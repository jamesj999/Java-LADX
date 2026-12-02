"""Staged English DX v1.0 checks. Usage: python checkpoints.py /path/to/azle.gbc."""

import io
import sys

from pyboy import PyBoy


def press(game, button, duration):
    game.button(button, duration)
    game.tick(duration + 1, False)


def stage(game, house, room, x, y):
    house.seek(0)
    game.load_state(house)
    memory = game.memory
    # Redirect the house exit to the production room with an existing follower.
    for warp in range(0xD401, 0xD415, 5):
        memory[warp:warp + 5] = [0, 0, room, x, y]
    memory[0xC280:0xC290] = [0] * 16
    memory[0xFF98], memory[0xFF99], memory[0xC11C] = 80, 112, 0
    memory[0xDB7B], memory[0xDB01], memory[0xDB43] = 1, 3, 2
    press(game, "down", 15)
    game.tick(280, False)
    assert (memory[0xFFF6], memory[0xFF98], memory[0xFF99]) == (room, x, y)


def observe(game):
    memory = game.memory
    roosters = [
        (memory[0xC200 + slot], memory[0xC210 + slot], memory[0xC280 + slot])
        for slot in range(16)
        if memory[0xC280 + slot] and memory[0xC3A0 + slot] == 0xD5
    ]
    assert memory[0xDB7B] == 1 and len(roosters) == 1
    position = (memory[0xFF98], memory[0xFF99])
    print(f"{memory[0xFFF6]:02X}", position, "height", memory[0xFFA2],
          "carry", memory[0xC15C], "rooster", roosters[0])
    return position, roosters[0]


def main(rom):
    game = PyBoy(rom, window="null", sound_emulated=False, cgb=True,
                 ram_file=io.BytesIO(bytes(0x8000)))
    try:
        game.set_emulation_speed(0)
        game.tick(3800, False)
        press(game, "start", 8)
        game.tick(171, False)
        for button in ("a", "a", "start", "a"):
            press(game, button, 8)
            game.tick(91, False)
        house = io.BytesIO()
        game.save_state(house)

        stage(game, house, 0x44, 10, 89)
        for button, duration in [("a", 110), ("right", 135), ("up", 190)]:
            press(game, button, duration)
            position, rooster = observe(game)
            assert rooster[2] == 7
        assert position == (155, 42)

        stage(game, house, 0x46, 10, 73)
        press(game, "right", 8)
        press(game, "a", 4)
        game.button_press("a")
        press(game, "left", 25)
        game.button_release("a")
        assert observe(game)[1][2] == 7
        assert game.memory[0xD752] == 0x20
        press(game, "right", 4)
        press(game, "a", 2)
        assert observe(game)[1][2] == 5
        game.tick(65, False)
        press(game, "right", 30)
        assert observe(game) == ((12, 73), (30, 72, 5))

        stage(game, house, 0x24, 148, 74)
        press(game, "a", 110)
        press(game, "up", 180)
        assert observe(game) == ((148, 74), (148, 74, 7))
    finally:
        game.stop(save=False)


if __name__ == "__main__":
    main(sys.argv[1])
