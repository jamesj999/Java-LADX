package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.state.InventoryItem;
import linksawakening.testing.RequiresRom;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class ManboLessonTest {
    @Test
    void swimToManboLearnTheSongAndPlayItToReachThePond() throws Exception {
        var h = TradeSequenceHarness.start();
        try (var game = h.game) {
            var p = h.d().playerState();
            p.progression().setHasFlippers(true);
            p.progression().setOcarinaSongFlags(4);
            p.inventory().setItemB(0);
            p.inventory().setItemA(0);
            p.inventory().setSubscreenItems(new int[10]);
            approach(h);
            h.finishDialog(0);
            assertTrue(h.runUntilDialog(20));
            assertTrue(h.showsDialog(0x18A));
            h.finishDialog(0);
            assertEquals(4, p.progression().ocarinaSongFlags());
            p.inventory().setItemB(InventoryItem.OCARINA.romValue());
            approach(h);
            h.finishDialog(1);
            assertTrue(h.runUntilDialog(20));
            assertTrue(h.showsDialog(0x18A));
            h.finishDialog(0);
            approach(h);
            h.finishDialog(0);
            assertTrue(h.runUntilDialog(20));
            assertTrue(h.showsDialog(0x187));
            h.finishDialog(0);
            assertTrue(h.runUntilDialog(1800));
            assertTrue(h.showsDialog(0x188));
            assertEquals(4, p.progression().ocarinaSongFlags());
            h.finishDialog(0);
            h.frames(20);
            assertEquals(6, p.progression().ocarinaSongFlags());
            assertEquals(1, p.progression().selectedSongIndex());
            game.headlessButton("left", true);
            for (int i = 0; i < 220 && h.d().roomSession().rooms().currentRoomId() == 0xFD; i++) h.frames(1);
            game.headlessButton("left", false);
            assertEquals(0x2A, h.d().roomSession().rooms().currentRoomId(), () -> h.d().headlessState()
                    .toString());
            h.frames(120);
            h.press("b");
            h.frames(600);
            assertEquals(0x45, h.d().roomSession().rooms().currentRoomId());
            assertEquals(56, h.d().link().position().romEntityX());
            assertEquals(96, h.d().link().position().romEntityY());
        }
    }

    private static void approach(TradeSequenceHarness h) {
        h.game.debugTeleport(new Warp(0, 0, 0x2A, 104, 48, -1));
        h.game.headlessButton("up", true);
        h.frames(50);
        h.game.headlessButton("up", false);
        h.frames(60);
        assertEquals(0xFD, h.d().roomSession().rooms().currentRoomId());
        h.game.headlessButton("right", true);
        assertTrue(h.runUntilDialog(180), () -> h.d().headlessState().toString());
        h.game.headlessButton("right", false);
        assertTrue(h.showsDialog(0x185));
    }
}
