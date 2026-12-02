package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.state.FollowerFlags;
import linksawakening.state.InventoryItem;
import linksawakening.testing.RequiresRom;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class GhostEscortTest {
    private TradeSequenceHarness h;

    @Test
    void escortThenTravelFromGraveToDungeonEntrance() throws Exception {
        h = TradeSequenceHarness.newGame();
        try (var game = h.game) {
            var rooms = game.diagnostics().roomSession();
            var progress = h.d().playerState().progression();
            var player = h.d().playerState();
            player.vitals().setMaxHearts(8);
            player.vitals().setHealth(64);
            player.inventory().setItemB(InventoryItem.OCARINA.romValue());
            player.inventory().setItemA(InventoryItem.POWER_BRACELET.romValue());
            player.equipmentLevels().setPowerBraceletLevel(1);
            progress.setOcarinaSongFlags(2);
            progress.setSelectedSongIndex(1);
            progress.setHasFlippers(true);
            var instruments = rooms.dungeon().dungeonProgressFlagsSnapshot();
            for (int i = 0; i < 4; i++) instruments[i] = 2;
            rooms.dungeon().restoreDungeonProgressFlags(instruments);
            stage(0xF6, 148, 64);
            rooms.story().restoreFollowers(new FollowerFlags(false, 2, false, false), 1, 148, 64);
            untilRoom("right", 0xF7, 100);
            h.frames(65);
            assertEquals(1, rooms.story().followingNpcState().ghostFollowingState());
            assertNull(h.entity(0xD4));
            hold("left", 65);
            assertRoom(0xF6);
            assertNotNull(h.entity(0xD4));
            hold("down", 14);
            hold("left", 55);
            dialog(0x213, 12);
            moveX(0x58);
            untilRoom("up", 0xE3, 120);
            dialog(0x214, 1200);
            dialog(0x215, 220);
            untilRoom(null, 0xF6, 120);
            h.frames(100);
            assertTrue(rooms.story().followingNpcState().ghostSeeksGrave());
            assertEquals(0x20, houseBits());

            h.press("b");
            untilRoom(null, 0x45, 700);
            h.frames(75);
            moveX(72);
            moveY(60);
            lift("left", "right");
            untilRoom("left", 0x44, 220);
            h.frames(64);
            moveX(120);
            untilRoom("down", 0x54, 200);
            h.frames(64);
            untilRoom("down", 0x64, 240);
            h.frames(64);
            hold("down", 120);
            lift("down", "up");
            untilRoom("down", 0x74, 140);
            h.frames(64);
            moveY(44);
            moveX(56);
            untilRoom("up", 0x64, 140);
            hold("up", 65);
            dialog(0x216, 500);
            h.frames(40);
            assertEquals(0x60, houseBits());
            assertEquals(0, rooms.story().followingNpcState().ghostFollowingState());
            assertFalse(rooms.story().followingNpcState().ghostSeeksGrave());
            assertNull(h.entity(0xD4));

            travelFromGraveToShore();
            assertRoom(0xD8);
            assertFalse(h.d().link().motion().isSwimming(), this::state);
            assertEquals(0x60, houseBits());
            moveY(120);
            untilRoom("right", 0xD9, 450);
            h.frames(64);
            moveY(96);
            moveX(40);
            h.frames(20);
            assertTrue(h.d().link().motion().isSwimming());
            h.press("b");
            untilRoom(null, 0xC0, 120);
            assertEquals(0x11, rooms.rooms().mapId());
            assertEquals(Warp.CATEGORY_SIDESCROLL, rooms.rooms().mapCategory());
            assertEquals(0x30, x());
            assertEquals(0x14, y());
            h.frames(60);
            moveY(94);
            untilRoom("right", 0xC1, 500);
            assertEquals(0x11, rooms.rooms().mapId());
            h.frames(60);
            moveX(0x58);
            untilRoom("up", 0xD9, 450);
            assertEquals(0x48, x());
            h.frames(60);
            moveX(0x58);
            untilRoom("up", 0xA1, 180);
            assertEquals(4, rooms.rooms().mapId());
            assertEquals(80, x());
            assertEquals(124, y());
            assertEquals(0x60, houseBits());
            assertEquals(0, rooms.story().followingNpcState().ghostFollowingState());
            assertFalse(rooms.story().followingNpcState().ghostSeeksGrave());
        }
    }

    @Test
    void ghostRefusesTheDungeonDoorWhileFollowing() throws Exception {
        h = TradeSequenceHarness.newGame();
        try (var game = h.game) {
            var rooms = game.diagnostics().roomSession();
            h.d().playerState().progression().setHasFlippers(true);
            rooms.story().restoreFollowers(new FollowerFlags(false, 1, false, false), 1, 88, 76);
            stage(0xD9, 88, 76);
            hold("up", 30);
            dialog(0x212, 40);
            assertRoom(0xD9);
        }
    }

    @Test
    void surfHarpArmsGhostAndKeepsItPendingAtTheWaterfall() throws Exception {
        h = TradeSequenceHarness.newGame();
        try (var game = h.game) {
            var rooms = game.diagnostics().roomSession();
            rooms.dungeon().restoreDungeonProgressFlags(new byte[8]);
            game.debugTeleport(new Warp(1, 3, 0x62, 72, 64, -1));
            hold("up", 32);
            for (int i = 0; i < 1800 && room() == 0x62; i++) {
                if (h.d().dialogController().isActive()) h.finishDialog(0);
                else h.frames(1);
            }
            assertRoom(0x2B);
            assertEquals(2, rooms.dungeon().dungeonProgressFlagsSnapshot()[3] & 2);
            assertEquals(2, rooms.story().followingNpcState().ghostFollowingState());
        }
    }

    private void travelFromGraveToShore() {
        travel("down", 0x74);
        moveY(48);
        moveX(104);
        moveY(32);
        moveX(120);
        travel("up", 0x64);
        lift("up", "down");
        travel("up", 0x54);
        travel("up", 0x44);
        moveY(64);
        travel("right", 0x45);
        moveX(40);
        lift("right", "left");
        moveX(104);
        moveY(80);
        travel("right", 0x46);
        lift("right", "left");
        moveX(40);
        travel("up", 0x36);
        moveY(96);
        travel("left", 0x35);
        moveX(72);
        moveY(112);
        moveX(40);
        moveY(96);
        moveX(24);
        travel("up", 0x25);
        moveY(112);
        moveX(10);
        moveY(80);
        moveX(56);
        lift("up", "down");
        moveY(62);
        lift("up", "down");
        moveY(32);
        moveX(120);
        moveY(48);
        travel("right", 0x26);
        travel("right", 0x27);
        moveX(56);
        moveY(32);
        travel("right", 0x28);
        moveX(24);
        moveY(96);
        moveX(72);
        lift("right", "left");
        moveX(150);
        moveY(112);
        travel("right", 0x29);
        moveX(24);
        travel("down", 0x39);
        moveY(64);
        moveX(136);
        moveY(48);
        travel("right", 0x3A);
        travel("right", 0x3B);
        moveX(72);
        moveY(112);
        moveX(120);
        travel("down", 0x4B);
        travel("down", 0x5B);
        travel("down", 0x6B);
        moveY(32);
        moveX(136);
        travel("down", 0x7B);
        travel("down", 0x8B);
        travel("down", 0x9B);
        moveY(64);
        moveX(92);
        moveY(32);
        moveX(40);
        moveY(64);
        travel("left", 0x9A);
        moveX(104);
        moveY(80);
        travel("left", 0x99);
        moveX(136);
        moveY(96);
        moveX(120);
        travel("down", 0xA9);
        moveY(64);
        moveX(72);
        travel("down", 0xB9);
        moveY(48);
        moveX(56);
        moveY(112);
        travel("left", 0xB8);
        moveX(136);
        travel("down", 0xC8);
        moveY(48);
        travel("right", 0xC9);
        moveX(24);
        moveY(80);
        travel("down", 0xD9);
        moveX(10);
        moveY(120);
        travel("left", 0xD8);
        moveX(92);
        moveY(94);
    }

    private void travel(String direction, int targetRoom) {
        untilRoom(direction, targetRoom, 450);
        h.frames(64);
    }

    private void stage(int room, int x, int y) {
        h.game.debugTeleport(new Warp(0, 0, room, x, y, -1));
    }

    private int houseBits() {
        return h.d().roomSession().dungeon().indoorARoomStatusSnapshot()[0xE3] & 0x60;
    }

    private int x() {
        return h.d().link().position().romEntityX();
    }

    private void lift(String toward, String away) {
        hold(toward, 12);
        h.game.headlessButton("a", true);
        hold(toward, 4);
        hold(away, 30);
        h.game.headlessButton("a", false);
        assertTrue(h.d().link().actions().isCarryingLiftedObject(), this::state);
        h.frames(2);
        h.press("a");
        h.frames(30);
    }

    private int y() {
        return h.d().link().position().romEntityY();
    }

    private void moveY(int target) {
        int sign = Integer.compare(target, y());
        String key = sign > 0 ? "down" : "up";
        h.game.headlessButton(key, true);
        for (int i = 0; i < 320 && (target - y()) * sign > 0; i++) h.frames(1);
        h.game.headlessButton(key, false);
        assertTrue(Math.abs(target - y()) <= 1, this::state);
    }

    private void moveX(int target) {
        int sign = Integer.compare(target, x());
        String key = sign > 0 ? "right" : "left";
        h.game.headlessButton(key, true);
        for (int i = 0; i < 320 && (target - x()) * sign > 0; i++) h.frames(1);
        h.game.headlessButton(key, false);
        assertTrue(Math.abs(target - x()) <= 1, this::state);
    }

    private void hold(String button, int n) {
        h.game.headlessButton(button, true);
        h.frames(n);
        h.game.headlessButton(button, false);
    }

    private String state() {
        return h.d().headlessState().toString() + " ROM xy " + x() + ","
                + h.d().link().position().romEntityY() + " ghost " + h.entity(0xD4);
    }

    private int room() {
        return h.d().roomSession().rooms().currentRoomId();
    }

    private void assertRoom(int room) {
        assertEquals(room, room(), this::state);
    }

    private void untilRoom(String key, int target, int limit) {
        if (key != null) h.game.headlessButton(key, true);
        for (int i = 0; i < limit && room() != target; i++) h.frames(1);
        if (key != null) h.game.headlessButton(key, false);
        assertRoom(target);
    }

    private void dialog(int id, int limit) {
        assertTrue(h.runUntilDialog(limit), this::state);
        assertTrue(h.showsDialog(id), () -> h.lastComparison);
        h.finishDialog(0);
    }
}
