"""Controller clear from the staged Turtle Rock approach. Usage: python head.py ROM"""
import io
import sys

from pyboy import PyBoy


def play(game):
    memory = game.memory
    game.tick(3800, False)
    game.button("start", 8)
    game.tick(180, False)
    for button in ("a", "a", "start", "a"):
        game.button(button, 8)
        game.tick(100, False)
    assert memory[0xFFF6] == 0xA3
    # Redirect the house exit and equip the sword and Ocarina before leaving.
    for warp in range(4):
        for offset, value in enumerate((0, 0, 0x10, 88, 80)):
            memory[0xD401 + warp * 5 + offset] = value
    for slot in range(16):
        memory[0xC280 + slot] = 0
    memory[0xFF98], memory[0xFF99], memory[0xC11C] = 80, 112, 0
    memory[0xDB00], memory[0xDB01], memory[0xDB4E] = 9, 1, 1
    memory[0xDB49], memory[0xDB4A] = 7, 2
    game.button("down", 40)
    game.tick(300, False)
    assert (memory[0xFFF6], memory[0xFF98], memory[0xFF99]) == (0x10, 88, 80)
    slot = next(i for i in range(16) if memory[0xC280+i] and memory[0xC3A0+i] == 0x7F)
    game.button("b", 8)
    health_changes = []
    for frame in range(3000):
        y = memory[0xFF99]
        if frame > 780 and frame % 16 == 0 and y > 76:
            game.button("up", min(5, y - 75))
        if frame > 785 and frame % 16 == 3:
            game.button("a", 4)
        game.tick(1, False)
        hp = memory[0xC360 + slot]
        if not health_changes or hp != health_changes[-1]:
            health_changes.append(hp)
        if not memory[0xC280 + slot]:
            break
    assert health_changes == list(range(16, -1, -1)), health_changes
    assert memory[0xD810] & 0x20 and not memory[0xC280 + slot]
    print("Head cleared on tick", frame + 1, "Link HP", memory[0xDB5A])
    game.button("up", 90)
    game.tick(220, False)
    destination = (memory[0xFFF7], memory[0xFFF6])
    assert destination == (7, 0x5D), destination
    print("Entrance", destination, "Link HP", memory[0xDB5A])


if __name__ == "__main__":
    with open(sys.argv[1], "rb") as cartridge:
        game = PyBoy(cartridge, window="null", sound_emulated=False, cgb=True,
                     ram_file=io.BytesIO(bytes(0x8000)))
        try:
            game.set_emulation_speed(0)
            play(game)
        finally:
            game.stop(save=False)
