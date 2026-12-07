package linksawakening.app;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_FLAME_SHOOTER;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_TURTLE_ROCK_HEAD;
import static linksawakening.world.room.RoomConstants.ROOM_OBJECTS_BASE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import linksawakening.rom.RomSymbols;
import linksawakening.state.FollowerFlags;
import linksawakening.state.InventoryItem;
import linksawakening.testing.RequiresRom;
import linksawakening.testing.RouteReplay;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
@RouteReplay
final class SignpostMamuRouteTest {
    @Test
    void carryFrogsSongFromSignpostMazeToTalTalMountain() throws Exception {
        replay(false);
    }

    @Test
    void carryFrogsSongThroughMountainCavesWithPostTowerEquipment() throws Exception {
        replay(true);
    }

    @Test
    void stagedRoosterRouteFromRoom17ToEaglesTower() throws Exception {
        var h = TradeSequenceHarness.newGame();
        try (var game = h.game) {
            var player = h.d().playerState();
            player.inventory().setItemA(InventoryItem.SWORD.romValue());
            player.inventory().setItemB(InventoryItem.ROCS_FEATHER.romValue());
            player.inventory().setSubscreenItems(new int[10]);
            player.inventory().giveInventoryItem(InventoryItem.PEGASUS_BOOTS.romValue());
            player.inventory().giveInventoryItem(InventoryItem.POWER_BRACELET.romValue());
            player.equipmentLevels().setSwordLevel(1);
            player.equipmentLevels().setPowerBraceletLevel(2);
            player.vitals().setMaxHearts(14);
            player.vitals().setHealth(112);
            player.progression().setHasFlippers(true);
            var overworld = new byte[0x100];
            overworld[0x2B] = 0x10;
            h.d().roomSession()
                    .story()
                    .restoreRoomStatuses(overworld, new byte[0x100], new byte[0x100], new byte[0x20]);
            h.d().roomSession().story().restoreFollowers(new FollowerFlags(true, 0, false, false), 2, 56, 64);
            game.debugTeleport(new Warp(0, 0, 0x17, 56, 64, -1));
            assertTrue(h.entity(0xD5) != null);
            approachMountainCrystal(h, false);
            crossMountainCaves(h, true);
            crossToEastShelf(h);
            swimToMountainBridges(h, true);
            waypoint(h, 0x0A, 148, 120);
            waypoint(h, 0x0A, 120, 120);
            walk(h, "up", 24);
            h.frames(100);
            assertRoom(h, 0x0A, 0x7E);
            y(h, 60);
            x(h, 24);
            y(h, 85);
            walk(h, "left", 50);
            h.frames(70);
            assertRoom(h, 0x0A, 0x7D);
            equip(h, InventoryItem.POWER_BRACELET, "a", "right");
            walk(h, "a", 110);
            assertTrue(h.d().link().actions().isRoosterCarryActive());
            // Fly around the block field to the north passage.
            walk(h, "left", 100);
            walk(h, "down", 45);
            walk(h, "left", 150);
            walk(h, "up", 190);
            walk(h, "right", 180);
            walk(h, "a", 2);
            h.frames(60);
            walk(h, "up", 40);
            h.frames(75);
            assertRoom(h, 0x0A, 0x7B);
            y(h, 112);
            x(h, 104);
            h.frames(40);
            // Face the rooster at the south arrival edge before lifting it again.
            walk(h, "down", 7);
            var rooster = h.entity(0xD5);
            walk(h, "a", 110);
            assertTrue(
                    h.d().link().actions().isRoosterCarryActive(),
                    () -> h.d().headlessState() + " rooster before lift " + rooster);
            walk(h, "up", 90);
            walk(h, "left", 85);
            walk(h, "down", 46);
            walk(h, "left", 95);
            walk(h, "a", 2);
            walk(h, "left", 34);
            h.frames(64);
            assertRoom(h, 0x0A, 0x7A);
            walk(h, "down", 8);
            walk(h, "a", 60);
            assertTrue(h.d().link().actions().isRoosterCarryActive());
            walk(h, "left", 156);
            walk(h, "a", 2);
            walk(h, "up", 100);
            h.frames(110);
            assertEquals(1, player.progression().birdKeyCount());
            assertEquals(0x10, h.d().roomSession().dungeon().indoorBRoomStatusSnapshot()[0x7A] & 0x10);
            assertTrue(h.d().roomSession().story().followerFlags().roosterFollowing());
            returnToEaglesTower(h);
            openAndEnterEaglesTower(h);
        }
    }

    private static void returnToEaglesTower(TradeSequenceHarness h) throws Exception {
        var route = SignpostMamuRouteTest.class.getResourceAsStream("/rooster/bird-key-return.tsv");
        assertNotNull(route);
        try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                var fields = line.split(" ", 3);
                int frames = Integer.parseInt(fields[1]);
                if (fields[0].equals("none")) h.frames(frames);
                else walk(h, fields[0], frames);
                if (fields.length == 2) continue;

                assertEquals(1, h.d().playerState().progression().birdKeyCount());
                assertTrue(h.d().roomSession().story().followerFlags().roosterFollowing());
                assertNotNull(h.entity(0xD5));
                switch (fields[2]) {
                    case "cave-exit" -> assertRoutePosition(h, 0, 0x0A, 120, 112);
                    case "east-shelf" -> assertRoutePosition(h, 0, 0x1D, 120, 80);
                    case "rooster-crossing" -> {
                        assertRoutePosition(h, 0x0A, 0x87, 92, 131);
                        assertTrue(h.d().link().actions().isRoosterCarryActive());
                    }
                    case "upper-cave-exit" -> assertRoutePosition(h, 0, 0x1F, 88, 64);
                    case "tower-ridge" -> assertRoutePosition(h, 0, 0x0F, 65, 97);
                    default -> throw new AssertionError("Unknown route checkpoint: " + line);
                }
            }
        }
    }

    private static void openAndEnterEaglesTower(TradeSequenceHarness h) {
        var session = h.d().roomSession();
        var rooms = session.rooms();
        assertRoutePosition(h, 0, 0x0E, 36, 97);
        assertEquals(Warp.CATEGORY_OVERWORLD, rooms.mapCategory());
        assertEquals(0, session.dungeon().overworldRoomStatusSnapshot()[0x0E] & 0x10);
        var objects = rooms.requireActiveRoom().roomObjectsArea();
        assertEquals(0x54, objects[ROOM_OBJECTS_BASE + 0x41]);
        assertEquals(0x20, objects[ROOM_OBJECTS_BASE + 0x51]);
        assertEquals(0x74, objects[ROOM_OBJECTS_BASE + 0x35]);

        // Face left at the rock. Hold the Bracelet first, then pull right.
        h.game.headlessButton("a", true);
        h.frames(1);
        h.game.headlessButton("right", true);
        h.frames(8);
        h.game.headlessButton("right", false);
        h.game.headlessButton("a", false);
        h.frames(26);
        assertEquals(0x03, objects[ROOM_OBJECTS_BASE + 0x51]);
        walk(h, "a", 5);
        h.frames(65);
        walk(h, "left", 12);
        walk(h, "up", 25);
        assertRoutePosition(h, 0, 0x0E, 24, 90);
        h.frames(650);
        assertEquals(0x10, session.dungeon().overworldRoomStatusSnapshot()[0x0E] & 0x10);
        assertEquals(0xE1, objects[ROOM_OBJECTS_BASE + 0x25]);
        assertEquals(0x77, objects[ROOM_OBJECTS_BASE + 0x35]);
        assertEquals(0x77, objects[ROOM_OBJECTS_BASE + 0x45]);
        assertEquals(1, h.d().playerState().progression().birdKeyCount());
        assertTrue(session.story().followerFlags().roosterFollowing());
        assertNotNull(h.entity(0xD5));

        walk(h, "down+right", 22);
        walk(h, "right", 47);
        walk(h, "up", 75);
        h.frames(300);
        assertTrue(h.d().headlessState().dialog());
        walk(h, "a", 5);
        h.frames(180);
        assertRoutePosition(h, 6, 0x0E, 80, 124);
        assertEquals(Warp.CATEGORY_INDOOR, rooms.mapCategory());
        assertFalse(h.d().headlessState().dialog());
        assertTrue(h.d().playerState().vitals().health() > 0);
        assertEquals(0x10, session.dungeon().overworldRoomStatusSnapshot()[0x0E] & 0x10);
        assertEquals(1, h.d().playerState().progression().birdKeyCount());
        // Source follower creation excludes D7, but the Organ pickup clears the flag.
        assertTrue(session.story().followerFlags().roosterFollowing());
        assertNull(h.entity(0xD5));
    }

    private static void assertRoutePosition(TradeSequenceHarness h, int map, int room, int x, int y) {
        assertRoom(h, map, room);
        assertEquals(x, h.d().link().position().romEntityX());
        assertEquals(y, h.d().link().position().romEntityY());
    }

    private static void replay(boolean postTower) throws Exception {
        var h = TradeSequenceHarness.start();
        try (var game = h.game) {
            var player = h.d().playerState();
            player.inventory().setItemA(InventoryItem.HOOKSHOT.romValue());
            player.inventory().setItemB(InventoryItem.ROCS_FEATHER.romValue());
            player.inventory().setSubscreenItems(new int[10]);
            player.inventory().giveInventoryItem(InventoryItem.POWER_BRACELET.romValue());
            player.inventory().giveInventoryItem(InventoryItem.OCARINA.romValue());
            player.equipmentLevels().setPowerBraceletLevel(1);
            player.progression().setOcarinaSongFlags(4);
            player.wallet().setRupees(300);
            if (postTower) {
                // Keep the Bracelet and Ocarina in the first two cursor slots.
                for (var item : new InventoryItem[] {
                    InventoryItem.SWORD, InventoryItem.BOMBS, InventoryItem.PEGASUS_BOOTS, InventoryItem.SHIELD
                }) {
                    player.inventory().giveInventoryItem(item.romValue());
                }
                player.equipmentLevels().setSwordLevel(1);
                player.equipmentLevels().setShieldLevel(2);
                player.ammunition().setBombCount(10);
                assertTrue(player.progression().hasFlippers());
                player.vitals().setMaxHearts(9);
                player.vitals().setHealth(72);
            }
            // Start at the first sign with the traversal items already collected.
            game.debugTeleport(new Warp(0, 0, 0xC4, 88, 122, -1));
            replayFirstFourSigns(h);
            replayRemainingSignsAndLesson(h, false, 0, 5);
            var session = h.d().roomSession();

            h.press("start");
            h.frames(80);
            h.press("right");
            h.frames(40);
            h.press("b");
            h.frames(40);
            h.press("start");
            h.frames(80);
            assertEquals(InventoryItem.OCARINA.romValue(), player.inventory().itemB());
            h.press("b");
            assertTrue(session.transitions().ocarinaPlaying());
            h.frames(300);
            assertFalse(session.transitions().ocarinaPlaying());

            travelFromLessonToMountainCrystal(h, postTower);
            if (postTower) {
                crossMountainCaves(h, false);
                crossToEastShelf(h, "down");
                assertEquals(0, session.dungeon().overworldRoomStatusSnapshot()[0x2B] & 0x10);
                swimToMountainBridges(h, false);
                traverseWesternMountain(h);
                enterFlameCave(h);
                crossFlameStream(h);
                openAndEnterTurtleRock(h);
            } else {
                verifyCrystalStopsFeatherJump(h);
            }
            assertEquals(5, player.progression().ocarinaSongFlags());
            assertEquals(2, player.progression().selectedSongIndex());
            assertEquals(0, player.wallet().rupees());
            assertTrue(player.vitals().health() > 0);
        }
    }

    static void replayFirstFourSigns(TradeSequenceHarness h, String... braceletCursorMoves) {
        var player = h.d().playerState();
        walk(h, "up", 2);
        read(h, 0xAB);

        x(h, 232);
        faceSign(h, 122, 0xA9);

        x(h, 248);
        y(h, 240);
        x(h, 232);
        faceSign(h, 234, 0xAC);

        // Hook the rock across the pit, then jump diagonally onto the grass below it.
        x(h, 184);
        y(h, 208);
        x(h, 130);
        y(h, 220);
        walk(h, "left", 2);
        walk(h, "a", 2);
        h.frames(39);
        h.game.headlessButton("down", true);
        h.game.headlessButton("left", true);
        walk(h, "b", 2);
        h.frames(13);
        h.game.headlessButton("down", false);
        h.frames(18);
        h.game.headlessButton("left", false);
        h.frames(12);
        assertTrue(coordinate(h, true) < 64, () -> h.d().headlessState().toString());

        h.press("start");
        h.frames(80);
        for (String direction : braceletCursorMoves) {
            h.press(direction);
            h.frames(20);
        }
        h.press("b");
        h.frames(4);
        h.press("start");
        h.frames(80);
        assertEquals(InventoryItem.POWER_BRACELET.romValue(), player.inventory().itemB());
        lift(h, "left", "right");
        x(h, 40);
        faceSign(h, 234, 0xAA);
    }

    static void replayRemainingSignsAndLesson(
            TradeSequenceHarness h, boolean fundedApproach, int expectedRupees, int expectedSongFlags) {
        var player = h.d().playerState();
        // Clear the landing rock so Link can line up the return shot.
        x(h, 56);
        lift(h, "up", "down");
        y(h, 229);
        walk(h, "right", 2);
        h.press("a");
        h.frames(65);
        assertTrue(coordinate(h, true) > 130, () -> h.d().headlessState().toString());

        x(h, 136);
        if (fundedApproach) {
            // Stay east of the Bush Crawler until the shallow-water lane.
            y(h, 176);
            x(h, 104);
            y(h, 160);
        } else {
            y(h, 208);
            x(h, 104);
            y(h, 192);
            x(h, 72);
            y(h, 176);
        }
        x(h, 56);
        y(h, 64);
        x(h, 40);
        faceSign(h, 58, 0xAB);

        // Follow the upper passage to reach the sixth sign from below.
        x(h, 72);
        y(h, 34);
        x(h, 215);
        y(h, 62);
        x(h, 200);
        faceSign(h, 58, 0xA9);

        x(h, 216);
        y(h, 208);
        x(h, 200);
        faceSign(h, 202, 0xAB);

        if (fundedApproach) {
            // Recover from the Zol's recoil before crossing to the next sign.
            h.frames(13);
            x(h, 221);
            y(h, 202);
            h.press("right");
            h.press("a");
            h.frames(40);
        }
        x(h, 280);
        faceSign(h, 202, 0xAA);

        x(h, 296);
        y(h, 176);
        x(h, 280);
        y(h, 80);
        faceSign(h, 74, 0xAC);

        x(h, 184);
        y(h, 64);
        x(h, 136);
        y(h, 80);
        x(h, 120);
        faceSign(h, 74, 0xA9);

        x(h, 136);
        y(h, 112);
        x(h, 120);
        faceSign(h, 106, 0xAB);

        x(h, 216);
        y(h, 122);
        x(h, 264);
        faceSign(h, 106, 0xA9);

        x(h, 248);
        y(h, 192);
        lift(h, "right", "left");
        x(h, 264);
        faceSign(h, 186, 0xAC);

        x(h, 216);
        y(h, 160);
        x(h, 40);
        y(h, 192);
        x(h, 24);
        faceSign(h, 186, 0xAE);

        x(h, 40);
        y(h, 156);
        x(h, 136);
        walk(h, "down", 30);
        h.frames(100);
        var session = h.d().roomSession();
        assertEquals(0x11, session.rooms().mapId(), () -> h.d().headlessState().toString());
        assertEquals(0xFB, session.rooms().currentRoomId());
        walk(h, "left", 56);
        h.game.headlessButton("up", true);
        assertTrue(h.runUntilDialog(80), () -> h.d().headlessState().toString());
        h.game.headlessButton("up", false);
        expect(h, 0xDC, 1);
        expect(h, 0xDD, 2100);
        assertEquals(expectedRupees, player.wallet().rupees());
        expect(h, 0xDF, 150);
        expect(h, 0xE0, 20);
        assertEquals(expectedSongFlags, player.progression().ocarinaSongFlags());
        assertEquals(2, player.progression().selectedSongIndex());
        assertEquals(expectedRupees, player.wallet().rupees());
        assertTrue(player.vitals().health() > 0);
    }

    static void exitLesson(TradeSequenceHarness h) {
        var session = h.d().roomSession();
        y(h, 110);
        x(h, 136);
        walk(h, "down", 30);
        h.frames(100);
        assertEquals(Warp.CATEGORY_OVERWORLD, session.rooms().mapCategory(), () -> h.d().headlessState()
                .toString());
        assertEquals(0xD4, session.rooms().currentRoomId());
        assertEquals(136, h.d().link().position().romEntityX());
        assertEquals(48, h.d().link().position().romEntityY());
    }

    private static void travelFromLessonToMountainCrystal(TradeSequenceHarness h, boolean postTower) {
        var game = h.game;
        var player = h.d().playerState();
        exitLesson(h);

        // Leave the maze by its north approach and jump the entrance pits.
        waypoint(h, 0xD4, 104, 48);
        waypoint(h, 0xD4, 104, 32);
        waypoint(h, 0xD4, 56, 32);
        waypoint(h, 0xC4, 56, 80);
        waypoint(h, 0xC4, 72, 80);
        waypoint(h, 0xB4, 72, 112);
        h.press("start");
        h.frames(80);
        h.press("left");
        h.frames(40);
        h.press("a");
        h.frames(40);
        h.press("start");
        h.frames(80);
        assertEquals(InventoryItem.ROCS_FEATHER.romValue(), player.inventory().itemA());
        waypoint(h, 0xB4, 111, 85);
        game.headlessButton("up", true);
        game.headlessButton("right", true);
        h.press("a");
        h.frames(12);
        game.headlessButton("right", false);
        h.frames(28);
        game.headlessButton("up", false);
        h.frames(16);
        waypoint(h, 0xA4, 120, 96);
        waypoint(h, 0xA4, 88, 96);
        waypoint(h, 0xA4, 88, 32);
        waypoint(h, 0xA4, 120, 32);
        waypoint(h, 0x94, 120, 112);
        waypoint(h, 0x94, 120, 48);
        h.press("start");
        h.frames(80);
        h.press("right");
        h.frames(40);
        h.press("b");
        h.frames(40);
        h.press("start");
        h.frames(80);
        assertEquals(InventoryItem.POWER_BRACELET.romValue(), player.inventory().itemB());

        for (int col : new int[] {104, 88}) {
            waypoint(h, 0x94, col, 48);
            lift(h, "left", "right");
        }
        for (int col : new int[] {104, 88, 72}) {
            waypoint(h, 0x93, col, 48);
            lift(h, "left", "right");
        }
        waypoint(h, 0x92, 24, 48);

        // Rejoin the forest and Tal Tal Heights approach used by the Ballad-to-D4 replay.
        waypoint(h, 0xA2, 24, 26);
        waypoint(h, 0xA1, 120, 26);
        waypoint(h, 0xA1, 120, 72);
        waypoint(h, 0xA1, 88, 72);
        waypoint(h, 0xA1, 88, 90);
        waypoint(h, 0xA0, 148, 90);
        waypoint(h, 0xA0, 148, 28);
        waypoint(h, 0xA0, 104, 28);
        waypoint(h, 0x90, 104, 62);
        lift(h, "up", "down");
        waypoint(h, 0x80, 104, 120);
        if (h.runUntilDialog(90)) h.finishDialog(0);
        waypoint(h, 0x70, 104, 64);
        waypoint(h, 0x60, 104, 32);
        waypoint(h, 0x61, 88, 32);
        waypoint(h, 0x61, 88, 88);
        waypoint(h, 0x62, 56, 88);
        waypoint(h, 0x52, 56, 64);
        waypoint(h, 0x52, 88, 64);
        waypoint(h, 0x42, 88, 88);
        waypoint(h, 0x42, 120, 88);
        waypoint(h, 0x42, 120, 56);
        waypoint(h, 0x43, 104, 56);
        waypoint(h, 0x43, 104, 96);
        waypoint(h, 0x44, 24, 96);
        waypoint(h, 0x44, 24, 80);
        jump(h, "right", 32);
        walk(h, "right", 8);
        if (h.runUntilDialog(60)) h.finishDialog(0);
        waypoint(h, 0x44, 72, 80);
        waypoint(h, 0x44, 72, 64);
        jump(h, "up", 32);
        waypoint(h, 0x34, 72, 112);
        waypoint(h, 0x34, 88, 96);
        waypoint(h, 0x34, 120, 96);
        waypoint(h, 0x34, 120, 80);
        waypoint(h, 0x35, 24, 80);
        waypoint(h, 0x35, 24, 96);
        waypoint(h, 0x35, 40, 96);
        waypoint(h, 0x35, 40, 112);
        waypoint(h, 0x35, 123, 112);
        waypoint(h, 0x35, 123, 92);
        waypoint(h, 0x36, 136, 92);
        waypoint(h, 0x26, 136, 91);
        waypoint(h, 0x26, 55, 91);
        waypoint(h, 0x26, 55, 106);
        waypoint(h, 0x25, 56, 106);
        waypoint(h, 0x25, 56, 80);
        lift(h, "up", "down");
        waypoint(h, 0x25, 56, 64);
        lift(h, "up", "down");
        waypoint(h, 0x25, 56, 28);
        waypoint(h, 0x25, 136, 28);
        waypoint(h, 0x25, 136, 40);
        waypoint(h, 0x26, 136, 40);
        waypoint(h, 0x27, 88, 40);
        waypoint(h, 0x17, 88, 75);
        waypoint(h, 0x17, 88, 64);
        lift(h, "left", "right");
        waypoint(h, 0x17, 56, 64);
        approachMountainCrystal(h, postTower);
    }

    private static void approachMountainCrystal(TradeSequenceHarness h, boolean equipSword) {
        var session = h.d().roomSession();
        walk(h, "up", 30);
        h.frames(100);
        assertEquals(0x0A, session.rooms().mapId(), () -> h.d().headlessState().toString());
        assertEquals(0xB6, session.rooms().currentRoomId());
        y(h, 74);
        walk(h, "right", 145);
        h.frames(65);
        assertEquals(0xB7, session.rooms().currentRoomId());
        if (equipSword) equip(h, InventoryItem.SWORD, "a", "left", "down");
        x(h, 40);
        walk(h, "up", 60);
        walk(h, "right", 45);
        x(h, 72);
        y(h, 42);
        walk(h, "right", 5);
        assertCrystalIntact(h);
    }

    private static void verifyCrystalStopsFeatherJump(TradeSequenceHarness h) {
        // The crystal at the east edge of this ledge stops the Feather jump.
        jump(h, "right", 28);
        assertRoom(h, 0x0A, 0xB7);
        assertTrue(coordinate(h, true) < 88, () -> h.d().headlessState().toString());
        assertCrystalIntact(h);
    }

    private static void crossMountainCaves(TradeSequenceHarness h, boolean withRooster) {
        var room = h.d().roomSession().rooms().requireActiveRoom();
        h.press("a");
        h.frames(24);
        assertEquals(0x0D, room.roomObjectsArea()[ROOM_OBJECTS_BASE + 0x25], () -> h.d().headlessState()
                .toString());
        // Push the blocks east and south to reach the staircase into B8.
        walk(h, "right", 110);
        walk(h, "down", 110);
        walk(h, "right", 20);
        h.frames(65);
        assertRoom(h, 0x0A, 0xB8);
        walk(h, "right", 130);
        h.frames(60);
        assertRoom(h, 0x0A, 0xB9);
        walk(h, "right", 60);
        h.frames(60);
        if (withRooster) {
            x(h, 104);
            walk(h, "down", 35);
            h.frames(65);
        } else {
            walk(h, "down", 20);
            h.frames(60);
            walk(h, "right", 80);
            h.frames(60);
        }
        assertRoom(h, 0x0A, 0xBA);
        walk(h, "right", 45);
        h.frames(60);
        assertRoom(h, 0x0A, 0xBB);
        // The lower lip of the pit is narrow. Jump diagonally onto the exit floor.
        if (!withRooster) equip(h, InventoryItem.ROCS_FEATHER, "b");
        y(h, 80);
        x(h, 36);
        y(h, 93);
        x(h, 48);
        h.game.headlessButton("right", true);
        h.game.headlessButton("down", true);
        h.press("b");
        h.frames(33);
        h.game.headlessButton("right", false);
        h.game.headlessButton("down", false);
        h.frames(15);
        x(h, 76);
        walk(h, "down", 25);
        h.frames(100);
        assertRoutePosition(h, 0, 0x18, 104, 18);
    }

    private static void crossToEastShelf(TradeSequenceHarness h, String... bootsCursorMoves) {
        // Re-enter the shelf exit to line up the eastbound Boots dash.
        walk(h, "up", 40);
        h.frames(100);
        assertRoom(h, 0x0A, 0xBB);
        equip(h, InventoryItem.PEGASUS_BOOTS, "b", bootsCursorMoves);
        y(h, 107);
        walk(h, "right", 1);
        walk(h, "b", 80);
        h.frames(65);
        assertRoom(h, 0x0A, 0xBC);
        walk(h, "right", 1);
        walk(h, "b", 47);
        x(h, 41);
        walk(h, "down", 30);
        h.frames(100);
        assertRoutePosition(h, 0, 0x18, 136, 18);
    }

    private static void swimToMountainBridges(TradeSequenceHarness h, boolean drainedWaterfall) {
        // Swim east to the long ladder, then return west on the upper bridges.
        waypoint(h, 0x18, 136, 58);
        waypoint(h, 0x19, 40, 58);
        waypoint(h, 0x19, 40, 89);
        waypoint(h, 0x1A, 120, 89);
        if (drainedWaterfall) {
            waypoint(h, 0x1A, 120, 98);
            waypoint(h, 0x1B, 128, 98);
            waypoint(h, 0x1C, 56, 98);
        } else {
            // Stay in the swim lane below the active waterfall.
            waypoint(h, 0x1B, 75, 88);
            waypoint(h, 0x1B, 75, 92);
            waypoint(h, 0x1C, 56, 92);
        }
        walk(h, "up", 220);
        h.frames(70);
        assertRoom(h, 0, 0x0C);
        waypoint(h, 0x0C, 56, 101);
        waypoint(h, 0x0B, 148, 102);
        walk(h, "left", 50);
        waypoint(h, 0x0A, 148, 112);
        h.frames(70);
        assertRoom(h, 0, 0x0A);
    }

    private static void traverseWesternMountain(TradeSequenceHarness h) {
        // Climb above the henhouse and hook the $C8 anchors across the two broken bridges.
        waypoint(h, 0x0A, 148, 122);
        waypoint(h, 0x0A, 72, 122);
        waypoint(h, 0x0A, 72, 54);
        waypoint(h, 0x09, 148, 54);
        equip(h, InventoryItem.HOOKSHOT, "b", "up", "up");
        waypoint(h, 0x09, 148, 48);
        waypoint(h, 0x09, 113, 48);
        walk(h, "b", 90);
        waypoint(h, 0x09, 26, 57);
        waypoint(h, 0x08, 138, 57);
        waypoint(h, 0x08, 138, 48);
        walk(h, "left", 16);
        walk(h, "b", 100);
        waypoint(h, 0x08, 26, 57);
        waypoint(h, 0x07, 68, 57);
        waypoint(h, 0x07, 68, 80);
        walk(h, "left", 1);
        walk(h, "a", 20);
        walk(h, "left", 25);
        h.frames(65);
        assertRoutePosition(h, 0x0A, 0xEE, 120, 48);

        // Follow MapLayout10 west and use the $ED stair to pass the wall into $EC.
        walk(h, "down", 8);
        walk(h, "left", 180);
        h.frames(55);
        assertRoom(h, 0x0A, 0xED);
        x(h, 72);
        walk(h, "down", 10);
        h.frames(65);
        assertRoutePosition(h, 0x0A, 0xEC, 104, 48);
        x(h, 20);
        y(h, 56);
        walk(h, "left", 105);
        h.frames(55);
        assertRoom(h, 0x0A, 0xEB);
        y(h, 72);
        x(h, 116);
        walk(h, "left", 1);
        walk(h, "b", 100);
        x(h, 20);
        y(h, 60);
        walk(h, "left", 100);
        h.frames(55);
        assertRoom(h, 0x0A, 0xEA);
        y(h, 80);
        x(h, 104);
        y(h, 90);
        x(h, 70);
        y(h, 112);
        x(h, 80);
        walk(h, "down", 32);
        h.frames(55);
        assertRoutePosition(h, 0, 0x15, 136, 64);
    }

    private static void enterFlameCave(TradeSequenceHarness h) {
        // The ladder in $14 connects the lower trail with the westbound upper ridge.
        waypoint(h, 0x15, 136, 96);
        waypoint(h, 0x14, 114, 96);
        waypoint(h, 0x14, 107, 90);
        waypoint(h, 0x14, 72, 90);
        waypoint(h, 0x14, 72, 44);
        waypoint(h, 0x15, 72, 44);
        walk(h, "up", 135);
        h.frames(55);
        assertRoom(h, 0, 0x05);
        waypoint(h, 0x04, 116, 106);
        waypoint(h, 0x04, 116, 88);
        waypoint(h, 0x04, 52, 88);
        waypoint(h, 0x04, 52, 104);
        waypoint(h, 0x03, 120, 104);
        walk(h, "down", 100);
        h.frames(55);
        assertRoom(h, 0, 0x13);

        equip(h, InventoryItem.BOMBS, "a", "down", "right");
        waypoint(h, 0x13, 120, 80);
        waypoint(h, 0x13, 100, 80);
        waypoint(h, 0x13, 100, 94);
        waypoint(h, 0x13, 72, 94);
        waypoint(h, 0x13, 72, 64);
        waypoint(h, 0x13, 88, 64);
        waypoint(h, 0x13, 88, 28);
        var objects = h.d().roomSession().rooms().requireActiveRoom().roomObjectsArea();
        assertEquals(0xBA, objects[ROOM_OBJECTS_BASE + 5]);
        walk(h, "a", 2);
        h.frames(115);
        walk(h, "up", 28);
        h.frames(65);
        walk(h, "a", 2);
        h.frames(130);
        assertRoom(h, 0, 0x13);
        assertEquals(0xE1, objects[ROOM_OBJECTS_BASE + 5]);
        walk(h, "up", 30);
        h.frames(65);
        assertRoutePosition(h, 0x1F, 0xFE, 112, 124);
    }

    private static void crossFlameStream(TradeSequenceHarness h) {
        equip(h, InventoryItem.SWORD, "a");
        equip(h, InventoryItem.SHIELD, "b", "down");
        var d = h.d();
        var session = d.roomSession();
        var player = d.playerState();
        assertEquals(2, player.equipmentLevels().shieldLevel());
        y(h, 90);
        x(h, 135);
        assertRoutePosition(h, 0x1F, 0xFE, 135, 90);

        int health = player.vitals().health();
        boolean blocked = false;
        boolean split = false;
        boolean turned = false;
        h.game.headlessButton("up", true);
        h.game.headlessButton("b", true);
        try {
            for (int frame = 0; frame < 650; frame++) {
                h.frames(1);
                assertEquals(health, player.vitals().health());
                assertEquals(0, player.vitals().subtractHealthBuffer());
                if (session.rooms().currentRoomId() != 0xEE) continue;
                assertRoom(h, 0x1F, 0xEE);
                boolean recoil = d.link().status().ignoringContactCollisions();
                if (recoil && !blocked) {
                    assertRoutePosition(h, 0x1F, 0xEE, 135, 72);
                    blocked = true;
                }
                split |= session.rooms().requireActiveRoom().entities().loadedEntities().stream()
                                .filter(e -> e.type() == ENTITY_FLAME_SHOOTER
                                        && e.spriteDefinition().address()
                                                == RomSymbols.Unknown046SpriteVariants.address())
                                .count()
                        >= 2;
                if (!turned && d.link().position().romEntityY() <= 38 && recoil) {
                    h.game.headlessButton("up", false);
                    h.game.headlessButton("left", true);
                    turned = true;
                }
                if (turned && d.link().position().romEntityX() <= 96) {
                    assertTrue(blocked && split);
                    assertRoutePosition(h, 0x1F, 0xEE, 96, 39);
                    return;
                }
            }
            throw new AssertionError("Flame stream crossing did not finish: " + d.headlessState());
        } finally {
            h.game.headlessButton("up", false);
            h.game.headlessButton("left", false);
            h.game.headlessButton("b", false);
        }
    }

    private static void openAndEnterTurtleRock(TradeSequenceHarness h) {
        walk(h, "left", 100);
        walk(h, "down", 32);
        walk(h, "left", 100);
        walk(h, "up", 24);
        h.frames(61);
        assertRoutePosition(h, 0, 0x03, 72, 80);
        walk(h, "down", 33);
        walk(h, "left", 120);
        h.frames(50);
        assertRoom(h, 0, 0x02);
        walk(h, "left", 48);
        walk(h, "down", 110);
        assertRoom(h, 0, 0x12);
        // Break the Like Like grab before heading west.
        walk(h, "b", 60);
        walk(h, "left", 160);
        assertRoom(h, 0, 0x11);
        walk(h, "left", 215);
        h.frames(80);
        assertRoom(h, 0, 0x10);

        waypoint(h, 0x10, 88, 64);
        waypoint(h, 0x10, 88, 81);
        walk(h, "up", 1);
        equip(h, InventoryItem.OCARINA, "b", "up", "up");
        var session = h.d().roomSession();
        var progress = h.d().playerState().progression();
        var head = h.entity(ENTITY_TURTLE_ROCK_HEAD);
        assertNotNull(head);
        assertEquals(1, session.entityState().entityHealth(head.slot()));
        assertEquals(0, session.dungeon().overworldRoomStatusSnapshot()[0x10] & 0x20);
        assertEquals(5, progress.ocarinaSongFlags());
        assertEquals(2, progress.selectedSongIndex());
        h.press("b");
        assertTrue(session.transitions().ocarinaPlaying());
        h.frames(1);
        assertEquals(16, session.entityState().entityHealth(head.slot()));
        TurtleRockEntranceTest.defeatAwakenedHead(h.game);
        assertNull(h.entity(ENTITY_TURTLE_ROCK_HEAD));
        waypoint(h, 0x10, 88, h.d().link().position().romEntityY());
        walk(h, "up", 120);
        h.frames(180);
        assertRoutePosition(h, 0x07, 0x5D, 80, 124);
        assertTrue(h.d().headlessState().dialog());
        h.finishDialog(0);
        assertFalse(h.d().headlessState().dialog());
    }

    private static void assertRoom(TradeSequenceHarness h, int map, int room) {
        var rooms = h.d().roomSession().rooms();
        assertEquals(map, rooms.mapId(), () -> h.d().headlessState().toString());
        assertEquals(room, rooms.currentRoomId(), () -> h.d().headlessState().toString());
    }

    private static void equip(TradeSequenceHarness h, InventoryItem item, String button, String... directions) {
        h.press("start");
        h.frames(80);
        for (String direction : directions) {
            h.press(direction);
            h.frames(20);
        }
        h.press(button);
        h.frames(40);
        h.press("start");
        h.frames(80);
        var inventory = h.d().playerState().inventory();
        assertEquals(item.romValue(), button.equals("a") ? inventory.itemA() : inventory.itemB());
    }

    private static void assertCrystalIntact(TradeSequenceHarness h) {
        var room = h.d().roomSession().rooms().requireActiveRoom();
        assertEquals(0xDD, room.roomObjectsArea()[ROOM_OBJECTS_BASE + 0x25]);
    }

    private static void expect(TradeSequenceHarness h, int dialog, int frames) {
        assertTrue(h.runUntilDialog(frames), () -> h.d().headlessState().toString());
        assertTrue(h.showsDialog(dialog), () -> h.lastComparison);
        h.finishDialog(0);
    }

    private static void lift(TradeSequenceHarness h, String toward, String away) {
        h.game.headlessButton("b", true);
        walk(h, toward, 8);
        walk(h, away, 12);
        h.game.headlessButton("b", false);
        assertTrue(h.d().link().actions().isCarryingLiftedObject(), () -> h.d().headlessState()
                .toString());
        h.frames(25);
        h.press("b");
        h.frames(30);
        assertFalse(h.d().link().actions().isCarryingLiftedObject());
    }

    private static void jump(TradeSequenceHarness h, String direction, int frames) {
        h.game.headlessButton(direction, true);
        h.press("a");
        h.frames(frames - 1);
        h.game.headlessButton(direction, false);
        h.frames(1);
    }

    private static void faceSign(TradeSequenceHarness h, int y, int dialog) {
        y(h, y + 3);
        walk(h, "up", 3);
        read(h, dialog);
    }

    private static void read(TradeSequenceHarness h, int dialog) {
        h.press("a");
        assertTrue(h.showsDialog(0x100 + dialog), () -> h.d().headlessState() + " " + h.lastComparison);
        h.finishDialog(0);
        h.frames(20);
    }

    private static void waypoint(TradeSequenceHarness h, int room, int targetX, int targetY) {
        x(h, targetX + 160 * ((room & 15) - 4));
        y(h, targetY + 128 * ((room >> 4) - 12));
    }

    private static void x(TradeSequenceHarness h, int target) {
        move(h, target, true);
    }

    private static void y(TradeSequenceHarness h, int target) {
        move(h, target, false);
    }

    private static void move(TradeSequenceHarness h, int target, boolean horizontal) {
        int start = coordinate(h, horizontal);
        if (start == target) return;
        int direction = Integer.signum(target - start);
        String key = horizontal ? (direction > 0 ? "right" : "left") : (direction > 0 ? "down" : "up");
        h.game.headlessButton(key, true);
        for (int frame = 0; frame < 350 && (coordinate(h, horizontal) - target) * direction < 0; frame++) {
            h.frames(1);
        }
        h.game.headlessButton(key, false);
        h.frames(1);
        assertTrue(
                Math.abs(coordinate(h, horizontal) - target) <= 2,
                () -> key + " to " + target + " from " + start + " " + h.d().headlessState());
    }

    // Overworld waypoints use one coordinate space across room seams.
    private static int coordinate(TradeSequenceHarness h, boolean horizontal) {
        int room = h.d().roomSession().rooms().currentRoomId();
        var position = h.d().link().position();
        if (h.d().roomSession().rooms().mapCategory() != Warp.CATEGORY_OVERWORLD) {
            return horizontal ? position.romEntityX() : position.romEntityY();
        }
        return horizontal
                ? position.romEntityX() + 160 * ((room & 15) - 4)
                : position.romEntityY() + 128 * ((room >> 4) - 12);
    }

    private static void walk(TradeSequenceHarness h, String key, int frames) {
        var buttons = key.split("\\+", -1);
        for (String button : buttons) h.game.headlessButton(button, true);
        h.frames(frames);
        for (String button : buttons) h.game.headlessButton(button, false);
        h.frames(1);
    }
}
