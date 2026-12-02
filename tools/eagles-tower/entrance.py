"""Replay the Eagle’s Tower entrance route on the original English DX ROM."""
import argparse
import io
from pathlib import Path

from pyboy import PyBoy


def stage_entrance(game):
    game.set_emulation_speed(0)
    game.tick(3800)
    game.button("start", 8)
    game.tick(180)
    for key in ("a", "a", "start", "a"):
        game.button(key, 8)
        game.tick(100)
    memory = game.memory
    assert memory[0xFFF6] == 0xA3
    # Redirect Marin's house exit to the production D7 destination.
    for offset in range(0, 20, 5):
        memory[0xD401 + offset:0xD406 + offset] = [1, 6, 0x0E, 80, 124]
    memory[0xC280:0xC290] = [0] * 16
    memory[0xFF98], memory[0xFF99], memory[0xC11C] = 80, 112, 0
    memory[0xDB00:0xDB0C] = [3, 1, 2, 4, 6, 8, 9, 10, 12, 0, 0, 0]
    memory[0xDB65:0xDB6B] = [3] * 6
    for address, value in {
        0xDB0C: 1, 0xDB0D: 1, 0xDB13: 1, 0xDB14: 1,
        0xDB43: 2, 0xDB44: 1, 0xDB4D: 0x10, 0xDB4E: 1,
        0xDB5A: 64, 0xDB5B: 8, 0xDC0F: 2,
    }.items():
        memory[address] = value
    game.button("down", 40)
    game.tick(310)
    assert (memory[0xFFF7], memory[0xFFF6], memory[0xFF98], memory[0xFF99]) == (6, 0x0E, 80, 124)


def replay(game):
    memory = game.memory
    frame = 0
    for line in Path(__file__).with_name("entrance-rom.tsv").read_text().splitlines():
        if not line.strip() or line.startswith("#"):
            continue
        chord, duration, *checkpoint = line.split()
        buttons = [] if chord == "none" else chord.split("+")
        for button in buttons:
            game.button_press(button)
        game.tick(int(duration))
        for button in buttons:
            game.button_release(button)
        frame += int(duration)
        entities = [(hex(memory[0xC3A0+i]), memory[0xC200+i], memory[0xC210+i], memory[0xC280+i])
                    for i in range(16) if memory[0xC280+i]]
        if not checkpoint:
            continue
        label = checkpoint[0]
        room = memory[0xFFF6]
        assert room == {
            "east-hall": 0x0F, "like-like-room": 0x10, "small-key": 0x10,
            "unlocked-door": 0x0C, "stairs": 0x1A, "ball-room": 0x16,
            "lift": 0x16, "carry": 0x1A, "return": 0x16, "throw": 0x16,
            "ball-across": 0x15, "pit-landing": 0x07, "switch-room": 0x08, "crystal-hit": 0x08,
            "west-gate": 0x15, "first-pillar": 0x15, "west-exit-blocked": 0x15,
        }[label], (frame, label, hex(room))
        if label == "small-key":
            assert memory[0xDBD0] == 1
        if label == "unlocked-door":
            assert memory[0xDBD0] == 0
        if label in {"lift", "carry", "return", "throw", "west-gate", "west-exit-blocked"}:
            assert any(kind == "0xa8" and status == (5 if label == "throw" else 7)
                       for kind, _, _, status in entities)
        if label == "first-pillar":
            assert memory[0xDB72] == 1 and memory[0xDA15] & 0x20
            assert all(kind != "0xa7" for kind, _, _, _ in entities)
        if label == "west-exit-blocked":
            assert (memory[0xFF98], memory[0xFF99], memory[0xD762]) == (20, 80, 0xDC)
        if label == "ball-across":
            assert ("0xa8", 38, 104, 5) in entities
        if label in {"switch-room", "crystal-hit"}:
            assert ("0x66", 72, 96, 5) in entities
            assert memory[0xD6FB] == (2 if label == "crystal-hit" else 0)
            assert memory[0xDB72] == 1
        print(frame, label, f"{room:02X}", memory[0xFF98], memory[0xFF99],
              list(memory[0xDB6F:0xDB73]), entities)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--rom", required=True, type=Path)
    args = parser.parse_args()
    game = PyBoy(str(args.rom), window="null", sound_emulated=False, cgb=True,
                 ram_file=io.BytesIO(bytes(0x8000)))
    try:
        stage_entrance(game)
        replay(game)
    finally:
        game.stop(save=False)
