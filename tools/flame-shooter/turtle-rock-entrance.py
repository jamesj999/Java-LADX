"""Check the staged, songless Turtle Rock approach. Usage: python turtle-rock-entrance.py ROM."""
import io
import sys

from pyboy import PyBoy


def play(game):
    m = game.memory

    def hold(button, frames, settle=1):
        game.button(button, frames)
        game.tick(frames + settle, False)

    def position():
        return m[0xDBA5], m[0xFFF6], m[0xFF98], m[0xFF99]

    game.tick(3800, False)
    hold("start", 8, 180)
    for button in ("a", "a", "start", "a"):
        hold(button, 8, 100)
    assert m[0xFFF6] == 0xA3

    # Stage the western edge of $11 with the connected route's relevant inventory.
    for warp in range(4):
        for offset, value in enumerate((0, 0, 0x11, 16, 64)):
            m[0xD401 + warp * 5 + offset] = value
    for slot in range(16):
        m[0xC280 + slot] = 0
    m[0xFF98], m[0xFF99], m[0xC11C] = 80, 112, 0
    m[0xDB00], m[0xDB01], m[0xDB44] = 4, 9, 2  # B, A, shield level
    m[0xDB49], m[0xDB4A], m[0xDB6B] = 0, 0, 2  # songs, selection, Organ bit
    hold("down", 16, 120)
    print("staged", position())
    assert position() == (0, 0x11, 16, 64)
    hold("left", 24, 60)
    print("seam", position())
    assert position() == (0, 0x10, 148, 64)
    hold("left", 60)
    print("center", position())
    hold("up", 50)
    print("gate", position())
    assert position() == (0, 0x10, 72, 49)
    slot = next(i for i in range(16) if m[0xC280 + i] and m[0xC3A0 + i] == 0x7F)
    hold("a", 2, 1)
    print("play", m[0xC166])
    assert m[0xC166] > 0
    game.tick(350, False)
    print("after", position(), "head", m[0xC290 + slot], m[0xC360 + slot],
          "dialog", hex(m[0xC173]), "room flags", hex(m[0xD810]))
    assert position()[:2] == (0, 0x10)
    assert m[0xC290 + slot] == 0 and m[0xC360 + slot] == 1
    assert not m[0xD810] & 0x20
    assert m[0xC19F] and m[0xC173] == 0x8E
    assert (m[0xDB49], m[0xDB44], m[0xDB6B] & 2) == (0, 2, 2)


if __name__ == "__main__":
    game = PyBoy(sys.argv[1], window="null", sound_emulated=False, cgb=True,
                 ram_file=io.BytesIO(bytes(0x8000)))
    try:
        game.set_emulation_speed(0)
        play(game)
    finally:
        game.stop(save=False)
