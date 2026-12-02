"""Original-ROM semantic checkpoints for the Angler's Tunnel interior route."""
import argparse
import io
from contextlib import contextmanager
from pathlib import Path

from pyboy import PyBoy


@contextmanager
def staged_room(rom, warp, *, fallen_key=False):
    game = PyBoy(str(rom), window="null", sound_emulated=False, cgb=True,
                 ram_file=io.BytesIO(bytes(0x8000)))
    try:
        game.set_emulation_speed(0)
        game.tick(3800)
        game.button("start", 8)
        game.tick(180)
        for key in ("a", "a", "start", "a"):
            game.button(key, 8)
            game.tick(100)
        memory = game.memory
        assert memory[0xFFF6] == 0xA3  # Marin's house
        for exit_index in range(4):
            for offset, value in enumerate(warp):
                memory[0xD401 + exit_index * 5 + offset] = value
        for slot in range(16):
            memory[0xC280 + slot] = 0
        memory[0xFF98], memory[0xFF99], memory[0xC11C] = 80, 112, 0
        for index, item in enumerate([10, 8, 2, 1, 3, 4, 12, 0, 0, 0, 0, 0]):
            memory[0xDB00 + index] = item
        for address, value in {
            0xDB43: 1, 0xDB44: 1, 0xDB4E: 1, 0xDB4D: 0x10,
            0xDB5B: 8, 0xDB5A: 64, 0xDC0F: 2, 0xDB0D: 1,
            0xDB65: 3, 0xDB66: 3, 0xDB67: 3,
        }.items():
            memory[address] = value
        if fallen_key:
            memory[0xD969] = 0x10
        game.button("down", 40)
        game.tick(310)
        assert (memory[0xFFF7], memory[0xFFF6]) == (3, warp[2])
        yield game
    finally:
        game.stop(save=False)


def buttons(game, chord, frames):
    keys = [] if chord == "none" else chord.split("+")
    for key in keys:
        game.button_press(key)
    game.tick(frames)
    for key in keys:
        game.button_release(key)


def actor_slot(memory, kind):
    return next(s for s in range(16) if memory[0xC280+s] and memory[0xC3A0+s] == kind)


def entrance(rom):
    with staged_room(rom, [1, 3, 0x7A, 80, 124]) as game:
        m = game.memory
        frames = 0
        for row in Path(__file__).with_name("entrance-rom.tsv").read_text().splitlines():
            if row.startswith("#"):
                continue
            chord, duration = row.split()
            buttons(game, chord, int(duration))
            frames += int(duration)
            if frames in (170, 1277):
                print(frames, hex(m[0xFFF6]), "map", m[0xDBCC], "keys", m[0xDBD0])
        assert (m[0xFFF6], m[0xDBCC], m[0xDBD0], m[0xD748]) == (0x71, 1, 1, 0xA1)
        print(frames, "first key", m[0xFF98], m[0xFF99], "health", m[0xDB5A])


def passages(rom):
    with staged_room(rom, [1, 3, 0x60, 72, 64]) as game:
        m = game.memory
        assert m[0xDB0C] == 0
        for chord, duration in (("none", 1), ("up", 10), ("a", 1), ("none", 150)):
            buttons(game, chord, duration)
        assert m[0xDB0C] == 1
        print("60 Flippers chest", m[0xFF98], m[0xFF99], "Flippers", m[0xDB0C])
    with staged_room(rom, [2, 3, 0x7C, 148, 48], fallen_key=True) as game:
        m = game.memory
        slot = actor_slot(m, 0x30)
        assert (m[0xC200+slot], m[0xC210+slot]) == (56, 117)
        print("7C basement key", m[0xC200+slot], m[0xC210+slot])
        m[0xDB0C] = 1  # Stage Flippers for the flooded part of the passage.
        assert m[0xDBD0] == 0
        for chord, frames in (("left", 56), ("none", 130), ("right", 24),
                              ("down+b", 90), ("left", 128), ("down", 20)):
            buttons(game, chord, frames)
        assert (m[0xFFF6], m[0xDBD0]) == (0x7C, 1)
        print("7C basement key collected", m[0xFF98], m[0xFF99], "keys", m[0xDBD0])
    with staged_room(rom, [1, 3, 0x6E, 26, 126]) as game:
        m = game.memory
        m[0xDBD0] = 1  # Stage the basement key for the key block approach.
        for chord, frames in (("up", 60), ("right", 14), ("up", 42)):
            buttons(game, chord, frames)
        assert (m[0xFFF6], m[0xDBD0]) == (0x6E, 0)
        print("6E key block", m[0xFF98], m[0xFF99], "keys", m[0xDBD0])
    with staged_room(rom, [2, 3, 0x1E, 56, 112]) as game:
        m = game.memory
        slot = actor_slot(m, 0xD8)
        game.button("right", 33)
        for frame in range(195):
            if frame in (0, 16, 32, 40, 50, 100, 160, 194):
                print("1E", frame, "Link", m[0xFF98], m[0xFF99], "Thwomp",
                      m[0xC200+slot], m[0xC210+slot], "state", m[0xC290+slot])
            if frame in (0, 40, 194):
                assert m[0xC210+slot] == (99 if frame == 40 else 48)
            game.tick()


def thwomp_ride_and_key(rom):
    with staged_room(rom, [2, 3, 0x1E, 56, 112]) as game:
        m = game.memory
        slot = actor_slot(m, 0xD8)
        for chord, duration in (("right", 16), ("left+b+up", 16), ("b+up", 30)):
            buttons(game, chord, duration)
        assert m[0xC210 + slot] == 99
        buttons(game, "right", 31)
        assert m[0xC147] == 1
        print("1E boarding", m[0xFF98], m[0xFF99], "Thwomp", m[0xC210 + slot])
        buttons(game, "none", 100)
        assert (m[0xFF99], m[0xC210 + slot], m[0xC147]) == (32, 48, 1)
        print("1E raised platform", m[0xFF98], m[0xFF99])
        for chord, duration in (("left+b", 50), ("left", 12), ("up", 100)):
            buttons(game, chord, duration)
        assert m[0xFFF6] == 0x72
        print("72 ladder exit", m[0xFF98], m[0xFF99])

    with staged_room(rom, [1, 3, 0x76, 40, 44]) as game:
        m = game.memory
        assert m[0xDBCF] == 0
        for chord, duration in (("up", 4), ("a", 1), ("none", 150)):
            buttons(game, chord, duration)
        assert m[0xDBCF] == 1
        print("76 Nightmare Key", m[0xFF98], m[0xFF99])


def surf_harp(rom):
    with staged_room(rom, [1, 3, 0x62, 80, 88]) as game:
        m = game.memory
        assert (m[0xDB68] & 2) == 0
        buttons(game, "up", 44)
        buttons(game, "none", 150)
        assert (m[0xDB68] & 2) == 2
        print("62 Surf Harp", m[0xFF98], m[0xFF99])


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--rom", required=True, type=Path)
    rom = parser.parse_args().rom
    entrance(rom)
    passages(rom)
    thwomp_ride_and_key(rom)
    surf_harp(rom)
