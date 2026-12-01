"""Probe the closed Egg performance and walk through its live entrance (English DX 1.0)."""
import argparse
import hashlib
import io

from pyboy import PyBoy


def instrument_tiles(memory):
    pixels = bytearray()
    for address in range(0x8500, 0x8700, 2):
        lo, hi = memory[address:address + 2]
        for shift in range(7, -1, -1):
            pixels.append(((lo >> shift) & 1) | (((hi >> shift) & 1) << 1))
    return hashlib.sha256(pixels).hexdigest()


def perform(game, count):
    m = game.memory
    # Redirect the house exit, clear the house actors and equip the learned Ballad on B.
    for index in range(4):
        for field, value in enumerate((0, 0, 6, 88, 88)):
            m[0xd401 + index * 5 + field] = value
    for slot in range(16):
        m[0xc280 + slot] = 0
    m[0xff98], m[0xff99], m[0xc11c] = 80, 112, 0
    for i in range(count):
        m[0xdb65 + i] = 3
    m[0xdb00], m[0xdb49], m[0xdb4a] = 9, 4, 0
    game.button("down", 16)
    game.tick(180, False)
    assert m[0xfff6] == 6 and m[0xd746] == 0xaa and not m[0xd806] & 0x10
    game.button("b", 1)
    previous = None
    for frame in range(3500):
        game.tick(1, False)
        actors = [i for i in range(16) if m[0xc280+i] and m[0xc3a0+i] == 0xde]
        state = (len(actors), m[0xd465], m[0xd746], m[0xd806])
        if state != previous:
            print(count, frame, state)
            previous = state
        if m[0xc19f] and frame % 16 == 0:
            game.button("a", 1)
        if frame == 600:
            assert m[0xd465] == (0x47 if count == 8 else 0x42)
            print("Instrument tile hash", instrument_tiles(m))
        if count == 3:
            if frame == 650:
                game.button("a", 1)
            if frame == 651:
                assert state == (1, 0x42, 0xaa, 0x80) and m[0xc167] == 0
                return
        elif frame == 3100:
            assert m[0xd746] == 0xcb and m[0xd806] & 0x10
            game.button("up", 120)
        elif m[0xfff6] == 0x70:
            assert m[0xfff7] == 8
            print("Entered $08:$70 at frame", frame)
            return
    raise RuntimeError("Egg entrance not reached")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("rom")
    args = parser.parse_args()
    with open(args.rom, "rb") as rom:
        game = PyBoy(rom, window="null", sound_emulated=False, cgb=True, ram_file=io.BytesIO(bytes(0x8000)))
        try:
            game.set_emulation_speed(0)
            game.tick(3800, False)
            game.button("start", 8)
            game.tick(180, False)
            for button in ("a", "a", "start", "a"):
                game.button(button, 8)
                game.tick(100, False)
            assert game.memory[0xfff6] == 0xa3
            base = io.BytesIO()
            game.save_state(base)
            for count in (3, 8):
                base.seek(0)
                game.load_state(base)
                perform(game, count)
        finally:
            game.stop(save=False)


if __name__ == "__main__":
    main()
