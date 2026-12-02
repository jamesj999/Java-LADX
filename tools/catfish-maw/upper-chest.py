"""Verify the Catfish's Maw upper seam and $A0 chest on English DX v1.0."""

import argparse
import io
from pathlib import Path
import runpy

from pyboy import PyBoy


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("rom")
    args = parser.parse_args()
    fixture = runpy.run_path(str(Path(__file__).with_name("first-stalfos.py")))
    game = PyBoy(
        args.rom, window="null", sound_emulated=False, cgb=True,
        ram_file=io.BytesIO(bytes(0x8000)),
    )
    frame = 0
    memory = game.memory

    def play(*commands):
        nonlocal frame
        for button, frames in commands:
            fixture["hold"](game, button, frames)
            game.tick(1, False)
            frame += frames + 1

    def checkpoint(room, x, y, rupees, keys):
        actual = (memory[0xFFF7], memory[0xFFF6], memory[0xFF98], memory[0xFF99])
        assert actual == (4, room, x, y), actual
        wallet = int(f"{memory[0xDB5D]:02x}{memory[0xDB5E]:02x}")
        assert wallet == rupees, wallet
        assert memory[0xDBD0] == keys
        print(f"{frame}\t04:{room:02X}\t{x}\t{y}\t{wallet}\t{keys}")

    try:
        fixture["stage"](game, room=0x9D, x=80, y=102, items=(10, 6, 3), settle_frames=45)
        # One Small Key in the current and saved D5 buffers, plus 158 BCD rupees.
        memory[0xDBD0] = memory[0xDB2E] = 1
        memory[0xDB5D], memory[0xDB5E] = 0x01, 0x58
        print("frame\tmap:room\tx\ty\trupees\tD5 keys")
        checkpoint(0x9D, 80, 102, 158, 1)
        play(("down", 71), (None, 33))
        checkpoint(0x9F, 80, 16, 158, 0)
        play(("down", 8), ("right", 83), (None, 41))
        checkpoint(0xA0, 11, 23, 158, 0)
        assert memory[0xD728] == 0xA0
        play(("down", 3), ("right", 6), ("a", 1), (None, 57), (None, 15))
        checkpoint(0xA0, 102, 25, 158, 0)
        play(("down", 17), ("right", 18), ("up", 5), ("a", 1))
        assert memory[0xD728] == 0xA1
        play((None, 140), ("a", 1), (None, 220))
        checkpoint(0xA0, 120, 42, 358, 0)
        assert memory[0xD9A0] & 0x10
    finally:
        game.stop(save=False)


if __name__ == "__main__":
    main()
