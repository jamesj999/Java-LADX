package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import linksawakening.app.screen.GameplayScreen;
import linksawakening.app.screen.RoomPictureScreen;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.RomSymbols;
import linksawakening.state.EaglesTowerState;
import linksawakening.state.InventoryItem;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.EntityRomConstants;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.room.DungeonItemState;
import linksawakening.world.room.RoomConstants;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class CatfishMawRouteTest {
    @Test
    void reachesNightmareKeyFromWaterHole() throws Exception {
        var h = TradeSequenceHarness.newGame();
        try (var game = h.game) {
            var player = h.d().playerState();
            player.progression().setHasFlippers(true);
            player.inventory().setItemA(InventoryItem.HOOKSHOT.romValue());
            player.vitals().setMaxHearts(8);
            player.vitals().setHealth(64);
            game.debugTeleport(new Warp(1, 4, 0x8D, 88, 80, -1));
            h.frames(5);
            var rooms = h.d().roomSession().rooms();
            var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/nightmare-key-route.txt");
            assertNotNull(route);
            try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
                int command = 0;
                for (String line; (line = reader.readLine()) != null; ) {
                    var fields = line.split(" ", 2);
                    var key = fields[0];
                    if (!key.equals("-")) game.headlessButton(key, true);
                    h.frames(Integer.parseInt(fields[1]));
                    if (!key.equals("-")) game.headlessButton(key, false);
                    var state = h.d().headlessState();
                    switch (++command) {
                        case 2 -> {
                            assertEquals(0xA3, state.room());
                            assertEquals(88, state.x());
                            assertEquals(16, state.y());
                        }
                        case 7 -> {
                            assertEquals(0xA2, state.room());
                            assertEquals(94, state.y());
                        }
                        case 14 -> {
                            assertEquals(0x04, state.map());
                            assertEquals(0x86, state.room());
                            assertEquals(136, state.x());
                            assertEquals(26, state.y());
                        }
                        case 18 -> {
                            var objects = rooms.requireActiveRoom().roomObjectsArea();
                            assertEquals(0x0D, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x17]);
                            for (int location = 0x27; location <= 0x67; location += 0x10) {
                                assertEquals(0x9D, objects[RoomConstants.ROOM_OBJECTS_BASE + location]);
                            }
                            assertEquals(0xA0, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x22]);
                            assertEquals(0, state.nightmareKey());
                        }
                        case 19 -> {
                            assertEquals(0x86, state.room());
                            assertEquals(105, state.y());
                        }
                        default -> {}
                    }
                }
            }
            assertEquals(0x86, h.d().headlessState().room());
            assertEquals(0xA1, rooms.requireActiveRoom().roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x22]);
            assertEquals(0xA9, h.d().dialogController().romDialogId());
            assertEquals(1, h.d().headlessState().nightmareKey());
        }
    }

    @Test
    void divingAtTheWaterHoleEntersTheSideViewPassage() throws Exception {
        var h = TradeSequenceHarness.newGame();
        try (var game = h.game) {
            h.d().playerState().progression().setHasFlippers(true);
            game.debugTeleport(new Warp(1, 4, 0x8D, 88, 80, -1));
            h.frames(5);
            assertEquals(0x8D, h.d().headlessState().room());
            h.press("b");
            h.frames(80);
            assertEquals(0xA3, h.d().headlessState().room());
            assertEquals(88, h.d().headlessState().x());
        }
    }

    @Test
    void carriesEarnedNightmareKeyToTheUpperApproachKeyhole() throws Exception {
        replayEntrance(RouteEnd.KEYHOLE);
    }

    @Test
    void earnsPowerfulBraceletFromCatfishMawEntrance() throws Exception {
        replayEntrance(RouteEnd.FIGHT);
    }

    @Test
    void earnsCoralTriangleFromCatfishMawEntrance() throws Exception {
        replayEntrance(RouteEnd.CORAL_TRIANGLE);
    }

    @Test
    void reachesUndergroundRoosterAfterEarningCoralTriangle() throws Exception {
        replayEntrance(RouteEnd.ROOSTER_GRAVE);
    }

    @Test
    void visibleTailSegmentRecoilUsesTheParentPosition() throws Exception {
        replayEntrance(RouteEnd.TAIL_CONTACT);
    }

    @Test
    void carriesFaceShrineFundsToCatfishMawChestBarrier() throws Exception {
        replayEntrance(RouteEnd.MAMU_FUNDS);
    }

    @Test
    void earnsMamuFundsThroughCatfishMawUpperSeam() throws Exception {
        replayEntrance(RouteEnd.MAMU_FUNDS_EARNED);
    }

    @Test
    void readsFirstFourMazeSignsWithEarnedCatfishMawFunds() throws Exception {
        replayEntrance(RouteEnd.MAZE_SIGNS);
    }

    @Test
    void revivesRoosterWithEarnedCatfishMawFunds() throws Exception {
        replayEntrance(RouteEnd.MAMU_LESSON);
    }

    @Test
    void collectsBirdKeyAfterFundedCatfishMawRoosterRevival() throws Exception {
        replayEntrance(RouteEnd.BIRD_KEY);
    }

    @Test
    void entersEaglesTowerWithTheFundedBirdKeyAndRooster() throws Exception {
        replayEntrance(RouteEnd.EAGLES_TOWER);
    }

    @Test
    void collectsMirrorShieldFromFundedEaglesTowerEntry() throws Exception {
        replayEntrance(RouteEnd.MIRROR_SHIELD);
    }

    @Test
    void collapsesFundedEaglesTowerAfterMirrorShield() throws Exception {
        replayEntrance(RouteEnd.TOWER_PILLARS);
    }

    @Test
    void earnsNightmareKeyAfterFundedEaglesTowerCollapse() throws Exception {
        replayEntrance(RouteEnd.TOWER_NIGHTMARE_KEY);
    }

    @Test
    void exitsFundedEaglesTowerWithTheOrganAndMirrorShield() throws Exception {
        replayEntrance(RouteEnd.TOWER_ORGAN_EXIT);
    }

    @Test
    void entersTurtleRockFromTheFundedOrganExit() throws Exception {
        replayEntrance(RouteEnd.TURTLE_ROCK_ENTRANCE);
    }

    private enum RouteEnd {
        KEYHOLE,
        TAIL_CONTACT,
        FIGHT,
        CORAL_TRIANGLE,
        ROOSTER_GRAVE,
        MAMU_FUNDS,
        MAMU_FUNDS_EARNED,
        MAZE_SIGNS,
        MAMU_LESSON,
        BIRD_KEY,
        EAGLES_TOWER,
        MIRROR_SHIELD,
        TOWER_PILLARS,
        TOWER_NIGHTMARE_KEY,
        TOWER_ORGAN_EXIT,
        TURTLE_ROCK_ENTRANCE
    }

    private static void replayEntrance(RouteEnd end) throws Exception {
        var h = TradeSequenceHarness.newGame();
        try (var game = h.game) {
            var player = h.d().playerState();
            player.vitals().setMaxHearts(8);
            player.vitals().setHealth(64);
            player.inventory().setItemA(1);
            player.inventory().setItemB(10);
            player.inventory().setSubscreenItems(new int[] {2, 3, 4, 8, 9, 12, 0, 0, 0, 0});
            player.equipmentLevels().setSwordLevel(1);
            player.equipmentLevels().setShieldLevel(1);
            player.equipmentLevels().setPowerBraceletLevel(1);
            player.ammunition().setBombCount(30);
            player.progression().setHasFlippers(true);
            player.progression().setHasMedicine(true);
            player.progression().setOcarinaSongFlags(2);
            player.progression().setSelectedSongIndex(1);
            var dungeon = h.d().roomSession().dungeon();
            dungeon.restoreDungeonProgressFlags(new byte[] {2, 2, 2, 2, 0, 0, 0, 0});
            game.debugTeleport(new Warp(1, 4, 0xA1, 80, 124, -1));
            var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/route.txt");
            assertNotNull(route);
            try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
                int command = 0;
                for (String line; (line = reader.readLine()) != null; ) {
                    play(h, line);
                    int room = h.d().roomSession().rooms().currentRoomId();
                    switch (++command) {
                        case 315 -> {
                            assertEquals(0x95, room);
                            var boss = h.entity(0x5F);
                            assertNotNull(boss);
                            assertEquals(190, h.d().roomSession().entityState().entityHealth(boss.slot()));
                        }
                        case 379 -> assertNull(h.entity(0x5F));
                        case 388 -> {
                            assertEquals(0x96, room);
                            assertTrue(h.d().dialogController().visibleText().contains("I've got what"));
                        }
                        case 401, 410, 421 -> assertEquals(0x91, room);
                        case 408 -> assertEquals(0x90, room);
                        case 420 -> assertEquals(0x8E, room);
                        case 425 -> assertEquals(0x92, room);
                        case 427 -> assertTrue(h.showsDialog(0x112), () -> h.lastComparison);
                        case 445, 461, 466 -> {
                            assertEquals(0x92, room);
                            var boss = h.entity(0x5F);
                            assertNotNull(boss);
                            assertEquals(
                                    command == 445 ? 190 : 125,
                                    h.d().roomSession().entityState().entityHealth(boss.slot()));
                        }
                        case 470 -> {
                            assertEquals(0x92, room);
                            assertNull(h.entity(0x5F));
                            assertEquals(12, player.vitals().health());
                        }
                        case 474 -> assertEquals(0x91, room);
                        case 482 -> assertEquals(0x96, room);
                        case 498 -> assertEquals(0xA7, room);
                        case 506 -> assertEquals(0xA6, room);
                        case 522 -> assertEquals(0x89, room);
                        case 523 -> assertEquals(8, player.vitals().health());
                        case 534 -> {
                            assertEquals(0x8A, room);
                            assertEquals(4, player.vitals().health());
                        }
                        case 538 -> {
                            assertEquals(0xA1, room);
                            assertEquals(40, player.vitals().health());
                        }
                        case 637 -> assertEquals(0x88, room);
                        case 643 -> assertEquals(0x87, room);
                        case 695, 705, 710, 716, 721 -> {
                            assertEquals(0x84, room);
                            var boss = h.entity(0x5F);
                            assertNotNull(boss);
                            int expectedHealth =
                                    switch (command) {
                                        case 695 -> 255;
                                        case 705 -> 254;
                                        case 710 -> 190;
                                        case 716 -> 189;
                                        default -> 125;
                                    };
                            assertEquals(
                                    expectedHealth,
                                    h.d().roomSession().entityState().entityHealth(boss.slot()));
                        }
                        case 698 -> assertEquals(0x112, h.d().dialogController().romDialogId());
                        case 722 -> assertEquals(0x113, h.d().dialogController().romDialogId());
                        case 726 -> {
                            assertEquals(0x84, room);
                            assertNull(h.entity(0x5F));
                            assertEquals(8, player.vitals().health());
                            assertPriorVictories(dungeon.indoorARoomStatusSnapshot());
                        }
                        case 740 -> {
                            assertEquals(0x88, room);
                            assertEquals(0, player.vitals().health());
                        }
                        case 743 -> {
                            assertEquals(0xA1, room);
                            assertEquals(40, player.vitals().health());
                            assertPriorVictories(dungeon.indoorARoomStatusSnapshot());
                        }
                        case 815 -> assertEquals(0x9E, room);
                        case 822 -> assertEquals(0xA9, room);
                        case 837 -> assertEquals(0xA8, room);
                        case 847, 864 -> assertEquals(0x81, room);
                        case 865 -> assertEquals(0x80, room);
                        case 866, 884, 890, 891, 899, 900 -> {
                            assertEquals(0x80, room);
                            var boss = h.entity(0x5F);
                            assertNotNull(boss);
                            int expectedHealth =
                                    switch (command) {
                                        case 866 -> 192;
                                        case 884 -> 191;
                                        case 890 -> 127;
                                        case 891 -> 126;
                                        case 899 -> 62;
                                        default -> 61;
                                    };
                            assertEquals(
                                    expectedHealth,
                                    h.d().roomSession().entityState().entityHealth(boss.slot()));
                        }
                        case 875 -> assertEquals(0x114, h.d().dialogController().romDialogId());
                        case 906 -> {
                            var boss = h.entity(0x5F);
                            assertNotNull(boss);
                            assertEquals(EntityStatus.DYING, boss.status());
                            assertFalse(player.inventory().owns(InventoryItem.HOOKSHOT.romValue()));
                        }
                        case 910 -> {
                            assertEquals(0x04, h.d().headlessState().map());
                            assertEquals(0x80, room);
                            assertNull(h.entity(0x5F));
                            assertEquals(4, player.vitals().health());
                            assertEquals(0x93, h.d().dialogController().romDialogId());
                            assertTrue(player.inventory().owns(InventoryItem.HOOKSHOT.romValue()));
                        }
                        case 931 -> {
                            assertEquals(0xA1, room);
                            assertEquals(40, player.vitals().health());
                            assertTrue(player.inventory().owns(InventoryItem.HOOKSHOT.romValue()));
                        }
                        case 1075 -> {
                            assertEquals(0x96, room);
                            assertEquals(12, player.vitals().health());
                        }
                        case 1095 -> {
                            assertEquals(0x90, room);
                            assertEquals(12, player.vitals().health());
                        }
                        case 1105 -> assertEquals(0x8D, room);
                        case 1124 -> {
                            var dive = h.d().headlessState();
                            assertEquals(0xA3, room);
                            assertEquals(89, dive.x());
                            assertEquals(16, dive.y());
                            assertEquals(8, dive.health());
                            assertEquals(0, dive.nightmareKey());
                            assertEquals(
                                    InventoryItem.HOOKSHOT.romValue(),
                                    player.inventory().itemA());
                        }
                        case 1127 -> {
                            assertEquals(0xA2, room);
                            assertEquals(8, player.vitals().health());
                        }
                        case 1130 -> {
                            var landing = h.d().headlessState();
                            assertEquals(0x86, room);
                            assertEquals(136, landing.x());
                            assertEquals(26, landing.y());
                            assertEquals(0, landing.nightmareKey());
                        }
                        case 1134 -> {
                            var objects = h.d().roomSession()
                                    .rooms()
                                    .requireActiveRoom()
                                    .roomObjectsArea();
                            for (int location = 0x27; location <= 0x67; location += 0x10) {
                                assertEquals(0x9D, objects[RoomConstants.ROOM_OBJECTS_BASE + location]);
                            }
                        }
                        case 1141 -> {
                            var state = h.d().headlessState();
                            assertEquals(0x86, room);
                            assertEquals(8, state.health());
                            assertEquals(1, state.nightmareKey());
                            assertEquals(0xA9, h.d().dialogController().romDialogId());
                            var objects = h.d().roomSession()
                                    .rooms()
                                    .requireActiveRoom()
                                    .roomObjectsArea();
                            assertEquals(0xA1, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x22]);
                        }
                        case 1180 -> {
                            assertEquals(0xA1, room);
                            assertEquals(40, player.vitals().health());
                            assertEquals(1, h.d().headlessState().nightmareKey());
                            assertPriorVictories(dungeon.indoorARoomStatusSnapshot());
                        }
                        case 1309 -> assertEquals(0xA7, room);
                        case 1316 -> assertEquals(0xA6, room);
                        case 1354 -> {
                            var state = h.d().headlessState();
                            assertEquals(0x89, room);
                            assertEquals(24, state.x());
                            assertEquals(32, state.y());
                        }
                        case 1366 -> {
                            var state = h.d().headlessState();
                            assertEquals(0x8A, room);
                            assertEquals(10, state.x());
                            assertEquals(103, state.y());
                            assertEquals(8, state.health());
                            assertEquals(
                                    0x0C,
                                    h.d().roomSession()
                                            .rooms()
                                            .requireActiveRoom()
                                            .shutterDoorMask());
                        }
                        case 1372 -> {
                            assertEquals(0x8A, room);
                            var entities = h.d().roomSession()
                                    .rooms()
                                    .requireActiveRoom()
                                    .entities();
                            assertEquals(
                                    1,
                                    entities.loadedEntities().stream()
                                            .filter(e -> e.type() == 0x9C && e.status() == EntityStatus.DYING)
                                            .count());
                        }
                        case 1380 -> {
                            assertEquals(0x8A, room);
                            assertNull(h.entity(0x9C));
                            assertNotNull(h.entity(0x15));
                            assertEquals(
                                    0,
                                    h.d().roomSession()
                                            .rooms()
                                            .requireActiveRoom()
                                            .shutterDoorMask());
                        }
                        case 1383 -> {
                            var state = h.d().headlessState();
                            assertEquals(0x8B, room);
                            assertEquals(10, state.x());
                            assertEquals(103, state.y());
                            assertEquals(4, state.health());
                        }
                        case 1387 -> {
                            assertEquals(0x8C, room);
                            assertEquals(103, h.d().headlessState().y());
                        }
                        case 1392 -> assertEquals(0xA4, room);
                        case 1393 -> {
                            assertEquals(0x8C, room);
                            assertEquals(120, h.d().headlessState().x());
                            assertEquals(96, h.d().headlessState().y());
                        }
                        default -> {}
                    }
                    if (end != RouteEnd.KEYHOLE && command == 1180) break;
                }
            }
            if (end != RouteEnd.KEYHOLE) {
                replayWesternBranch(h, end);
                return;
            }
            var state = h.d().headlessState();
            assertEquals(0x04, state.map());
            assertEquals(0x8C, state.room());
            assertEquals(90, state.y());
            assertEquals(0, state.smallKeys());
            assertEquals(0x8C, h.d().dialogController().romDialogId());
            var objects = h.d().roomSession().rooms().requireActiveRoom().roomObjectsArea();
            assertEquals(0xDE, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x48]);
            assertEquals(4, state.health());
            assertEquals(1, state.nightmareKey());
            assertEquals(InventoryItem.HOOKSHOT.romValue(), player.inventory().itemA());
            var status = dungeon.indoorARoomStatusSnapshot();
            assertPriorVictories(status);
            assertEquals(0x10, status[0x80] & 0x10);
        }
    }

    private static void replayWesternBranch(TradeSequenceHarness h, RouteEnd end) throws Exception {
        var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/small-key-97-route.txt");
        assertNotNull(route);
        try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
            int command = 0;
            for (String line; (line = reader.readLine()) != null; ) {
                play(h, line);
                switch (++command) {
                    case 127 -> {
                        var state = h.d().headlessState();
                        assertEquals(0x97, state.room());
                        assertEquals(56, state.x());
                        assertEquals(58, state.y());
                        assertEquals(1, state.smallKeys());
                        assertEquals(0xAA, h.d().dialogController().romDialogId());
                        var objects =
                                h.d().roomSession().rooms().requireActiveRoom().roomObjectsArea();
                        assertEquals(0xA1, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x23]);
                    }
                    case 146 -> {
                        var state = h.d().headlessState();
                        assertEquals(0xA1, state.room());
                        assertEquals(40, state.health());
                        assertEquals(1, state.smallKeys());
                    }
                    case 309 -> {
                        var state = h.d().headlessState();
                        assertEquals(0x8C, state.room());
                        assertEquals(1, state.smallKeys());
                        var objects =
                                h.d().roomSession().rooms().requireActiveRoom().roomObjectsArea();
                        assertEquals(0xDE, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x48]);
                    }
                    case 310 -> {
                        var state = h.d().headlessState();
                        assertEquals(0x8C, state.room());
                        assertEquals(135, state.x());
                        assertEquals(78, state.y());
                        assertEquals(0, state.smallKeys());
                        var objects =
                                h.d().roomSession().rooms().requireActiveRoom().roomObjectsArea();
                        assertEquals(0x0D, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x48]);
                    }
                    case 318 -> {
                        var state = h.d().headlessState();
                        assertEquals(0x8B, state.room());
                        assertEquals(138, state.x());
                        assertEquals(32, state.y());
                    }
                    default -> {}
                }
            }
        }
        var state = h.d().headlessState();
        assertEquals(0x04, state.map());
        assertEquals(0x85, state.room());
        assertEquals(80, state.x());
        assertEquals(113, state.y());
        assertEquals(8, state.health());
        assertEquals(0, state.smallKeys());
        assertEquals(0xB3, h.d().dialogController().romDialogId());
        assertNotNull(h.entity(0x5D));
        assertEquals(1, state.nightmareKey());
        assertEquals(
                InventoryItem.HOOKSHOT.romValue(),
                h.d().playerState().inventory().itemA());
        var status = h.d().roomSession().dungeon().indoorARoomStatusSnapshot();
        assertPriorVictories(status);
        assertEquals(0x10, status[0x80] & 0x10);
        assertEquals(0x04, status[0x8B] & 0x04);
        var fight = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/slime-eel-fight-route.txt");
        assertNotNull(fight);
        try (var reader = new BufferedReader(new InputStreamReader(fight, StandardCharsets.UTF_8))) {
            int command = 0;
            for (String line; (line = reader.readLine()) != null; ) {
                play(h, line);
                switch (++command) {
                    case 65, 83 -> assertSlimeEelMouth(h, 100, 255);
                    case 68, 86 -> assertSlimeEelMouth(h, 102, 254);
                    case 70, 88 -> assertSlimeEelMouth(h, 103, 253);
                    case 72 -> assertSlimeEelMouth(h, 109, 252);
                    case 90 -> {
                        assertSlimeEelMouth(h, 109, 252);
                        assertEquals(8, h.d().headlessState().health());
                        if (end == RouteEnd.TAIL_CONTACT) {
                            assertTailContactRecoil(h);
                            return;
                        }
                    }
                    case 99 -> assertSlimeEelMouth(h, 105, 255);
                    case 102 -> assertSlimeEelMouth(h, 107, 254);
                    case 104 -> {
                        assertSlimeEelMouth(h, 107, 253);
                        assertEquals(0xB5, h.d().dialogController().romDialogId());
                    }
                    case 113 -> {
                        assertEquals(9, h.d().playerState().vitals().maxHearts());
                        assertEquals(72, h.d().headlessState().health());
                        assertEquals(
                                0,
                                h.d().roomSession().rooms().requireActiveRoom().shutterDoorMask());
                        assertEquals(0x20, h.d().roomSession().dungeon().indoorARoomStatusSnapshot()[0x85] & 0x20);
                    }
                    case 117 -> {
                        assertEquals(0x82, h.d().headlessState().room());
                        assertEquals(0, h.d().roomSession().dungeon().view().progressFlag(4) & 2);
                    }
                    default -> {}
                }
            }
            assertEquals(119, command);
        }
        assertEquals(0x82, h.d().headlessState().room());
        assertEquals(0x104, h.d().dialogController().romDialogId());
        assertEquals(2, h.d().roomSession().dungeon().view().progressFlag(4) & 2);
        replaySouthernFaceShrine(h, end);
    }

    private static void replaySouthernFaceShrine(TradeSequenceHarness h, RouteEnd end) throws Exception {
        var player = h.d().playerState();
        assertFalse(player.inventory().owns(InventoryItem.BOW.romValue()));
        assertEquals(0, player.progression().faceKeyCount());
        assertEquals(1, player.equipmentLevels().powerBraceletLevel());

        var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/southern-face-shrine-route.txt");
        assertNotNull(route);
        try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
            int command = 0;
            for (String line; (line = reader.readLine()) != null; ) {
                play(h, line);
                switch (++command) {
                    case 4 -> assertEquals(0x154, h.d().dialogController().romDialogId());
                    case 8 -> assertRoutePosition(h, 0, 0xD9, 88, 64);
                    case 14 -> assertRoutePosition(h, 0x11, 0xC1, 80, 20);
                    case 18 -> assertRoutePosition(h, 0x11, 0xC0, 149, 95);
                    case 23 -> assertRoutePosition(h, 0, 0xD9, 40, 96);
                    case 67 -> assertRoutePosition(h, 0, 0x8E, 28, 90);
                    case 101 -> {
                        assertRoutePosition(h, 0, 0x9E, 117, 16);
                        assertEquals(
                                InventoryItem.POWER_BRACELET.romValue(),
                                player.inventory().itemA());
                    }
                    case 149 -> assertRoutePosition(h, 0, 0xBC, 116, 32);
                    case 165 -> assertRoutePosition(h, 0, 0xAC, 88, 63);
                    default -> {}
                }
            }
            assertEquals(166, command);
        }
        assertRoutePosition(h, 0x16, 0x8F, 80, 124);
        assertFalse(h.d().headlessState().loading());
        assertTrue(h.d().headlessState().health() > 0);
        assertEquals(2, h.d().roomSession().dungeon().view().progressFlag(4) & 2);
        assertTrue(player.progression().hasFlippers());
        assertTrue(player.inventory().owns(InventoryItem.HOOKSHOT.romValue()));
        assertEquals(InventoryItem.SWORD.romValue(), player.inventory().itemB());
        assertFalse(player.inventory().owns(InventoryItem.BOW.romValue()));
        assertEquals(0, player.progression().faceKeyCount());
        assertFalse(player.progression().hasMedicine());

        for (String command : List.of("start 1", "- 75", "left 1", "up 1", "a 1", "start 1", "- 60")) {
            play(h, command);
        }
        assertEquals(InventoryItem.PEGASUS_BOOTS.romValue(), player.inventory().itemA());
        assertEquals(InventoryItem.SWORD.romValue(), player.inventory().itemB());

        play(h, "up 255");
        assertRoutePosition(h, 0x16, 0x7F, 80, 78);
        assertKnightHealth(h, 12);

        play(h, "right 40");
        play(h, "a+left 32");
        play(h, "- 1");
        assertRoutePosition(h, 0x16, 0x7F, 85, 78);
        assertKnightHealth(h, 10);
        assertEquals(8, h.d().headlessState().health());
        assertEquals(0, player.progression().faceKeyCount());
        // The swapped ROM dash inputs land a second hit. The following approach
        // exhausts the health left from Catfish's Maw, so use the default Continue.
        playSecondKnightDash(h);
        play(h, "a+left 20");
        play(h, "- 1");
        play(h, "a 12");
        play(h, "a+up 68");
        assertEquals(0, h.d().headlessState().health());
        play(h, "- 360");
        play(h, "a 1");
        play(h, "- 110");
        assertRoutePosition(h, 0x16, 0x8F, 80, 124);
        assertEquals(40, h.d().headlessState().health());
        assertEquals(0, player.progression().faceKeyCount());

        play(h, "up 255");
        assertKnightHealth(h, 12);
        play(h, "right 40");
        play(h, "a+left 32");
        play(h, "- 1");
        assertKnightHealth(h, 10);
        playSecondKnightDash(h);

        var finish = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/armos-knight-finish.txt");
        assertNotNull(finish);
        try (var reader = new BufferedReader(new InputStreamReader(finish, StandardCharsets.UTF_8))) {
            int frame = 0;
            for (String line; (line = reader.readLine()) != null; ) {
                play(h, line);
                frame += Integer.parseInt(line.split(" ", 2)[1]);
                switch (frame) {
                    case 80 -> assertKnightHealth(h, 6);
                    case 376 -> assertKnightHealth(h, 4);
                    case 572 -> assertKnightHealth(h, 2);
                    case 788 -> assertKnightHealth(h, 0);
                    default -> {}
                }
            }
            assertEquals(1285, frame);
        }
        assertRoutePosition(h, 0x16, 0x7F, 116, 26);
        assertNull(h.entity(0x88));
        assertEquals(1, player.progression().faceKeyCount());
        assertEquals(0xA4, h.d().dialogController().romDialogId());
        assertEquals(4, h.d().headlessState().health());
        assertFalse(player.inventory().owns(InventoryItem.BOW.romValue()));
        assertTrue(player.inventory().owns(InventoryItem.HOOKSHOT.romValue()));
        assertEquals(2, h.d().roomSession().dungeon().view().progressFlag(4) & 2);

        var ruinsExit = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/face-key-ruins-exit.txt");
        assertNotNull(ruinsExit);
        try (var reader = new BufferedReader(new InputStreamReader(ruinsExit, StandardCharsets.UTF_8))) {
            int command = 0;
            for (String line; (line = reader.readLine()) != null; ) {
                play(h, line);
                switch (++command) {
                    case 9 -> assertRoutePosition(h, 0, 0xAC, 88, 64);
                    case 33 -> {
                        assertRoutePosition(h, 0, 0xAC, 88, 64);
                        assertEquals(40, h.d().headlessState().health());
                        assertEquals(1, player.progression().faceKeyCount());
                    }
                    case 192 -> assertRoutePosition(h, 0, 0xBF, 10, 112);
                    default -> {}
                }
            }
            assertEquals(195, command);
        }
        assertRoutePosition(h, 0, 0xBF, 18, 73);
        assertEquals(4, h.d().headlessState().health());
        assertEquals(1, player.progression().faceKeyCount());
        assertTrue(player.progression().hasFlippers());
        assertTrue(player.inventory().owns(InventoryItem.HOOKSHOT.romValue()));
        assertFalse(player.inventory().owns(InventoryItem.BOW.romValue()));
        assertEquals(InventoryItem.PEGASUS_BOOTS.romValue(), player.inventory().itemA());
        assertEquals(InventoryItem.SWORD.romValue(), player.inventory().itemB());
        assertEquals(2, h.d().roomSession().dungeon().view().progressFlag(4) & 2);
        replayFaceKeyToFaceShrine(h, end);
    }

    private static void replayFaceKeyToFaceShrine(TradeSequenceHarness h, RouteEnd end) throws Exception {
        var shore = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/face-key-eastern-shore.txt");
        assertNotNull(shore);
        try (var reader = new BufferedReader(new InputStreamReader(shore, StandardCharsets.UTF_8))) {
            // Branch on entry to $9E, before the original northward dash.
            for (int command = 1; command <= 12; command++) {
                String line = reader.readLine();
                assertNotNull(line);
                play(h, line);
                switch (command) {
                    case 4 -> assertRoutePosition(h, 0, 0xAF, 21, 106);
                    case 10 -> assertRoutePosition(h, 0, 0x9F, 56, 122);
                    case 12 -> assertRoutePosition(h, 0, 0x9E, 149, 110);
                    default -> {}
                }
            }
        }
        assertEquals(4, h.d().headlessState().health());
        var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/face-key-to-face-shrine.txt");
        assertNotNull(route);
        var player = h.d().playerState();
        var dungeon = h.d().roomSession().dungeon();
        try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
            int command = 0;
            for (String line; (line = reader.readLine()) != null; ) {
                play(h, line);
                switch (++command) {
                    case 16 -> assertEquals(12, h.d().headlessState().health());
                    case 58 -> assertRoutePosition(h, 0, 0x8E, 120, 112);
                    case 85 -> assertRoutePosition(h, 0, 0x8D, 90, 95);
                    case 90 -> {
                        assertRoutePosition(h, 0, 0x9D, 122, 80);
                        assertEquals(52, h.d().headlessState().health());
                        assertEquals(1, player.progression().faceKeyCount());
                    }
                    case 123 -> assertRoutePosition(h, 0x1F, 0xF1, 136, 96);
                    case 155 -> {
                        assertRoutePosition(h, 0x1F, 0xF1, 136, 96);
                        assertEquals(40, h.d().headlessState().health());
                    }
                    case 170 -> assertRoutePosition(h, 0x1F, 0xF0, 40, 79);
                    case 174 -> assertRoutePosition(h, 0, 0x9C, 88, 16);
                    case 180 -> {
                        assertRoutePosition(h, 0, 0x8C, 120, 58);
                        assertEquals(0x10, dungeon.overworldRoomStatusSnapshot()[0x8C] & 0x10);
                    }
                    default -> {}
                }
            }
            assertEquals(186, command);
        }
        assertRoutePosition(h, 5, 0xD4, 80, 124);
        assertFalse(h.d().headlessState().loading());
        assertEquals(40, h.d().headlessState().health());
        assertEquals(1, player.progression().faceKeyCount());
        assertTrue(player.progression().hasFlippers());
        assertEquals(InventoryItem.HOOKSHOT.romValue(), player.inventory().itemA());
        assertEquals(InventoryItem.SWORD.romValue(), player.inventory().itemB());
        assertTrue(player.inventory().owns(InventoryItem.PEGASUS_BOOTS.romValue()));
        assertTrue(player.inventory().owns(InventoryItem.POWER_BRACELET.romValue()));
        assertFalse(player.inventory().owns(InventoryItem.BOW.romValue()));
        assertEquals(2, dungeon.view().progressFlag(4) & 2);
        assertPriorVictories(dungeon.indoorARoomStatusSnapshot());
        replayFaceShrineBracelet(h, end);
    }

    private static void replayFaceShrineBracelet(TradeSequenceHarness h, RouteEnd end) throws Exception {
        var player = h.d().playerState();
        assertEquals(1, player.equipmentLevels().powerBraceletLevel());
        assertEquals(2, player.ammunition().bombCount());
        assertEquals(8, player.wallet().rupees());
        var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/face-shrine-bracelet.txt");
        assertNotNull(route);
        int chestLocation = RoomConstants.ROOM_OBJECTS_BASE + 0x11;
        var session = h.d().roomSession();
        try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
            int command = 0;
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                play(h, line);
                switch (++command) {
                    case 41 -> {
                        assertRoutePosition(h, 5, 0xD3, 127, 66);
                        assertEquals(1, player.ammunition().bombCount());
                    }
                    case 54 -> assertEquals(58, player.wallet().rupees());
                    case 111 -> {
                        assertRoutePosition(h, 5, 0xC1, 90, 58);
                        assertEquals(2, player.ammunition().bombCount());
                    }
                    case 211 -> {
                        assertRoutePosition(h, 5, 0xB3, 136, 58);
                        assertEquals(11, player.ammunition().bombCount());
                    }
                    case 259 -> assertEquals(0, h.d().headlessState().health());
                    case 262 -> {
                        assertRoutePosition(h, 5, 0xD4, 80, 124);
                        assertEquals(40, h.d().headlessState().health());
                        assertEquals(11, player.ammunition().bombCount());
                    }
                    case 395 -> assertRoutePosition(h, 5, 0xD9, 136, 16);
                    case 412 -> assertRoutePosition(h, 5, 0xD2, 56, 78);
                    case 452 -> {
                        assertRoutePosition(h, 5, 0xCE, 74, 74);
                        assertEquals(0xA0, session.rooms().requireActiveRoom().roomObjectsArea()[chestLocation]);
                        assertEquals(1, player.equipmentLevels().powerBraceletLevel());
                        assertEquals(6, player.ammunition().bombCount());
                    }
                    default -> {}
                }
            }
            assertEquals(458, command);
        }
        assertRoutePosition(h, 5, 0xCE, 24, 42);
        assertEquals(0xA1, session.rooms().requireActiveRoom().roomObjectsArea()[chestLocation]);
        assertEquals(0x10, session.dungeon().indoorARoomStatusSnapshot()[0xCE] & 0x10);
        assertEquals(2, player.equipmentLevels().powerBraceletLevel());
        assertEquals(6, player.ammunition().bombCount());
        assertEquals(8, h.d().headlessState().health());
        assertPriorVictories(session.dungeon().indoorARoomStatusSnapshot());
        replayFaceShrineEastWing(h, end);
    }

    private static void replayFaceShrineEastWing(TradeSequenceHarness h, RouteEnd end) throws Exception {
        var player = h.d().playerState();
        var session = h.d().roomSession();
        var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/face-shrine-east.txt");
        assertNotNull(route);
        try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                var fields = line.split(" ", 3);
                play(h, fields[0] + " " + fields[1]);
                if (fields.length == 2) continue;
                switch (fields[2]) {
                    case "fairy" -> {
                        assertRoutePosition(h, 5, 0xCE, 135, 21);
                        assertEquals(56, player.vitals().health());
                        assertEquals(6, player.ammunition().bombCount());
                    }
                    case "c8" -> {
                        assertRoutePosition(h, 5, 0xC8, 80, 111);
                        if (end == RouteEnd.MAMU_FUNDS
                                || end == RouteEnd.MAMU_FUNDS_EARNED
                                || end == RouteEnd.MAZE_SIGNS
                                || end == RouteEnd.MAMU_LESSON
                                || end == RouteEnd.BIRD_KEY
                                || end == RouteEnd.EAGLES_TOWER
                                || end == RouteEnd.MIRROR_SHIELD
                                || end == RouteEnd.TOWER_PILLARS
                                || end == RouteEnd.TOWER_NIGHTMARE_KEY
                                || end == RouteEnd.TOWER_ORGAN_EXIT
                                || end == RouteEnd.TURTLE_ROCK_ENTRANCE) {
                            replayMamuFunds(h);
                            replayMamuFundsExit(h);
                            replayMamuFundsD5(h, end);
                            return;
                        }
                        if (end == RouteEnd.CORAL_TRIANGLE || end == RouteEnd.ROOSTER_GRAVE) {
                            replayFaceShrineKey(h);
                            if (end == RouteEnd.ROOSTER_GRAVE) replayRoosterGrave(h);
                            return;
                        }
                    }
                    case "c9" -> assertRoutePosition(h, 5, 0xC9, 23, 32);
                    case "dash-jump" -> {
                        assertRoutePosition(h, 5, 0xCF, 136, 93);
                        assertEquals(
                                InventoryItem.PEGASUS_BOOTS.romValue(),
                                player.inventory().itemA());
                        assertEquals(
                                InventoryItem.ROCS_FEATHER.romValue(),
                                player.inventory().itemB());
                    }
                    case "tiles" -> {
                        assertEquals(0xD6, h.d().headlessState().room());
                        assertNull(h.entity(0x9A));
                    }
                    case "d1" -> {
                        assertRoutePosition(h, 5, 0xD1, 53, 79);
                        assertEquals(6, player.ammunition().bombCount());
                    }
                    case "three-wizrobes" -> {
                        assertEquals(
                                1,
                                session.rooms().requireActiveRoom().entities().loadedEntities().stream()
                                        .filter(entity -> entity.type() == 0x21)
                                        .count());
                        assertEquals(4, player.ammunition().bombCount());
                    }
                    case "d1-clear" -> {
                        assertEquals(0xD1, h.d().headlessState().room());
                        assertNull(h.entity(0x21));
                        assertEquals(2, player.ammunition().bombCount());
                    }
                    case "cd" -> assertRoutePosition(h, 5, 0xCD, 127, 68);
                    case "c6" -> assertRoutePosition(h, 5, 0xC6, 46, 100);
                    case "be-key" -> {
                        assertRoutePosition(h, 5, 0xBE, 108, 42);
                        assertEquals(1, h.d().headlessState().smallKeys());
                    }
                    case "continue" -> {
                        assertRoutePosition(h, 5, 0xD4, 80, 124);
                        assertEquals(40, player.vitals().health());
                        assertEquals(2, player.ammunition().bombCount());
                        assertEquals(1, h.d().headlessState().smallKeys());
                    }
                    case "cc" -> {
                        assertEquals(0xCC, h.d().headlessState().room());
                        assertEquals(0, h.d().headlessState().smallKeys());
                    }
                    case "cc-heart" -> {
                        assertNull(h.entity(0x2D));
                        assertEquals(31, player.vitals().health());
                    }
                    case "smasher" -> assertSmasherHealth(h, 8);
                    case "first-hit" -> assertSmasherHealth(h, 6);
                    case "second-hit" -> assertSmasherHealth(h, 4);
                    case "third-hit" -> assertSmasherHealth(h, 2);
                    case "fourth-hit" -> assertSmasherHealth(h, 0);
                    case "smasher-fairy" -> {
                        assertNull(h.entity(0x92));
                        assertEquals(60, player.vitals().health());
                    }
                    case "bd" -> assertRoutePosition(h, 5, 0xBD, 80, 85);
                    case "bomb-refill" -> {
                        assertEquals(11, player.ammunition().bombCount());
                        assertEquals(2, player.equipmentLevels().powerBraceletLevel());
                        assertPriorVictories(session.dungeon().indoorARoomStatusSnapshot());
                    }
                    case "db" -> assertRoutePosition(h, 5, 0xDB, 136, 16);
                    case "da" -> assertRoutePosition(h, 5, 0xDA, 148, 48);
                    case "c3" -> assertRoutePosition(h, 5, 0xC3, 24, 32);
                    case "tile-key" -> {
                        assertEquals(0xC3, h.d().headlessState().room());
                        assertEquals(
                                InventoryItem.SHIELD.romValue(),
                                player.inventory().itemB());
                        assertNotNull(h.entity(0x30));
                    }
                    case "c3-key" -> {
                        assertEquals(0xC3, h.d().headlessState().room());
                        assertEquals(1, h.d().headlessState().smallKeys());
                    }
                    case "c3-block" -> {
                        assertEquals(0xC3, h.d().headlessState().room());
                        assertEquals(0, h.d().headlessState().smallKeys());
                        assertEquals(
                                0x0D,
                                session.rooms()
                                        .requireActiveRoom()
                                        .roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x18]);
                    }
                    case "ba" -> assertRoutePosition(h, 5, 0xBA, 141, 64);
                    case "horse-shutters" -> {
                        assertEquals(0xBA, h.d().headlessState().room());
                        var objects = session.rooms().requireActiveRoom().roomObjectsArea();
                        assertEquals(0x09, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x30]);
                        assertEquals(0x0B, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x39]);
                    }
                    case "b9" -> {
                        assertRoutePosition(h, 5, 0xB9, 149, 63);
                        assertEquals(20, player.vitals().health());
                        assertEquals(11, player.ammunition().bombCount());
                        assertEquals(0, h.d().headlessState().smallKeys());
                    }
                    default -> throw new IllegalArgumentException("Unknown Face Shrine checkpoint: " + fields[2]);
                }
            }
        }
    }

    private static void replayFaceShrineKey(TradeSequenceHarness h) throws Exception {
        replayFaceShrineBranch(h, "face-shrine-key.txt");
        replayFaceShrineBranch(h, "face-shrine-nightmare-door.txt");
        replayFacade(h);
    }

    private static void replayFacade(TradeSequenceHarness h) throws Exception {
        var player = h.d().playerState();
        var session = h.d().roomSession();
        var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/face-shrine-facade.txt");
        assertNotNull(route);
        try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                var fields = line.split(" ", 3);
                play(h, fields[0] + " " + fields[1]);
                if (fields.length == 2) continue;
                switch (fields[2]) {
                    case "arena-ready" -> assertFacadeHit(h, 0);
                    case "facade-hit-1" -> assertFacadeHit(h, 1);
                    case "facade-hit-2" -> assertFacadeHit(h, 2);
                    case "facade-hit-3" -> assertFacadeHit(h, 3);
                    case "facade-hit-4" -> assertFacadeHit(h, 4);
                    case "facade-hit-5" -> assertFacadeHit(h, 5);
                    case "facade-heart-drop" -> {
                        assertEquals(0xBC, h.d().headlessState().room());
                        assertNull(h.entity(EntityRomConstants.ENTITY_FACADE));
                        assertEquals(9, player.vitals().maxHearts());
                        var heart = h.entity(EntityRomConstants.ENTITY_HEART_CONTAINER);
                        assertNotNull(heart);
                        assertEquals(80, heart.x());
                        assertEquals(72, heart.y());
                    }
                    case "facade-heart-collected" -> {
                        assertEquals(0xBC, h.d().headlessState().room());
                        assertNull(h.entity(EntityRomConstants.ENTITY_HEART_CONTAINER));
                        assertEquals(10, player.vitals().maxHearts());
                        assertEquals(0xA0, session.dungeon().indoorARoomStatusSnapshot()[0xBC] & 0xA0);
                    }
                    case "b5-entered" -> {
                        assertEquals(0xB5, h.d().headlessState().room());
                        assertEquals(0, session.dungeon().view().progressFlag(5) & 0x02);
                    }
                    case "coral-triangle" -> {
                        assertEquals(0xB5, h.d().headlessState().room());
                        assertEquals(0x90, session.dungeon().indoorARoomStatusSnapshot()[0xB5] & 0x90);
                        assertEquals(0x02, session.dungeon().view().progressFlag(5) & 0x02);
                        assertEquals(0x105, h.d().dialogController().romDialogId());
                        assertEquals(10, player.ammunition().bombCount());
                        assertEquals(2, player.equipmentLevels().powerBraceletLevel());
                        assertTrue(player.inventory().owns(InventoryItem.HOOKSHOT.romValue()));
                    }
                    default -> throw new IllegalArgumentException("Unknown Facade checkpoint: " + fields[2]);
                }
            }
        }
    }

    private static void replayRoosterGrave(TradeSequenceHarness h) throws Exception {
        var player = h.d().playerState();
        var session = h.d().roomSession();
        assertEquals(2, player.progression().ocarinaSongFlags());
        assertEquals(1, player.progression().selectedSongIndex());
        assertEquals(InventoryItem.BOMBS.romValue(), player.inventory().itemA());
        assertEquals(InventoryItem.ROCS_FEATHER.romValue(), player.inventory().itemB());
        assertTrue(player.inventory().owns(InventoryItem.OCARINA.romValue()));
        assertEquals(0, session.dungeon().overworldRoomStatusSnapshot()[0x92] & 0x20);

        var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/rooster-grave.txt");
        assertNotNull(route);
        try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                var fields = line.split(" ", 3);
                play(h, fields[0] + " " + fields[1]);
                if (fields.length == 2) continue;
                switch (fields[2]) {
                    case "instrument-exit" -> assertRoutePosition(h, 0, 0x8C, 56, 64);
                    case "manbos-pond", "pond-return" -> assertRoutePosition(h, 0, 0x45, 56, 96);
                    case "mabe" -> {
                        assertRoutePosition(h, 0, 0x92, 20, 128);
                        assertEquals(
                                InventoryItem.POWER_BRACELET.romValue(),
                                player.inventory().itemA());
                        assertEquals(2, player.equipmentLevels().powerBraceletLevel());
                        assertEquals(0, session.dungeon().overworldRoomStatusSnapshot()[0x92] & 0x20);
                    }
                    case "grave-stairs" -> {
                        assertRoutePosition(h, 0x1F, 0xF4, 88, 37);
                        assertEquals(0x20, session.dungeon().overworldRoomStatusSnapshot()[0x92] & 0x20);
                    }
                    default -> throw new IllegalArgumentException("Unknown rooster grave checkpoint: " + fields[2]);
                }
            }
        }
        assertRoutePosition(h, 0x1F, 0xE4, 88, 85);
        assertEquals(60, player.wallet().rupees());
        var skeleton = h.entity(0xDC);
        assertNotNull(skeleton);
        assertEquals(80, skeleton.x());
        assertEquals(64, skeleton.y());
        assertFalse(session.story().followerFlags().roosterFollowing());
    }

    private static void replayMamuFunds(TradeSequenceHarness h) throws Exception {
        var player = h.d().playerState();
        var dungeon = h.d().roomSession().dungeon();
        assertEquals(58, player.wallet().rupees());
        assertEquals(0, dungeon.indoorARoomStatusSnapshot()[0xC9] & 0x10);

        var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/mamu-funds.txt");
        assertNotNull(route);
        try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                var fields = line.split(" ", 3);
                play(h, fields[0] + " " + fields[1]);
                if (fields.length == 3) {
                    assertEquals("chest", fields[2]);
                    assertRoutePosition(h, 5, 0xC9, 120, 58);
                    assertEquals(-1, h.d().dialogController().romDialogId());
                }
            }
        }
        assertRoutePosition(h, 5, 0xC8, 80, 111);
        assertEquals(0x10, dungeon.indoorARoomStatusSnapshot()[0xC9] & 0x10);
        assertEquals(158, player.wallet().rupees());
        assertEquals(2, player.progression().ocarinaSongFlags());
    }

    private static void replayMamuFundsExit(TradeSequenceHarness h) throws Exception {
        var player = h.d().playerState();
        var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/mamu-funds-exit.txt");
        assertNotNull(route);
        try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                var fields = line.split(" ", 3);
                play(h, fields[0] + " " + fields[1]);
                if (fields.length == 2) continue;
                switch (fields[2]) {
                    case "entrance" -> assertRoutePosition(h, 5, 0xD4, 80, 124);
                    case "outside" -> assertRoutePosition(h, 0, 0x8C, 56, 101);
                    case "pond" -> assertRoutePosition(h, 0, 0x45, 56, 96);
                    default -> throw new IllegalArgumentException("Unknown funded exit checkpoint: " + fields[2]);
                }
                assertEquals(158, player.wallet().rupees());
                assertEquals(2, player.progression().ocarinaSongFlags());
            }
        }
    }

    private static void replayMamuFundsD5(TradeSequenceHarness h, RouteEnd end) throws Exception {
        var player = h.d().playerState();
        var dungeon = h.d().roomSession().dungeon();
        assertEquals(0, dungeon.indoorARoomStatusSnapshot()[0xA0] & 0x10);

        var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/mamu-funds-d5.txt");
        assertNotNull(route);
        try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                var fields = line.split(" ", 3);
                play(h, fields[0] + " " + fields[1]);
                if (fields.length == 2) continue;
                var state = h.d().headlessState();
                switch (fields[2]) {
                    case "eastern-waterway" -> {
                        assertEquals(0, state.map());
                        assertEquals(0x9B, state.room());
                    }
                    case "dive" -> {
                        assertEquals(0x11, state.map());
                        assertEquals(0xC0, state.room());
                    }
                    case "entrance" -> {
                        assertRoutePosition(h, 4, 0xA1, 80, 124);
                        assertEquals(158, player.wallet().rupees());
                        if (end != RouteEnd.MAMU_FUNDS) {
                            replayMamuUpperChest(h);
                            boolean withOrgan =
                                    end == RouteEnd.TOWER_ORGAN_EXIT || end == RouteEnd.TURTLE_ROCK_ENTRANCE;
                            boolean withNightmareKey = end == RouteEnd.TOWER_NIGHTMARE_KEY || withOrgan;
                            boolean withCollapse = end == RouteEnd.TOWER_PILLARS || withNightmareKey;
                            boolean withMirrorShield = end == RouteEnd.MIRROR_SHIELD || withCollapse;
                            boolean withTower = end == RouteEnd.EAGLES_TOWER || withMirrorShield;
                            boolean withBirdKey = end == RouteEnd.BIRD_KEY || withTower;
                            if (end == RouteEnd.MAZE_SIGNS || end == RouteEnd.MAMU_LESSON || withBirdKey) {
                                boolean withLesson = end != RouteEnd.MAZE_SIGNS;
                                replayFundedMazeApproach(h, withLesson);
                                replayFundedMazeCrossing(h, withLesson);
                                SignpostMamuRouteTest.replayFirstFourSigns(h, "left");
                                assertEquals(358, player.wallet().rupees());
                                assertEquals(2, player.progression().ocarinaSongFlags());
                                assertEquals(1, player.progression().selectedSongIndex());
                                assertRoutePosition(h, 0, 0xD4, 40, 106);
                                if (withLesson) {
                                    SignpostMamuRouteTest.replayRemainingSignsAndLesson(h, true, 58, 3);
                                    replayFundedRevival(h);
                                    if (withBirdKey) replayFundedBirdKey(h);
                                    if (withTower) replayFundedEaglesTowerEntry(h);
                                    if (withMirrorShield) replayFundedMirrorShield(h);
                                    if (withCollapse) replayFundedTowerPillars(h);
                                    if (withNightmareKey) replayFundedTowerNightmareKey(h);
                                    if (withOrgan) replayFundedTowerOrganExit(h);
                                    if (end == RouteEnd.TURTLE_ROCK_ENTRANCE) replayFundedTurtleRockEntrance(h);
                                } else {
                                    assertEquals(8, player.vitals().health());
                                }
                            }
                            return;
                        }
                    }
                    case "barrier" -> assertRoutePosition(h, 4, 0xA0, 120, 74);
                    default -> throw new IllegalArgumentException("Unknown funded D5 checkpoint: " + fields[2]);
                }
                assertEquals(158, player.wallet().rupees());
            }
        }
        assertRoutePosition(h, 4, 0xA0, 120, 74);
        var objects = h.d().roomSession().rooms().requireActiveRoom().roomObjectsArea();
        assertEquals(0xA0, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x17]);
        assertEquals(0xA6, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x37]);
        assertEquals(InventoryItem.HOOKSHOT.romValue(), player.inventory().itemA());
        assertEquals(InventoryItem.ROCS_FEATHER.romValue(), player.inventory().itemB());
        assertEquals(0, dungeon.indoorARoomStatusSnapshot()[0xA0] & 0x10);
        assertEquals(158, player.wallet().rupees());
        assertEquals(2, player.progression().ocarinaSongFlags());
    }

    private static void replayMamuUpperChest(TradeSequenceHarness h) throws Exception {
        var player = h.d().playerState();
        var session = h.d().roomSession();
        var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/mamu-funds-upper-chest.txt");
        assertNotNull(route);
        try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                var fields = line.split(" ", 3);
                play(h, fields[0] + " " + fields[1]);
                if (fields.length == 2) continue;
                switch (fields[2]) {
                    case "lower-door" -> assertRoutePosition(h, 4, 0x9F, 149, 83);
                    case "continue" -> {
                        assertRoutePosition(h, 4, 0xA1, 80, 124);
                        assertEquals(40, player.vitals().health());
                    }
                    case "walkway" -> assertRoutePosition(h, 4, 0x9F, 126, 26);
                    case "upper-seam" -> assertRoutePosition(h, 4, 0xA0, 10, 26);
                    case "hookshot" -> {
                        assertRoutePosition(h, 4, 0xA0, 102, 25);
                        assertEquals(
                                InventoryItem.HOOKSHOT.romValue(),
                                player.inventory().itemA());
                    }
                    case "funds" -> {
                        assertRoutePosition(h, 4, 0xA0, 120, 42);
                        var objects = session.rooms().requireActiveRoom().roomObjectsArea();
                        assertEquals(0xA1, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x17]);
                        assertEquals(-1, h.d().dialogController().romDialogId());
                        assertEquals(358, player.wallet().rupees());
                    }
                    case "mambo-return" -> assertRoutePosition(h, 4, 0xA1, 80, 124);
                    case "outside" -> assertRoutePosition(h, 0, 0xD9, 88, 88);
                    default -> throw new IllegalArgumentException(
                            "Unknown funded upper chest checkpoint: " + fields[2]);
                }
            }
        }
        assertRoutePosition(h, 0, 0xD9, 88, 88);
        assertEquals(0x10, session.dungeon().indoorARoomStatusSnapshot()[0xA0] & 0x10);
        assertEquals(358, player.wallet().rupees());
        assertEquals(2, player.progression().ocarinaSongFlags());
    }

    private static void replayFundedMazeApproach(TradeSequenceHarness h, boolean withLesson) throws Exception {
        var player = h.d().playerState();
        var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/mamu-maze-approach.txt");
        assertNotNull(route);
        try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
            int approachFrame = 0;
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                var fields = line.split(" ", 3);
                play(h, fields[0] + " " + fields[1]);
                approachFrame += Integer.parseInt(fields[1]);
                if (withLesson && approachFrame == 31_740) {
                    assertRoutePosition(h, 0, 0xA0, 108, 15);
                    assertEquals(16, player.vitals().health());
                    replayRecordedControls(h, "mamu-maze-hearts.txt");
                    assertRoutePosition(h, 0, 0xA0, 108, 15);
                    assertEquals(40, player.vitals().health());
                    assertEquals(358, player.wallet().rupees());
                }
                if (withLesson && approachFrame == 39_542) {
                    assertRoutePosition(h, 0, 0xA4, 120, 15);
                    replayRecordedControls(h, "mamu-maze-a4.txt");
                    assertRoutePosition(h, 0, 0xB4, 120, 15);
                    assertEquals(36, player.vitals().health());
                    assertEquals(358, player.wallet().rupees());
                    break;
                }
                if (fields.length == 2) continue;
                switch (fields[2]) {
                    case "dive" -> assertRoutePosition(h, 0x11, 0xC1, 80, 89);
                    case "surface" -> assertRoutePosition(h, 0, 0xD9, 40, 96);
                    case "pond" -> assertRoutePosition(h, 0, 0x45, 56, 96);
                    case "mabe" -> assertRoutePosition(h, 0, 0x92, 20, 128);
                    case "maze" -> assertRoutePosition(h, 0, 0xB4, 120, 15);
                    default -> throw new IllegalArgumentException("Unknown maze checkpoint: " + fields[2]);
                }
                assertEquals(358, player.wallet().rupees());
            }
        }
        assertTrue(player.vitals().health() > 0);
    }

    private static void replayFundedRevival(TradeSequenceHarness h) throws Exception {
        SignpostMamuRouteTest.exitLesson(h);
        var player = h.d().playerState();
        var session = h.d().roomSession();

        equipForRevival(h, InventoryItem.OCARINA, "a", 1, "left", "up");
        h.press("a");
        assertTrue(session.transitions().ocarinaPlaying());
        h.frames(750);
        assertRoutePosition(h, 0, 0x45, 56, 96);
        assertEquals(58, player.wallet().rupees());
        assertEquals(3, player.progression().ocarinaSongFlags());

        // Match the traversal loadout of the recorded pond-to-Mabe leg.
        equipForRevival(h, InventoryItem.ROCS_FEATHER, "b", -1, "right", "down");
        equipForRevival(h, InventoryItem.POWER_BRACELET, "a", -1);
        replayRecordedControls(h, "mamu-pond-to-mabe.txt");
        assertRoutePosition(h, 0, 0x92, 20, 128);
        assertEquals(58, player.wallet().rupees());
        assertEquals(2, player.equipmentLevels().powerBraceletLevel());
        assertEquals(0, session.dungeon().overworldRoomStatusSnapshot()[0x92] & 0x20);
        replayGraveApproach(h);
        assertRoutePosition(h, 0x1F, 0xE4, 88, 83);
        assertEquals(0x20, session.dungeon().overworldRoomStatusSnapshot()[0x92] & 0x20);
        assertNotNull(h.entity(0xDC));
        assertFalse(session.story().followerFlags().roosterFollowing());

        // Keep out of the revival bomb’s blast radius before playing.
        play(h, "down 10");
        h.frames(1);
        play(h, "up 2");
        h.frames(1);
        equipForRevival(h, InventoryItem.OCARINA, "b", 2);
        h.press("b");
        assertTrue(session.transitions().ocarinaPlaying());
        h.frames(1100);
        assertTrue(h.showsDialog(0x16D), () -> h.lastComparison);
        assertFalse(session.story().followerFlags().roosterFollowing());
        h.finishDialog(0);
        h.frames(45);
        assertRevivedRooster(h);
        assertEquals(0x20, session.dungeon().indoorARoomStatusSnapshot()[0xE4] & 0x20);

        play(h, "up 12");
        play(h, "- 1");
        play(h, "a 110");
        assertTrue(h.d().link().actions().isRoosterCarryActive(), () -> h.d().headlessState()
                .toString());
        assertTrue(h.d().headlessState().z() > 0);
        play(h, "- 1");
        h.press("a");
        h.frames(50);
        play(h, "down 222");
        h.frames(70);
        assertRoutePosition(h, 0, 0x92, 88, 82);
        assertFalse(h.d().link().actions().isRoosterCarryActive());
        assertRevivedRooster(h);
    }

    private static void replayFundedBirdKey(TradeSequenceHarness h) throws Exception {
        var player = h.d().playerState();
        var session = h.d().roomSession();
        assertEquals(4, player.vitals().health());
        assertEquals(0, player.progression().birdKeyCount());

        var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/mabe-to-bird-key.txt");
        assertNotNull(route);
        try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                var fields = line.split(" ", 3);
                play(h, fields[0] + " " + fields[1]);
                if (fields.length == 2) continue;
                switch (fields[2]) {
                    case "pond" -> assertRoutePosition(h, 0, 0x45, 56, 96);
                    case "pond-continue" -> {
                        assertRoutePosition(h, 0, 0x45, 56, 96);
                        assertEquals(40, player.vitals().health());
                    }
                    case "tal-tal-entry" -> assertRoutePosition(h, 0x0A, 0xB6, 80, 124);
                    case "crystal-intact", "crystal-cut" -> {
                        assertEquals(0x0A, session.rooms().mapId());
                        assertEquals(0xB7, session.rooms().currentRoomId());
                        int[] objects = session.rooms().requireActiveRoom().roomObjectsArea();
                        int expected = fields[2].equals("crystal-intact") ? 0xDD : 0x0D;
                        assertEquals(expected, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x25]);
                    }
                    case "east-shelf" -> assertRoutePosition(h, 0, 0x18, 136, 18);
                    case "key-cave" -> assertRoutePosition(h, 0x0A, 0x7E, 96, 124);
                    case "north-flight", "west-flight", "key-flight" -> {
                        assertEquals(0x0A, session.rooms().mapId());
                        assertTrue(h.d().link().actions().isRoosterCarryActive(), line);
                        assertTrue(h.d().headlessState().z() > 0, line);
                    }
                    default -> throw new AssertionError("Unknown Bird Key checkpoint: " + line);
                }
                assertTrue(session.story().followerFlags().roosterFollowing(), line);
                assertNotNull(h.entity(EntityRomConstants.ENTITY_ROOSTER), line);
            }
        }

        assertRoutePosition(h, 0x0A, 0x7A, 74, 59);
        assertTrue(h.showsDialog(0x0A5), () -> h.lastComparison);
        assertEquals(1, player.progression().birdKeyCount());
        assertEquals(0x10, session.dungeon().indoorBRoomStatusSnapshot()[0x7A] & 0x10);
        assertEquals(0, session.dungeon().overworldRoomStatusSnapshot()[0x2B] & 0x10);
        assertEquals(58, player.wallet().rupees());
        assertEquals(3, player.progression().ocarinaSongFlags());
        assertTrue(player.vitals().health() > 0);
        assertTrue(session.story().followerFlags().roosterFollowing());
        assertNotNull(h.entity(EntityRomConstants.ENTITY_ROOSTER));
    }

    private static void replayFundedEaglesTowerEntry(TradeSequenceHarness h) throws Exception {
        var player = h.d().playerState();
        var session = h.d().roomSession();
        var rooms = session.rooms();
        var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/bird-key-to-eagles-tower.txt");
        assertNotNull(route);
        try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                var fields = line.split(" ", 3);
                play(h, fields[0] + " " + fields[1]);
                if (fields.length == 2) continue;
                assertEquals(1, player.progression().birdKeyCount(), line);
                assertTrue(session.story().followerFlags().roosterFollowing(), line);
                assertNotNull(h.entity(EntityRomConstants.ENTITY_ROOSTER), line);
                switch (fields[2]) {
                    case "key-cave-exit" -> assertRoutePosition(h, 0, 0x0A, 120, 112);
                    case "east-shelf" -> assertRoutePosition(h, 0, 0x1D, 120, 80);
                    case "rooster-crossing" -> {
                        assertRoutePosition(h, 0x0A, 0x87, 92, 131);
                        assertTrue(h.d().link().actions().isRoosterCarryActive());
                        assertTrue(h.d().headlessState().z() > 0);
                    }
                    case "tower-ridge" -> assertRoutePosition(h, 0, 0x0F, 72, 80);
                    case "closed-keyhole" -> {
                        assertRoutePosition(h, 0, 0x0E, 36, 97);
                        assertEquals(0, session.dungeon().overworldRoomStatusSnapshot()[0x0E] & 0x10);
                        var objects = rooms.requireActiveRoom().roomObjectsArea();
                        assertEquals(0x54, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x41]);
                        assertEquals(0x20, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x51]);
                        assertEquals(0x74, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x35]);
                    }
                    case "opened-tower" -> {
                        assertRoutePosition(h, 0, 0x0E, 24, 90);
                        assertEquals(0x10, session.dungeon().overworldRoomStatusSnapshot()[0x0E] & 0x10);
                        var objects = rooms.requireActiveRoom().roomObjectsArea();
                        assertEquals(0xE1, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x25]);
                        assertEquals(0x77, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x35]);
                        assertEquals(0x77, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x45]);
                    }
                    default -> throw new AssertionError("Unknown Eagle's Tower checkpoint: " + line);
                }
            }
        }

        assertRoutePosition(h, 6, 0x0E, 80, 124);
        assertEquals(Warp.CATEGORY_INDOOR, rooms.mapCategory());
        assertFalse(h.d().headlessState().dialog());
        assertTrue(player.vitals().health() > 0);
        assertEquals(1, player.progression().birdKeyCount());
        assertEquals(0x10, session.dungeon().overworldRoomStatusSnapshot()[0x0E] & 0x10);
        assertEquals(0, session.dungeon().overworldRoomStatusSnapshot()[0x2B] & 0x10);
        assertTrue(session.story().followerFlags().roosterFollowing());
        assertNull(h.entity(EntityRomConstants.ENTITY_ROOSTER));
    }

    private static void replayFundedMirrorShield(TradeSequenceHarness h) throws Exception {
        var player = h.d().playerState();
        var session = h.d().roomSession();
        var inventory = player.inventory();
        var ownedItems = Arrays.stream(InventoryItem.values())
                .filter(item -> item != InventoryItem.EMPTY && item != InventoryItem.UNKNOWN)
                .filter(item -> inventory.owns(item.romValue()))
                .toList();
        byte[] dungeonProgress = session.dungeon().dungeonProgressFlagsSnapshot();
        assertEquals(4, player.vitals().health());
        assertEquals(1, player.equipmentLevels().shieldLevel());
        assertEquals(0, h.d().headlessState().smallKeys());

        var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/eagles-tower-mirror-shield.txt");
        assertNotNull(route);
        try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                var fields = line.split(" ", 3);
                play(h, fields[0] + " " + fields[1]);
                if (fields.length == 2) continue;
                switch (fields[2]) {
                    case "first-continue", "pit-continue" -> {
                        assertRoutePosition(h, 6, 0x0E, 80, 124);
                        assertEquals(40, player.vitals().health());
                    }
                    case "small-key" -> {
                        assertRoutePosition(h, 6, 0x10, 40, 59);
                        assertEquals(1, h.d().headlessState().smallKeys());
                    }
                    case "north-door" -> {
                        assertRoutePosition(h, 6, 0x0C, 96, 77);
                        assertEquals(0, h.d().headlessState().smallKeys());
                    }
                    case "initial-chest", "chest-return" -> {
                        assertRoutePosition(h, 6, 0x1A, 104, 48);
                        assertMirrorShieldChest(h, false);
                    }
                    case "switch-passage" -> assertRoutePosition(h, 6, 0x08, 6, 96);
                    case "return-fall" -> assertRoutePosition(h, 6, 0x0B, 40, 64);
                    case "hookshot-crossing" -> {
                        assertRoutePosition(h, 6, 0x1A, 72, 47);
                        assertMirrorShieldChest(h, false);
                    }
                    default -> throw new AssertionError("Unknown Mirror Shield checkpoint: " + line);
                }
            }
        }

        assertRoutePosition(h, 6, 0x1A, 56, 58);
        assertMirrorShieldChest(h, true);
        assertEquals(8, player.vitals().health());
        assertEquals(2, player.equipmentLevels().powerBraceletLevel());
        assertEquals(1, player.progression().birdKeyCount());
        assertEquals(3, player.progression().ocarinaSongFlags());
        assertTrue(player.progression().hasFlippers());
        assertTrue(session.story().followerFlags().roosterFollowing());
        assertEquals(0x10, session.dungeon().overworldRoomStatusSnapshot()[0x0E] & 0x10);
        assertArrayEquals(dungeonProgress, session.dungeon().dungeonProgressFlagsSnapshot());
        for (var item : ownedItems) assertTrue(inventory.owns(item.romValue()), item.name());
    }

    private static void assertMirrorShieldChest(TradeSequenceHarness h, boolean opened) {
        var session = h.d().roomSession();
        var objects = session.rooms().requireActiveRoom().roomObjectsArea();
        assertEquals(opened ? 0xA1 : 0xA0, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x23]);
        assertEquals(opened ? 0x10 : 0, session.dungeon().indoorBRoomStatusSnapshot()[0x1A] & 0x10);
        assertEquals(opened ? 2 : 1, h.d().playerState().equipmentLevels().shieldLevel());
    }

    private static void replayFundedTowerPillars(TradeSequenceHarness h) throws Exception {
        var player = h.d().playerState();
        var session = h.d().roomSession();
        var dungeon = session.dungeon();
        assertEquals(EaglesTowerState.INITIAL, dungeon.eaglesTower());

        var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/eagles-tower-collapse.txt");
        assertNotNull(route);
        try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                var fields = line.split(" ", 3);
                play(h, fields[0] + " " + fields[1]);
                if (fields.length == 2) continue;
                switch (fields[2]) {
                    case "first-continue" -> {
                        assertRoutePosition(h, 6, 0x0E, 80, 124);
                        assertEquals(40, player.vitals().health());
                        assertEquals(2, player.equipmentLevels().shieldLevel());
                        assertEquals(0, dungeon.eaglesTower().pillars());
                    }
                    case "first-pillar" -> assertFundedPillar(h, 0x15, 1);
                    case "second-pillar" -> assertFundedPillar(h, 0x14, 2);
                    case "third-pillar" -> assertFundedPillar(h, 0x19, 3);
                    case "card-chest" -> {
                        assertEquals(0x1C, session.rooms().currentRoomId());
                        var objects = session.rooms().requireActiveRoom().roomObjectsArea();
                        assertEquals(0xA0, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x28]);
                        assertEquals(new EaglesTowerState(0x1C, 89, 11, 3), dungeon.eaglesTower());
                    }
                    case "collapse-start" -> {
                        assertEquals(0x18, session.rooms().currentRoomId());
                        assertEquals(4, dungeon.eaglesTower().pillars());
                        assertInstanceOf(
                                RoomPictureScreen.class,
                                h.game.state().screens().currentScreen());
                        assertEquals(0, dungeon.dungeonProgressFlagsSnapshot()[6] & 4);
                    }
                    default -> throw new AssertionError("Unknown tower pillar checkpoint: " + line);
                }
            }
        }

        assertFundedPillar(h, 0x18, 4);
        assertInstanceOf(GameplayScreen.class, h.game.state().screens().currentScreen());
        assertFundedTowerCollapseRetained(h);
        assertEquals(1, player.progression().birdKeyCount());
        assertTrue(session.story().followerFlags().roosterFollowing());
    }

    private static void assertFundedTowerCollapseRetained(TradeSequenceHarness h) {
        var dungeon = h.d().roomSession().dungeon();
        assertEquals(4, dungeon.eaglesTower().pillars());
        assertEquals(4, dungeon.dungeonProgressFlagsSnapshot()[6] & 4);
        var roomStatus = dungeon.indoorBRoomStatusSnapshot();
        for (int room : new int[] {0x14, 0x15, 0x18, 0x19}) {
            assertEquals(0x20, roomStatus[room] & 0x20);
        }
        assertEquals(0x10, roomStatus[0x1A] & 0x10);
        assertEquals(2, h.d().playerState().equipmentLevels().shieldLevel());
    }

    private static void replayFundedTowerNightmareKey(TradeSequenceHarness h) throws Exception {
        var player = h.d().playerState();
        var session = h.d().roomSession();
        var dungeon = session.dungeon();
        assertRoutePosition(h, 6, 0x18, 84, 112);
        assertEquals(0, player.vitals().health());
        assertEquals(0, h.d().headlessState().nightmareKey());

        var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/eagles-tower-nightmare-key.txt");
        assertNotNull(route);
        try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                var fields = line.split(" ", 3);
                play(h, fields[0] + " " + fields[1]);
                if (fields.length == 2) continue;
                switch (fields[2]) {
                    case "continue" -> {
                        assertRoutePosition(h, 6, 0x0E, 80, 124);
                        assertFalse(h.d().link().status().isPassingOut());
                        assertEquals(40, player.vitals().health());
                        assertFundedTowerCollapseRetained(h);
                    }
                    case "upper-stair" -> assertRoutePosition(h, 6, 0x2A, 136, 32);
                    case "grim-creeper" -> {
                        assertEquals(0x28, session.rooms().currentRoomId());
                        var creeper = h.entity(EntityRomConstants.ENTITY_GRIM_CREEPER);
                        assertNotNull(creeper);
                        assertEquals(EntityStatus.ACTIVE, creeper.status());
                    }
                    case "grim-creeper-defeated" -> {
                        assertEquals(0x28, session.rooms().currentRoomId());
                        assertNull(h.entity(EntityRomConstants.ENTITY_GRIM_CREEPER));
                        assertEquals(0, session.rooms().requireActiveRoom().shutterDoorMask());
                        assertEquals(0x20, dungeon.indoorBRoomStatusSnapshot()[0x28] & 0x20);
                    }
                    case "key-chest-revealed" -> {
                        assertEquals(0x24, session.rooms().currentRoomId());
                        var objects = session.rooms().requireActiveRoom().roomObjectsArea();
                        assertEquals(0xA0, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x28]);
                        assertEquals(0, h.d().headlessState().nightmareKey());
                    }
                    default -> throw new AssertionError("Unknown tower Nightmare Key checkpoint: " + line);
                }
            }
        }

        assertRoutePosition(h, 6, 0x24, 136, 58);
        var objects = session.rooms().requireActiveRoom().roomObjectsArea();
        assertEquals(0xA1, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x28]);
        assertEquals(0x10, dungeon.indoorBRoomStatusSnapshot()[0x24] & 0x10);
        assertEquals(1, h.d().headlessState().nightmareKey());
        int d7KeyIndex = 6 * DungeonItemState.ITEM_FLAG_SIZE + DungeonItemState.NIGHTMARE_KEY_INDEX;
        assertEquals(1, dungeon.dungeonItemFlagsSnapshot()[d7KeyIndex]);
        assertFundedTowerCollapseRetained(h);
    }

    private static void replayFundedTowerOrganExit(TradeSequenceHarness h) throws Exception {
        var diagnostics = h.d();
        var session = diagnostics.roomSession();
        var player = diagnostics.playerState();
        var dungeon = session.dungeon();
        int startingHearts = player.vitals().maxHearts();
        assertRoutePosition(h, 6, 0x24, 136, 58);
        assertEquals(16, player.vitals().health());
        assertTrue(session.story().followerFlags().roosterFollowing());
        assertEquals(0, dungeon.dungeonProgressFlagsSnapshot()[6] & 2);

        var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/eagles-tower-organ-exit.txt");
        assertNotNull(route);
        try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                var fields = line.split(" ", 3);
                play(h, fields[0] + " " + fields[1]);
                if (fields.length == 2) continue;
                switch (fields[2]) {
                    case "continue" -> {
                        assertRoutePosition(h, 6, 0x0E, 80, 124);
                        assertEquals(40, player.vitals().health());
                        assertEquals(1, diagnostics.headlessState().nightmareKey());
                        assertEquals(2, player.equipmentLevels().shieldLevel());
                    }
                    case "nightmare-passage" -> {
                        assertEquals(0x2B, session.rooms().currentRoomId());
                        assertEquals(4, dungeon.indoorBRoomStatusSnapshot()[0x2D] & 4);
                    }
                    case "eagle-intro" -> {
                        assertEquals(0xE8, session.rooms().currentRoomId());
                        assertNotNull(h.entity(EntityRomConstants.ENTITY_EVIL_EAGLE));
                        assertTrue(diagnostics.dialogController().isActive());
                    }
                    case "first-hit", "second-hit", "eagle-defeated" -> {
                        assertEquals(0xE8, session.rooms().currentRoomId());
                        var eagle = session.rooms().requireActiveRoom().entities().loadedEntities().stream()
                                .filter(entity -> entity.type() == EntityRomConstants.ENTITY_EVIL_EAGLE
                                        && entity.slot() > 3
                                        && entity.spriteDefinition().variantCount() == 4)
                                .findFirst()
                                .orElseThrow();
                        int expectedHealth =
                                switch (fields[2]) {
                                    case "first-hit" -> 10;
                                    case "second-hit" -> 8;
                                    default -> 0;
                                };
                        assertEquals(expectedHealth, session.entityState().entityHealth(eagle.slot()));
                        assertEquals(
                                InventoryItem.SHIELD.romValue(),
                                player.inventory().itemB());
                        assertEquals(2, player.equipmentLevels().shieldLevel());
                    }
                    case "heart" -> {
                        assertEquals(0xE8, session.rooms().currentRoomId());
                        assertEquals(startingHearts + 1, player.vitals().maxHearts());
                        assertEquals(0x20, dungeon.indoorBRoomStatusSnapshot()[0xE8] & 0x20);
                        assertEquals(0x20, dungeon.indoorBRoomStatusSnapshot()[0x2E] & 0x20);
                    }
                    case "organ-award", "organ-hint", "organ-ending", "organ-completion" -> {
                        assertEquals(0x2C, session.rooms().currentRoomId());
                        assertEquals(2, dungeon.dungeonProgressFlagsSnapshot()[6] & 2);
                        boolean complete = fields[2].equals("organ-completion");
                        assertEquals(!complete, session.story().followerFlags().roosterFollowing());
                        int dialogId =
                                switch (fields[2]) {
                                    case "organ-award" -> 0x106;
                                    case "organ-hint" -> 0x156;
                                    default -> -1;
                                };
                        assertEquals(
                                dialogId >= 0, diagnostics.dialogController().isActive());
                        if (dialogId >= 0)
                            assertEquals(
                                    dialogId, diagnostics.dialogController().romDialogId());
                        assertEquals(
                                !complete,
                                session.rooms().requireActiveRoom().entities().loadedEntities().stream()
                                        .anyMatch(entity -> entity.type()
                                                        == EntitySpriteHandlerCatalog.ENTITY_INSTRUMENT_OF_THE_SIRENS
                                                && entity.sourceLoadOrder() >= 0));
                    }
                    default -> throw new AssertionError("Unknown tower Organ checkpoint: " + line);
                }
            }
        }

        assertRoutePosition(h, 0, 0x0E, 88, 50);
        assertEquals(Warp.CATEGORY_OVERWORLD, session.rooms().mapCategory());
        assertEquals(startingHearts + 1, player.vitals().maxHearts());
        assertTrue(player.vitals().health() > 0);
        assertEquals(2, dungeon.dungeonProgressFlagsSnapshot()[6] & 2);
        assertFalse(session.story().followerFlags().roosterFollowing());
        assertNull(h.entity(EntityRomConstants.ENTITY_ROOSTER));
        assertTrue(player.inventory().owns(InventoryItem.SHIELD.romValue()));
        assertFundedTowerCollapseRetained(h);
    }

    private static void replayFundedTurtleRockEntrance(TradeSequenceHarness h) throws Exception {
        var diagnostics = h.d();
        var session = diagnostics.roomSession();
        var player = diagnostics.playerState();
        var dungeon = session.dungeon();
        var inventory = player.inventory();
        assertRoutePosition(h, 0, 0x0E, 88, 50);
        assertEquals(0x10, dungeon.overworldRoomStatusSnapshot()[0x0E] & 0x10);
        assertEquals(2, dungeon.dungeonProgressFlagsSnapshot()[6] & 2);
        assertEquals(2, player.equipmentLevels().shieldLevel());
        assertEquals(1, player.equipmentLevels().swordLevel());
        assertTrue(inventory.owns(InventoryItem.SHIELD.romValue()));
        assertTrue(inventory.owns(InventoryItem.SWORD.romValue()));
        assertTrue(inventory.owns(InventoryItem.HOOKSHOT.romValue()));
        assertTrue(inventory.owns(InventoryItem.OCARINA.romValue()));
        assertTrue(player.progression().hasFlippers());
        assertEquals(1, player.ammunition().bombCount());
        assertEquals(3, player.progression().ocarinaSongFlags());
        assertEquals(1, player.progression().selectedSongIndex());
        assertFalse(session.story().followerFlags().roosterFollowing());

        int flameApproachHealth = 0;
        var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/organ-exit-to-turtle-rock.txt");
        assertNotNull(route);
        try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                var fields = line.split(" ", 3);
                play(h, fields[0] + " " + fields[1]);
                if (fields.length == 2) continue;
                switch (fields[2]) {
                    case "tower-ladder" -> assertRoutePosition(h, 0, 0x0E, 88, 88);
                    case "eastern-cave-exit" -> assertRoutePosition(h, 0, 0x1E, 56, 16);
                    case "west-passage" -> assertRoutePosition(h, 0, 0x1D, 24, 48);
                    case "bridge-ladder" -> assertRoutePosition(h, 0, 0x0C, 53, 102);
                    case "western-trail" -> assertRoutePosition(h, 0, 0x15, 136, 64);
                    case "cave-open" -> {
                        assertRoutePosition(h, 0, 0x13, 88, 26);
                        assertEquals(Warp.CATEGORY_OVERWORLD, session.rooms().mapCategory());
                        var objects = session.rooms().requireActiveRoom().roomObjectsArea();
                        assertEquals(0xE1, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x05]);
                        assertEquals(0, player.ammunition().bombCount());
                    }
                    case "cave-entrance" -> assertRoutePosition(h, 0x1F, 0xFE, 112, 124);
                    case "flame-approach" -> {
                        assertRoutePosition(h, 0x1F, 0xFE, 135, 90);
                        assertEquals(InventoryItem.SHIELD.romValue(), inventory.itemB());
                        flameApproachHealth = player.vitals().health();
                    }
                    case "flame-block" -> {
                        assertRoutePosition(h, 0x1F, 0xEE, 135, 72);
                        assertTrue(diagnostics.link().status().ignoringContactCollisions());
                        assertEquals(0, player.vitals().subtractHealthBuffer());
                    }
                    case "flame-split" -> {
                        assertRoutePosition(h, 0x1F, 0xEE, 135, 72);
                        assertEquals(
                                2,
                                session.rooms().requireActiveRoom().entities().loadedEntities().stream()
                                        .filter(entity -> entity.type() == EntityRomConstants.ENTITY_FLAME_SHOOTER
                                                && entity.spriteDefinition().address()
                                                        == RomSymbols.Unknown046SpriteVariants.address())
                                        .count());
                    }
                    case "flame-crossing" -> {
                        assertRoutePosition(h, 0x1F, 0xEE, 96, 39);
                        assertTrue(flameApproachHealth > 0);
                        assertEquals(flameApproachHealth, player.vitals().health());
                        assertEquals(0, player.vitals().subtractHealthBuffer());
                    }
                    case "western-cave-exit" -> assertRoutePosition(h, 0, 0x03, 72, 80);
                    case "head-asleep", "head-awake" -> {
                        assertRoutePosition(h, 0, 0x10, 88, 80);
                        assertEquals(Warp.CATEGORY_OVERWORLD, session.rooms().mapCategory());
                        assertEquals(0, dungeon.overworldRoomStatusSnapshot()[0x10] & 0x20);
                        assertEquals(InventoryItem.SWORD.romValue(), inventory.itemA());
                        assertEquals(InventoryItem.OCARINA.romValue(), inventory.itemB());
                        assertEquals(2, player.progression().selectedSongIndex());
                        var head = h.entity(EntityRomConstants.ENTITY_TURTLE_ROCK_HEAD);
                        assertNotNull(head);
                        boolean awake = fields[2].equals("head-awake");
                        assertEquals(awake, session.transitions().ocarinaPlaying());
                        assertEquals(awake ? 16 : 1, session.entityState().entityHealth(head.slot()));
                    }
                    case "head-cleared" -> {
                        assertEquals(0x10, session.rooms().currentRoomId());
                        assertEquals(0x20, dungeon.overworldRoomStatusSnapshot()[0x10] & 0x20);
                        assertNull(h.entity(EntityRomConstants.ENTITY_TURTLE_ROCK_HEAD));
                    }
                    default -> throw new AssertionError("Unknown Turtle Rock entrance checkpoint: " + line);
                }
            }
        }
        assertRoutePosition(h, 7, 0x5D, 80, 124);
        assertEquals(Warp.CATEGORY_INDOOR, session.rooms().mapCategory());
        assertTrue(diagnostics.dialogController().isActive());
        assertEquals(0x20, dungeon.overworldRoomStatusSnapshot()[0x10] & 0x20);
        assertEquals(2, dungeon.dungeonProgressFlagsSnapshot()[6] & 2);
        assertTrue(inventory.owns(InventoryItem.SHIELD.romValue()));
        assertEquals(2, player.equipmentLevels().shieldLevel());
        assertEquals(3, player.progression().ocarinaSongFlags());
        assertEquals(2, player.progression().selectedSongIndex());
        assertTrue(player.vitals().health() > 0);
    }

    private static void assertFundedPillar(TradeSequenceHarness h, int room, int count) {
        var state = h.d().headlessState();
        var dungeon = h.d().roomSession().dungeon();
        assertEquals(6, state.map());
        assertEquals(room, state.room());
        assertEquals(count, dungeon.eaglesTower().pillars());
        assertEquals(0x20, dungeon.indoorBRoomStatusSnapshot()[room] & 0x20);
    }

    private static void assertRevivedRooster(TradeSequenceHarness h) {
        var player = h.d().playerState();
        assertEquals(58, player.wallet().rupees());
        assertEquals(3, player.progression().ocarinaSongFlags());
        assertEquals(2, player.progression().selectedSongIndex());
        assertTrue(player.vitals().health() > 0);
        assertTrue(h.d().roomSession().story().followerFlags().roosterFollowing());
        var roosters = h.d().roomSession().rooms().requireActiveRoom().entities().loadedEntities().stream()
                .filter(entity -> entity.type() == EntityRomConstants.ENTITY_ROOSTER)
                .toList();
        assertEquals(1, roosters.size());
        assertEquals(EntityStatus.ACTIVE, roosters.getFirst().status());
        assertNull(h.entity(0xDC));
    }

    private static void replayGraveApproach(TradeSequenceHarness h) throws Exception {
        var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/rooster-grave.txt");
        assertNotNull(route);
        try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
            String line;
            do {
                line = reader.readLine();
                assertNotNull(line, "Missing grave approach in rooster-grave.txt");
            } while (!line.startsWith("# Approach and push the vane"));
            while ((line = reader.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) continue;
                var fields = line.split(" ", 3);
                play(h, fields[0] + " " + fields[1]);
            }
        }
    }

    private static void equipForRevival(
            TradeSequenceHarness h, InventoryItem item, String button, int song, String... directions) {
        var player = h.d().playerState();
        var inventory = player.inventory();
        h.press("start");
        h.frames(80);
        for (String direction : directions) {
            h.press(direction);
            h.frames(20);
        }
        h.press(button);
        h.frames(20);
        if (song >= 0 && player.progression().selectedSongIndex() != song) {
            h.press("right");
            h.frames(20);
        }
        h.press("start");
        h.frames(100);
        assertEquals(item.romValue(), button.equals("a") ? inventory.itemA() : inventory.itemB());
        if (song >= 0) assertEquals(song, player.progression().selectedSongIndex());
    }

    private static void replayRecordedControls(TradeSequenceHarness h, String recording) throws Exception {
        var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/" + recording);
        assertNotNull(route);
        try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (!line.isBlank() && !line.startsWith("#")) play(h, line);
            }
        }
    }

    private static void replayFundedMazeCrossing(TradeSequenceHarness h, boolean withLesson) throws Exception {
        var player = h.d().playerState();
        var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/mamu-maze-crossing.txt");
        assertNotNull(route);
        try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                var fields = line.split(" ", 3);
                play(h, fields[0] + " " + fields[1]);
                if (fields.length == 2) continue;
                switch (fields[2]) {
                    case "boots" -> assertEquals(
                            InventoryItem.PEGASUS_BOOTS.romValue(),
                            player.inventory().itemA());
                    case "launch" -> assertRoutePosition(h, 0, 0xB4, 120, 48);
                    case "south" -> assertRoutePosition(h, 0, 0xC4, 120, 20);
                    case "hookshot" -> assertEquals(
                            InventoryItem.HOOKSHOT.romValue(),
                            player.inventory().itemA());
                    case "first-sign" -> {
                        if (withLesson) {
                            assertRoutePosition(h, 0, 0xC4, 82, 122);
                            play(h, "right 3");
                        }
                        assertRoutePosition(h, 0, 0xC4, 88, 122);
                    }
                    default -> throw new IllegalArgumentException("Unknown maze crossing checkpoint: " + fields[2]);
                }
                assertEquals(358, player.wallet().rupees());
                assertTrue(player.vitals().health() > 0, fields[2]);
                assertEquals(
                        InventoryItem.ROCS_FEATHER.romValue(),
                        player.inventory().itemB());
            }
        }
    }

    private static void assertFacadeHit(TradeSequenceHarness h, int hits) {
        assertEquals(5, h.d().headlessState().map());
        assertEquals(0xBC, h.d().headlessState().room());
        var facade = h.entity(EntityRomConstants.ENTITY_FACADE);
        assertNotNull(facade);
        assertTrue(facade.sourceLoadOrder() >= 0);
        assertEquals(hits == 5 ? EntityStatus.DYING : EntityStatus.ACTIVE, facade.status());
        assertEquals(
                Math.max(0, 18 - 4 * hits), h.d().roomSession().entityState().entityHealth(facade.slot()));
        assertEquals(15 - hits, h.d().playerState().ammunition().bombCount());
    }

    private static void replayFaceShrineBranch(TradeSequenceHarness h, String recording) throws Exception {
        var session = h.d().roomSession();
        var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/" + recording);
        assertNotNull(route);
        try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                var fields = line.split(" ", 3);
                play(h, fields[0] + " " + fields[1]);
                if (fields.length == 2) continue;
                var state = h.d().headlessState();
                switch (fields[2]) {
                    case "upper-bb" -> assertRoutePosition(h, 5, 0xBB, 18, 24);
                    case "b4-drop" -> {
                        assertEquals(0xB4, state.room());
                        assertNull(h.entity(0x21));
                        var key = h.entity(0x30);
                        assertNotNull(key);
                        assertEquals(40, key.x());
                        assertEquals(60, key.y());
                        assertEquals(0, state.smallKeys());
                    }
                    case "b4-key" -> {
                        assertEquals(0xB4, state.room());
                        assertNull(h.entity(0x30));
                        assertEquals(1, state.smallKeys());
                    }
                    case "continue-with-key" -> {
                        assertRoutePosition(h, 5, 0xD4, 80, 124);
                        assertEquals(1, state.smallKeys());
                    }
                    case "b4-key-spent" -> {
                        assertEquals(0xCC, state.room());
                        assertEquals(0, state.smallKeys());
                    }
                    case "smasher-defeated" -> assertSmasherHealth(h, 0);
                    case "lower-b9" -> assertRoutePosition(h, 5, 0xB9, 116, 64);
                    case "return-lower-b9" -> assertRoutePosition(h, 5, 0xB9, 132, 66);
                    case "dodongos-cleared" -> {
                        assertEquals(0xC7, state.room());
                        assertNull(h.entity(0x60));
                    }
                    case "be-key" -> {
                        assertEquals(0xBE, state.room());
                        assertEquals(1, state.smallKeys());
                    }
                    case "c6-locked" -> {
                        assertRoutePosition(h, 5, 0xC6, 36, 32);
                        assertEquals(1, state.smallKeys());
                        assertEquals(
                                0xDE,
                                h.d().roomSession()
                                        .rooms()
                                        .requireActiveRoom()
                                        .roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x11]);
                    }
                    case "c6-unlocked" -> {
                        assertEquals(0xC6, state.room());
                        assertEquals(0, state.smallKeys());
                        assertEquals(
                                0x0D,
                                h.d().roomSession()
                                        .rooms()
                                        .requireActiveRoom()
                                        .roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x11]);
                    }
                    case "nightmare-key" -> {
                        assertEquals(0xB6, state.room());
                        assertEquals(1, state.nightmareKey());
                        assertEquals(
                                0xA1,
                                h.d().roomSession()
                                        .rooms()
                                        .requireActiveRoom()
                                        .roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x23]);
                    }
                    case "d1-continue" -> {
                        assertEquals(0xD4, state.room());
                        assertEquals(1, state.nightmareKey());
                        assertEquals(6, h.d().playerState().ammunition().bombCount());
                    }
                    case "bd-refill" -> {
                        assertEquals(0xBD, state.room());
                        assertEquals(16, h.d().playerState().ammunition().bombCount());
                    }
                    case "cb-cleared" -> {
                        assertEquals(0xCB, state.room());
                        assertNull(h.entity(EntityRomConstants.ENTITY_WIZROBE));
                        assertEquals(15, h.d().playerState().ammunition().bombCount());
                    }
                    case "c4-locked", "c4-open" -> {
                        assertEquals(0xC4, state.room());
                        assertEquals(1, state.nightmareKey());
                        var objects =
                                h.d().roomSession().rooms().requireActiveRoom().roomObjectsArea();
                        boolean opened = fields[2].equals("c4-open");
                        assertEquals(opened ? 0x43 : 0xA4, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x04]);
                        assertEquals(opened ? 0x44 : 0xA5, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x05]);
                    }
                    case "bc-entered" -> {
                        assertRoutePosition(h, 5, 0xBC, 80, 128);
                        assertEquals(1, state.nightmareKey());
                        assertEquals(20, state.health());
                        var player = h.d().playerState();
                        assertEquals(
                                InventoryItem.BOMBS.romValue(),
                                player.inventory().itemA());
                        assertEquals(
                                InventoryItem.ROCS_FEATHER.romValue(),
                                player.inventory().itemB());
                        assertEquals(0, session.dungeon().view().progressFlag(5) & 0x02);
                        assertNotNull(h.entity(EntityRomConstants.ENTITY_FACADE));
                    }
                    default -> throw new IllegalArgumentException("Unknown Face Shrine checkpoint: " + fields[2]);
                }
            }
        }
    }

    private static void assertSmasherHealth(TradeSequenceHarness h, int health) {
        assertEquals(0xC5, h.d().headlessState().room());
        var smasher = h.entity(0x92);
        assertNotNull(smasher);
        assertEquals(health, h.d().roomSession().entityState().entityHealth(smasher.slot()));
    }

    private static void playSecondKnightDash(TradeSequenceHarness h) {
        for (String command : List.of("a+left 20", "- 1", "a+down 12", "a+right 28", "a+up 28")) {
            play(h, command);
        }
        assertKnightHealth(h, 8);
    }

    private static void assertKnightHealth(TradeSequenceHarness h, int health) {
        var knight = h.entity(0x88);
        assertNotNull(knight);
        assertEquals(health, h.d().roomSession().entityState().entityHealth(knight.slot()));
    }

    private static void assertRoutePosition(TradeSequenceHarness h, int map, int room, int x, int y) {
        var state = h.d().headlessState();
        assertEquals(map, state.map());
        assertEquals(room, state.room());
        assertEquals(x, state.x());
        assertEquals(y, state.y());
    }

    private static void assertTailContactRecoil(TradeSequenceHarness h) {
        for (String command :
                List.of("down 9", "left 8", "- 336", "right 8", "up 20", "down 1", "- 2", "a 1", "- 10")) {
            play(h, command);
        }
        var before = h.d().headlessState();
        assertEquals(43, before.x());
        assertEquals(91, before.y());
        assertEquals(0, before.speedX());
        assertEquals(0, before.speedY());
        h.frames(1);
        var parent = h.entity(0x5D);
        assertNotNull(parent);
        assertEquals(80, parent.x());
        assertEquals(72, parent.y());
        assertTrue(parent.spriteDefinition().dynamicVariant(0).stream()
                .anyMatch(sprite -> parent.x() + sprite.xOffset() == 36 && parent.y() + sprite.yOffset() == 90));
        h.frames(1);
        var after = h.d().headlessState();
        assertEquals(-24, (byte) after.speedX());
        assertEquals(12, (byte) after.speedY());
    }

    private static void assertSlimeEelMouth(TradeSequenceHarness h, int y, int health) {
        var session = h.d().roomSession();
        var mouth = session.rooms().requireActiveRoom().entities().loadedEntities().stream()
                .filter(e -> e.type() == 0x5D && e.sourceLoadOrder() < 0)
                .findFirst()
                .orElseThrow();
        assertEquals(48, mouth.x());
        assertEquals(y, mouth.y());
        assertEquals(health, session.entityState().entityHealth(mouth.slot()));
    }

    private static void play(TradeSequenceHarness h, String line) {
        var fields = line.split(" ", 2);
        var keys = fields[0].equals("-") ? new String[0] : fields[0].split("[+]", -1);
        for (var key : keys) h.game.headlessButton(key, true);
        h.frames(Integer.parseInt(fields[1]));
        for (var key : keys) h.game.headlessButton(key, false);
    }

    private static void assertPriorVictories(byte[] status) {
        for (int room : new int[] {0x95, 0x92, 0x84}) {
            assertEquals(0x20, status[room] & 0x20);
        }
    }
}
