"""Compare local Face Shrine milestones on English DX v1.0 using PyBoy."""
import argparse
import io
from pathlib import Path

from pyboy import PyBoy

from entrance import stage_entrance


def play(game, inputs):
    for chord, frames in inputs:
        buttons = chord.split("+") if chord else []
        for button in buttons:
            game.button_press(button)
        game.tick(frames)
        for button in buttons:
            game.button_release(button)


def stairs(game):
    stage_entrance(game, destination=(0xB9, 141, 64), bracelet_level=2)
    play(game, (
        ("left", 20), ("down", 55), ("left", 65), ("up", 20), ("left", 65),
        ("down", 20), ("right", 36), ("down", 9), ("", 65),
    ))
    memory = game.memory
    assert (memory[0xFFF6], memory[0xFF98], memory[0xFF99]) == (0xDC, 24, 19)
    print("Staged B9 stairs reach DC at (24,19)")


def hookshot_and_key_block(game):
    stage_entrance(game, destination=(0xC6, 140, 84), bracelet_level=2)
    memory = game.memory
    memory[0xDB00] = 6  # Stage Hookshot on B.
    assert memory[0xDBD0] == 0
    play(game, (("up", 36), ("left", 3), ("b", 1), ("", 65)))
    assert (memory[0xFFF6], memory[0xFF98], memory[0xFF99]) == (0xC6, 56, 47)
    play(game, (("up", 110), ("down", 8), ("left", 45), ("up", 115), ("", 65)))
    assert (memory[0xFFF6], memory[0xFF98], memory[0xFF99]) == (0xC6, 36, 34)
    assert (memory[0xD722], memory[0xDBD0]) == (0xDE, 0)
    print("Staged C6 Hookshot arrives at (56,47) and the key block stops Link at (36,34)")


def nightmare_key(game):
    stage_entrance(game, destination=(0xB6, 56, 74), bracelet_level=2)
    memory = game.memory
    assert memory[0xC18E] == 0x0D
    assert (memory[0xD734], memory[0xDBCF]) == (0xA0, 0)
    play(game, (("down", 1), ("a", 3), ("up+a", 24), ("up", 1)))
    assert any(memory[0xC280 + slot] == 7 and memory[0xC3A0 + slot] == 5
               for slot in range(16))
    assert (memory[0xD734], memory[0xDBCF]) == (0xA0, 0)
    play(game, (("a", 30), ("", 150)))
    assert (memory[0xFFF6], memory[0xD734], memory[0xDBCF], memory[0xDB32]) == (0xB6, 0xA1, 1, 1)
    print("Staged B6 pot opens chest $23 and awards the Nightmare Key")


def nightmare_door(game):
    stage_entrance(game, destination=(0xC4, 80, 112), bracelet_level=2)
    memory = game.memory
    memory[0xDBCF] = memory[0xDB32] = 1  # Stage the independently verified B6 reward.
    assert (memory[0xD715], memory[0xD716]) == (0xA4, 0xA5)
    play(game, (("up", 90), ("", 90)))
    assert (memory[0xFFF6], memory[0xD715], memory[0xD716], memory[0xDBCF]) == (0xC4, 0x43, 0x44, 1)
    print("Staged C4 Nightmare door opens and the key remains in inventory")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--rom", required=True, type=Path)
    args = parser.parse_args()
    for check in (stairs, hookshot_and_key_block, nightmare_key, nightmare_door):
        game = PyBoy(str(args.rom), window="null", sound_emulated=False, cgb=True,
                     ram_file=io.BytesIO(bytes(0x8000)))
        try:
            check(game)
        finally:
            game.stop(save=False)
