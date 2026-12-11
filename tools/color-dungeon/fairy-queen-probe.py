"""Probe the English DX v1.0 Fairy Queen reward and cemetery warp."""
import argparse
import io
from pathlib import Path

from pyboy import PyBoy


def wait_until(game, predicate, limit=1500):
    for _ in range(limit):
        if predicate():
            return
        game.tick(1, False)
    raise AssertionError("Timed out waiting for ROM checkpoint")


def stage(game, tunic):
    game.set_emulation_speed(0)
    game.tick(3800, False)
    game.button("start", 8)
    game.tick(180, False)
    for key in ("a", "a", "start", "a"):
        game.button(key, 8)
        game.tick(100, False)
    memory = game.memory
    assert memory[0xFFF6] == 0xA3
    memory[0xD401:0xD415] = [1, 0xFF, 1, 72, 72] * 4
    memory[0xC280:0xC290] = [0] * 16
    memory[0xFF98], memory[0xFF99], memory[0xC11C] = 80, 112, 0
    memory[0xDC0F] = tunic
    game.button("down", 40)
    game.tick(220, False)
    assert tuple(memory[0xFFF6:0xFFF8]) == (1, 0xFF)
    assert tuple(memory[0xD401:0xD406]) == (0, 0, 0x77, 0x78, 0x2E)


def answer(game, dialog, selection=0):
    memory = game.memory
    wait_until(game, lambda: memory[0xC19F] and memory[0xC173] == dialog)
    while memory[0xC19F] and memory[0xC173] == dialog:
        wait_until(game, lambda: (memory[0xC19F] & 0x7F) in (0, 0x0C, 0x0D) or memory[0xC1CC])
        if memory[0xC19F] == 0:
            break
        if (memory[0xC19F] & 0x7F) == 0x0D and memory[0xC177] != selection:
            game.button("right")
            game.tick(3, False)
            assert memory[0xC177] == selection
        game.button("a")
        game.tick(12, False)


def probe(rom, original, reward):
    game = PyBoy(io.BytesIO(rom.read_bytes()), window="null", sound_emulated=False)
    try:
        stage(game, original)
        writes = []
        memory = game.memory
        game.hook_register(0x36, 0x52C7, lambda _: writes.append(memory[0xDC0F]), None)
        game.button("up", 2)
        game.tick(3, False)
        game.button("a")
        game.tick(3, False)
        answer(game, 0x68, reward - 1)
        answer(game, 0x5D if reward == 1 else 0xAE)
        answer(game, 0x6B)
        answer(game, 0x5B if reward == 1 else 0x5A)
        assert writes == [reward], writes
        answer(game, 0x6C)
        wait_until(game, lambda: memory[0xDBA5] == 0 and memory[0xFFF6] == 0x77)
        wait_until(game, lambda: tuple(memory[0xFF98:0xFF9A]) == (0x78, 0x2E))
        result = tuple(memory[a] for a in (0xDBA5, 0xFFF7, 0xFFF6, 0xFF98, 0xFF99, 0xDC0F))
        assert result == (0, 0, 0x77, 0x78, 0x2E, reward), result
        print(f"{original} -> {reward}, $36:52C7 readback {writes}, exit", " ".join(f"{v:02X}" for v in result))
    finally:
        game.stop(save=False)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("rom", type=Path)
    args = parser.parse_args()
    for before, after in ((0, 1), (0, 2), (1, 2), (2, 1)):
        probe(args.rom, before, after)
