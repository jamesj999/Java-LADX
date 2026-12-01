"""Play the dark and lit Southern Face Shrine approaches. Usage: python ancient-mural.py ROM"""
import hashlib
import io
import sys

from pyboy import PyBoy


def capture(rom, light_torches):
    game = PyBoy(rom, window="null", sound_emulated=False, cgb=True,
                 ram_file=io.BytesIO(bytes(0x8000)))
    game.set_emulation_speed(0)
    mem = game.memory
    frame = 0

    def move(button, duration):
        nonlocal frame
        if button:
            game.button(button, duration)
        game.tick(duration + 1, True)
        frame += duration + 1

    def checkpoint(label):
        print(frame, label, "room/x/y", *map(hex, (mem[0xFFF6], mem[0xFF98], mem[0xFF99])),
              "objects/BGP", *map(hex, (mem[0xD764], mem[0xD767], mem[0xDB97])),
              "game", mem[0xDB95], mem[0xDB96], "AC status", hex(mem[0xD8AC]))

    def dialog():
        return mem[0xC112] * 256 + mem[0xC173] if mem[0xC19F] else None

    try:
        game.tick(3800, False)
        game.button("start", 8)
        game.tick(180, False)
        for button in ("a", "a", "start", "a"):
            game.button(button, 8)
            game.tick(100, False)
        assert mem[0xFFF6] == 0xA3

        # Redirect the house exit, stage the defeated Knight and equip powder.
        for i in range(4):
            for j, value in enumerate((1, 0x16, 0x7F, 80, 40)):
                mem[0xD401 + 5*i + j] = value
        for i in range(16):
            mem[0xC280 + i] = 0
        mem[0xFF98], mem[0xFF99], mem[0xC11C] = 80, 112, 0
        mem[0xDA7F], mem[0xDB13] = 0x9C, 1
        mem[0xDB4E] = 1
        mem[0xDB00], mem[0xDB4C] = 0x0C, 0x10
        game.button("down", 16)
        game.tick(120, False)
        assert mem[0xFFF6] == 0x7F and mem[0xFFF7] == 0x16
        if not light_torches:
            move("up", 180)
            move("a", 2)
            assert dialog() == 0xE6 and not mem[0xD8AC] & 0x10
            checkpoint("dark dialog E6")
            return

        while mem[0xFFF6] != 0x6F or mem[0xC124] or mem[0xFF99] > 99:
            assert frame < 180
            move("up", 2)
        move("left", 12)
        move("b", 2)
        move(None, 48)
        assert (mem[0xD764], mem[0xD767], mem[0xDB97]) == (0xAC, 0xAB, 0xF9)
        checkpoint("left torch")
        move("right", 25)
        move("b", 2)
        move(None, 45)
        assert (mem[0xD764], mem[0xD767], mem[0xDB97]) == (0xAC, 0xAC, 0xE4)
        checkpoint("both torches")
        move("left", 12)
        move("up", 80)
        assert mem[0xD8AC] == 0 and mem[0xDB4C] == 8
        move("a", 2)
        assert mem[0xDB95] == 10 and mem[0xD8AC] == 0x10
        checkpoint("mural entry")
        move(None, 220)
        assert dialog() == 0xE7
        checkpoint("story E7")
        for _ in range(150):
            if dialog() is None:
                break
            move("a", 8)
        move(None, 150)
        assert mem[0xDB96] == 5
        # PyBoy outputs CGB channels as 5-bit values shifted left three.
        rgb5 = (game.screen.ndarray[:, :, :3] >> 3).tobytes()
        print("settled mural RGB555 channel SHA-256", hashlib.sha256(rgb5).hexdigest())
        move("start", 2)
        move(None, 100)
        assert (mem[0xDB95], mem[0xDB96], mem[0xFFF6], mem[0xD8AC]) == (11, 7, 0x6F, 0x10)
        checkpoint("returned")
        for _ in range(300):
            if mem[0xFFF6] == 0xAC:
                break
            move("down", 3)
        assert mem[0xFFF6] == 0xAC, (mem[0xFFF6], mem[0xFF98], mem[0xFF99])
        for _ in range(360):
            if dialog() is not None:
                break
            move(None, 1)
        assert dialog() == 0xC8
        checkpoint("owl dialog C8")
        for _ in range(240):
            if mem[0xD8AC] & 0x20:
                break
            move("a" if dialog() is not None else None, 8)
        assert mem[0xD8AC] & 0x30 == 0x30
        checkpoint("owl heard")
        move(None, 300)
        assert not any(mem[0xC280 + i] and mem[0xC3A0 + i] == 0x41 for i in range(16))
        exit_y = mem[0xFF99]
        move("down", 8)
        assert mem[0xFF99] > exit_y
        checkpoint("owl departed")
    finally:
        game.stop(save=False)


if __name__ == "__main__":
    for light in (False, True):
        with open(sys.argv[1], "rb") as cartridge:
            capture(cartridge, light)
