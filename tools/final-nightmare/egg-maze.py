"""Walk all four Egg routes in PyBoy, starting outside the opened Egg on English DX 1.0."""
import argparse
import io

from pyboy import PyBoy


def walk(game, button, arrived, limit=1400):
    game.button_press(button)
    try:
        for _ in range(limit):
            game.tick(1, False)
            if arrived():
                return
        memory = game.memory
        raise RuntimeError(f"{button}: room {memory[0xfff6]:02X} at ({memory[0xff98]},{memory[0xff99]})")
    finally:
        game.button_release(button)
        game.tick(2, False)


def center(game):
    for address, positive, negative in [(0xff98, "right", "left"), (0xff99, "down", "up")]:
        coordinate = game.memory[address]
        if abs(coordinate - 80) > 1:
            walk(game, positive if coordinate < 80 else negative, lambda: abs(game.memory[address] - 80) <= 1, 170)


def traverse(game, sequence_offset, sequence):
    memory = game.memory
    # Redirect the opening-house exit and stage the already-open Egg and selected book clue.
    for index in range(4):
        for field, value in enumerate((0, 0, 6, 88, 88)):
            memory[0xd401 + index * 5 + field] = value
    for slot in range(16):
        memory[0xc280 + slot] = 0
    memory[0xff98], memory[0xff99], memory[0xc11c] = 80, 112, 0
    memory[0xd806] |= 0x10
    memory[0xdb7c] = sequence_offset
    game.button("down", 16)
    game.tick(160, False)
    assert memory[0xfff6] == 6
    walk(game, "up", lambda: memory[0xfff6] == 0x70)
    game.tick(110, False)
    assert memory[0xc19f] and memory[0xc173] == 0x5e
    for frame in range(400):
        if not memory[0xc19f]:
            break
        if frame % 12 == 0:
            game.button("a", 1)
        game.tick(1, False)
    walk(game, "up", lambda: memory[0xfff6] == 0x71)
    game.tick(115, False)
    buttons = ("right", "left", "up")
    exits = [sequence[0], (sequence[1] + 1) % 3, *sequence]
    for index, direction in enumerate(exits):
        center(game)
        walk(game, buttons[direction], lambda: memory[0xc124] != 0)
        game.tick(110, False)
        print(sequence_offset, buttons[direction], hex(memory[0xfff6]), memory[0xc5aa])
        expected_progress = [1, 0, 1, 2, 3, 4, 5, 6, 7, 0][index]
        assert memory[0xc5aa] == expected_progress
        assert memory[0xfff6] == (0x73 if index == 9 else 0x71)
    walk(game, "up", lambda: memory[0xfff6] == 0x74)
    game.tick(160, False)
    assert memory[0xc3a0] == 0xe6
    print(f"{sequence_offset:02X} reached arena {memory[0xfff6]:02X} at ({memory[0xff98]},{memory[0xff99]})")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("rom")
    args = parser.parse_args()
    with open(args.rom, "rb") as rom:
        rom.seek(2 * 0x4000 + 0x79da - 0x4000)  # WindFishEggMazeSequence
        routes = rom.read(32)
        rom.seek(0)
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
            for offset in range(0, 32, 8):
                base.seek(0)
                game.load_state(base)
                traverse(game, offset, routes[offset:offset + 8])
        finally:
            game.stop(save=False)


if __name__ == "__main__":
    main()
