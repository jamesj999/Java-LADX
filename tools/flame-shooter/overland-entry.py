"""Compare the staged Tal Tal entrance and shield crossing. Usage: python overland-entry.py ROM."""
import io
import sys

from pyboy import PyBoy

from cave import approach


def play(game):
    memory = game.memory

    def hold(button, frames):
        if button != "none":
            game.button_press(button)
        game.tick(frames, False)
        if button != "none":
            game.button_release(button)

    def position():
        return memory[0xDBA5], memory[0xFFF7], memory[0xFFF6], memory[0xFF98], memory[0xFF99]

    game.tick(3800, False)
    hold("start", 8)
    hold("none", 180)
    for button in ("a", "a", "start", "a"):
        hold(button, 8)
        hold("none", 100)
    assert memory[0xFFF6] == 0xA3

    # Redirect the house exit to the rock-covered Tal Tal approach.
    for warp in range(4):
        for offset, value in enumerate((0, 0, 0x13, 88, 28)):
            memory[0xD401 + warp * 5 + offset] = value
    for slot in range(16):
        memory[0xC280 + slot] = 0
    memory[0xFF98], memory[0xFF99], memory[0xC11C] = 80, 112, 0
    memory[0xDB00], memory[0xDB01], memory[0xDB44], memory[0xDB4D] = 4, 2, 2, 10
    memory[0xDB5B], memory[0xDB5A] = 9, 72
    hold("down", 16)
    hold("none", 120)
    assert position() == (0, 0, 0x13, 88, 28), position()
    for button, frames in (("a", 2), ("none", 115), ("up", 28), ("none", 65),
                           ("a", 2), ("none", 130)):
        hold(button, frames)
    assert position() == (0, 0, 0x13, 88, 25), position()
    print("cave approach", position())
    hold("up", 30)
    hold("none", 65)
    assert position() == (1, 0x1F, 0xFE, 112, 124), position()
    print("cave entrance", position())
    hold("up", 34)
    hold("right", 23)
    assert position() == (1, 0x1F, 0xFE, 135, 90), position()
    approach(game, 2, True, stop_at_crossing=True)


if __name__ == "__main__":
    game = PyBoy(sys.argv[1], window="null", sound_emulated=False, cgb=True,
                 ram_file=io.BytesIO(bytes(0x8000)))
    try:
        game.set_emulation_speed(0)
        play(game)
    finally:
        game.stop(save=False)
