"""Replay a staged, bow-free English DX v1.0 fight. Usage: python armos-knight-dash.py ROM."""
import io
from pathlib import Path
import sys

from pyboy import PyBoy


def replay(rom):
    game = PyBoy(rom, window="null", sound_emulated=False, cgb=True,
                 ram_file=io.BytesIO(bytes(0x8000)))
    game.set_emulation_speed(0)
    mem = game.memory

    def hold(frames, *buttons):
        for button in buttons:
            game.button_press(button)
        game.tick(frames, False)
        for button in buttons:
            game.button_release(button)

    def slot(actor):
        return next((i for i in range(16)
                     if mem[0xC280 + i] and mem[0xC3A0 + i] == actor), None)

    hits = []

    def record_damage(_):
        knight = slot(0x88)
        if knight is not None and game.register_file.C == knight:
            attack = mem[0xC19E]
            health = mem[0xC360 + knight]
            print(game.frame_count, "attack", attack, "Knight HP before hit", health)
            hits.append((attack, health))

    try:
        game.hook_register(3, 0x71C0, record_damage, None)
        hold(3800)
        for button, frames in (("start", 180), ("a", 100), ("a", 100),
                               ("start", 100), ("a", 100)):
            game.button(button, 8)
            hold(frames)
        assert mem[0xFFF6] == 0xA3

        # Stage the house exit and combat equipment before the first Down.
        for i in range(4):
            mem[0xD401 + 5*i:0xD406 + 5*i] = [0, 0, 0xAC, 88, 80]
        for i in range(16):
            mem[0xC280 + i] = 0
        mem[0xFF98], mem[0xFF99], mem[0xC11C] = 80, 112, 0
        mem[0xDB00], mem[0xDB01], mem[0xDB4E] = 8, 1, 1
        mem[0xDB5A], mem[0xDB5B], mem[0xDB0D] = 8, 9, 0
        mem[0xDB45], mem[0xDB4D] = 0, 2
        hold(16, "down")
        hold(104)
        assert mem[0xFFF6] == 0xAC
        hold(140, "up")
        assert mem[0xFFF6] == 0x8F and mem[0xDB13] == 0
        print(game.frame_count, "shrine entrance", mem[0xFF98], mem[0xFF99])

        route = Path(__file__).with_suffix(".txt")
        for step, line in enumerate(route.read_text().splitlines(), 1):
            frames, *buttons = line.split()
            hold(int(frames), *buttons)
            if step == 1:
                knight = slot(0x88)
                assert mem[0xFFF6] == 0x7F and knight is not None
                assert mem[0xC360 + knight] == 12
                print(game.frame_count, "arena", mem[0xFF98], mem[0xFF99])
        assert hits == [(1, health) for health in range(12, 0, -2)]
        knight = slot(0x88)
        assert knight is not None and mem[0xC360 + knight] == 0

        for _ in range(800):
            if mem[0xDB13]:
                assert mem[0xDB13] == 1 and mem[0xFFF6] == 0x7F
                assert mem[0xDA7F] == 0x9C and mem[0xC19F]
                assert mem[0xDB5A] == 8 and mem[0xDB4D] == 2
                assert mem[0xC112] * 256 + mem[0xC173] == 0xA4
                print(game.frame_count, "Face Key", hex(mem[0xDA7F]), "health", mem[0xDB5A])
                return
            key = slot(0x30)
            if key is not None and mem[0xC2E0 + key] == 0 and not mem[0xC19F]:
                dx = mem[0xC200 + key] - mem[0xFF98]
                dy = mem[0xC210 + key] - mem[0xFF99]
                if abs(dx) > 4:
                    hold(1, "right" if dx > 0 else "left")
                    continue
                if abs(dy) > 4:
                    hold(1, "down" if dy > 0 else "up")
                    continue
            hold(1)
        raise AssertionError("Face Key was not awarded")
    finally:
        game.stop(save=False)


if __name__ == "__main__":
    replay(sys.argv[1])
