#!/usr/bin/env python3
"""Run the controlled Key Cavern entrance route using a locally supplied ROM."""

import argparse
import hashlib
import io
import json
from pathlib import Path

from pyboy import PyBoy

ROOT = Path(__file__).resolve().parents[2]


def setup(p, *, boots_west=False):
    room, x, y, direction = (0x46, 24, 48, 0) if boots_west else (0x52, 72, 108, 2)
    p.tick(3800)
    p.button("start", 8)
    p.tick(180)
    for key in ("a", "a", "start", "a"):
        p.button(key, 8)
        p.tick(100)
    m = p.memory
    assert m[0xDB95] == 0x0B and m[0xFFF6] == 0xA3

    # Redirect the house exit through the normal room loader.
    for warp in range(4):
        for offset, value in enumerate((1, 2, room, x, y)):
            m[0xD401 + warp * 5 + offset] = value
    for slot in range(16):
        m[0xC280 + slot] = 0
    m[0xFF98], m[0xFF99], m[0xC11C] = 80, 112, 0
    p.button("down", 40)
    p.tick(310)
    assert m[0xFFF6] == room and m[0xFFF7] == 2 and m[0xC124] == 0

    # Give Link the starting equipment and entry pose.
    for address, value in {
        0xFF98: x,
        0xFF99: y,
        0xFF9A: 0,
        0xFF9B: 0,
        0xFFA2: 0,
        0xFFA3: 0,
        0xFF9E: direction,
        0xDB43: 1,
        0xDB44: 1,
        0xDB00: 3,
        0xDB01: 1,
        0xDB03: 4,  # shield, Feather and powder in backpack slots 1–3
        0xDB04: 10,
        0xDB05: 12,
        0xDB4C: 0x19,
        0xDB4E: 1,
        0xDB5A: 24,
        0xDB5B: 3,
    }.items():
        m[address] = value


def snapshot(m):
    return {
        "map": m[0xFFF7],
        "room": m[0xFFF6],
        "position": [m[0xFF98], m[0xFF99]],
        "health": m[0xDB5A],
        "max_hearts": m[0xDB5B],
        "instrument_3_flags": m[0xDB67],
        "link_motion": m[0xC11C],
        "carry": m[0xC15C],
        "room_event": m[0xC18E],
        "room_event_resolved": m[0xC18F],
        "scroll": m[0xC124],
        "chest_tile": m[0xD735] if m[0xFFF6] == 0x46 else m[0xD739],
        "bombs": m[0xDB4D],
        "inventory": list(m[0xDB00:0xDB0C]),
        "small_keys": m[0xDBD0],
        "nightmare_key": m[0xDBCF],
        "room_status": m[0xD900 + m[0xFFF6]],
        "entities": [
            dict(
                slot=slot,
                type=m[0xC3A0 + slot],
                status=m[0xC280 + slot],
                position=[m[0xC200 + slot], m[0xC210 + slot]],
            )
            for slot in range(16)
            if m[0xC280 + slot]
        ],
    }


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--rom", type=Path, default=ROOT / "java/src/main/resources/rom/azle.gbc")
    parser.add_argument("--setup", choices=("entrance", "boots-west"), default="entrance")
    parser.add_argument("--route", type=Path)
    parser.add_argument(
        "--extension",
        type=Path,
        action="append",
        default=[],
        help="append a continuation, in order",
    )
    parser.add_argument(
        "--trace-stalfos", action="store_true", help="record $54 background collision corrections"
    )
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    boots_west = args.setup == "boots-west"
    route = args.route or Path(__file__).with_name(
        "boots-west-staged.tsv" if boots_west else "entrance.tsv"
    )
    p = PyBoy(
        str(args.rom),
        window="null",
        sound_emulated=False,
        cgb=True,
        ram_file=io.BytesIO(bytes(0x8000)),
    )
    p.set_emulation_speed(0)
    checkpoints = {}
    frame = 0
    steps = route.read_text().splitlines()
    for extension in args.extension:
        steps.extend(extension.read_text().splitlines())
    stalfos_collisions = []
    pending_stalfos = None

    def trace_stalfos(phase):
        nonlocal pending_stalfos
        m = p.memory
        if m[0xFFF6] != 0x54 or m[0xFFF7] != 2:
            return
        slot = p.register_file.C
        position = [m[0xC200 + slot], m[0xC210 + slot]]
        if phase == "before":
            pending_stalfos = position
        elif pending_stalfos != position:
            stalfos_collisions.append(
                {
                    "frame": frame,
                    "slot": slot,
                    "state": m[0xC290 + slot],
                    "height": m[0xC310 + slot],
                    "speed": [m[0xC240 + slot], m[0xC250 + slot]],
                    "proposed": pending_stalfos,
                    "corrected": position,
                    "flags": m[0xC2A0 + slot],
                    "objects": [m[0xC503], m[0xC50D]],
                }
            )

    try:
        setup(p, boots_west=boots_west)
        if args.trace_stalfos:
            for address in (0x4B0F, 0x4B1E):
                p.hook_register(0x06, address, trace_stalfos, "before")
            for address in (0x4B12, 0x4B21):
                p.hook_register(0x06, address, trace_stalfos, "after")
        start = snapshot(p.memory)
        for line in steps:
            if not line.strip() or line.startswith("#"):
                continue
            buttons, duration, *label = line.split()
            pressed = [] if buttons == "none" else buttons.split("+")
            for button in pressed:
                p.button_press(button)
            if args.trace_stalfos:
                for _ in range(int(duration)):
                    frame += 1
                    p.tick()
            else:
                p.tick(int(duration))
                frame += int(duration)
            for button in pressed:
                p.button_release(button)
            if label:
                checkpoints[label[0]] = dict(frame=frame, **snapshot(p.memory))
    finally:
        p.stop(save=False)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(
        json.dumps(
            {
                "rom_sha256": hashlib.sha256(args.rom.read_bytes()).hexdigest(),
                "route_sha256": hashlib.sha256(route.read_bytes()).hexdigest(),
                "extension_sha256": hashlib.sha256(args.extension[0].read_bytes()).hexdigest()
                if args.extension
                else None,
                "extension_hashes": [
                    hashlib.sha256(path.read_bytes()).hexdigest() for path in args.extension
                ],
                "setup": f"D3 {args.setup} via redirected house exit, then level-one equipment and entry pose",
                "start": start,
                "checkpoints": checkpoints,
                "stalfos_collisions": stalfos_collisions,
            },
            indent=2,
        )
        + "\n"
    )


if __name__ == "__main__":
    main()
