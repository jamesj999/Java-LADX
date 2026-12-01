"""Local WRAM checkpoints. Boot with blank SRAM, redirect the house door to the Egg pit."""

import argparse
import hashlib
import io
from pathlib import Path

from pyboy import PyBoy

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("rom", type=Path)
args = parser.parse_args()
print("ROM", hashlib.sha256(args.rom.read_bytes()).hexdigest())
p = PyBoy(
    str(args.rom), window="null", sound_emulated=False, cgb=True, ram_file=io.BytesIO(bytes(0x8000))
)
p.set_emulation_speed(0)
m = p.memory
try:
    p.tick(3800)
    p.button("start", 8)
    p.tick(180)
    for button in ["a", "a", "start", "a"]:
        p.button(button, 8)
        p.tick(100)
    assert m[0xFFF6] == 0xA3
    for i in range(4):
        for j, value in enumerate([1, 8, 0x73, 0x48, 0x70]):
            m[0xD401 + 5 * i + j] = value
    for i in range(16):
        m[0xC280 + i] = 0
    m[0xFF98], m[0xFF99], m[0xC11C] = 80, 112, 0
    p.button("down", 40)
    p.tick(300)
    assert m[0xFFF6] == 0x73
    p.button("up", 75)
    p.tick(300)
    assert m[0xFFF6] == 0x74 and m[0xFFF7] == 8
    s = next(i for i in range(16) if m[0xC280 + i] and m[0xC3A0 + i] == 0xE6)
    print(
        "pit -> arena",
        hex(m[0xFFF6]),
        "slot",
        s,
        "dialog",
        hex(m[0xC19F]),
        "visited",
        hex(m[0xDA74]),
    )
    base = io.BytesIO()
    p.save_state(base)
    # Independent pre-transition setups. Timers, position and health below are injected.
    for form, state, health in [(1, 5, 255), (2, 9, 255), (3, 3, 239), (4, 13, 255), (5, 0, 239)]:
        base.seek(0)
        p.load_state(base)
        m[0xC19F], m[0xC11C], m[0xC16B] = 0, 0, 4
        m[0xD219], m[0xC290 + s], m[0xC360 + s] = form, state, health
        m[0xC200 + s], m[0xC210 + s], m[0xC310 + s] = 80, 48, 0
        m[0xC2E0 + s], m[0xC300 + s], m[0xC410 + s] = 0, 0, 0
        for _ in range(6):
            p.tick()
            if m[0xD219] != form or m[0xC290 + s] != state:
                break
        print(
            "after",
            form,
            state,
            "->",
            m[0xD219],
            m[0xC290 + s],
            hex(m[0xC2E0 + s]),
            "sheets",
            hex(m[0xC195]),
            hex(m[0xC196]),
        )
        assert (m[0xD219], m[0xC290 + s]) == ((form + 1, 0) if form < 5 else (5, 1))
    m[0xC19F], m[0xC290 + s], m[0xC2E0 + s], m[0xD223] = 0, 2, 0, 0
    p.tick(8)
    stairs = next(i for i in range(16) if m[0xC280 + i] and m[0xC390 + i] == 2)
    print("stairs", stairs, m[0xC200 + stairs], m[0xC210 + stairs])
    m[0xC2E0 + stairs] = 1
    m[0xFF98], m[0xFF99] = 72, 100
    p.tick(4)
    m[0xFF98], m[0xFF99] = 80, 48
    for _ in range(180):
        p.tick()
        if m[0xDB95] == 1:
            break
    print("ending", m[0xDB95], m[0xDB96], hex(m[0xFF99]))
    assert m[0xDB95] == 1
finally:
    p.stop(save=False)
