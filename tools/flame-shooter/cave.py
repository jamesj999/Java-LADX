"""Staged mountain cave approach, English DX v1.0. Usage: python cave.py ROM"""
import io
import sys

from pyboy import PyBoy


def approach(game, level, raised, *, stop_at_crossing=False):
    m = game.memory
    initial_health = m[0xDB5A]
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
            assert health == initial_health and inv == 0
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
                game.button_release("left")
                game.button_release("b")
                if stop_at_crossing:
                    return
                for button, duration in (("left", 100), ("down", 32), ("left", 100), ("up", 24)):
                    game.button(button, duration)
                    game.tick(duration + 1, False)
                game.tick(60, False)
                exterior = (m[0xDBA5], m[0xFFF6], m[0xFF98], m[0xFF99])
                assert exterior == (0, 0x03, 72, 80), exterior
                assert m[0xDB5A] == 24
                print("mountain exit", exterior, "HP", m[0xDB5A])
                cross_mountain(game)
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


def cross_mountain(game):
    m = game.memory
    for button, duration in (("down", 33), ("left", 120)):
        game.button(button, duration)
        game.tick(duration + 1, False)
    game.tick(50, False)
    reached = [m[0xFFF6]]
    for button, repetitions in (("left", 4), ("down", 3), ("left", 1), ("down", 2),
                                ("left", 1), ("up", 1), ("left", 20)):
        for _ in range(repetitions):
            game.button(button, 12)
            game.tick(13, False)
            if m[0xC124]:
                game.tick(60, False)
            if reached[-1] != m[0xFFF6]:
                reached.append(m[0xFFF6])
    assert reached == [2, 0x12, 0x11, 0x10], reached
    print("Turtle Rock", m[0xFF98], m[0xFF99], "HP", m[0xDB5A])
    game.button("a", 2)
    game.tick(352, False)
    slot = next(i for i in range(16) if m[0xC280+i] and m[0xC3A0+i] == 0x7F)
    print("awake", m[0xC290+slot], "HP", m[0xC360+slot])
    assert m[0xC290+slot] != 0 and m[0xC360+slot] == 16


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
        m[0xDB01], m[0xDB49], m[0xDB4A] = 9, 7, 2
        game.button("down", 16)
        game.tick(120, False)
        assert (m[0xFFF6], m[0xFF98], m[0xFF99]) == (0xFE, 135, 57)
        state = io.BytesIO()
        game.save_state(state)
        for level, raised in ((2, True), (2, False), (1, True)):
            state.seek(0)
            game.load_state(state)
            m[0xDB44] = level
            approach(game, level, raised)
            for button in ("left", "up", "b"):
                game.button_release(button)
            game.tick(1, False)
    finally:
        game.stop(save=False)


if __name__ == "__main__":
    with open(sys.argv[1], "rb") as rom:
        capture(rom)
