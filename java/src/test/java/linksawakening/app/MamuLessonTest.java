package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.state.InventoryItem;
import linksawakening.testing.RequiresRom;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class MamuLessonTest {
    @Test
    void lessonsRequireAnOcarinaConsentAndThreeHundredRupees() throws Exception {
        var h = TradeSequenceHarness.start();
        try (var game = h.game) {
            var p = game.diagnostics().playerState();
            p.progression().setOcarinaSongFlags(4);
            p.inventory().setItemA(0);
            p.inventory().setItemB(0);
            p.inventory().setSubscreenItems(new int[10]);
            p.wallet().setRupees(299);
            approach(h, 0xDB);
            h.finishDialog(0);
            p.inventory().giveInventoryItem(InventoryItem.OCARINA.romValue());
            approach(h, 0xDC);
            h.finishDialog(0);
            assertTrue(h.runUntilDialog(20));
            assertTrue(h.showsDialog(0xDE));
            h.finishDialog(0);
            assertEquals(299, p.wallet().rupees());
            p.wallet().setRupees(300);
            approach(h, 0xDC);
            h.finishDialog(1);
            assertTrue(h.runUntilDialog(20));
            assertTrue(h.showsDialog(0xDE));
            h.finishDialog(0);
            assertEquals(300, p.wallet().rupees());
            approach(h, 0xDC);
            h.finishDialog(0);
            h.frames(650);
            int[] tiles = h.d().roomSession().rooms().requireActiveRoom().tileIds();
            var digest = java.security.MessageDigest.getInstance("SHA-256");
            for (int tile : tiles) digest.update((byte) tile);
            assertEquals(
                    "94993d8e4e4b2459c92b093dd147865b618b2f03a38f21bfacfde913f4567c2d",
                    java.util.HexFormat.of().formatHex(digest.digest()));
            assertTrue(h.runUntilDialog(1400));
            assertTrue(h.showsDialog(0xDD), h.lastComparison);
            assertEquals(0, p.wallet().rupees());
            h.finishDialog(0);
            assertTrue(h.runUntilDialog(150));
            assertTrue(h.showsDialog(0xDF));
            assertEquals(4, p.progression().ocarinaSongFlags());
            h.finishDialog(0);
            assertTrue(h.runUntilDialog(20));
            assertTrue(h.showsDialog(0xE0));
            assertEquals(5, p.progression().ocarinaSongFlags());
            assertEquals(2, p.progression().selectedSongIndex());
            h.finishDialog(0);
            game.debugTeleport(new Warp(1, 0x1F, 0xE4, 88, 96, -1));
            h.frames(4);
            h.press("b");
            assertTrue(h.runUntilDialog(1200));
            assertTrue(h.showsDialog(0x16D));
            h.finishDialog(0);
            h.frames(10);
            assertTrue(h.d().roomSession().story().followerFlags().roosterFollowing());
        }
    }

    private static void approach(TradeSequenceHarness h, int dialog) {
        h.game.debugTeleport(new Warp(1, 0x11, 0xFB, 80, 96, -1));
        h.game.headlessButton("up", true);
        assertTrue(h.runUntilDialog(80));
        h.game.headlessButton("up", false);
        assertTrue(h.showsDialog(dialog), () -> h.lastComparison);
    }
}
