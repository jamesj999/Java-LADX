#!/usr/bin/env python3
"""Compare shared Java audio writes with the same requests on the CGB ROM driver."""

import argparse
import importlib.metadata
import io
import re
from itertools import groupby
from pathlib import Path

from pyboy import PyBoy

AUDIO_SOURCE = Path(__file__).resolve().parents[2] / "LADX-Disassembly/src/code/audio"
WRITE = re.compile(r";; ([0-9A-F]{2}):([0-9A-F]{4}) \$(E0|E2)(?: \$([0-9A-F]{2}))?")
REQUEST = {"JINGLE": 0xFFF2, "WAVE": 0xFFF3, "NOISE": 0xFFF4}
OWNER = {"JINGLE": 0xD31F, "WAVE": 0xD33F, "NOISE": 0xD34F}
CONTINUATION = {"JINGLE": 0xD361, "WAVE": 0xD371, "NOISE": 0xD379}
# DI; LD SP,CFFF; switch to bank 1F; copy requests; run PlayAudioStep; JR -2.
DRIVER_STEP = [
    0xF3,
    0x31,
    0xFF,
    0xCF,
    0x3E,
    0x1F,
    0xCD,
    0x0C,
    0x08,
    0xCD,
    0xCC,
    0x7F,
    0xCD,
    0xA4,
    0x08,
    0x18,
    0xFE,
]


def verified_write_sites(rom):
    for source in sorted(AUDIO_SOURCE.glob("*.asm")):
        for line in source.read_text().splitlines():
            match = WRITE.search(line)
            if match:
                bank, address, opcode = (int(value, 16) for value in match.groups()[:3])
                offset = bank * 0x4000 + address - 0x4000
                register = int(match[4], 16) if match[4] else None
                instruction = bytes([opcode] if register is None else [opcode, register])
                if rom[offset : offset + len(instruction)] != instruction:
                    raise ValueError(f"ROM instruction differs at {bank:02x}:{address:04x}")
                yield bank, address, register


def compare(rom, sites, name, frames):
    player = PyBoy(
        str(rom), window="null", sound_emulated=True, cgb=True, ram_file=io.BytesIO(bytes(0x8000))
    )
    player.set_emulation_speed(0)
    try:
        player.tick(100, render=False, sound=False)
        player.memory[0xC000:0xC003] = [0xF3, 0x18, 0xFE]
        player.register_file.PC = 0xC000
        player.tick(1, render=False, sound=False)
        player.memory[0xC000 : 0xC000 + len(DRIVER_STEP)] = DRIVER_STEP
        player.memory[0xD300:0xD400] = [0] * 256
        player.memory[0xC10B] = 0  # one music step per call
        player.memory[0xC50E] = 0  # disable incidental room noise requests
        player.memory[0xFF26] = 0
        player.memory[0xFF26] = 0x80
        player.memory[0xFF24] = 0x77
        player.memory[0xFF25] = 0xFF

        track, _, first, last, release, resume = map(int, frames[0][2:8])
        player.memory[0xD368] = track
        writes = []

        def on_write(fixed):
            r = player.register_file
            register = r.C if fixed is None else fixed
            if first <= register <= last or 0x30 <= register <= 0x3F:
                writes.append((register, r.A))

        for bank, address, fixed in sites:
            player.hook_register(bank, address, on_write, fixed)

        matched = 0
        compared_ticks = 0
        started = False
        priorities = []
        initial_wave = []
        for row in frames:
            tick, request = int(row[1]), int(row[3])
            java = [int(value, 16) for value in row[8:]]
            writes.clear()
            player.memory[REQUEST[name]] = request
            player.register_file.PC = 0xC000
            player.tick(1, render=False, sound=False)
            if player.register_file.PC != 0xC00F:
                raise RuntimeError(f"{name} tick {tick}: ROM driver step did not return")

            channel = [reg << 8 | value for reg, value in writes if first <= reg <= last]
            if tick == 0:
                initial_wave = [(reg, value) for reg, value in writes if 0x30 <= reg <= 0x3F]
            started |= request != 0
            if request:
                priorities.append(f"{request:02X}->{player.memory[CONTINUATION[name]]:02X}")
            if started and tick < resume:
                if bool(player.memory[OWNER[name]] & 0x80) != (tick < release):
                    raise ValueError(f"{name} tick {tick}: unexpected ROM ownership")
                if java != channel:
                    raise ValueError(f"{name} tick {tick}: Java {java!r}, ROM {channel!r}")
                matched += len(channel)
                compared_ticks += 1
            if tick == resume:
                # Compare the resumed note's envelope/level and frequency/trigger writes.
                # The score emulation and ROM differ in redundant sweep/DAC/length writes.
                note_registers = range(last - 2, last + 1)
                rom_note = [write for write in channel if write >> 8 in note_registers]
                java_note = [write for write in java if write >> 8 in note_registers]
                if not rom_note or java_note != rom_note:
                    raise ValueError(
                        f"{name} tick {tick}: Java note {java_note!r}, ROM note {rom_note!r}"
                    )
                matched += len(rom_note)
                compared_ticks += 1
                if name == "WAVE":
                    restored = [(reg, value) for reg, value in writes if 0x30 <= reg <= 0x3F]
                    if len(restored) != 16 or restored != initial_wave:
                        raise ValueError("ROM did not restore the music waveform")
        print(
            f"{name}: {matched} writes match across {compared_ticks} ticks, release {release}, "
            f"resume {resume}, request->continuation {' '.join(priorities)}"
        )
    finally:
        player.stop(save=False)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--rom", required=True, type=Path)
    parser.add_argument("--java-trace", required=True, type=Path)
    args = parser.parse_args()
    sites = list(verified_write_sites(args.rom.read_bytes()))
    print(
        f"PyBoy {importlib.metadata.version('pyboy')}, {len(sites)} verified write sites",
        flush=True,
    )
    for name, rows in groupby(
        map(str.split, args.java_trace.read_text().splitlines()), key=lambda row: row[0]
    ):
        compare(args.rom, sites, name, list(rows))


if __name__ == "__main__":
    main()
