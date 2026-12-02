"""Check the first Master Stalfos sword collapse and bomb hit on English DX v1.0."""

import argparse
import io

from pyboy import PyBoy


def hold(game, button, frames):
    if button:
        game.button_press(button)
    game.tick(frames, False)
    if button:
        game.button_release(button)


def stage(game, *, room=0x95, x=80, y=125, items=(2, 1, 10), bombs=0x30, settle_frames=250):
    game.set_emulation_speed(0)
    hold(game, None, 3800)
    game.button("start", 8)
    hold(game, None, 180)
    for button in ("a", "a", "start", "a"):
        game.button(button, 8)
        hold(game, None, 100)

    memory = game.memory
    assert memory[0xFFF6] == 0xA3
    for offset in range(0, 20, 5):
        memory[0xD401 + offset:0xD406 + offset] = [1, 4, room, x, y]
    memory[0xC280:0xC290] = [0] * 16
    memory[0xFF98], memory[0xFF99], memory[0xC11C] = 80, 112, 0
    memory[0xDB00:0xDB0C] = [*items, 3, 4, 8, 9, 12, 0, 0, 0, 0]
    memory[0xDB65:0xDB69] = [2] * 4
    for address, value in {
        0xDB0D: 1, 0xDB49: 2, 0xDB4A: 1, 0xDB0C: 1,
        0xDB43: 1, 0xDB44: 1, 0xDB4E: 1, 0xDB4D: bombs,
        0xDB5A: 64, 0xDB5B: 8,
    }.items():
        memory[address] = value
    game.button("down", 20)
    hold(game, None, settle_frames)
    assert (memory[0xFFF7], memory[0xFFF6]) == (4, room)


def checkpoint(game, frame, expected_hp):
    memory = game.memory
    assert (memory[0xFFF7], memory[0xFFF6]) == (4, 0x95)
    slots = [slot for slot in range(16) if memory[0xC280 + slot] and memory[0xC3A0 + slot] == 0x5F]
    assert len(slots) == 1
    boss_hp = memory[0xC360 + slots[0]]
    assert boss_hp == expected_hp
    print(f"{frame}\t{memory[0xFF98]}\t{memory[0xFF99]}\t{memory[0xDB5A]}\t{boss_hp}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("rom")
    args = parser.parse_args()
    game = PyBoy(
        args.rom, window="null", sound_emulated=False, cgb=True,
        ram_file=io.BytesIO(bytes(0x8000)),
    )
    try:
        stage(game)
        assert (game.memory[0xFF98], game.memory[0xFF99]) == (80, 115)
        frame = 0
        print("frame\tx\ty\tlink_health\tstalfos_health")
        checkpoint(game, frame, 255)
        route = (
            (None, 220), ("a", 12), (None, 40), ("right", 14), ("up", 45),
            ("left", 1), ("a", 14), (None, 9), ("down", 1), ("a", 14),
            (None, 9), ("down", 28), ("b", 1), ("up", 22), (None, 110), (None, 130),
        )
        for command, (button, frames) in enumerate(route, start=1):
            hold(game, button, frames)
            frame += frames
            if command in (11, 16):
                checkpoint(game, frame, 254 if command == 11 else 190)
    finally:
        game.stop(save=False)


if __name__ == "__main__":
    main()
