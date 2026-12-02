"""Original-ROM comparison from the staged $17 door through the $18 shelf."""
import io
import sys

from pyboy import PyBoy


def play(game):
    memory = game.memory

    def hold(button, frames, settle=1):
        game.button(button, frames)
        game.tick(frames + settle, False)

    def position():
        return memory[0xDBA5], memory[0xFFF7], memory[0xFFF6], memory[0xFF98], memory[0xFF99]

    def move(button, address, target):
        game.button_press(button)
        for _ in range(140):
            if abs(memory[address] - target) <= 1:
                break
            game.tick(1, False)
        game.button_release(button)
        game.tick(1, False)
        assert abs(memory[address] - target) <= 1, (button, target, position())

    game.tick(3800, False)
    hold("start", 8, 172)
    for button in ("a", "a", "start", "a"):
        hold(button, 8, 92)
    assert memory[0xFFF6] == 0xA3

    # Prepare only the cave comparison. The Java replay reaches $17 from the paid lesson.
    for warp in range(4):
        for offset, value in enumerate((0, 0, 0x17, 56, 64)):
            memory[0xD401 + warp * 5 + offset] = value
    for slot in range(16):
        memory[0xC280 + slot] = 0
    memory[0xFF98], memory[0xFF99], memory[0xC11C] = 80, 112, 0
    memory[0xDB00], memory[0xDB01], memory[0xDB4E] = 10, 1, 1
    memory[0xDB5A], memory[0xDB5B] = 72, 9
    hold("down", 15, 281)
    assert position()[2:] == (0x17, 56, 64), position()

    hold("up", 30, 101)
    assert position() == (1, 0x0A, 0xB6, 80, 124), position()
    move("up", 0xFF99, 74)
    hold("right", 145, 66)
    assert position()[2] == 0xB7, position()
    move("right", 0xFF98, 40)
    hold("up", 60)
    hold("right", 45)
    move("left", 0xFF98, 72)
    move("up", 0xFF99, 42)
    hold("right", 5)

    assert memory[0xD736] == 0xDD
    hold("a", 6, 19)
    assert memory[0xD736] == 0x0D
    print("B7 crystal cleared", position())

    for button, frames in (("right", 55), ("right", 55), ("down", 55), ("down", 55),
                           ("right", 20), ("up", 30)):
        hold(button, frames)
    assert position()[2] == 0xB8, position()
    for button, frames in (("right", 130), ("right", 60), ("down", 20), ("right", 80)):
        hold(button, frames, 61)
    assert position()[2] == 0xB9, position()
    move("right", 0xFF98, 104)
    hold("down", 35, 66)
    assert position()[2] == 0xBA, position()
    hold("right", 45, 61)
    assert position()[2] == 0xBB, position()
    print("BB entry", position())

    hold("right", 29, 61)
    hold("down", 40, 61)
    move("right", 0xFF98, 48)
    game.button_press("down")
    game.button_press("right")
    game.button("b", 1)
    game.tick(34, False)
    game.button_release("down")
    game.button_release("right")
    game.tick(15, False)
    hold("down", 26, 96)
    assert position()[2:] == (0x18, 104, 18), position()
    print("Cave exit", position())

    hold("down", 40)
    hold("right", 145)
    assert position()[2:] == (0x18, 108, 58), position()
    hold("left", 145)
    assert position()[2:] == (0x18, 68, 58), position()
    hold("down", 100)
    assert position()[2:] == (0x18, 68, 64), position()
    print("Shelf limits east X=108, west X=68, south Y=64")


if __name__ == "__main__":
    game = PyBoy(sys.argv[1], window="null", sound_emulated=False, cgb=True,
                 ram_file=io.BytesIO(bytes(0x8000)))
    try:
        game.set_emulation_speed(0)
        play(game)
    finally:
        game.stop(save=False)
