"""Replay the Eagle’s Tower entrance route on the original English DX ROM."""
import argparse
import hashlib
import io
from itertools import chain
from pathlib import Path

from pyboy import PyBoy


def stage_entrance(game, rooster=False):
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
    if rooster:
        # Represent arrival from the Bird Key route, which opened the tower.
        memory[0xDB7B] = 1
        memory[0xD80E] |= 0x10


def route_inputs(cards, post_collapse=False, mirror_shield=False):
    entrance = Path(__file__).with_name("entrance-rom.tsv").read_text().splitlines()
    if mirror_shield:
        checkpoint = next(i for i, line in enumerate(entrance) if line.endswith(" return-upstairs"))
        shield = Path(__file__).with_name("mirror-shield-rom.tsv").read_text().splitlines()
        return chain(entrance[:checkpoint + 1], shield)
    suffix_name = "cards-rom.tsv" if cards else "detour-rom.tsv"
    suffix = Path(__file__).with_name(suffix_name).read_text().splitlines()
    recovery = Path(__file__).with_name("post-collapse-rom.tsv").read_text().splitlines() if post_collapse else ()
    rooftop = Path(__file__).with_name("rooftop-rom.tsv").read_text().splitlines() if post_collapse else ()
    instrument_exit = Path(__file__).with_name("instrument-exit.tsv").read_text().splitlines() if post_collapse else ()
    return chain(entrance, suffix, recovery, rooftop, instrument_exit)


def verify_collapse(game, frame, duration):
    """Probe the cinematic in the card route's existing post-throw wait."""
    memory = game.memory
    checkpoints = {
        0: (8, 0), 43: (8, 7), 46: (8, 7), 205: (8, 8), 253: (8, 8),
        400: (8, 9), 477: (8, 10), 491: (0x0B, 2), 555: (0x0B, 7),
    }
    images = {43, 46, 205, 253, 400, 477}
    entry = None
    verified = set()
    for elapsed in range(1, duration + 1):
        game.tick()
        mode, subtype = memory[0xDB95], memory[0xDB96]
        if entry is None:
            if mode != 8:
                continue
            entry = elapsed
        age = elapsed - entry
        if age not in checkpoints:
            continue
        assert (mode, subtype) == checkpoints[age]
        assert (memory[0xFFF7], memory[0xFFF6], memory[0xFF98], memory[0xFF99]) == (6, 0x18, 84, 113)
        assert (memory[0xDB72], memory[0xD6FB], memory[0xDB5A]) == (4, 2, 8)
        finished = age == 555
        assert bool(memory[0xDB6B] & 4) == finished
        assert bool(memory[0xDA18] & 0x20) == finished
        verified.add(age)
        digest = ""
        if age in images:
            # Quantize the display to the RGB555 levels used by the Java renderer.
            digest = hashlib.sha256((game.screen.ndarray[:, :, :3] >> 3).tobytes()).hexdigest()
        print(frame + elapsed, "collapse", age, mode, subtype, digest)
    assert verified == checkpoints.keys()


def assert_rooster_state(memory, following):
    assert memory[0xDB7B] == following
    assert not any(memory[0xC280 + slot] and memory[0xC3A0 + slot] == 0xD5 for slot in range(16))


def replay(game, cards=False, post_collapse=False, mirror_shield=False, rooster=False):
    memory = game.memory
    frame = 0
    if rooster:
        assert_rooster_state(memory, True)
    for line in route_inputs(cards, post_collapse, mirror_shield):
        if not line.strip() or line.startswith("#"):
            continue
        chord, duration, *checkpoint = line.split()
        buttons = [] if chord == "none" else chord.split("+")
        for button in buttons:
            game.button_press(button)
        if checkpoint == ["tower-collapse"]:
            assert chord == "none"
            verify_collapse(game, frame, int(duration))
        else:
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
            "mirror-shield-fall": 0x0B, "mirror-shield-closed": 0x1A,
            "mirror-shield-crossed": 0x1A, "mirror-shield-pickup": 0x1A,
            "east-hall": 0x0F, "like-like-room": 0x10, "small-key": 0x10,
            "unlocked-door": 0x0C, "stairs": 0x1A, "ball-room": 0x16,
            "lift": 0x16, "carry": 0x1A, "return": 0x16, "throw": 0x16,
            "ball-across": 0x15, "pit-landing": 0x07, "switch-room": 0x08, "crystal-hit": 0x08,
            "north-passage": 0x04, "return-stairs-room": 0x03, "return-upstairs": 0x12,
            "parked-ball": 0x15, "recovered-ball": 0x15, "carry-second-room": 0x14,
            "ball-detour": 0x11, "ball-over-fence": 0x14, "second-pit-landing": 0x06,
            "west-first-floor": 0x05, "west-stairs": 0x17, "tiles-cleared": 0x13,
            "west-second-room": 0x14, "ball-on-pillar-side": 0x14, "second-pillar": 0x14,
            "west-gate": 0x15, "first-pillar": 0x15, "west-exit-blocked": 0x15,
            "third-route-lift": 0x14, "third-route-block-moved": 0x14,
            "third-route-east-ball": 0x14, "third-route-return-to-15": 0x15,
            "third-route-carry-19": 0x19, "third-route-south-ball": 0x19, "third-pillar": 0x19,
            "fourth-carry-1d": 0x1D, "fourth-ball-below": 0x1D, "fourth-recovered": 0x1D,
            "fourth-carry-1c": 0x1C, "fourth-ball-north": 0x1C,
            "detour-hinox": 0x1B, "detour-west-stairs": 0x17,
            "detour-tile-room": 0x13, "return-tiles-cleared": 0x13,
            "detour-room-14": 0x14, "upper-bomb-passage": 0x14,
            "pillar-corridor": 0x18, "lower-bomb-passage": 0x18,
            "north-ball-approach": 0x1C, "hookshot-fired": 0x1C,
            "hookshot-no-latch": 0x1C, "card-hookshot-fired": 0x1C,
            "card-hookshot-crossed": 0x1C, "card-ball-lifted": 0x1C,
            "card-ball-in-pillar-room": 0x18, "tower-collapse": 0x18,
            "recovery-game-over": 0x18, "recovery-entrance": 0x0E, "recovery-east-hall": 0x0F,
            "recovery-shield-chest": 0x1A, "recovery-crystal": 0x08, "recovery-west-stairs": 0x17,
            "recovery-hinox": 0x1B, "recovery-hinox-key": 0x1B,
            "recovery-crystal-lowered": 0x1D, "recovery-upper-stair": 0x2A,
            "recovery-upper-passage": 0x2E, "recovery-grim-creeper": 0x28,
            "recovery-grim-creeper-defeated": 0x28, "recovery-key-room": 0x24,
            "recovery-key-chest": 0x24, "recovery-nightmare-key": 0x24,
            "roof-key-room-exit": 0x28, "roof-nightmare-door": 0x2D,
            "roof-nightmare-passage": 0x2B, "roof-hookshot-crossed": 0x2B,
            "roof-ladder": 0xF8, "roof-eagle-intro": 0xE8,
            "roof-eagle-ready": 0xE8, "roof-first-hit": 0xE8, "roof-eagle-half": 0xE8,
            "roof-eagle-defeated": 0xE8, "roof-heart": 0xE8, "roof-return-ladder": 0xF8,
            "roof-return-passage": 0x2E, "roof-instrument-room": 0x2C, "roof-organ": 0x2C,
            "roof-instrument-hint": 0x2C, "roof-instrument-exit": 0x0E,
            "card-chest": 0x1C, "card-room-exit": 0x1D, "card-chest-return": 0x1C,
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
        if label in {"crystal-hit", "north-passage", "return-stairs-room", "return-upstairs", "parked-ball"}:
            assert list(memory[0xDB6F:0xDB73]) == [0x15, 38, 104, 1]
            assert memory[0xD6FB] == 2
        if label == "parked-ball":
            assert ("0xa8", 38, 104, 5) in entities
        if label in {"recovered-ball", "carry-second-room", "ball-detour", "ball-on-pillar-side"}:
            assert memory[0xDB6F] == room and memory[0xDB72] == 1
            assert any(kind == "0xa8" and status == 7 for kind, _, _, status in entities)
        if label in {"ball-over-fence", "second-pit-landing", "west-first-floor", "west-stairs",
                     "tiles-cleared", "west-second-room"}:
            assert list(memory[0xDB6F:0xDB73]) == [0x14, 55, 113, 1]
        if label == "second-pit-landing":
            assert (memory[0xFF98], memory[0xFF99]) == (120, 112)
        if label == "tiles-cleared":
            assert memory[0xD75A] == 0x0B
        if label == "second-pillar":
            assert list(memory[0xDB6F:0xDB73]) == [0x14, 88, 113, 2]
            assert memory[0xDA14] & 0x20 and memory[0xDA15] & 0x20
            assert ("0xa7", 88, 64, 5) not in entities
        if label in {"third-route-lift", "third-route-block-moved",
                     "third-route-return-to-15", "third-route-carry-19"}:
            assert memory[0xDB72] == 2 and memory[0xDB6F] == room
            assert any(kind == "0xa8" and status == 7 for kind, _, _, status in entities)
        if label == "third-route-block-moved":
            assert memory[0xD711 + 0x66] == 0x0D
        if label == "third-route-east-ball":
            assert memory[0xD711 + 0x67] == 0x1D
            assert list(memory[0xDB6F:0xDB73]) == [0x14, 154, 112, 2]
        if label == "third-route-south-ball":
            assert list(memory[0xDB6F:0xDB73]) == [0x19, 38, 113, 2]
        if label == "third-pillar":
            assert memory[0xDB72] == 3 and memory[0xDB5A] > 0
            assert all(memory[0xDA00 + destroyed] & 0x20 for destroyed in (0x14, 0x15, 0x19))
            assert ("0xa7", 72, 80, 5) not in entities
        if label.startswith("fourth-"):
            assert memory[0xDB72] == 3 and memory[0xDB5A] == 2
            assert memory[0xDB6F] == room
        if label in {"fourth-carry-1d", "fourth-recovered", "fourth-carry-1c"}:
            assert any(kind == "0xa8" and status == 7 for kind, _, _, status in entities)
        if label == "fourth-ball-below":
            assert ("0xa8", 51, 96, 5) in entities
        if label == "fourth-ball-north":
            assert ("0xa8", 83, 11, 5) in entities
        if label.startswith("detour-") or label in {
            "return-tiles-cleared", "upper-bomb-passage", "pillar-corridor",
            "lower-bomb-passage", "north-ball-approach", "hookshot-fired", "hookshot-no-latch",
        }:
            assert list(memory[0xDB6F:0xDB73]) == [0x1C, 83, 11, 3]
            if cards:
                assert memory[0xDB5A] > 0
            else:
                assert memory[0xDB5A] == 2
        if label == "return-tiles-cleared":
            assert memory[0xD75A] == 0x0B
        if label in {"upper-bomb-passage", "lower-bomb-passage"}:
            assert memory[0xD783] == 0x3D
        if label in {"pillar-corridor", "lower-bomb-passage"}:
            assert ("0xa7", 88, 80, 5) in entities
        if label == "north-ball-approach":
            assert memory[0xD713] == 0x3D
            assert ("0xa8", 83, 11, 5) in entities
        if label == "hookshot-fired":
            assert ("0x3", 53, 48, 5) in entities
        if label == "hookshot-no-latch":
            assert (memory[0xFF98], memory[0xFF99]) == (44, 48)
            assert memory[0xD739] == 0x0D  # Cell $28, the hidden chest.
            assert all(kind != "0x3" for kind, _, _, _ in entities)
            assert sum(kind == "0x90" and status == 5 for kind, _, _, status in entities) == 3
        if label in {"card-chest", "card-room-exit", "card-chest-return"}:
            assert memory[0xDB5A] > 0 and list(memory[0xDB6F:0xDB73]) == [0x1C, 83, 11, 3]
            assert not memory[0xDA1C] & 0x10
            if room == 0x1C:
                assert memory[0xD739] == 0xA0
                assert all(kind != "0x90" for kind, _, _, _ in entities)
        if cards and label in {"north-ball-approach", "card-hookshot-fired", "card-hookshot-crossed"}:
            assert memory[0xD739] == 0xA0
            assert ("0xa8", 83, 11, 5) in entities
        if label == "card-hookshot-fired":
            assert (memory[0xFF98], memory[0xFF99]) == (44, 48)
            assert ("0x3", 56, 48, 5) in entities
        if label == "card-hookshot-crossed":
            assert (memory[0xFF98], memory[0xFF99]) == (119, 47)
            assert all(kind != "0x3" for kind, _, _, _ in entities)
        if label in {"card-ball-lifted", "card-ball-in-pillar-room"}:
            assert memory[0xDB6F] == room and memory[0xDB72] == 3
            assert any(kind == "0xa8" and status == 7 for kind, _, _, status in entities)
        if label == "tower-collapse" or label.startswith("recovery-"):
            assert (memory[0xDB5A] == 0) == (label == "recovery-game-over")
            assert memory[0xDB72] == 4 and memory[0xDB6B] & 4
            assert all(memory[0xDA00 + destroyed] & 0x20 for destroyed in (0x14, 0x15, 0x18, 0x19))
        if label == "recovery-entrance":
            assert memory[0xD6FB] == 0 and memory[0xDB44] == 1
        if label == "recovery-shield-chest":
            assert memory[0xD711 + 0x23] == 0xA0
            assert memory[0xDB44] == 1 and memory[0xD6FB] == 0
        if label in {"recovery-crystal", "recovery-west-stairs", "recovery-hinox", "recovery-hinox-key"}:
            assert memory[0xD6FB] == 2
        if label == "recovery-hinox":
            assert memory[0xDB44] == 1 and not (memory[0xDA1B] & 0x10)
            assert any(kind == "0x89" and status == 5 for kind, _, _, status in entities)
        if label == "recovery-hinox-key":
            assert all(kind != "0x89" for kind, _, _, _ in entities)
        if label in {
            "recovery-hinox-key", "recovery-crystal-lowered", "recovery-upper-stair",
            "recovery-upper-passage", "recovery-grim-creeper", "recovery-grim-creeper-defeated",
            "recovery-key-room", "recovery-key-chest", "recovery-nightmare-key",
        }:
            assert memory[0xDBD0] == 1 and memory[0xDA1B] & 0x10 and memory[0xDB44] == 1
            assert memory[0xD6FB] == (2 if label == "recovery-hinox-key" else 0)
        if label == "recovery-upper-stair":
            assert memory[0xD711 + 0x16] == 0xDB
            assert (memory[0xFF98], memory[0xFF99]) == (136, 32)
        if label in {"recovery-grim-creeper", "recovery-grim-creeper-defeated"}:
            defeated = label == "recovery-grim-creeper-defeated"
            assert any(kind == "0xbc" for kind, _, _, _ in entities) != defeated
            assert memory[0xDA28] & 0x20 == (0x20 if defeated else 0)
        if label in {"recovery-key-room", "recovery-key-chest", "recovery-nightmare-key"}:
            picked_up = label == "recovery-nightmare-key"
            assert memory[0xDBCF] == int(picked_up)
            assert memory[0xDA24] & 0x10 == (0x10 if picked_up else 0)
            assert memory[0xD711 + 0x28] == {
                "recovery-key-room": 0x0D, "recovery-key-chest": 0xA0, "recovery-nightmare-key": 0xA1,
            }[label]
            if label == "recovery-key-chest":
                assert list(memory[0xD711 + 0x34:0xD711 + 0x36]) == [0xA6, 0xA6]
        if label == "roof-key-room-exit":
            assert memory[0xDBD0] == 1 and memory[0xDBCF] == 1
        if label == "roof-nightmare-door":
            assert list(memory[0xD713:0xD715]) == [0xA4, 0xA5]
            assert not memory[0xDA2D] & 4
        if label == "roof-nightmare-passage":
            assert memory[0xDA2D] & 4
        if label == "roof-hookshot-crossed":
            assert memory[0xFF98] >= 110
        if label == "roof-ladder":
            assert memory[0xFF98] == 72 and memory[0xFFF9]
        if label == "roof-eagle-intro":
            assert memory[0xC19F] and memory[0xC173] == 0xBA
            assert list(memory[0xDB00:0xDB02]) == [4, 6]
        bird_health = {
            "roof-eagle-ready": 12, "roof-first-hit": 10, "roof-eagle-half": 6, "roof-eagle-defeated": 0,
        }
        if label in bird_health:
            assert memory[0xC3AD] == 0x63 and memory[0xC28D]
            assert memory[0xC36D] == bird_health[label]
            assert memory[0xFF99] == 80 and memory[0xDB5A] > 0
        if label == "roof-heart":
            assert memory[0xDB5B] == 9
            assert memory[0xDAE8] & 0x20 and memory[0xDA2E] & 0x20
        if label == "roof-return-passage":
            assert list(memory[0xD715:0xD717]) == [0x43, 0x44]
        if label == "roof-instrument-room":
            assert not memory[0xDB6B] & 2
        if label == "roof-organ":
            assert memory[0xDB6B] & 2 and memory[0xC19F]
            assert (memory[0xC112] << 8) | memory[0xC173] == 0x106
        if label == "roof-instrument-hint":
            assert memory[0xC19F]
            assert (memory[0xC112] << 8) | memory[0xC173] == 0x156
        if label == "roof-instrument-exit":
            assert not memory[0xDBA5] and not memory[0xC19F]
            assert (memory[0xFF98], memory[0xFF99]) == (88, 50)
            assert memory[0xDB44] == 1 and memory[0xDB6B] & 7 == 7 and memory[0xDB5B] == 9
        if rooster:
            assert_rooster_state(memory, label != "roof-instrument-exit")
        if label.startswith("mirror-shield-"):
            assert memory[0xD6FB] == 2 and memory[0xDB5A] > 0
            if label != "mirror-shield-fall":
                picked_up = label == "mirror-shield-pickup"
                assert memory[0xDB44] == (2 if picked_up else 1)
                assert memory[0xDA1A] & 0x10 == (0x10 if picked_up else 0)
                assert memory[0xD711 + 0x23] == (0xA1 if picked_up else 0xA0)
                if label == "mirror-shield-crossed":
                    assert (memory[0xFF98], memory[0xFF99]) == (73, 47)
        print(frame, label, f"{room:02X}", memory[0xFF98], memory[0xFF99],
              list(memory[0xDB6F:0xDB73]), entities)


def verify_rooster_lifecycle(game):
    memory = game.memory
    stage_entrance(game, rooster=True)
    entrance_frame = game.frame_count
    clear_frames = []

    def on_rooster_clear(_):
        # $03:5E25 is the write at the end of SirensInstrumentState2Handler.
        assert (memory[0xDB7B], memory[0xDBA5], memory[0xFFF7], memory[0xFFF6]) == (1, 1, 6, 0x2C)
        assert memory[0xDB6B] & 2 and not memory[0xC19F]
        clear_frames.append(game.frame_count - entrance_frame + 1)

    game.hook_register(3, 0x5E25, on_rooster_clear, None)
    replay(game, cards=True, post_collapse=True, rooster=True)
    assert len(clear_frames) == 1
    print(clear_frames[0], "rooster-clear in $2C")

    for button, duration in (("down", 38), ("up", 75)):
        game.button_press(button)
        game.tick(duration)
        game.button_release(button)
        game.tick(250)
        assert_rooster_state(memory, False)
    assert (memory[0xDBA5], memory[0xFFF7], memory[0xFFF6]) == (1, 6, 0x0E)
    assert memory[0xDB6B] & 2
    print(game.frame_count - entrance_frame, "tower re-entry")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--rom", required=True, type=Path)
    parser.add_argument("--cards", action="store_true", help="branch after parking the ball and match the cards")
    parser.add_argument("--post-collapse", action="store_true", help="continue after the cards branch collapses the tower")
    parser.add_argument("--mirror-shield", action="store_true", help="branch after the first-floor switch to collect the Mirror Shield")
    parser.add_argument("--rooster", action="store_true", help="stage the rooster flag and verify the Organ clears it")
    args = parser.parse_args()
    if args.mirror_shield and (args.cards or args.post_collapse):
        parser.error("--mirror-shield selects a separate entrance branch")
    if args.post_collapse and not args.cards:
        parser.error("--post-collapse requires --cards")
    if args.rooster and not args.post_collapse:
        parser.error("--rooster requires --cards --post-collapse")
    game = PyBoy(str(args.rom), window="null", sound_emulated=False, cgb=True,
                 ram_file=io.BytesIO(bytes(0x8000)))
    try:
        if args.rooster:
            verify_rooster_lifecycle(game)
        else:
            stage_entrance(game)
            replay(game, cards=args.cards, post_collapse=args.post_collapse, mirror_shield=args.mirror_shield)
    finally:
        game.stop(save=False)
