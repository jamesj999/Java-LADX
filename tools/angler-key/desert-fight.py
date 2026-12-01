"""Staged English DX v1.0 combat and key recovery. Usage: python desert-fight.py ROM"""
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

        for i in range(4):
            for j, value in enumerate((0, 0, 0xCE, 112, 80)):
                mem[0xD401+5*i+j] = value
        for i in range(16):
            mem[0xC280+i] = 0
        mem[0xFF98], mem[0xFF99], mem[0xC11C] = 80, 112, 0
        mem[0xDB00], mem[0xDB4E] = 1, 1
        mem[0xDB5A], mem[0xDB5B] = 112, 14
        game.button("down", 16)
        previous = None
        hp_steps = []
        for frame in range(2400):
            game.tick(1, False)
            room = mem[0xFFF6]
            bosses = [i for i in slots(0x87) if mem[0xC2D0+i] != 2]
            if room == 0xCE and bosses:
                slot = bosses[0]
                status, state, hp = (mem[base+slot] for base in (0xC280, 0xC290, 0xC360))
                x, y, z = (mem[base+slot] for base in (0xC200, 0xC210, 0xC310))
                sample = dialog(), status, state, hp
                if sample != previous:
                    print(frame, sample, x, y, z)
                    previous = sample
                if not hp_steps or hp_steps[-1] != hp:
                    hp_steps.append(hp)
                if dialog() is None:
                    if state >= 2 and z < 128 and status == 5:
                        # Aim a normal sword swing. Keep Link out of the quicksand center.
                        mem[0xFF98], mem[0xFF99], mem[0xFF9E] = x, (y-z+15)&255, 2
                        if 78 <= x <= 98 and 67 <= y-z+15 <= 91:
                            mem[0xFF98], mem[0xFF99], mem[0xFF9E] = (x+15)&255, y-z, 1
                        if frame % 12 == 0:
                            game.button("b", 3)
                    else:
                        mem[0xFF98], mem[0xFF99] = 120, 80
            elif room in (0xCE, 0xF8) and slots(0x30):
                key = slots(0x30)[0]
                if mem[0xC2E0+key] == 0:
                    mem[0xFF98], mem[0xFF99] = mem[0xC200+key], mem[0xC210+key]
                if mem[0xDB12] and dialog() == 0xA3:
                    print("Award", frame, hex(room), hex(mem[0xD8CE]), mem[0xDB12])
                    assert hp_steps == list(range(8, -1, -1))
                    return
            if dialog() is not None and frame % 13 == 0:
                game.button("a", 5)
        raise AssertionError("Angler Key was not awarded")
    finally:
        game.stop(save=False)


if __name__ == "__main__":
    with open(sys.argv[1], "rb") as cartridge:
        capture(cartridge)
