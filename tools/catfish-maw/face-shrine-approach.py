"""Replay the English DX v1.0 shoreline and D6 approach from two staged starts."""

import argparse
import io
from pathlib import Path

from pyboy import PyBoy


def verify(rom, *, shore=False):
    game = PyBoy(rom, window="null", sound_emulated=False, cgb=True,
                 ram_file=io.BytesIO(bytes(0x8000)))
    game.set_emulation_speed(0)
    mem = game.memory

    def play(button, frames):
        if button != "-":
            game.button_press(button)
        game.tick(frames, False)
        if button != "-":
            game.button_release(button)

    def location():
        return tuple(mem[address] for address in (0xFFF7, 0xFFF6, 0xFF98, 0xFF99))

    def checkpoint(expected):
        actual = location()
        assert actual == expected, (expected, actual)
        print(f"${actual[0]:02X}:${actual[1]:02X} {actual[2:]} "
              f"health={mem[0xDB5A]} key={mem[0xDB13]} status8C={mem[0xD88C]:02X}")

    try:
        play("-", 3800)
        play("start", 8)
        play("-", 172)
        for button in ("a", "a", "start", "a"):
            play(button, 8)
            play("-", 92)
        assert mem[0xFFF6] == 0xA3

        # Stage either the shoreline seam or the water south of the Armos island.
        destination = (0, 0, 0x8E, 27, 95) if shore else (0, 0, 0x9D, 72, 82)
        for warp in range(4):
            for offset, value in enumerate(destination):
                mem[0xD401 + 5 * warp + offset] = value
        for slot in range(16):
            mem[0xC280 + slot] = 0
        mem[0xDB0C], mem[0xDB13] = 1, 1  # Flippers, Face Key
        mem[0xDB00], mem[0xDB01] = 1, (8 if shore else 6)  # Sword and Boots/Hookshot
        if shore:
            mem[0xDB4E] = 1  # Level-one sword
        mem[0xDB5A], mem[0xDB5B] = 72, 9
        mem[0xFF98], mem[0xFF99], mem[0xC11C] = 80, 112, 0
        play("down", 20)
        play("-", 100)
        if shore:
            checkpoint((0, 0x8E, 27, 95))
            kinds = [mem[0xC3A0 + slot] for slot in range(16) if mem[0xC280 + slot]]
            assert kinds.count(0xBA) == 2  # Bombers
            for button, frames in (("left", 37), ("-", 65), ("left", 59)):
                play(button, frames)
            checkpoint((0, 0x8D, 89, 95))
            for button, frames in (("down", 42), ("right", 48), ("down", 75),
                                   ("right", 16), ("down", 110)):
                play(button, frames)
            checkpoint((0, 0x9D, 122, 73))
            kinds = {mem[0xC3A0 + slot] for slot in range(16) if mem[0xC280 + slot]}
            assert {0x0F, 0xBA} <= kinds  # Armos and Bomber
            assert mem[0xDB5A] == 72
            assert mem[0xDB13] == 1
            return
        checkpoint((0, 0x9D, 73, 67))

        checkpoints = {
            2: (0, 0x9D, 47, 42),
            9: (0x1F, 0xF1, 136, 96),
            14: (0x1F, 0xF0, 140, 98),
            19: (0x1F, 0xF0, 40, 79),
            23: (0, 0x9C, 88, 16),
            26: (0, 0x8C, 120, 82),
            29: (0, 0x8C, 120, 58),
            34: (0, 0x8C, 56, 79),
            37: (5, 0xD4, 80, 93),
        }
        controls = Path(__file__).with_name("face-shrine-approach-rom-controls.txt")
        for command, line in enumerate(controls.read_text().splitlines(), 1):
            button, frames = line.split()
            play(button, int(frames))
            if command in checkpoints:
                checkpoint(checkpoints[command])
            if command == 2:
                slot = next(slot for slot in range(16)
                            if mem[0xC280 + slot] and mem[0xC3A0 + slot] == 0x0F)
                assert mem[0xC290 + slot] == 1
            if command == 29:
                assert mem[0xD88C] & 0x10
        assert command == 37
        assert mem[0xDB13] == 1
    finally:
        game.stop(save=False)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--rom", required=True)
    rom = parser.parse_args().rom
    verify(rom, shore=True)
    verify(rom)
