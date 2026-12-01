"""Staged mountain cave approach, English DX v1.0. Usage: python cave.py ROM"""
import io
import sys

from pyboy import PyBoy


def approach(game, level, raised):
    m = game.memory
    m[0xDB44] = level
    game.button_press("up")
    if raised:
        game.button_press("b")
    protected = level == 2 and raised
    turned = blocked = split = hit = False
    for frame in range(550):
        game.tick(1, False)
        if m[0xFFF6] != 0xEE or m[0xC124] != 0:
            continue
        x, y = m[0xFF98], m[0xFF99]
        health, inv, ignore = m[0xDB5A], m[0xDBC7], m[0xC13E]
        fragments = sum(m[0xC280+i] != 0 and m[0xC3A0+i] == 0xE2 and m[0xC2B0+i] == 2
                        for i in range(16))
        if protected:
            assert health == 24 and inv == 0
            if not blocked and ignore == 8:
                print("block", frame, x, y, "speedY", m[0xFF9B], "ignore", ignore)
                blocked = True
            if not split and fragments >= 2:
                print("split", frame, x, y, "fragments", fragments)
                split = True
            if not turned and blocked and y <= 38 and ignore == 8:
                game.button_release("up")
                game.button_press("left")
                turned = True
            if turned and x <= 96:
                assert split
                print("cross", frame, x, y, "HP", health)
                return
        else:
            assert fragments == 0
            if not hit and inv == 31:
                print("contact", level, raised, frame, x, y, "speedY", m[0xFF9B], "ignore", ignore)
                hit = True
            if hit and health == 4:
                print("damage settled", frame, x, y, "HP", health)
                return
    raise AssertionError("Cave checkpoint not reached")


def capture(cartridge):
    game = PyBoy(cartridge, window="null", sound_emulated=False, cgb=True,
                 ram_file=io.BytesIO(bytes(0x8000)))
    game.set_emulation_speed(0)
    m = game.memory
    try:
        game.tick(3800, False)
        game.button("start", 8)
        game.tick(180, False)
        for button in ("a", "a", "start", "a"):
            game.button(button, 8)
            game.tick(100, False)
        assert m[0xFFF6] == 0xA3
        # Redirect the house exit to the corridor south of the shooter.
        for i in range(4):
            for j, value in enumerate((1, 0x1F, 0xFE, 136, 56)):
                m[0xD401+5*i+j] = value
        for i in range(16):
            m[0xC280+i] = 0
        m[0xFF98], m[0xFF99], m[0xC11C] = 80, 112, 0
        m[0xDB00], m[0xDB44] = 4, 2
        game.button("down", 16)
        game.tick(120, False)
        assert (m[0xFFF6], m[0xFF98], m[0xFF99]) == (0xFE, 135, 57)
        state = io.BytesIO()
        game.save_state(state)
        for level, raised in ((2, True), (2, False), (1, True)):
            state.seek(0)
            game.load_state(state)
            approach(game, level, raised)
            for button in ("left", "up", "b"):
                game.button_release(button)
            game.tick(1, False)
    finally:
        game.stop(save=False)


if __name__ == "__main__":
    with open(sys.argv[1], "rb") as rom:
        capture(rom)
