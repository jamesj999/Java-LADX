package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import linksawakening.app.CatfishMawRouteReplay.RouteEnd;
import linksawakening.app.screen.EndingScreen;
import linksawakening.state.InventoryItem;
import linksawakening.world.entity.EntityRomConstants;
import linksawakening.world.room.RoomConstants;

final class CatfishMawTurtleRockReplay {
    private CatfishMawTurtleRockReplay() {}

    static void replay(TradeSequenceHarness h, RouteEnd end) throws Exception {
        replaySuffix(h, "turtle-rock-keys.txt", "gibdo-key");
        if (end == RouteEnd.TURTLE_ROCK_GIBDO_KEY) return;
        replaySuffix(h, "turtle-rock-to-mabe.txt", "bow-owned");
        if (end == RouteEnd.TURTLE_ROCK_MARIN) return;
        replaySuffix(h, "mabe-to-blaino.txt", "blaino-cleared");
        if (end == RouteEnd.TURTLE_ROCK_BLAINO) return;
        replaySuffix(h, "blaino-to-thunder-drum-exit.txt", "turtle-rock-exit");
        if (end == RouteEnd.TURTLE_ROCK_THUNDER_DRUM_EXIT) return;
        replaySuffix(h, "thunder-drum-exit-to-coral-triangle.txt", "face-shrine-exit");
        replaySuffix(h, "coral-triangle-to-wind-fish-egg.txt", "egg-entry");
        if (end == RouteEnd.WIND_FISH_EGG) return;
        int deathsAtEggEntry = h.d().playerState().progression().deathCount();
        replaySuffix(h, "wind-fish-egg-to-the-end.txt", "the-end");
        assertEquals(deathsAtEggEntry, h.d().playerState().progression().deathCount());
    }

    private static void replaySuffix(TradeSequenceHarness h, String recording, String expectedLastCheckpoint)
            throws Exception {
        var resource = CatfishMawTurtleRockReplay.class.getResourceAsStream("/catfish-maw/" + recording);
        assertNotNull(resource, recording);

        List<String> held = List.of();
        String lastCheckpoint = "";
        try (var reader = new BufferedReader(new InputStreamReader(resource, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                var fields = line.split(" ", 3);
                List<String> next = fields[0].equals("-") ? List.of() : List.of(fields[0].split("[+]", -1));
                for (String button : held) {
                    if (!next.contains(button)) h.game.headlessButton(button, false);
                }
                for (String button : next) {
                    if (!held.contains(button)) h.game.headlessButton(button, true);
                }
                int frames = Integer.parseInt(fields[1]);
                if (fields.length == 3 && fields[2].equals("the-end")) {
                    h.frames(frames - 1);
                    h.game.headlessFrame();
                } else {
                    h.frames(frames);
                }
                held = next;
                if (fields.length == 3) {
                    lastCheckpoint = fields[2];
                    assertCheckpoint(h, lastCheckpoint);
                }
            }
        }
        for (String button : held) h.game.headlessButton(button, false);
        assertEquals(expectedLastCheckpoint, lastCheckpoint, recording);
    }

    private static void assertCheckpoint(TradeSequenceHarness h, String checkpoint) {
        var state = h.d().headlessState();
        var player = h.d().playerState();
        var room = h.d().roomSession().rooms().requireActiveRoom();
        switch (checkpoint) {
            case "vire-clear" -> {
                assertPosition(state, 7, 0x57, 140, 40);
                assertNull(h.entity(EntityRomConstants.ENTITY_VIRE));
            }
            case "west-key" -> {
                assertPosition(state, 7, 0x4C, 40, 60);
                assertEquals(1, state.smallKeys());
            }
            case "east-switch" -> {
                assertPosition(state, 7, 0x58, 42, 26);
                assertEquals(0xAA, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x12]);
                assertEquals(0, state.health());
            }
            case "both-keys" -> {
                assertPosition(state, 7, 0x5A, 42, 58);
                assertEquals(2, state.smallKeys());
            }
            case "bomb-refill" -> {
                assertPosition(state, 7, 0x45, 140, 58);
                assertEquals(0, state.smallKeys());
                assertEquals(10, player.ammunition().bombCount());
            }
            case "gibdo-supplies" -> {
                assertPosition(state, 7, 0x3E, 104, 26);
                assertEquals(10, player.ammunition().magicPowderCount());
                assertEquals(17, state.health());
            }
            case "gibdo-key" -> {
                assertPosition(state, 7, 0x3E, 41, 60);
                assertNull(h.entity(EntityRomConstants.ENTITY_GIBDO));
                assertEquals(1, state.smallKeys());
            }
            case "tarin-restored" -> {
                assertPosition(state, 0, 0x51, 107, 65);
                assertEquals(1, h.d().roomSession().story().tarinFlag());
                assertEquals(9, player.ammunition().magicPowderCount());
                assertEquals(3, player.progression().ocarinaSongFlags());
            }
            case "marin-intro" -> {
                assertPosition(state, 0, 0x92, 40, 92);
                assertNotNull(h.entity(EntityRomConstants.ENTITY_MARIN_INDOOR));
                assertEquals(4, h.d().dialogController().romDialogId());
            }
            case "ballad-learned" -> {
                assertPosition(state, 0, 0x92, 40, 92);
                assertEquals(7, player.progression().ocarinaSongFlags());
                assertEquals(0, player.progression().selectedSongIndex());
            }
            case "shovel-owned" -> {
                assertPosition(state, 0, 0x93, 72, 98);
                assertTrue(player.inventory().owns(InventoryItem.SHOVEL.romValue()));
            }
            case "bow-owned" -> {
                assertPosition(state, 0, 0x93, 72, 98);
                assertTrue(player.inventory().owns(InventoryItem.BOW.romValue()));
                assertEquals(20, player.ammunition().arrowCount());
                assertEquals(7, player.progression().ocarinaSongFlags());
            }
            case "third-lock" -> {
                assertPosition(state, 7, 0x43, 149, 103);
                assertEquals(0, state.smallKeys());
            }
            case "statue-key" -> {
                assertPosition(state, 7, 0x41, 40, 62);
                assertEquals(1, state.smallKeys());
                assertEquals(19, player.ammunition().arrowCount());
            }
            case "gear-keys-spent" -> {
                assertPosition(state, 7, 0x43, 10, 32);
                assertEquals(1, state.smallKeys());
            }
            case "upper37" -> {
                assertPosition(state, 7, 0x37, 40, 80);
                assertEquals(0, state.smallKeys());
            }
            case "blaino-cleared" -> {
                assertPosition(state, 7, 0x3F, 131, 77);
                assertNull(h.entity(EntityRomConstants.ENTITY_BLAINO));
                assertEquals(0, room.shutterDoorMask());
                assertEquals(1, h.d().roomSession().dungeon().dungeonProgressFlagsSnapshot()[7] & 1);
            }
            case "crystal-toggled" -> {
                assertPosition(state, 7, 0x52, 71, 98);
                assertEquals(1, player.ammunition().bombCount());
            }
            case "smasher-cleared" -> {
                assertPosition(state, 7, 0x5B, 95, 109);
                assertNull(h.entity(EntityRomConstants.ENTITY_SMASHER));
                assertEquals(0, room.shutterDoorMask());
            }
            case "magic-rod" -> {
                assertPosition(state, 7, 0x37, 55, 42);
                assertTrue(player.inventory().owns(InventoryItem.MAGIC_ROD.romValue()));
            }
            case "torch-room" -> assertPosition(state, 7, 0x46, 80, 115);
            case "torch-key" -> {
                assertPosition(state, 7, 0x46, 132, 58);
                var objects = room.roomObjectsArea();
                int base = RoomConstants.ROOM_OBJECTS_BASE;
                assertEquals(0xAC, objects[base + 0x61]);
                assertEquals(0xAC, objects[base + 0x68]);
                assertEquals(1, state.smallKeys());
            }
            case "cue-ball-cleared" -> {
                assertPosition(state, 7, 0x38, 141, 107);
                assertNull(h.entity(EntityRomConstants.ENTITY_CUE_BALL));
                assertEquals(0, state.smallKeys());
            }
            case "nightmare-key" -> {
                assertPosition(state, 7, 0x32, 136, 58);
                assertEquals(1, state.nightmareKey());
            }
            case "hot-head-cleared" -> {
                assertPosition(state, 7, 0x34, 80, 114);
                assertNull(h.entity(EntityRomConstants.ENTITY_HOT_HEAD));
                assertEquals(11, player.vitals().maxHearts());
                assertEquals(88, state.health());
            }
            case "thunder-drum" -> {
                assertPosition(state, 7, 0x30, 80, 58);
                assertEquals(0x107, h.d().dialogController().romDialogId());
                assertInstrument(h, 7);
            }
            case "turtle-rock-exit" -> {
                assertPosition(state, 0, 0x10, 88, 16);
                assertEquals(7, player.progression().ocarinaSongFlags());
                for (int i : new int[] {0, 1, 2, 3, 4, 6, 7}) assertInstrument(h, i);
                // The funded branch left Face Shrine before the Coral Triangle award.
                assertEquals(0, h.d().roomSession().dungeon().view().progressFlag(5) & 2);
            }
            case "face-shrine-reentry" -> {
                assertPosition(state, 5, 0xD4, 80, 124);
                assertEquals(0, state.nightmareKey());
                assertEquals(0, h.d().roomSession().dungeon().view().progressFlag(5) & 2);
            }
            case "face-shrine-bombs" -> {
                assertPosition(state, 5, 0xB3, 136, 58);
                assertEquals(10, player.ammunition().bombCount());
            }
            case "face-shrine-b4-key" -> {
                assertPosition(state, 5, 0xB4, 40, 62);
                assertEquals(1, state.smallKeys());
            }
            case "face-shrine-b4-key-spent" -> {
                assertPosition(state, 5, 0xCC, 79, 111);
                assertEquals(0, state.smallKeys());
            }
            case "face-shrine-smasher-cleared" -> {
                assertPosition(state, 5, 0xC5, 113, 112);
                assertNull(h.entity(EntityRomConstants.ENTITY_SMASHER));
            }
            case "face-shrine-b7-bombs" -> {
                assertPosition(state, 5, 0xB7, 72, 58);
                assertEquals(20, player.ammunition().bombCount());
            }
            case "face-shrine-dodongos-cleared" -> {
                assertPosition(state, 5, 0xC7, 108, 45);
                assertNull(h.entity(EntityRomConstants.ENTITY_DODONGO_SNAKE));
            }
            case "face-shrine-be-key" -> {
                assertPosition(state, 5, 0xBE, 109, 42);
                assertEquals(1, state.smallKeys());
            }
            case "face-shrine-nightmare-key" -> {
                assertPosition(state, 5, 0xB6, 56, 76);
                assertEquals(1, state.nightmareKey());
                assertEquals(0, state.smallKeys());
            }
            case "face-shrine-cd-ammo" -> {
                assertPosition(state, 5, 0xCD, 136, 32);
                assertEquals(15, player.ammunition().arrowCount());
                assertEquals(10, player.ammunition().bombCount());
            }
            case "face-shrine-facade-cleared" -> {
                assertPosition(state, 5, 0xBC, 80, 72);
                assertNull(h.entity(EntityRomConstants.ENTITY_FACADE));
                assertEquals(12, player.vitals().maxHearts());
                assertEquals(96, state.health());
            }
            case "coral-triangle" -> {
                assertPosition(state, 5, 0xB5, 80, 59);
                assertEquals(0x105, h.d().dialogController().romDialogId());
                assertAllInstruments(h);
            }
            case "face-shrine-exit" -> {
                assertPosition(state, 0, 0x8C, 56, 64);
                assertAllInstruments(h);
            }
            case "arrows-bought" -> {
                assertPosition(state, 0x0E, 0xA1, 92, 96);
                assertEquals(25, player.ammunition().arrowCount());
            }
            case "fully-restocked" -> {
                assertEquals(96, state.health());
                assertEquals(25, player.ammunition().arrowCount());
                assertEquals(35, player.wallet().rupees());
            }
            case "egg-closed" -> {
                assertPosition(state, 0, 6, 88, 74);
                assertEquals(0xAA, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x35]);
                assertEquals(0, h.d().roomSession().dungeon().overworldRoomStatusSnapshot()[6] & 0x10);
                assertAllInstruments(h);
            }
            case "ballad-selected" -> {
                assertEquals(
                        InventoryItem.OCARINA.romValue(), player.inventory().itemB());
                assertEquals(0, player.progression().selectedSongIndex());
            }
            case "egg-open" -> {
                assertPosition(state, 0, 6, 88, 74);
                assertEquals(0xC1, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x25]);
                assertEquals(0xCB, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x35]);
                assertEquals(0x10, h.d().roomSession().dungeon().overworldRoomStatusSnapshot()[6] & 0x10);
            }
            case "egg-entry" -> {
                assertPosition(state, 8, 0x70, 80, 124);
                assertAllInstruments(h);
                assertEquals(0, h.d().roomSession().dungeon().eggMazeSequenceOffset());
                assertEquals(6, player.ammunition().magicPowderCount());
                assertEquals(25, player.ammunition().arrowCount());
            }
            case "maze-exit" -> assertPosition(state, 8, 0x73, 81, 128);
            case "nightmare-arena" -> {
                assertPosition(state, 8, 0x74, 88, 80);
                assertEquals(0xF5, h.d().dialogController().romDialogId());
            }
            case "agahnim" -> {
                assertPosition(state, 8, 0x74, 88, 72);
                assertEquals(3, player.ammunition().magicPowderCount());
            }
            case "moldorm" -> assertPosition(state, 8, 0x74, 82, 98);
            case "ganon" -> assertPosition(state, 8, 0x74, 88, 54);
            case "ganon-cleared" -> {
                assertPosition(state, 8, 0x74, 95, 74);
                assertEquals(20, state.health());
            }
            case "dethl" -> {
                assertPosition(state, 8, 0x74, 96, 58);
                assertEquals(
                        InventoryItem.MAGIC_ROD.romValue(), player.inventory().itemB());
                assertEquals(255, h.d().roomSession().entityState().entityHealth(0));
            }
            case "dethl-first-hit" -> {
                assertEquals(254, h.d().roomSession().entityState().entityHealth(0));
                assertEquals(24, player.ammunition().arrowCount());
            }
            case "dethl-twelfth-hit" -> {
                assertEquals(243, h.d().roomSession().entityState().entityHealth(0));
                assertEquals(13, player.ammunition().arrowCount());
            }
            case "defeat-dialog" -> {
                assertEquals(0xF6, h.d().dialogController().romDialogId());
                assertEquals(239, h.d().roomSession().entityState().entityHealth(0));
                assertEquals(9, player.ammunition().arrowCount());
                assertEquals(4, state.health());
            }
            case "stairs-dialog" -> assertEquals(0xD7, h.d().dialogController().romDialogId());
            case "credits-handoff" -> {
                assertPosition(state, 8, 0x74, 80, 18);
                assertTrue(h.d().roomSession().entities().endingReached());
                assertEquals(1, ending(h).subtype());
                assertEquals(0, ending(h).subscene());
            }
            case "ending-dialog-cf" -> assertEquals(0xCF, ending(h).dialogId());
            case "ending-dialog-d0" -> assertEquals(0xD0, ending(h).dialogId());
            case "ending-dialog-d2" -> assertEquals(0xD2, ending(h).dialogId());
            case "credits-white" -> {
                assertEquals(3, ending(h).subtype());
                assertEquals(2, ending(h).subscene());
            }
            case "staff-roll" -> assertEquals(8, ending(h).subtype());
            case "the-end" -> {
                assertEquals(9, ending(h).subtype());
                assertEquals(1, ending(h).subscene());
                assertEquals(
                        1921524723, Arrays.hashCode(h.game.services().visual().indexedDisplayBuffer()));
            }
            default -> throw new AssertionError("Unknown funded Turtle Rock checkpoint " + checkpoint);
        }
        if (!checkpoint.equals("east-switch")) assertTrue(state.health() > 0, checkpoint);
    }

    private static void assertInstrument(TradeSequenceHarness h, int dungeonIndex) {
        assertEquals(
                2,
                h.d().roomSession().dungeon().view().progressFlag(dungeonIndex) & 2,
                "dungeon " + (dungeonIndex + 1));
    }

    private static void assertAllInstruments(TradeSequenceHarness h) {
        for (int i = 0; i < 8; i++) assertInstrument(h, i);
    }

    private static EndingScreen ending(TradeSequenceHarness h) {
        return assertInstanceOf(EndingScreen.class, h.game.state().screens().currentScreen());
    }

    private static void assertPosition(HeadlessGameDriver.State state, int map, int room, int x, int y) {
        assertEquals(map, state.map());
        assertEquals(room, state.room());
        assertEquals(x, state.x());
        assertEquals(y, state.y());
    }
}
