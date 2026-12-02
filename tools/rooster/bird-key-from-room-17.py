"""Replay the mountain route in English DX v1.0.

Usage: python bird-key-from-room-17.py ROM [--undrained-bridges]
"""
import io
import sys

from pyboy import PyBoy

from checkpoints import observe


def play(game, undrained_bridges=False):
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

    # One bootstrap. Redirect the house exit to the outdoor approach and supply late-game state.
    for warp in range(4):
        for offset, value in enumerate((0, 0, 0x17, 56, 64)):
            memory[0xD401 + warp * 5 + offset] = value
    for slot in range(16):
        memory[0xC280 + slot] = 0
    memory[0xFF98], memory[0xFF99], memory[0xC11C] = 80, 112, 0
    memory[0xDB00], memory[0xDB01], memory[0xDB4E] = 10, 1, 1
    memory[0xDB5A], memory[0xDB5B] = 72, 9
    memory[0xDB7B], memory[0xDB43] = 1, 2
    memory[0xDB02], memory[0xDB03] = 8, 3
    memory[0xDB0C] = 1
    memory[0xD82B] = 0 if undrained_bridges else 0x10
    if undrained_bridges:
        memory[0xDB04] = 6  # Hookshot, two cursor slots after the Boots.
    hold("down", 15, 281)
    assert position()[2:] == (0x17, 56, 64), position()

    observe(game)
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
    observe(game)
    print("B7 crystal cleared", position())

    for button, frames in (("right", 55), ("right", 55), ("down", 55), ("down", 55),
                           ("right", 20), ("up", 30)):
        hold(button, frames)
    assert position()[2] == 0xB8, position()
    for button, frames in (("right", 130), ("right", 60), ("down", 20), ("right", 80)):
        hold(button, frames, 61)
    assert position()[2] == 0xB9, position()
    move("left", 0xFF98, 104)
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

    hold("up", 20, 150)
    assert position()[2] == 0xBB, position()
    hold("start", 8, 100)
    hold("b", 8, 50)
    hold("start", 8, 100)
    assert memory[0xDB00] == 8
    move("up", 0xFF99, 107)
    hold("right", 1)
    game.button_press("b")
    for _ in range(100):
        game.tick(1, False)
        if position()[2] == 0xBC:
            break
    game.button_release("b")
    assert position()[2] == 0xBC, position()
    hold("right", 10, 0)
    hold("down", 8, 53)
    observe(game)
    hold("right", 1)
    hold("b", 47, 1)
    move("left", 0xFF98, 41)
    hold("down", 30, 95)
    assert position() == (0, 0, 0x18, 136, 18), position()
    observe(game)
    move("down", 0xFF99, 58)
    hold("right", 40, 70)
    assert position()[2] == 0x19, position()
    move("right", 0xFF98, 40)
    move("down", 0xFF99, 89)
    # Swim east to the Angler's Tunnel waterfall.
    for room in (0x1A, 0x1B):
        game.button_press("right")
        for _ in range(300):
            game.tick(1, False)
            if position()[2] == room:
                break
        game.button_release("right")
        game.tick(70, False)
        assert position()[2] == room, position()
    for button, frames in (("right", 120), ("down", 12), ("right", 100)):
        hold(button, frames, 70)
    if undrained_bridges:
        assert memory[0xD82B] & 0x10 == 0
        hold("right", 150, 70)
        assert position() == (0, 0, 0x1C, 49, 92), position()
        print("Undrained waterfall crossed", position())
    move("right", 0xFF98, 56)
    hold("up", 220, 70)
    assert position()[2] == 0x0C, position()
    observe(game)
    move("up", 0xFF99, 101)
    hold("left", 85, 70)
    assert position()[2] == 0x0B, position()
    hold("left", 50)
    hold("left", 100, 70)
    assert position()[2] == 0x0A, position()
    if undrained_bridges:
        print("Westbound bridge approach", position())
        move("down", 0xFF99, 122)
        move("left", 0xFF98, 72)
        move("up", 0xFF99, 54)
        hold("left", 110, 80)
        assert position()[2] == 0x09, position()
        for button in ("start", "down", "b", "start"):
            hold(button, 8, 80)
        assert memory[0xDB00] == 6
        move("up", 0xFF99, 48)
        move("left", 0xFF98, 113)
        hold("left", 1)
        hold("b", 2, 90)
        assert position() == (0, 0, 0x09, 25, 48), position()
        print("First Hookshot crossing", position())
        move("down", 0xFF99, 57)
        hold("left", 35, 70)
        assert position()[2] == 0x08, position()
        move("left", 0xFF98, 138)
        move("up", 0xFF99, 48)
        move("left", 0xFF98, 122)
        hold("left", 1)
        hold("b", 2, 90)
        assert position() == (0, 0, 0x08, 21, 48), position()
        print("Second Hookshot crossing", position())
        move("right", 0xFF98, 26)
        move("down", 0xFF99, 57)
        hold("left", 100, 80)
        assert position()[2] == 0x07, position()
        print("Western ridge", position(), "HP", memory[0xDB5A])
        return

    hold("down", 8)
    move("left", 0xFF98, 120)
    hold("up", 24, 100)
    assert position() == (1, 0x0A, 0x7E, 96, 124), position()
    observe(game)
    hold("left", 100, 70)
    hold("up", 35)
    move("up", 0xFF99, 60)
    move("left", 0xFF98, 24)
    move("down", 0xFF99, 85)
    hold("left", 50, 70)
    assert position()[2] == 0x7D, position()
    observe(game)
    hold("start", 8, 100)
    hold("right", 8, 20)
    hold("a", 8, 50)
    hold("start", 8, 100)
    assert memory[0xDB01] == 3
    hold("a", 110)
    assert memory[0xC15C] and memory[0xFFA2]
    # Fly around the blocks via the south, west and north edges.
    for button, frames in (("up", 125), ("left", 100), ("down", 45), ("left", 150),
                           ("up", 155), ("up", 35), ("right", 180)):
        hold(button, frames)
    hold("a", 2, 60)
    hold("up", 40, 75)
    assert position()[2] == 0x7B and not memory[0xC15C], position()
    observe(game)
    move("up", 0xFF99, 112)
    move("left", 0xFF98, 104)
    game.tick(40, False)
    for button, frames in (("a", 110), ("up", 76), ("left", 85), ("down", 46), ("left", 95), ("a", 2), ("left", 34)):
        hold(button, frames)
    game.tick(64, False)
    assert position()[2] == 0x7A, position()
    observe(game)
    for button, frames in (("down", 8), ("a", 60), ("left", 156), ("a", 2), ("up", 100)):
        hold(button, frames)
    game.tick(110, False)
    assert memory[0xDB14] == 1 and memory[0xDA7A] & 0x10
    print("Bird Key awarded", position(), hex(memory[0xDA7A]))

    def follow(steps, expected):
        for button, frames, *settle in steps:
            if button == "none":
                game.tick(frames, False)
            else:
                hold(button, frames, *settle)
        assert position() == expected, position()
        assert memory[0xDB14] == 1 and memory[0xDB7B] == 1
        assert any(memory[0xC280 + slot] and memory[0xC3A0 + slot] == 0xD5 for slot in range(16))
        print("Return checkpoint", position(), "HP", memory[0xDB5A])

    # Bring the rooster back over the pits and release before each room seam.
    follow((
        ("a", 4), ("down", 25), ("down", 14), ("none", 55),
        ("left", 1), ("a", 70), ("right", 160), ("left", 8), ("a", 70),
        ("down", 10), ("right", 125), ("left", 14), ("a", 70),
        ("right", 120), ("down", 80), ("left", 28), ("down", 65), ("right", 220),
        ("a", 2, 60), ("right", 34, 70),
    ), (1, 0x0A, 0x7B, 11, 96))
    follow((
        ("left", 1), ("a", 70), ("right", 85), ("up", 60), ("left", 55), ("up", 80),
        ("right", 168), ("none", 20), ("down", 175), ("none", 25),
        ("left", 62, 55), ("down", 65), ("a", 2, 60), ("down", 34, 70),
    ), (1, 0x0A, 0x7D, 100, 16))
    follow((
        ("up", 1), ("a", 70), ("down", 32, 55), ("left", 230, 55), ("down", 190, 55),
        ("right", 200, 60), ("up", 22, 60), ("right", 130, 55), ("a", 2, 65),
        ("right", 40, 70), ("down", 22), ("right", 40, 70),
    ), (1, 0x0A, 0x7E, 11, 96))
    follow((
        ("right", 14), ("up", 35), ("right", 72), ("down", 90, 70),
    ), (0, 0, 0x0A, 120, 112))

    # Return east over the bridges, descend the waterfall ladder and swim to $F9.
    follow((
        ("down", 9), ("right", 70, 70), ("right", 160, 70), ("up", 19),
        ("right", 120, 70), ("right", 17), ("down", 225, 70),
        ("right", 270, 65), ("left", 5), ("up", 95, 70),
    ), (1, 0x0A, 0xF9, 32, 124))
    follow((
        ("up", 130), ("right", 200), ("up", 100, 65), ("right", 112),
        ("up", 125, 65), ("right", 45, 65),
    ), (1, 0x0A, 0xFA, 11, 26))
    follow((
        ("right", 52), ("down", 33), ("right", 43), ("down", 100, 70),
        ("right", 21), ("down", 60, 70), ("right", 12), ("down", 28, 70),
    ), (0, 0, 0x1D, 120, 80))


if __name__ == "__main__":
    game = PyBoy(sys.argv[1], window="null", sound_emulated=False, cgb=True,
                 ram_file=io.BytesIO(bytes(0x8000)))
    try:
        game.set_emulation_speed(0)
        play(game, "--undrained-bridges" in sys.argv[2:])
    finally:
        game.stop(save=False)
