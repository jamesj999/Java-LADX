"""Verify the BA horse-piece shutter in the original English DX ROM."""
import argparse
import io
from pathlib import Path

from pyboy import PyBoy

from entrance import stage_entrance


def replay(game, second_throw_delay):
    stage_entrance(game, destination=(0xBA, 141, 64), bracelet_level=2)
    memory = game.memory

    def press(chord, frames):
        buttons = chord.split("+") if chord else []
        for button in buttons:
            game.button_press(button)
        game.tick(frames)
        for button in buttons:
            game.button_release(button)

    def piece(slot):
        return tuple(memory[address + slot] for address in (0xC280, 0xC290, 0xC3B0))

    def doors():
        return tuple(memory[address] for address in (0xD741, 0xD751, 0xD74A, 0xD75A))

    closed = (0x39, 0x3A, 0x3B, 0x3C)
    assert (piece(0), piece(1)) == ((5, 0, 1), (5, 0, 4))
    for chord, frames in (
        ("left", 57), ("left+a", 8), ("right+a", 30), ("left+a", 1),
        ("", 24), ("a", 1), ("", 90), ("left", 110), ("", 70),
        ("a", 24), ("", 1), ("right+a", 1), ("", 24),
    ):
        press(chord, frames)
    assert piece(0) == (7, 2, 1)
    press("a", 1)
    press("", 85)
    assert piece(0) == (5, 3, 0) and doors() == closed

    for chord, frames in (
        ("right", 19), ("down", 9), ("a", 24), ("", 1),
        ("left+a", 1), ("", 24 + second_throw_delay),
    ):
        press(chord, frames)
    assert piece(1) == (7, 2, 4)
    press("a", 1)
    assert piece(1)[:2] == (5, 2)
    press("", 100)
    assert memory[0xFFF6] == 0xBA
    return (piece(0), piece(1)), doors()


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--rom", required=True, type=Path)
    args = parser.parse_args()
    for delay, expected in (
        (0, (((5, 4, 1), (5, 4, 1)), (0x39, 0x3A, 0x3B, 0x3C))),
        (1, (((5, 4, 0), (5, 4, 0)), (0x09, 0x0A, 0x0B, 0x0C))),
    ):
        game = PyBoy(str(args.rom), window="null", sound_emulated=False, cgb=True,
                     ram_file=io.BytesIO(bytes(0x8000)))
        try:
            result = replay(game, delay)
            assert result == expected, (delay, result)
            print(f"BA delay={delay} pieces={result[0]} doors={result[1]}")
        finally:
            game.stop(save=False)
