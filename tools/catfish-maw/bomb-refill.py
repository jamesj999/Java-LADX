"""Verify the $9B ten-bomb refill from a staged English DX v1.0 entry."""

import argparse
import importlib.util
import io
from pathlib import Path

from pyboy import PyBoy


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("rom")
    args = parser.parse_args()

    spec = importlib.util.spec_from_file_location(
        "first_stalfos", Path(__file__).with_name("first-stalfos.py")
    )
    first_stalfos = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(first_stalfos)

    game = PyBoy(
        args.rom, window="null", sound_emulated=False, cgb=True,
        ram_file=io.BytesIO(bytes(0x8000)),
    )
    try:
        # ROM inventory order is B, A, then the subscreen.
        first_stalfos.stage(game, room=0x9B, x=72, y=92, items=(10, 1, 2), bombs=0)
        memory = game.memory
        slots = [
            slot for slot in range(16)
            if memory[0xC280 + slot] and memory[0xC3A0 + slot] == 0x86
        ]
        assert len(slots) == 1
        slot = slots[0]
        assert (memory[0xC200 + slot], memory[0xC210 + slot]) == (72, 96)
        assert memory[0xC3B0 + slot] == 2
        assert (memory[0xFF98], memory[0xFF99]) == (72, 92)
        assert memory[0xDB4D] == 0
        first_stalfos.hold(game, "b", 24)
        assert memory[0xFFF6] == 0x9B
        assert memory[0xC280 + slot] == 0
        assert memory[0xDB4D] == 0x10
        print("Room $9B, Feather jump at (72,92), bombs 0 → 10")
    finally:
        game.stop(save=False)


if __name__ == "__main__":
    main()
