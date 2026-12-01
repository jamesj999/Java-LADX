package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.state.Direction;
import linksawakening.testing.RequiresRom;
import org.junit.jupiter.api.Test;

@RequiresRom
final class TrendyGameRomTest {
    @Test
    void ownerChargesOnlyForAnAcceptedAffordableGame() throws Exception {
        var h = TradeSequenceHarness.start();
        var wallet = h.d().playerState().wallet();
        wallet.setRupees(9);
        h.d().roomSession().rooms().loadIndoorFromSavedPosition(0x0f, 0xa0, 0);
        h.d().link().position().setRoomEntryRomPosition(114, 112);
        h.d().link().animation().setDirection(Direction.RIGHT.javaIndex());
        h.frames(32);
        h.press("a");
        assertTrue(h.showsDialog(0x3b));
        h.finishDialog(1);
        h.frames(36);
        assertFalse(h.d().dialogController().isActive());
        h.press("a");
        assertTrue(h.showsDialog(0x3b));
        h.finishDialog(0);
        assertTrue(h.runUntilDialog(12));
        assertTrue(h.showsDialog(0x34));
        assertEquals(9, wallet.rupees());
        assertEquals(0, wallet.subtractRupeeBuffer());
    }

    @Test
    void paidCraneDeliversDollForCollectionAtTheChute() throws Exception {
        var h = TradeSequenceHarness.start();
        var player = h.d().playerState();
        player.progression().setTradeSequenceItem(0);
        player.wallet().setRupees(10);
        var rooms = h.d().roomSession().rooms();
        rooms.loadIndoorFromSavedPosition(0x0f, 0xa0, 0);
        h.d().link().position().setRoomEntryRomPosition(114, 112);
        h.d().link().animation().setDirection(Direction.RIGHT.javaIndex());
        h.frames(40);
        h.press("a");
        assertTrue(h.showsDialog(0x3b));
        h.finishDialog(0);
        assertTrue(h.runUntilDialog(12));
        assertTrue(h.showsDialog(0x3c));
        h.finishDialog(0);
        h.d().link().position().setRoomEntryRomPosition(40, 100);
        h.game.headlessButton("b", true);
        h.frames(257);
        h.game.headlessButton("b", false);
        h.frames(2);
        h.game.headlessButton("a", true);
        h.frames(65);
        h.game.headlessButton("a", false);
        h.frames(1100);
        assertEquals(0, player.wallet().rupees());
        assertEquals(0, player.progression().tradeSequenceItem());
        assertTrue(rooms.activeRoomOrNull().entities().loadedEntities().stream()
                .anyMatch(e -> e.type() == 0x4f && e.slot() == 12 && e.x() == 24 && e.y() == 96));
        h.game.headlessButton("left", true);
        h.frames(16);
        h.game.headlessButton("left", false);
        h.game.headlessButton("up", true);
        h.frames(10);
        h.game.headlessButton("up", false);
        assertTrue(
                h.runUntilDialog(160),
                () -> h.game.diagnostics().headlessState().toString());
        assertTrue(h.showsDialog(0x44));
        assertEquals(1, player.progression().tradeSequenceItem());
        h.finishDialog(0);
        rooms.loadIndoorFromSavedPosition(0x0f, 0xa0, 0);
        h.frames(8);
        assertFalse(rooms.activeRoomOrNull().entities().loadedEntities().stream()
                .anyMatch(e -> e.type() == 0x4f && e.slot() == 12));
    }
}
