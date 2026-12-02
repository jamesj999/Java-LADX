#!/usr/bin/env python3
"""Staged Town Tool Shop check with a user-supplied English DX v1.0 ROM."""

import argparse
from io import BytesIO
from pathlib import Path

from pyboy import PyBoy


def check(p):
    m = p.memory

    def tick(frames):
        p.tick(frames, False)

    def button(key, frames, settle=1):
        p.button(key, frames)
        tick(frames + settle)

    def dialog(index):
        assert m[0xC19F] and m[0xC173] == index
        for frame in range(900):
            if not m[0xC19F] or m[0xC173] != index:
                return
            if frame % 18 == 0:
                p.button("a", 1)
            tick(1)
        raise AssertionError(f"Dialog {index:02x} did not close")

    p.set_emulation_speed(0)
    tick(3800)
    button("start", 8, 172)
    for key in ("a", "a", "start", "a"):
        button(key, 8, 92)
    assert m[0xFFF6] == 0xA3

    # Redirect only the starting house's exit. Both shop doors below use their own ROM warps.
    for index in range(4):
        start = 0xD401 + index * 5
        m[start : start + 5] = [0, 0, 0x93, 0x48, 0x62]
    m[0xC280:0xC290] = [0] * 16
    m[0xFF98], m[0xFF99], m[0xC11C] = 80, 112, 0
    button("down", 16, 140)
    assert m[0xFFF6] == 0x93
    m[0xDB4E], m[0xDB0D], m[0xDB5E] = 1, 1, 0x37  # Sword, medicine, 37 rupees.
    button("up", 20, 120)
    assert (m[0xFFF7], m[0xFFF6]) == (0x0E, 0xA1)
    m[0xFF98], m[0xFF99], m[0xFF9E] = 0x1D, 0x45, 2
    tick(2)
    button("b", 1)
    assert (m[0xC509], m[0xC505]) == (1, 0)

    m[0xFF98], m[0xFF99] = 0x50, 0x74
    tick(140)
    button("down", 12)
    assert (m[0xFFF6], m[0xFF99], m[0xC509], m[0xDB46], m[0xDB6E]) == (0xA1, 0x79, 1, 0, 0)
    dialog(0x2F)

    # Sample upward facing at frame $20. Every subsequent move, warp and dialog is normal input.
    m[0xFF98], m[0xFF99] = 0x5A, 0x40
    for _ in range(256):
        if m[0xFFE7] == 0x21:
            break
        tick(1)
    assert m[0xC380] == 2
    button("left", 10)
    button("down", 80, 120)
    assert m[0xFFF6] == 0x93 and 11 in m[0xDB00:0xDB0C]
    assert (m[0xDB46], m[0xDB6E], m[0xDC0C] & 0x40) == (1, 1, 0x40)
    assert list(m[0xDB5D:0xDB5F]) == [0, 0x37] and list(m[0xDB91:0xDB93]) == [0, 0]
    dialog(0x36)
    button("up", 18, 150)
    assert (m[0xFFF6], m[0xFF99], m[0xC200], m[0xC210]) == (0xA1, 0x74, 0x50, 0x40)
    dialog(0x38)
    tick(1)
    assert (m[0xC290], m[0xC2E0], m[0xDB0D], m[0xDB94]) == (5, 0xC0, 0, 0xFF)
    tick(1)  # First state-5 frame latches the motion block for the following Link update.
    button("down", 100)
    assert (m[0xFF99], m[0xDB5A], m[0xC11C], m[0xDB46]) == (0x74, 0, 0, 1)
    tick(140)
    assert (m[0xC11C], m[0xDB46], m[0xDB6E]) == (7, 0, 1)
    tick(260)
    button("up", 1, 5)
    button("a", 1, 240)
    assert m[0xFFF6] == 0xA1 and list(m[0xC505:0xC509]) == [5, 2, 3, 4]
    assert m[0xDB6E] == 1 and m[0xDB5E] == 0x37
    # A paid shield in the continued game uses the ordinary price and clears the hand.
    m[0xFF98], m[0xFF99], m[0xFF9E] = 0x5D, 0x45, 2
    tick(2)
    button("b", 1)
    assert m[0xC509] == 3
    m[0xFF98], m[0xFF99], m[0xFF9E] = 0x60, 0x60, 0
    tick(25)
    button("a", 1)
    dialog(0x32)
    tick(2)
    dialog(0x35)
    tick(100)
    assert m[0xC509] == 0 and m[0xDB5E] == 0x17 and m[0xDB46] == 0
    assert 4 in m[0xDB00:0xDB0C]

    # The shop greeting has no name tokens. Substitute a name-bearing dialog ID at its
    # normal open call, then observe the five decoded characters in the bank 00 printer.
    name = []
    original_name = list(m[0xDB4F:0xDB54])

    def select_name_dialog(_):
        assert p.register_file.A == 0x2E
        p.register_file.A = 6

    p.hook_register(0, 0x2385, select_name_dialog, None)
    p.hook_register(0, 0x2602, lambda _: name.append(p.register_file.A), None)
    button("a", 1)
    dialog(6)
    assert bytes(name) == b"THIEF" and list(m[0xDB4F:0xDB54]) == original_name
    p.hook_deregister(0, 0x2385)
    p.hook_deregister(0, 0x2602)
    tick(100)

    # Stock the continued file the same way as the connected Catfish's Maw route.
    assert m[0xDB4D] == 0
    m[0xDB0B] = 2  # Bombs owned with zero ammo.
    m[0xFF98], m[0xFF99], m[0xFF9E] = 0x7D, 0x45, 2
    tick(2)
    button("b", 1)
    assert m[0xC509] == 4
    m[0xFF98], m[0xFF99], m[0xFF9E] = 0x60, 0x60, 0
    tick(25)
    button("a", 8)
    dialog(0x33)
    tick(2)
    dialog(0x35)
    tick(100)
    assert m[0xC509] == 0 and m[0xDB5E] == 0x07 and m[0xDB46] == 0
    assert m[0xDB4D] == 0x10 and 2 in m[0xDB00:0xDB0C]
    print(
        "Seen 2F, stolen shovel 36, return 38, lethal beam, bow restock, "
        "paid shield, THIEF dialog name, ten bombs for ten rupees."
    )


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("rom", type=Path)
    with parser.parse_args().rom.open("rb") as rom:
        emulator = PyBoy(
            rom, window="null", sound_emulated=False, cgb=True, ram_file=BytesIO(bytes(0x8000))
        )
        try:
            check(emulator)
        finally:
            emulator.stop(save=False)
