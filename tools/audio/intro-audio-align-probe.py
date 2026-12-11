#!/usr/bin/env python3
"""Compare local Java and PyBoy intro audio at paired frame boundaries."""

import argparse
from collections import Counter
import hashlib
import importlib.metadata
import io
import json
from pathlib import Path
import re
import wave

import numpy as np
from pyboy import PyBoy


ROOT = Path(__file__).resolve().parents[2]
SAMPLE_RATE = 48000
CLOCK_HZ = 4194304
CYCLES_PER_FRAME = 70224
APU_REGISTERS = {
    **dict(zip(range(0x10, 0x15), ("NR10", "NR11", "NR12", "NR13", "NR14"))),
    **dict(zip(range(0x16, 0x1F), ("NR21", "NR22", "NR23", "NR24", "NR30", "NR31", "NR32", "NR33", "NR34"))),
    **dict(zip(range(0x20, 0x27), ("NR41", "NR42", "NR43", "NR44", "NR50", "NR51", "NR52"))),
}


def audio_write_sites(rom):
    """Find annotated LDH/LD A-to-register writes in the ROM audio routines."""
    source_dir = ROOT / "LADX-Disassembly/src/code"
    for source in sorted((source_dir / "audio").glob("*.asm")) + [source_dir / "intro.asm"]:
        for line in source.read_text().splitlines():
            match = re.search(r";; ([0-9A-F]{2}):([0-9A-F]{4}) ((?:\$[0-9A-F]{2} ?)+)", line)
            if not match:
                continue
            bank, address = (int(field, 16) for field in match.groups()[:2])
            code = bytes.fromhex(match[3].replace("$", ""))
            if code == b"\xe2":
                register = None  # LDH [C], A
            elif code[0] == 0xE0 and code[1] in APU_REGISTERS:
                register = code[1]  # LDH [imm8], A
            elif code[0] == 0xEA and code[2] == 0xFF and code[1] in APU_REGISTERS:
                register = code[1]  # LD [imm16], A
            else:
                continue
            offset = bank * 0x4000 + (address & 0x3FFF)
            if rom[offset : offset + len(code)] != code:
                raise ValueError(f"ROM instruction mismatch at {bank:02X}:{address:04X}")
            yield bank, address, register


def capture_emulator(rom_path, sites, frames):
    records, chunks, stages = [], [], {}
    tick = 0
    origin = None
    emulator = PyBoy(
        str(rom_path), window="null", cgb=True, sound_emulated=True,
        sound_sample_rate=SAMPLE_RATE, ram_file=io.BytesIO(bytes(0x8000)),
    )
    emulator.set_emulation_speed(0)

    def register_write(fixed_register):
        registers = emulator.register_file
        register = registers.C if fixed_register is None else fixed_register
        if origin is not None and register in APU_REGISTERS:
            records.append(dict(frame=tick - origin, register=register, value=registers.A))

    def noise_request(noise):
        if origin is not None:
            records.append(dict(frame=tick - origin, noise=noise))

    try:
        for bank, address, register in sites:
            emulator.hook_register(bank, address, register_write, register)
        emulator.hook_register(1, 0x70A9, noise_request, 12)
        emulator.hook_register(1, 0x71D6, noise_request, 15)
        while len(chunks) < frames:
            if origin is None and tick >= 1000:
                raise RuntimeError("Intro sea stage was not reached in 1000 boot ticks")
            emulator.tick(1, render=False, sound=True)
            stage = emulator.memory[0xDB96]
            if origin is not None:
                chunks.append(emulator.sound.ndarray.astype(np.int16) * 256)
                stages.setdefault(f"{stage:02X}", tick - origin)
            elif stage == 3:
                # Java begins in the initialized sea state. Both compared intervals
                # advance that state, so the tick that sets it lies outside the capture.
                origin = tick + 1
            tick += 1
    finally:
        emulator.stop(save=False)
    return origin, chunks, records, stages


def read_chunks(path, sample_counts):
    with wave.open(str(path), "rb") as source:
        if (source.getnchannels(), source.getsampwidth(), source.getframerate(),
                source.getnframes()) != (2, 2, SAMPLE_RATE, sum(sample_counts)):
            raise ValueError(f"Unexpected PCM format or length in {path.name}")
        pcm = np.frombuffer(source.readframes(source.getnframes()), dtype="<i2").reshape(-1, 2)
    return np.split(pcm, np.cumsum(sample_counts)[:-1])


def correlation(a, b):
    if np.std(a) == 0 or np.std(b) == 0:
        return None
    return float(np.corrcoef(a, b)[0, 1])


def pcm_metrics(chunks, reference, sizes):
    spans = [chunk[:size].astype(float) for chunk, size in zip(chunks, sizes)]
    pcm = np.concatenate(spans)
    result = dict(stereo_rms=float(np.sqrt(np.mean(pcm ** 2))), dc_left_right=pcm.mean(axis=0).tolist())
    if reference is not None:
        reference_spans = [chunk[:size].astype(float) for chunk, size in zip(reference, sizes)]
        other = np.concatenate(reference_spans)
        result["sample_correlation_left_right"] = [
            correlation(pcm[:, side], other[:, side]) for side in range(2)
        ]
        result["frame_rms_correlation"] = correlation(
            [np.sqrt(np.mean(span ** 2)) for span in spans],
            [np.sqrt(np.mean(span ** 2)) for span in reference_spans],
        )
    return result


def compare_writes(engine, emulator):
    result = {}
    for register, name in APU_REGISTERS.items():
        java = [(r["frame"], r["value"]) for r in engine if r.get("register") == register]
        pyboy = [(r["frame"], r["value"]) for r in emulator if r.get("register") == register]
        if java or pyboy:
            result[name] = dict(
                java=len(java), pyboy=len(pyboy),
                same_value_and_frame=sum((Counter(java) & Counter(pyboy)).values()),
                value_sequence_identical=[value for _, value in java] == [value for _, value in pyboy],
            )
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--rom", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True, help="Directory from captureIntroAudio")
    args = parser.parse_args()
    engine = [json.loads(line) for line in (args.output / "engine.jsonl").read_text().splitlines()]
    engine_frames = [r for r in engine if "samples" in r]
    frames = len(engine_frames)
    if not frames or [r["frame"] for r in engine_frames] != list(range(frames)):
        raise ValueError("Java capture must contain a contiguous frame trace starting at frame zero")
    rom = args.rom.read_bytes()
    sites = list(audio_write_sites(rom))
    origin, reference, emulator, stages = capture_emulator(args.rom, sites, frames)
    engine_sizes = [r["samples"] for r in engine_frames]
    emulator_sizes = [len(chunk) for chunk in reference]
    common_sizes = list(map(min, engine_sizes, emulator_sizes))
    if min(common_sizes) <= 0:
        raise ValueError("A paired frame had no PCM samples")
    before = read_chunks(args.output / "engine-pre-hpf.wav", engine_sizes)
    after = read_chunks(args.output / "engine.wav", engine_sizes)
    noise_java = [(r["frame"], r["noise"]) for r in engine if "noise" in r]
    noise_pyboy = [(r["frame"], r["noise"]) for r in emulator if "noise" in r]
    engine_stages = {}
    for r in engine:
        if "stage" in r:
            engine_stages.setdefault(r["stage"], r["frame"])
    nominal_samples = (frames * CYCLES_PER_FRAME * SAMPLE_RATE) // CLOCK_HZ
    result = dict(
        rom_sha256=hashlib.sha256(rom).hexdigest(),
        route_sha256=hashlib.sha256(f"no-input;after-first-sea-stage;{frames}-frames".encode()).hexdigest(),
        emulator="PyBoy " + importlib.metadata.version("pyboy"),
        frames=frames,
        sample_rate=SAMPLE_RATE,
        emulator_first_tick=origin,
        engine_stages=engine_stages,
        emulator_subtypes=stages,
        samples=dict(
            java=sum(engine_sizes), pyboy=sum(emulator_sizes), nominal_full_frames=nominal_samples,
            common_prefixes=sum(common_sizes), java_histogram=dict(sorted(Counter(engine_sizes).items())),
            pyboy_histogram=dict(sorted(Counter(emulator_sizes).items())),
        ),
        noise_java=noise_java,
        noise_pyboy=noise_pyboy,
        register_hook_sites=len(sites),
        register_writes=compare_writes(engine, emulator),
        pcm16_common_prefixes=dict(
            java_pre_hpf=pcm_metrics(before, reference, common_sizes),
            java_post_hpf=pcm_metrics(after, reference, common_sizes),
            pyboy=pcm_metrics(reference, None, common_sizes),
        ),
    )
    summary = json.dumps(result, indent=2, allow_nan=False) + "\n"
    (args.output / "intro-audio-alignment.json").write_text(summary)
    print(summary, end="")


if __name__ == "__main__":
    main()
