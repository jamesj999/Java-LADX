package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.dialog.DialogController;
import linksawakening.state.Direction;
import linksawakening.testing.RequiresRom;
import org.junit.jupiter.api.Test;

@RequiresRom
final class BowWowReturnTest {
    @Test
    void madamRewardsTheHandoffAndRemembersBowWowOnReentry() throws Exception {
        var h = TradeSequenceHarness.start();
        var room = h.d().roomSession();
        byte[] progress = new byte[8];
        progress[1] = 2;
        room.dungeon().restoreDungeonProgressFlags(progress);
        room.story().setBowWowState(1);
        var health = h.d().playerState().vitals();
        health.setMaxHearts(5);
        health.setHealth(8);

        for (int dialog : new int[] {0x12F, 0x130}) {
            room.rooms().loadIndoorFromSavedPosition(0x10, 0xA7, 0);
            var madam = h.entity(0x79);
            h.d().link().position().setRoomEntryRomPosition(madam.x(), madam.y() + 0x10);
            h.d().link().animation().setDirection(Direction.UP.javaIndex());
            h.frames(40);
            assertEquals(0, h.entity(0x79).spriteVariant() & ~1);
            h.press("a");
            assertTrue(h.runUntilDialog(8));
            assertEquals(
                    DialogController.BoxPosition.BOTTOM,
                    h.d().dialogController().boxPosition());
            assertTrue(h.showsDialog(dialog), () -> h.lastComparison);
            assertEquals(0, room.story().bowWowState());
            h.finishDialog(0);
            h.frames(160);
            assertEquals(health.maxHearts() * 8, health.health());
        }
    }
}
