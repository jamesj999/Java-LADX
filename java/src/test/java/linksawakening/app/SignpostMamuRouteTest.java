package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.state.InventoryItem;
import linksawakening.testing.RequiresRom;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class SignpostMamuRouteTest {
    @Test
    void walkTheMazeAndLearnFrogsSong() throws Exception {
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
            // Start at the first sign with the traversal items already collected.
            game.debugTeleport(new Warp(0, 0, 0xC4, 88, 122, -1));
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
            h.press("b");
            h.frames(4);
            h.press("start");
            h.frames(80);
            assertEquals(
                    InventoryItem.POWER_BRACELET.romValue(), player.inventory().itemB());
            lift(h, "left", "right");
            x(h, 40);
            faceSign(h, 234, 0xAA);
            // Clear the landing rock so Link can line up the return shot.
            x(h, 56);
            lift(h, "up", "down");
            y(h, 229);
            walk(h, "right", 2);
            h.press("a");
            h.frames(65);
            assertTrue(coordinate(h, true) > 130, () -> h.d().headlessState().toString());

            x(h, 136);
            y(h, 208);
            x(h, 104);
            y(h, 192);
            x(h, 72);
            y(h, 176);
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
            assertEquals(
                    0x11, session.rooms().mapId(), () -> h.d().headlessState().toString());
            assertEquals(0xFB, session.rooms().currentRoomId());
            walk(h, "left", 56);
            h.game.headlessButton("up", true);
            assertTrue(h.runUntilDialog(80), () -> h.d().headlessState().toString());
            h.game.headlessButton("up", false);
            expect(h, 0xDC, 1);
            expect(h, 0xDD, 2100);
            assertEquals(0, player.wallet().rupees());
            expect(h, 0xDF, 150);
            expect(h, 0xE0, 20);
            assertEquals(5, player.progression().ocarinaSongFlags());
            assertEquals(2, player.progression().selectedSongIndex());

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
        }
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

    // Waypoints use one coordinate space across the four overworld rooms.
    private static int coordinate(TradeSequenceHarness h, boolean horizontal) {
        int room = h.d().roomSession().rooms().currentRoomId();
        var position = h.d().link().position();
        return horizontal
                ? position.romEntityX() + 160 * ((room & 15) - 4)
                : position.romEntityY() + 128 * ((room >> 4) - 12);
    }

    private static void walk(TradeSequenceHarness h, String key, int frames) {
        h.game.headlessButton(key, true);
        h.frames(frames);
        h.game.headlessButton(key, false);
        h.frames(1);
    }
}
