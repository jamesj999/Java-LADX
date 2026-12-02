"""Replay the Catfish's Maw water hole to the Nightmare Key in English DX v1.0."""
import argparse
import io
from pathlib import Path

from pyboy import PyBoy


def stage_water_hole(game):
    game.set_emulation_speed(0)
    game.tick(3800, False)
    game.button("start", 8)
    game.tick(180, False)
    for key in ("a", "a", "start", "a"):
        game.button(key, 8)
        game.tick(100, False)
    memory = game.memory
    assert memory[0xFFF6] == 0xA3
    # Redirect the house exit, and equip the Feather on B and Hookshot on A.
    memory[0xD401:0xD415] = [1, 4, 0x8D, 88, 80] * 4
    memory[0xC280:0xC290] = [0] * 16
    memory[0xFF98], memory[0xFF99], memory[0xC11C] = 80, 112, 0
    memory[0xDB00:0xDB0C] = [10, 6, 1, 2, 3, 4, 8, 9, 12, 0, 0, 0]
    memory[0xDB65:0xDB69] = [2] * 4
    for address, value in {
        0xDB0C: 1, 0xDB0D: 1, 0xDB43: 1, 0xDB44: 1, 0xDB49: 2,
        0xDB4A: 1, 0xDB4D: 0x30, 0xDB4E: 1, 0xDB5A: 64, 0xDB5B: 8,
    }.items():
        memory[address] = value
    game.button("down", 20)
    game.tick(250, False)
    assert (memory[0xFFF7], memory[0xFFF6], memory[0xFF98], memory[0xFF99]) == (4, 0x8D, 88, 84)


def replay(game):
    memory = game.memory
    positions = {2: (0xA3, 88, 16), 5: (0xA2, 124, 91), 10: (0x86, 136, 26),
                 15: (0x86, 119, 107), 21: (0x86, 40, 58)}
    for command, line in enumerate(
            Path(__file__).with_name("nightmare-key-rom-controls.txt").read_text().splitlines(), 1):
        button, frames = line.split()
        if button != "-":
            game.button_press(button)
        game.tick(int(frames), False)
        if button != "-":
            game.button_release(button)
        checkpoint = (memory[0xFFF6], memory[0xFF98], memory[0xFF99])
        if command in positions:
            assert checkpoint == positions[command], (command, checkpoint)
            print(f"{command}: ${checkpoint[0]:02X} ({checkpoint[1]},{checkpoint[2]})")
        if command == 14:
            # The bridge fills rows 2–6 and stops before the landing in row 1.
            assert [memory[0xD718 + 16 * row] for row in range(1, 7)] == [0x0D] + [0x9D] * 5
            assert memory[0xD733] == 0xA0 and memory[0xDBCF] == 0
    pickup = (memory[0xD733], memory[0xDBCF], memory[0xC173])
    assert pickup == (0xA1, 1, 0xA9), pickup
    print("Nightmare Key awarded, chest opened, dialog $A9")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("rom", type=Path)
    args = parser.parse_args()
    emulator = PyBoy(str(args.rom), window="null", sound_emulated=False, cgb=True,
                     ram_file=io.BytesIO(bytes(0x8000)))
    try:
        stage_water_hole(emulator)
        replay(emulator)
    finally:
        emulator.stop(save=False)
