"""Turtle Rock entrance to Vire, English DX v1.0. Usage: python vire.py ROM"""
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
            for j, value in enumerate((1, 7, 0x5D, 80, 64)):
                mem[0xD401+5*i+j] = value
        for i in range(16):
            mem[0xC280+i] = 0
        mem[0xFF98], mem[0xFF99], mem[0xC11C] = 80, 112, 0
        mem[0xDB01], mem[0xDB4E] = 1, 1
        mem[0xDB5A], mem[0xDB5B] = 112, 14
        game.button("down", 16)
        game.tick(120, False)
        game.button_press("up")
        elapsed = 0
        health = []
        volley = split = False
        for frame in range(12000):
            game.tick(1, False)
            if mem[0xC19F] and frame % 16 == 0:
                game.button("a", 2)
            if mem[0xFFF6] != 0x57:
                continue
            family = slots(0xBD)
            kinds = [mem[0xC2B0 + slot] for slot in family]
            volley |= kinds.count(2) == 2
            if not split and kinds.count(1) == 2:
                print("Split", elapsed, "bat HP", [mem[0xC360 + i] for i in family if mem[0xC2B0 + i] == 1])
                split = True
            if 0 in kinds:
                hp = mem[0xC360 + family[kinds.index(0)]]
                if not health or health[-1] != hp:
                    health.append(hp)
            if elapsed > 50 and not family:
                break
            if mem[0xFF99] > 79:
                game.button_press("up")
            else:
                game.button_release("up")
            if elapsed > 400 and elapsed % 32 == 0:
                game.button("a", 4)
            elapsed += 1
        assert volley and split and not slots(0xBD), (health, elapsed)
        assert 3 in health and 2 in health and mem[0xCF57] != 0
        print("Clear", elapsed, "adult HP", health, "room mask", mem[0xCF57], "Link HP", mem[0xDB5A])
        game.button_release("up")
        for frame in range(500):
            x = mem[0xFF98]
            for button, held in (("left", x > 82), ("right", x < 78), ("down", 78 <= x <= 82)):
                (game.button_press if held else game.button_release)(button)
            game.tick(1, False)
            if mem[0xFFF6] == 0x5D:
                break
        assert mem[0xFFF6] == 0x5D
        for button in ("left", "right", "down"):
            game.button_release(button)
        game.button_press("up")
        for frame in range(300):
            game.tick(1, False)
            if mem[0xFFF6] == 0x57 and not mem[0xC124]:
                break
        assert mem[0xFFF6] == 0x57 and not slots(0xBD)
        print("Re-entered", hex(mem[0xFFF6]), "without Vire")
    finally:
        game.stop(save=False)


if __name__ == "__main__":
    with open(sys.argv[1], "rb") as rom:
        capture(rom)
