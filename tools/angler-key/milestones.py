"""Check the CGB cascade and cliff approach using a user-supplied ROM."""

import argparse
import io

from pyboy import PyBoy


def checkpoint(p):
    state = io.BytesIO()
    p.save_state(state)
    return state


def restore(p, state):
    state.seek(0)
    p.load_state(state)


def exit_house(p, room, y):
    m = p.memory
    for warp in range(4):
        for i, value in enumerate((0, 0, room, 0x48, y)):
            m[0xD401 + warp * 5 + i] = value
    for slot in range(16):
        m[0xC280 + slot] = 0
    m[0xFF98], m[0xFF99], m[0xC11C] = 80, 112, 0
    p.button("down", 40)
    p.tick(300)
    assert m[0xFFF6] == room and m[0xDBA5] == 0


def trace(p):
    m = p.memory
    p.tick(3800)
    p.button("start", 8)
    p.tick(180)
    for button in ("a", "a", "start", "a"):
        p.button(button, 8)
        p.tick(100)
    assert m[0xDB95] == 0x0B and m[0xFFF6] == 0xA3
    house = checkpoint(p)
    exit_house(p, 0x2B, 0x68)
    below_keyhole = checkpoint(p)
    p.button("up", 35)
    p.tick()
    assert (m[0xC112], m[0xC173], m[0xD82B] & 0x10) == (2, 0x32, 0)
    print("No key: dialog $232, entrance closed")

    restore(p, below_keyhole)
    m[0xDB12] = 1
    p.button("up", 35)
    stages = {0: (1, 0), 40: (2, 0), 41: (3, 0), 169: (3, 1), 233: (3, 3),
              297: (3, 5), 457: (3, 10), 489: None}
    for frame in range(490):
        p.tick()
        if frame in stages:
            active = [(m[0xC290 + s], m[0xC3D0 + s]) for s in range(16)
                      if m[0xC280 + s] and m[0xC3A0 + s] == 0x5F]
            assert active == ([] if stages[frame] is None else [stages[frame]])
            assert m[0xD82B] & 0x10 and m[0xDB12] == 1
            assert m[0xC167] == (0 if frame == 489 else 2)
            assert m[0xD725] == (0xE1 if frame >= 233 else 0xE9)
            assert m[0xD737] == (0xC6 if frame >= 297 else 0x0E)
            print(f"{frame:3}  block={m[0xC167]:02X}  door={m[0xD725]:02X}  stairs={m[0xD737]:02X}")

    # Carry the observed status back to the house setup to isolate the upper-cliff approach.
    status = m[0xD82B]
    restore(p, house)
    m[0xD82B] = status
    exit_house(p, 0x1B, 0x58)
    assert m[0xD775] == 0x4A
    p.button("down", 75)
    p.tick(75)
    assert m[0xFFF6] == 0x2B and list(m[0xD401:0xD406]) == [1, 3, 0x7A, 0x50, 0x7C]
    p.button("up", 80)
    p.tick(120)
    assert (m[0xDBA5], m[0xFFF7], m[0xFFF6]) == (1, 3, 0x7A)
    print("Dry upper cliff $1B -> lower entrance $2B -> D4 $03:$7A")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("rom")
    args = parser.parse_args()
    emulator = PyBoy(args.rom, window="null", sound_emulated=False, cgb=True, ram_file=io.BytesIO(bytes(0x8000)))
    try:
        emulator.set_emulation_speed(0)
        trace(emulator)
    finally:
        emulator.stop(save=False)
