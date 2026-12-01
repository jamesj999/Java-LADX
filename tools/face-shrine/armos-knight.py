"""Staged English DX v1.0 combat and key recovery. Usage: python armos-knight.py ROM"""
import io
import sys

from pyboy import PyBoy


def capture(rom):
    game = PyBoy(rom, window="null", sound_emulated=False, cgb=True,
                 ram_file=io.BytesIO(bytes(0x8000)))
    game.set_emulation_speed(0)
    mem = game.memory

    def slots(actor):
        return [i for i in range(16) if mem[0xC280+i] and mem[0xC3A0+i] == actor]

    def dialog():
        return mem[0xC112]*256 + mem[0xC173] if mem[0xC19F] else None

    try:
        game.tick(3800, False)
        game.button("start", 8)
        game.tick(180, False)
        for button in ("a", "a", "start", "a"):
            game.button(button, 8)
            game.tick(100, False)
        assert mem[0xFFF6] == 0xA3

        # Redirect the house exit and equip Link before the approach.
        for i in range(4):
            for j, value in enumerate((0, 0, 0xAC, 88, 80)):
                mem[0xD401+5*i+j] = value
        for i in range(16):
            mem[0xC280+i] = 0
        mem[0xFF98], mem[0xFF99], mem[0xC11C] = 80, 112, 0
        mem[0xDB00], mem[0xDB4E], mem[0xDB45] = 5, 1, 0x30
        mem[0xDB5A], mem[0xDB5B] = 112, 14
        game.button("down", 16)
        game.tick(120, False)
        health = []
        visited = []
        step = 0
        game.button_press("up")
        for frame in range(5200):
            game.tick(1, False)
            room = mem[0xFFF6]
            if not visited or visited[-1] != room:
                visited.append(room)
            if room != 0x7F:
                continue
            if step == 0 and mem[0xC124] == 0 and mem[0xFF99] <= 110:
                game.button_release("up")
                game.button_press("left")
                step = 1
            if step == 1 and mem[0xFF98] <= 72:
                game.button_release("left")
                game.button_press("up")
                step = 2
            if step == 2 and mem[0xFF99] <= 80:
                game.button_release("up")
                step = 3

            bosses = slots(0x88)
            keys = slots(0x30)
            if bosses:
                slot = bosses[0]
                hp = mem[0xC360 + slot]
                if not health or health[-1] != hp:
                    health.append(hp)
                    print(frame, "Knight HP", hp)
                if step == 3 and mem[0xC290 + slot] >= 3 and frame % 20 == 0:
                    game.button("b", 2)
            elif keys:
                slot = keys[0]
                if mem[0xC2E0 + slot] == 0:
                    dx = mem[0xC200 + slot] - mem[0xFF98]
                    dy = mem[0xC210 + slot] - mem[0xFF99]
                    if abs(dx) > 4:
                        game.button("right" if dx > 0 else "left", 1)
                    elif abs(dy) > 4:
                        game.button("down" if dy > 0 else "up", 1)
                if mem[0xDB13]:
                    print(frame, "Face Key", hex(mem[0xDA7F]), "rooms", visited)
                    assert visited == [0xAC, 0x8F, 0x7F]
                    assert health == list(range(12, -1, -1))
                    assert dialog() == 0xA4 and mem[0xDA7F] & 0x10
                    return
            if dialog() is not None and frame % 13 == 0:
                game.button("a", 5)
        raise AssertionError("Face Key was not awarded")
    finally:
        game.stop(save=False)


if __name__ == "__main__":
    with open(sys.argv[1], "rb") as cartridge:
        capture(cartridge)
