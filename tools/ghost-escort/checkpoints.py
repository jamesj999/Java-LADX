"""Post-D4 ghost and Catfish's Maw doorway checkpoints, English DX 1.0."""

import argparse
import io

from pyboy import PyBoy


class Route:
    def __init__(self, emulator):
        self.p = emulator
        self.m = emulator.memory
        self.frame = 0

    def tick(self, n):
        self.p.tick(n, False)
        self.frame += n

    def hold(self, key, n):
        self.p.button_press(key)
        self.tick(n)
        self.p.button_release(key)
        self.tick(1)

    def report(self, name):
        m = self.m
        print(
            f"{self.frame:5} {name:15} room={m[0xFFF6]:02X} xy={m[0xFF98]:02X},{m[0xFF99]:02X} "
            f"ghost={m[0xDB79]} seeks={m[0xDB7A]} E3={m[0xD9E3]:02X}",
            flush=True,
        )

    def until(self, predicate, limit, key=None):
        if key:
            self.p.button_press(key)
        for _ in range(limit):
            if predicate():
                break
            self.tick(1)
        if key:
            self.p.button_release(key)
        if not predicate():
            self.report(f"timeout {key}")
            raise AssertionError("checkpoint timed out")
        self.tick(1)

    def room(self, room, key=None, limit=350):
        self.until(lambda: self.m[0xFFF6] == room, limit, key)
        self.tick(68)
        self.report("room")

    def coord(self, axis, target):
        addr = 0xFF98 if axis == "x" else 0xFF99
        sign = 1 if self.m[addr] < target else -1
        key = ("right" if sign > 0 else "left") if axis == "x" else ("down" if sign > 0 else "up")
        self.until(lambda: (target - self.m[addr]) * sign <= 0, 400, key)

    def dialog(self, low, limit):
        m = self.m
        self.until(lambda: m[0xC19F] and m[0xC173] == low and m[0xC112] == 2, limit)
        self.report(f"dialog 2{low:02X}")
        for _ in range(120):
            if not m[0xC19F]:
                return
            self.hold("a", 1)
            self.tick(6)
        raise AssertionError("dialog did not close")

    def lift(self, toward, away):
        self.hold(toward, 12)
        self.p.button_press("a")
        self.hold(toward, 4)
        self.hold(away, 30)
        self.p.button_release("a")
        self.tick(2)
        assert self.m[0xC15C] == 1
        self.hold("a", 1)
        self.tick(30)

    def stage_first_start(self, house):
        house.seek(0)
        self.p.load_state(house)
        m = self.m
        for i in range(4):
            for j, v in enumerate((0, 0, 0xF6, 148, 64)):
                m[0xD401 + i * 5 + j] = v
        for i in range(16):
            m[0xC280 + i] = 0
        for i in range(4):
            m[0xDB65 + i] = 2
        m[0xDB43], m[0xDB0C], m[0xDB00], m[0xDB01], m[0xDB49], m[0xDB4A] = 1, 1, 9, 3, 2, 1
        m[0xDB5A], m[0xDB5B] = 64, 8
        m[0xD9E3] = 0
        m[0xFF98], m[0xFF99], m[0xC11C] = 80, 112, 0
        self.hold("down", 20)
        self.tick(150)
        assert m[0xFFF6] == 0xF6

    def run(self):
        m = self.m
        self.tick(3800)
        self.hold("start", 8)
        self.tick(172)
        for key in ("a", "a", "start", "a"):
            self.hold(key, 8)
            self.tick(92)
        assert m[0xFFF6] == 0xA3
        house = io.BytesIO()
        self.p.save_state(house)
        self.stage_first_start(house)
        m[0xDB79] = 2
        self.frame = 0
        self.room(0xF7, "right")
        assert m[0xDB79] == 1
        self.room(0xF6, "left")
        assert any(m[0xC280 + s] and m[0xC3A0 + s] == 0xD4 for s in range(16))
        self.coord("y", 78)
        self.hold("left", 55)
        self.dialog(0x13, 60)
        self.coord("x", 88)
        self.room(0xE3, "up")
        self.dialog(0x14, 1400)
        self.dialog(0x15, 240)
        self.room(0xF6)
        assert m[0xDB7A] == 1 and m[0xD9E3] & 0x20
        self.hold("b", 1)
        self.room(0x45, limit=700)
        self.coord("x", 72)
        self.coord("y", 60)
        self.lift("left", "right")
        self.room(0x44, "left")
        self.coord("x", 120)
        self.room(0x54, "down")
        self.room(0x64, "down")
        self.hold("down", 120)
        self.lift("down", "up")
        self.room(0x74, "down")
        self.coord("y", 44)
        self.coord("x", 56)
        self.room(0x64, "up")
        self.hold("up", 65)
        self.dialog(0x16, 500)
        self.tick(60)
        assert (m[0xDB79], m[0xDB7A], m[0xD9E3] & 0x60) == (0, 0, 0x60)
        self.report("grave complete")

        self.travel_from_grave_to_shore()
        self.coord("y", 120)
        self.room(0xD9, "right")
        self.coord("y", 96)
        self.coord("x", 40)
        self.tick(20)
        self.hold("b", 1)
        self.room(0xC0)
        assert (m[0xFFF7], m[0xFF98], m[0xFF99]) == (0x11, 48, 20)
        self.coord("y", 94)
        self.room(0xC1, "right", 550)
        assert m[0xFFF7] == 0x11
        self.coord("x", 88)
        assert list(m[0xD401:0xD406]) == [0, 0, 0xD9, 72, 96]
        self.room(0xD9, "up")
        self.coord("x", 88)
        self.until(lambda: m[0xFFF6] == 0xA1, 200, "up")
        self.until(lambda: (m[0xFF98], m[0xFF99]) == (80, 124), 80)
        assert (m[0xDBA5], m[0xFFF7], m[0xFF98], m[0xFF99]) == (1, 4, 80, 124)
        assert (m[0xDB79], m[0xDB7A], m[0xD9E3] & 0x60) == (0, 0, 0x60)
        self.report("D5 doorway")

    def travel_from_grave_to_shore(self):
        self.room(0x74, "down")
        self.coord("y", 48)
        self.coord("x", 104)
        self.coord("y", 32)
        self.coord("x", 120)
        self.room(0x64, "up")
        self.lift("up", "down")
        self.room(0x54, "up")
        self.room(0x44, "up")
        self.coord("y", 64)
        self.room(0x45, "right")
        self.coord("x", 40)
        self.lift("right", "left")
        self.coord("x", 104)
        self.coord("y", 80)
        self.room(0x46, "right")
        self.lift("right", "left")
        self.coord("x", 40)
        self.room(0x36, "up")
        self.coord("y", 96)
        self.room(0x35, "left")
        self.coord("x", 72)
        self.coord("y", 112)
        self.coord("x", 40)
        self.coord("y", 96)
        self.coord("x", 24)
        self.room(0x25, "up")
        self.coord("y", 112)
        self.coord("x", 10)
        self.coord("y", 80)
        self.coord("x", 56)
        self.lift("up", "down")
        self.coord("y", 62)
        self.lift("up", "down")
        self.coord("y", 32)
        self.coord("x", 120)
        self.coord("y", 48)
        self.room(0x26, "right")
        self.room(0x27, "right")
        self.coord("x", 56)
        self.coord("y", 32)
        self.room(0x28, "right")
        self.coord("x", 24)
        self.coord("y", 96)
        self.coord("x", 72)
        self.lift("right", "left")
        self.coord("x", 150)
        self.coord("y", 112)
        self.room(0x29, "right")
        self.coord("x", 24)
        self.room(0x39, "down")
        self.coord("y", 64)
        self.coord("x", 136)
        self.coord("y", 48)
        self.room(0x3A, "right")
        self.room(0x3B, "right")
        self.coord("x", 72)
        self.coord("y", 112)
        self.coord("x", 120)
        self.room(0x4B, "down")
        self.room(0x5B, "down")
        self.room(0x6B, "down")
        self.coord("y", 32)
        self.coord("x", 136)
        self.room(0x7B, "down")
        self.room(0x8B, "down")
        self.room(0x9B, "down")
        self.coord("y", 64)
        self.coord("x", 92)
        self.coord("y", 32)
        self.coord("x", 40)
        self.coord("y", 64)
        self.room(0x9A, "left")
        self.coord("x", 104)
        self.coord("y", 80)
        self.room(0x99, "left")
        self.coord("x", 136)
        self.coord("y", 96)
        self.coord("x", 120)
        self.room(0xA9, "down")
        self.coord("y", 64)
        self.coord("x", 72)
        self.room(0xB9, "down")
        self.coord("y", 48)
        self.coord("x", 56)
        self.coord("y", 112)
        self.room(0xB8, "left")
        self.coord("x", 136)
        self.room(0xC8, "down")
        self.coord("y", 48)
        self.room(0xC9, "right")
        self.coord("x", 24)
        self.coord("y", 80)
        self.room(0xD9, "down")
        self.coord("x", 10)
        self.coord("y", 120)
        self.room(0xD8, "left")
        self.coord("x", 92)
        self.coord("y", 94)
        assert (self.m[0xFF98], self.m[0xFF99]) == (88, 94)
        self.report("D8 shore")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("rom")
    args = parser.parse_args()
    emulator = PyBoy(
        args.rom, window="null", sound_emulated=False, cgb=True, ram_file=io.BytesIO(bytes(0x8000))
    )
    try:
        emulator.set_emulation_speed(0)
        Route(emulator).run()
    finally:
        emulator.stop(save=False)
