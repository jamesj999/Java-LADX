"""Replay Turtle Rock in English DX v1.0. Usage: python vire.py ROM [--third-key | --fourth-key | --blaino | --blaino-defeat | --rod-switch | --nightmare-key | --thunder-drum | --thunder-drum-exit]"""
import io
import sys
from pathlib import Path

from pyboy import PyBoy


def capture(rom, west=False, bomb_refill=False, bomb_wall=False, gibdos=False, third_key=False,
            fourth_key=False, blaino=False, blaino_defeat=False, rod_switch=False,
            nightmare_key=False, thunder_drum=False, thunder_drum_exit=False):
    thunder_drum |= thunder_drum_exit
    nightmare_key |= thunder_drum
    rod_switch |= nightmare_key
    blaino |= blaino_defeat or rod_switch
    fourth_key |= blaino
    third_key |= fourth_key
    gibdos |= third_key
    bomb_wall |= gibdos
    bomb_refill |= bomb_wall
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
        mem[0xDB00], mem[0xDB02], mem[0xDB03], mem[0xDB43] = 10, 3, 8, 2
        if bomb_wall:
            mem[0xDB04] = 2
        if blaino:
            # Ordinary D8 equipment. This variant stages it before leaving the house.
            mem[0xDB05], mem[0xDB06], mem[0xDB45] = 6, 5, 0x20
        assert mem[0xDB4D] == 0
        if rod_switch:
            # Two bombs for the hidden entrance and the enclosed switch.
            mem[0xDB4D] = 2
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
        game.button_release("up")
        recordings = ("west-rom.tsv",) if west or bomb_refill else (
            "east-rom.tsv", "smasher-rom.tsv", "rod-approach-rom.tsv")
        route = [row for name in recordings
                 for row in Path(__file__).with_name(name).read_text().splitlines()]
        if bomb_refill:
            end = next(i for i, row in enumerate(route) if row.endswith("\troom45"))
            route[end + 1:] = Path(__file__).with_name("bomb-refill-rom.tsv").read_text().splitlines()
        if bomb_wall:
            route += Path(__file__).with_name("bomb-wall-rom.tsv").read_text().splitlines()
        if gibdos:
            route += Path(__file__).with_name("gibdos-rom.tsv").read_text().splitlines()
        if third_key:
            route += Path(__file__).with_name("third-key-rom.tsv").read_text().splitlines()
        if fourth_key:
            name = "blaino-rom.tsv" if blaino else "fourth-key-rom.tsv"
            route += Path(__file__).with_name(name).read_text().splitlines()
        if rod_switch:
            end = next(i for i, row in enumerate(route) if row.endswith("\tbothkeys"))
            route[end + 1:] = [row for name in ("rod-switch-rom.tsv", "rod-collection-rom.tsv")
                               for row in Path(__file__).with_name(name).read_text().splitlines()]
        elif blaino_defeat:
            end = next(i for i, row in enumerate(route) if row.endswith("\tupper37"))
            route[end + 1:] = Path(__file__).with_name("blaino-defeat-rom.tsv").read_text().splitlines()
        if nightmare_key:
            route += Path(__file__).with_name("nightmare-key-rom.tsv").read_text().splitlines()
        if thunder_drum:
            route += Path(__file__).with_name("thunder-drum-rom.tsv").read_text().splitlines()
        for row in route:
            if not row or row.startswith("#"):
                continue
            buttons, ticks, *checkpoint = row.split()
            keys = [] if buttons == "none" else buttons.split("+")
            for key in keys:
                game.button_press(key)
            game.tick(int(ticks), False)
            for key in keys:
                game.button_release(key)
            if checkpoint == ["hinox"]:
                assert mem[0xFFF6] == 0x4E and slots(0x89)
            elif checkpoint == ["bones"]:
                assert mem[0xFFF6] == 0x54 and not slots(0x81) and not slots(0x82)
            elif checkpoint == ["westkey"]:
                assert mem[0xFFF6] == 0x4C and mem[0xDBD0] == 1 and not slots(0x30)
            elif checkpoint == ["westreturn"]:
                assert mem[0xFFF6] == 0x5D and mem[0xDBD0] == 1
            elif checkpoint == ["bothkeys"]:
                assert mem[0xFFF6] == 0x5A and mem[0xDBD0] == 2 and not slots(0x30)
            elif checkpoint == ["firstlock"]:
                assert mem[0xFFF6] == 0x49 and mem[0xD737] == 0x0D and mem[0xDBD0] == 1
            elif checkpoint == ["seconddoor"]:
                assert mem[0xFFF6] == 0x4B and mem[0xD741] == 0x09 and mem[0xDBD0] == 0
            elif checkpoint == ["room45"]:
                assert mem[0xFFF6] == 0x45
            elif checkpoint == ["westwall"]:
                assert mem[0xFFF6] == 0x45 and mem[0xD751] == 0x49 and mem[0xDB4D] == 0
            elif checkpoint in (["refill"], ["refillmenu"]):
                assert mem[0xFFF6] == 0x45 and mem[0xDB4D] == 0x10
                assert mem[0xD751] == 0x49 and not slots(0x86)
                assert (2 in mem[0xDB00:0xDB0C]) == bomb_wall
            elif checkpoint == ["armed"]:
                assert mem[0xDB01] == 2
            elif checkpoint == ["openedwall"]:
                assert mem[0xFFF6] == 0x45 and mem[0xD751] == 0x3E and mem[0xDB4D] == 9
            elif checkpoint == ["room44"]:
                assert mem[0xFFF6] == 0x44 and mem[0xD75A] == 0x3E
            elif checkpoint == ["lock44"]:
                assert mem[0xFFF6] == 0x44 and mem[0xD772] == 0xDE and mem[0xDBD0] == 0
                assert mem[0xFF98] < 32 and mem[0xFF99] >= 90
            elif checkpoint == ["back45"]:
                assert mem[0xFFF6] == 0x45 and mem[0xD751] == 0x3E and mem[0xDBD0] == 0
            elif checkpoint == ["westblast"]:
                assert mem[0xD743] == 0x0D and mem[0xDB4D] == 8
            elif checkpoint == ["northblast"]:
                assert mem[0xD745] == 0x0D and mem[0xDB4D] == 7
            elif checkpoint == ["zolclear"]:
                assert mem[0xFFF6] == 0x45 and not slots(0x9B) and mem[0xD715] == 0x43
            elif checkpoint in (["gibdos"], ["ledge"]):
                assert mem[0xFFF6] == 0x3E and len(slots(0x1F)) == 2 and mem[0xDBD0] == 0
                if checkpoint == ["ledge"]:
                    assert mem[0xFF99] == 106
            elif checkpoint == ["upper3e"]:
                assert mem[0xFFF6] == 0x3E and mem[0xFF98] >= 112 and mem[0xFF99] < 80
                assert len(slots(0x1F)) == 2 and mem[0xDBD0] == 0
            elif checkpoint == ["gibdoclear"]:
                assert mem[0xFFF6] == 0x3E and not slots(0x1F) and mem[0xDBD0] == 0
            elif checkpoint == ["keydrop3e"]:
                assert mem[0xFFF6] == 0x3E and slots(0x30) and mem[0xDBD0] == 0
                assert not slots(0x1F)
            elif checkpoint == ["thirdkey"]:
                assert mem[0xFFF6] == 0x3E and mem[0xDBD0] == 1 and not slots(0x30)
            elif checkpoint == ["reentry45"]:
                assert mem[0xFFF6] == 0x45 and mem[0xDBD0] == 1 and mem[0xD751] == 0x3E
                assert mem[0xD754] == 0xA9 and mem[0xDB4D] == 5
            elif checkpoint == ["returnblast1"]:
                assert mem[0xFFF6] == 0x45 and mem[0xD755] == 0x0D and mem[0xDB4D] == 4
            elif checkpoint == ["returnblast2"]:
                assert mem[0xFFF6] == 0x45 and mem[0xD754] == 0x0D and mem[0xDB4D] == 3
            elif checkpoint == ["keyed44"]:
                assert mem[0xFFF6] == 0x44 and mem[0xD772] == 0xDE and mem[0xDBD0] == 1
            elif checkpoint == ["spent44"]:
                assert mem[0xFFF6] == 0x44 and mem[0xD772] == 0x0D and mem[0xDBD0] == 0
            elif checkpoint == ["room43"]:
                assert mem[0xFFF6] == 0x43 and mem[0xD765] == 0xDE and mem[0xDBD0] == 0
            elif checkpoint == ["south49"]:
                assert mem[0xFFF6] == 0x49 and mem[0xD712] == 0x3D and mem[0xDB4D] == 2
            elif checkpoint == ["south42"]:
                assert mem[0xFFF6] == 0x42 and mem[0xDB4D] == 1
            elif checkpoint == ["bombed41"]:
                assert mem[0xFFF6] == 0x41 and mem[0xD74A] == 0x3E and mem[0xDB4D] == 0
            elif checkpoint == ["chestroom40"]:
                assert mem[0xFFF6] == 0x40 and mem[0xD747] == 0xA0
            elif checkpoint in (["fourthchest"], ["gearchest"]):
                assert mem[0xFFF6] == 0x40 and mem[0xD747] == 0xA1
                assert mem[0xDBD0] == (2 if blaino else 1)
            elif checkpoint in (["back43key"], ["blocked43"], ["upper43key"], ["hooked43"]):
                assert mem[0xFFF6] == 0x43 and mem[0xD765] == 0xDE and mem[0xDBD0] == 1
                if checkpoint == ["blocked43"]:
                    assert (mem[0xFF98], mem[0xFF99]) == (116, 104)
                    assert 6 not in mem[0xDB00:0xDB0C]
                if checkpoint == ["hooked43"]:
                    assert (mem[0xFF98], mem[0xFF99]) == ((54, 90) if rod_switch else (55, 91))
            elif checkpoint == ["statuekey"]:
                assert mem[0xFFF6] == 0x41 and mem[0xDBD0] == 1 and not slots(0x30)
            elif checkpoint == ["spent42"]:
                assert mem[0xFFF6] == 0x42 and mem[0xD729] == 0x0D and mem[0xDBD0] == 1
            elif checkpoint == ["unlock43"]:
                assert mem[0xFFF6] == 0x43 and mem[0xD765] == 0x0D and mem[0xDBD0] == 0
            elif checkpoint == ["stairs64"]:
                assert mem[0xFFF6] == 0x64 and mem[0xFFF9] != 0
                assert mem[0xDBD0] == 0 and mem[0xDB5A] > 0
            elif checkpoint == ["side65"]:
                assert mem[0xFFF6] == 0x65 and mem[0xFFF9] != 0 and mem[0xDB5A] > 0
            elif checkpoint == ["upper37"]:
                assert mem[0xFFF6] == 0x37 and mem[0xFFF9] == 0 and mem[0xDB5A] > 0
            elif checkpoint == ["blaino"]:
                assert mem[0xFFF6] == 0x3F and slots(0xBE) and mem[0xDB5A] > 0
            elif (blaino_defeat or rod_switch) and checkpoint and checkpoint[0].startswith("blaino-hp"):
                boss, = slots(0xBE)
                assert mem[0xFFF6] == 0x3F and mem[0xC360 + boss] == int(checkpoint[0][-1])
                assert mem[0xDB5A] == (28 if rod_switch else 4)
            elif checkpoint == ["blaino-clear"]:
                assert mem[0xFFF6] == 0x3F and not slots(0xBE)
                assert mem[0xDA3F] & 0x20 and any(mem[0xC290 + i] in (1, 2) for i in slots(0x61))
            elif checkpoint == ["rod-shutter"]:
                assert mem[0xFFF6] == 0x37 and (mem[0xFF98], mem[0xFF99]) == (106, 125)
                assert mem[0xD757:0xD75A] == [0xDC] * 3 and mem[0xD724] == 0xA0
            elif checkpoint == ["rod-switch-shutter"]:
                assert mem[0xFFF6] == 0x37 and (mem[0xFF98], mem[0xFF99]) == (106, 125)
                assert mem[0xD6FB] == 2 and mem[0xD724] == 0xA0
                assert 7 not in mem[0xDB00:0xDB0C]
            elif checkpoint == ["magic-rod"]:
                assert mem[0xFFF6] == 0x37 and (mem[0xFF98], mem[0xFF99]) == (55, 41)
                assert mem[0xD6FB] == 2 and mem[0xD724] == 0xA1
                assert 7 in mem[0xDB00:0xDB0C] and mem[0xDB5A] == 28
            elif checkpoint == ["rod-warp"]:
                assert mem[0xFFF6] == 0x5D and (mem[0xFF98], mem[0xFF99]) == (80, 72)
                assert mem[0xDB01] == 7 and mem[0xD6FB] == 2 and mem[0xDB5A] == 28
            elif checkpoint == ["rod-vire-clear"]:
                assert mem[0xFFF6] == 0x57 and not slots(0xBD) and mem[0xDB5A] == 20
            elif checkpoint == ["rod-hinox-fairy"]:
                assert mem[0xFFF6] == 0x4D and mem[0xDB5A] == 56
            elif checkpoint == ["rod-torch-key"]:
                assert mem[0xFFF6] == 0x46 and mem[0xDBD0] == 1
                assert (mem[0xD772], mem[0xD779], mem[0xD739]) == (0xAC, 0xAC, 0xA1)
            elif checkpoint == ["rod-ice60"]:
                assert mem[0xFFF6] == 0x60 and mem[0xDB01] == 7 and mem[0xDBD0] == 1
            elif checkpoint == ["rod-ice-exit39"]:
                assert mem[0xFFF6] == 0x39 and (mem[0xFF98], mem[0xFF99]) == (72, 32)
                assert mem[0xDBD0] == 1
            elif checkpoint == ["rod-cue-entry"]:
                assert mem[0xFFF6] == 0x38 and mem[0xDBD0] == 0 and mem[0xC360] == 8
                assert slots(0x8E)
            elif checkpoint and checkpoint[0].startswith("cue-hp"):
                assert mem[0xFFF6] == 0x38 and 0 in slots(0x8E)
                assert mem[0xC360] == int(checkpoint[0][-1]) and mem[0xDB5A] == 48
            elif checkpoint == ["rod-cue-clear"]:
                assert mem[0xFFF6] == 0x38 and not slots(0x8E)
                assert mem[0xD712:0xD714] == [0x43, 0x44] and slots(0x2F)
            elif checkpoint == ["rod-nightmare-chest"]:
                assert mem[0xFFF6] == 0x32 and not slots(0xB1) and mem[0xD739] == 0xA0
                assert mem[0xDBCF] == 0
            elif checkpoint == ["rod-nightmare-key"]:
                assert mem[0xFFF6] == 0x32 and (mem[0xFF98], mem[0xFF99]) == (136, 58)
                assert mem[0xD739] == 0xA1 and mem[0xDBCF] == 1 and mem[0xD6FB] == 2
                assert mem[0xDB5A] == 48 and not mem[0xC19F]
            elif checkpoint == ["rod-ice-return50"]:
                assert mem[0xFFF6] == 0x50 and (mem[0xFF98], mem[0xFF99]) == (120, 112)
                assert mem[0xDBCF] == 1 and mem[0xDB5A] == 48
            elif checkpoint == ["rod-boss-ice-approach"]:
                assert mem[0xFFF6] == 0x51 and mem[0xDBCF] == 1 and mem[0xDB5A] == 48
            elif checkpoint in (["rod-boss-ice63"], ["rod-boss-ice62"]):
                assert mem[0xFFF6] == int(checkpoint[0][-2:], 16)
                assert mem[0xDB01] == 7 and mem[0xDBCF] == 1 and mem[0xDB5A] == 48
            elif checkpoint == ["rod-nightmare-door"]:
                assert mem[0xFFF6] == 0x3B and mem[0xDBCF] == 1
                assert mem[0xD715:0xD717] == [0xA4, 0xA5] and not mem[0xDA3B] & 0x04
            elif checkpoint == ["rod-hot-head-entry"]:
                boss, = slots(0x62)
                assert mem[0xFFF6] == 0x34 and mem[0xDA3B] & 0x04
                assert mem[0xDB01] == 7 and mem[0xC360 + boss] == 255 and mem[0xDB5A] == 48
            elif checkpoint in (["hot-head-shell-hit"], ["hot-head-shell-break"]):
                boss, = slots(0x62)
                broken = checkpoint == ["hot-head-shell-break"]
                assert mem[0xFFF6] == 0x34 and mem[0xDB5A] == 48
                assert mem[0xC290 + boss] == (3 if broken else 2)
                assert mem[0xC360 + boss] == (187 if broken else 251)
                assert mem[0xC3D0 + boss] == (5 if broken else 0)
            elif checkpoint in (["hot-head-core8"], ["hot-head-core4"]):
                boss, = slots(0x62)
                assert mem[0xFFF6] == 0x34 and mem[0xDB5A] == 48
                assert mem[0xC360 + boss] == int(checkpoint[0][-1])
            elif checkpoint == ["hot-head-hp0"]:
                boss, = slots(0x62)
                assert mem[0xFFF6] == 0x34 and mem[0xC360 + boss] == 0
                assert mem[0xC280 + boss] == 1 and mem[0xDB5A] == 48
            elif checkpoint == ["hot-head-heart-drop"]:
                assert mem[0xFFF6] == 0x34 and not slots(0x62) and slots(0x36)
                assert mem[0xDB5B] == 14
            elif checkpoint == ["hot-head-heart"]:
                assert mem[0xFFF6] == 0x34 and not slots(0x36) and mem[0xDB5B] == 15
                assert mem[0xDA34] & 0x20 and mem[0xD715:0xD717] == [0x43, 0x44]
            elif checkpoint == ["thunder-drum-room"]:
                assert mem[0xFFF6] == 0x30 and slots(0x39) and not mem[0xDB6C] & 0x02
            elif checkpoint == ["thunder-drum"]:
                drum, = slots(0x39)
                assert mem[0xFFF6] == 0x30 and mem[0xDB6C] & 0x02 and mem[0xC290 + drum] == 1
                assert mem[0xDB01] == 7 and mem[0xD6FB] == 2 and mem[0xDB5A] == 112
            elif checkpoint == ["crystal52"]:
                assert mem[0xFFF6] == 0x52 and slots(0x66)
                assert mem[0xD6FB] == 2 and mem[0xDB4D] == 0
            elif checkpoint == ["switch-return"]:
                assert mem[0xFFF6] == 0x5A and (mem[0xFF98], mem[0xFF99]) == (41, 58)
                assert mem[0xD6FB] == 2 and mem[0xDBD0] == 2 and mem[0xDB5A] == 16
            elif checkpoint == ["room58"]:
                assert mem[0xFFF6] == 0x58
            elif checkpoint == ["switch"]:
                assert mem[0xD723] == 0xAA and mem[0xD74A] == 0x0B
            elif checkpoint == ["room59"]:
                assert mem[0xFFF6] == 0x59
            elif checkpoint == ["chest"]:
                assert mem[0xD755] == 0xA1 and slots(0x1B)
            elif checkpoint == ["room5a"]:
                assert mem[0xFFF6] == 0x5A
            elif checkpoint == ["filled"]:
                assert not slots(0xB1) and slots(0x30) and mem[0xDBD0] == 0
            elif checkpoint == ["key"]:
                assert mem[0xFFF6] == 0x5A and mem[0xDBD0] == 1 and not slots(0x30)
            elif checkpoint == ["smasher"]:
                assert mem[0xFFF6] == 0x5B and slots(0x92) and mem[0xC360] == 8
            elif checkpoint and checkpoint[0] in ("hp6", "hp4", "hp2", "hp0"):
                assert mem[0xC360] == int(checkpoint[0][2:])
            elif checkpoint == ["clear"]:
                assert mem[0xFFF6] == 0x5B and not slots(0x92)
            elif checkpoint == ["beak"]:
                assert mem[0xFFF6] == 0x5F and mem[0xD739] == 0xA1 and mem[0xDBCE] == 1
            elif checkpoint == ["back5b"]:
                assert mem[0xFFF6] == 0x5B and mem[0xDBD0] == 1
            elif checkpoint == ["room50"]:
                assert mem[0xFFF6] == 0x50
            elif checkpoint == ["beforelava"]:
                assert mem[0xFFF6] == 0x50 and mem[0xD727] == 0xA7
            elif checkpoint == ["lava"]:
                assert mem[0xFFF6] == 0x50 and mem[0xD727] == 0x0D and mem[0xD728] == 0x06
            elif checkpoint == ["keyblock"]:
                assert mem[0xFFF6] == 0x49 and mem[0xD737] == 0xDE and mem[0xDBD0] == 1
            elif checkpoint == ["spent"]:
                assert mem[0xFFF6] == 0x49 and mem[0xD737] == 0x0D and mem[0xDBD0] == 0
            elif checkpoint == ["locked4a"]:
                assert mem[0xFFF6] == 0x4A and mem[0xD74A] == 0x33 and mem[0xDBD0] == 0
            elif checkpoint:
                raise ValueError(row)
            if checkpoint:
                print(checkpoint[0], hex(mem[0xFFF6]), mem[0xFF98], mem[0xFF99], "HP", mem[0xDB5A], "keys", mem[0xDBD0])
        if thunder_drum_exit:
            verify_instrument_exit(game)
    finally:
        game.stop(save=False)


def verify_instrument_exit(game):
    mem = game.memory
    assert mem[0xDB65:0xDB6D] == [0, 0, 0, 0, 0, 0, 0, 3]
    assert 9 not in mem[0xDB00:0xDB0C]
    assert mem[0xDB49] == 0 and not mem[0xD810] & 0x20
    dialogs = {}
    for frame in range(1, 2001):
        game.tick(1, False)
        if mem[0xC19F]:
            dialogs.setdefault(mem[0xC173], frame)
            if frame % 32 == 0:
                game.button("a", 2)
        if (mem[0xDBA5], mem[0xFFF6], mem[0xFF98], mem[0xFF99]) == (0, 0x10, 88, 16):
            assert list(dialogs) == [0x07, 0x57] and not mem[0xC19F], dialogs
            assert mem[0xDB6C] == 3 and mem[0xDB5A] == 112 and not mem[0xD810] & 0x20
            print("Instrument dialogs", dialogs, "overworld exit", frame, "$10 at (88,16)")
            return
    raise AssertionError("The Thunder Drum warp did not reach overworld $10")


if __name__ == "__main__":
    with open(sys.argv[1], "rb") as rom:
        capture(rom, west="--west" in sys.argv[2:], bomb_refill="--bomb-refill" in sys.argv[2:],
                bomb_wall="--bomb-wall" in sys.argv[2:], gibdos="--gibdos" in sys.argv[2:],
                third_key="--third-key" in sys.argv[2:],
                fourth_key="--fourth-key" in sys.argv[2:],
                blaino="--blaino" in sys.argv[2:],
                blaino_defeat="--blaino-defeat" in sys.argv[2:],
                rod_switch="--rod-switch" in sys.argv[2:],
                nightmare_key="--nightmare-key" in sys.argv[2:],
                thunder_drum="--thunder-drum" in sys.argv[2:],
                thunder_drum_exit="--thunder-drum-exit" in sys.argv[2:])
