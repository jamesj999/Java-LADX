"""Replay the Face Shrine entrance route on the original English DX ROM."""
import argparse
import io
from pathlib import Path

from pyboy import PyBoy


def stage_entrance(game):
    game.set_emulation_speed(0)
    game.tick(3800)
    game.button("start", 8)
    game.tick(180)
    for key in ("a", "a", "start", "a"):
        game.button(key, 8)
        game.tick(100)
    memory = game.memory
    assert memory[0xFFF6] == 0xA3
    # Redirect Marin's house exit to the production D6 destination.
    for offset in range(0, 20, 5):
        memory[0xD401 + offset:0xD406 + offset] = [1, 5, 0xD4, 80, 124]
    memory[0xC280:0xC290] = [0] * 16
    memory[0xFF98], memory[0xFF99], memory[0xC11C] = 80, 112, 0
    memory[0xDB00:0xDB0C] = [10, 2, 1, 3, 4, 6, 8, 9, 12, 0, 0, 0]
    memory[0xDB65:0xDB6A] = [3] * 5
    for address, value in {
        0xDB0C: 1, 0xDB0D: 1, 0xDB13: 1,
        0xDB43: 1, 0xDB44: 1, 0xDB4D: 0x10, 0xDB4E: 1,
        0xDB5A: 64, 0xDB5B: 8, 0xDC0F: 2,
    }.items():
        memory[address] = value
    game.button("down", 40)
    game.tick(310)
    assert (memory[0xFFF7], memory[0xFFF6], memory[0xFF98], memory[0xFF99]) == (5, 0xD4, 80, 124)


def replay(game):
    memory = game.memory
    frame = 0
    for line in Path(__file__).with_name("entrance-rom.tsv").read_text().splitlines():
        if line.startswith("#") or not line.strip():
            continue
        chord, duration, *checkpoint = line.split()
        buttons = [] if chord == "none" else chord.split("+")
        for button in buttons:
            game.button_press(button)
        game.tick(int(duration))
        for button in buttons:
            game.button_release(button)
        frame += int(duration)
        if not checkpoint:
            continue
        label = checkpoint[0]
        room = memory[0xFFF6]
        assert room == {"wizrobes": 0xD3, "shutter": 0xD3, "rupees": 0xCF,
                        "crystal-room": 0xC8, "hidden-room": 0xC2}[label]
        if label in {"wizrobes", "shutter"}:
            wizrobes = sum(memory[0xC280 + slot] != 0 and memory[0xC3A0 + slot] == 0x21
                           for slot in range(16))
            assert wizrobes == (3 if label == "wizrobes" else 0)
            assert memory[0xD718] == (0x35 if label == "wizrobes" else 0x43)
        if label == "rupees":
            assert memory[0xD9CF] & 0x10
        print(frame, label, f"{room:02X}", memory[0xFF98], memory[0xFF99], memory[0xDB5A])
    assert (memory[0xDB5D], memory[0xDB5E]) == (0, 0x50)
    assert memory[0xDB43] == 1


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--rom", required=True, type=Path)
    args = parser.parse_args()
    game = PyBoy(str(args.rom), window="null", sound_emulated=False, cgb=True,
                 ram_file=io.BytesIO(bytes(0x8000)))
    try:
        stage_entrance(game)
        replay(game)
    finally:
        game.stop(save=False)
