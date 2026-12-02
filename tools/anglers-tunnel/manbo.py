"""Compare Surf Harp exit, Manbo's lesson and first use on English DX v1.0."""

import argparse
from pathlib import Path

from compare import buttons, staged_room


def checkpoint(memory):
    return tuple(memory[address] for address in (0xFFF6, 0xFF98, 0xFF99))


def compare(rom):
    with staged_room(rom, [1, 3, 0x62, 80, 88]) as game:
        memory = game.memory
        memory[0xDB0C] = 1  # Flippers
        memory[0xDB00] = 9  # Ocarina on B
        memory[0xDB49] = 4  # Ballad
        memory[0xDB68] = 1  # Angler Fish defeated, Harp still uncollected

        buttons(game, "up", 44)
        game.tick(150)
        assert memory[0xDB68] == 3
        for frame in range(3400):
            if memory[0xC19F] and frame % 16 == 0:
                game.button("a", 2)
            game.tick()
            if memory[0xFFF6] == 0x2B:
                break
        game.tick(220)
        assert checkpoint(memory) == (0x2B, 72, 34)
        print("Surf Harp exit", checkpoint(memory))

        for chord, frames in (("down", 48), ("left", 50), ("left+a", 100),
                              ("none", 50), ("left", 70), ("left", 24),
                              ("none", 20), ("up", 75), ("none", 60)):
            buttons(game, chord, frames)
            game.tick()
        assert checkpoint(memory) == (0xFD, 11, 48)

        game.button("right", 120)
        seen = []
        for frame in range(3000):
            game.tick()
            if memory[0xC19F]:
                dialog = memory[0xC173]
                if not seen or dialog != seen[-1]:
                    seen.append(dialog)
                    assert checkpoint(memory) == (0xFD, 47, 48)
                    assert memory[0xDB49] == 4
                    print("Lesson dialog low byte", hex(dialog), "frame", frame + 1)
                if frame % 16 == 0:
                    game.button("a", 2)
            if memory[0xDB49] == 6:
                break
        assert seen == [0x85, 0x87, 0x88]
        assert (memory[0xDB49], memory[0xDB4A]) == (6, 1)
        print("Mambo learned and selected", frame + 1)

        buttons(game, "left", 160)
        game.tick(61)
        assert checkpoint(memory) == (0x2A, 104, 48)
        buttons(game, "b", 2)
        game.tick(661)
        assert checkpoint(memory) == (0x45, 56, 96)
        print("Manbo's Pond", checkpoint(memory))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--rom", required=True, type=Path)
    compare(parser.parse_args().rom)
