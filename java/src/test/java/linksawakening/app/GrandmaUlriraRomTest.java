package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.testing.RequiresRom;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class GrandmaUlriraRomTest {
    private static final int GRANDMA = 0x75;

    private static void stage(TradeSequenceHarness h, int room, int flags, int item, int bowWow) {
        var dungeon = h.d().roomSession().dungeon();
        var progress = dungeon.dungeonProgressFlagsSnapshot();
        progress[4] = (byte) flags;
        dungeon.restoreDungeonProgressFlags(progress);
        h.d().playerState().progression().setTradeSequenceItem(item);
        h.d().roomSession().story().setBowWowState(bowWow);
        h.game.debugTeleport(new Warp(0, 0, room, room == 0xB1 ? 104 : 88, 96, -1));
        h.frames(32);
    }

    private static void dialog(TradeSequenceHarness h, int id) {
        assertTrue(h.runUntilDialog(350), () -> "Missing dialog " + Integer.toHexString(id));
        assertTrue(h.showsDialog(id), () -> h.lastComparison);
    }

    private static void approach(TradeSequenceHarness h) {
        h.game.headlessButton("right", true);
        h.frames(4);
        h.game.headlessButton("right", false);
        h.frames(2);
        h.press("a");
    }

    @Test
    void instrumentFiveSelectsThePlacedGrandmaAndBowWowTakesPriority() throws Exception {
        var h = TradeSequenceHarness.start();
        try (var game = h.game) {
            stage(h, 0xCD, 1, 9, 0);
            assertNull(h.entity(GRANDMA));
            stage(h, 0xB1, 1, 9, 0);
            assertEquals(120, h.entity(GRANDMA).x());
            assertEquals(0x4CFB, h.entity(GRANDMA).spriteDefinition().address());
            approach(h);
            dialog(h, 0x15A);
            h.finishDialog(0);
            stage(h, 0xB1, 2, 9, 0);
            assertNull(h.entity(GRANDMA));
            stage(h, 0xCD, 2, 9, 0);
            assertEquals(104, h.entity(GRANDMA).x());
            assertEquals(0x4D07, h.entity(GRANDMA).spriteDefinition().address());
            approach(h);
            dialog(h, 0x15B);
            h.finishDialog(0);
            stage(h, 0xB1, 0, 10, 0x80);
            approach(h);
            dialog(h, 0x178);
            h.finishDialog(0);
            assertEquals(10, game.diagnostics().playerState().progression().tradeSequenceItem());
        }
    }

    private static void cross(TradeSequenceHarness h, String direction, int target) {
        var rooms = h.d().roomSession().rooms();
        h.game.headlessButton(direction, true);
        for (int i = 0; i < 180 && rooms.currentRoomId() != target; i++) h.frames(1);
        h.game.headlessButton(direction, false);
        h.frames(80);
        assertEquals(target, rooms.currentRoomId());
    }

    @Test
    void refusesThenEarnsTheHookAndTradesItOnTheRaft() throws Exception {
        var h = TradeSequenceHarness.start();
        try (var game = h.game) {
            stage(h, 0xCD, 2, 10, 0);
            var player = h.d().playerState().progression();
            approach(h);
            dialog(h, 0x15C);
            h.finishDialog(1);
            dialog(h, 0x159);
            h.finishDialog(0);
            h.frames(24);
            assertEquals(10, player.tradeSequenceItem());
            assertEquals(0, player.exchangingTradeSequenceItem());
            assertNull(h.entity(0xAF));
            h.press("a");
            dialog(h, 0x15C);
            h.finishDialog(0);
            for (int i = 0; i < 8 && player.exchangingTradeSequenceItem() == 0; i++) h.frames(1);
            assertEquals(1, player.exchangingTradeSequenceItem());
            h.press("start");
            h.frames(126);
            var grandma = h.entity(GRANDMA);
            var broom = grandma.spriteDefinition()
                    .dynamicVariant(grandma.spriteVariant())
                    .get(2);
            assertEquals(-4, broom.xOffset());
            assertEquals(-14, broom.yOffset());
            assertEquals(10, player.tradeSequenceItem());
            assertNull(h.entity(0xAF));
            h.frames(1);
            assertEquals(11, player.tradeSequenceItem());
            dialog(h, 0x15D);
            assertEquals(1, player.exchangingTradeSequenceItem());
            h.finishDialog(0);
            dialog(h, 0x15E);
            assertEquals(0, player.exchangingTradeSequenceItem());
            assertEquals(10, h.entity(0xAF).spriteVariant());
            h.finishDialog(0);
            h.frames(32);
            assertEquals(32, h.d().roomSession().dungeon().overworldRoomStatusSnapshot()[0xCD] & 32);
            assertNull(h.entity(0xAF));

            cross(h, "down", 0xDD);
            cross(h, "up", 0xCD);
            game.headlessButton("up", true);
            for (int i = 0; i < 90 && h.d().link().position().romEntityY() > 96; i++) h.frames(1);
            game.headlessButton("up", false);
            approach(h);
            dialog(h, 0x15F);
            h.finishDialog(0);

            // Stage above the raft, then land, face the fisherman and trade by button input.
            game.debugTeleport(new Warp(Warp.CATEGORY_SIDESCROLL, 0x0F, 0xF5, 84, 32, -1));
            h.frames(30);
            h.press("left");
            h.frames(2);
            h.press("a");
            dialog(h, 0x1E8);
            h.finishDialog(0);
            dialog(h, 0x1E9);
            h.finishDialog(0);
            dialog(h, 0x1EB);
            h.finishDialog(0);
            dialog(h, 0x1EC);
            assertEquals(12, player.tradeSequenceItem());
            h.finishDialog(0);
            h.frames(24);
            assertEquals(32, h.d().roomSession().dungeon().indoorBRoomStatusSnapshot()[0xF5] & 32);
        }
    }
}
