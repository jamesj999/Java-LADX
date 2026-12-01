package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import linksawakening.save.SaveRamStore;
import linksawakening.state.Direction;
import linksawakening.testing.RequiresRom;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@RequiresRom
final class GoriyaTradeRomTest {
    @Test
    void exchangesEquippedShovelAndReturnsItToTheSavedBoomerangSlot(@TempDir Path dir) throws Exception {
        var h = TradeSequenceHarness.start();
        try (var game = h.game) {
            var p = h.d().playerState();
            var inventory = p.inventory();
            var progress = p.progression();
            progress.setTradeSequenceItem(13);
            enter(h);
            assertNull(h.entity(0x8F));
            progress.setTradeSequenceItem(14);
            progress.setExchangingTradeSequenceItem(1);
            enter(h);
            assertNull(h.entity(0x8F));
            progress.setExchangingTradeSequenceItem(0);
            enter(h);
            inventory.setItemB(1);
            talk(h);
            finish(h, 0x221, 1);
            finish(h, 0x223, 0);
            talk(h);
            finish(h, 0x221, 0);
            finish(h, 0x227, 0);
            inventory.setItemB(11);
            talk(h);
            finish(h, 0x221, 0);
            finish(h, 0x224, 0);
            assertEquals(13, inventory.itemB());
            assertEquals(11, progress.boomerangTradedItem());
            h.frames(32);
            h.press("b");
            h.frames(2);
            assertTrue(h.d().roomSession().playerItems().boomerangActive());
            h.frames(120);
            inventory.swapItemBWithSubscreen(3);
            var path = dir.resolve("barter.sav");
            var store = SaveRamStore.open(path);
            store.createNewGame(0, new int[] {1, 0, 0, 0, 0});
            game.saveState().saveRamStore = store;
            game.state().screens().selectSaveSlot(0);
            game.flows().saves().saveCurrentPlayerState();
            var saved = SaveRamStore.open(path).readSlot(0);
            assertEquals(11, saved.boomerangTradedItem());
            game.flows().saves().startSavedGame(saved);
            enter(h);
            talk(h);
            finish(h, 0x225, 0);
            finish(h, 0x226, 0);
            assertEquals(11, inventory.subscreenItem(3));
            assertEquals(13, progress.boomerangTradedItem());
            talk(h);
            finish(h, 0x221, 1);
        }
    }

    @Test
    void bombsTheBeachCaveAndWalksToTheTradeCounter() throws Exception {
        var h = TradeSequenceHarness.start();
        try (var game = h.game) {
            var p = h.d().playerState();
            p.progression().setTradeSequenceItem(14);
            p.ammunition().setBombCount(3);
            p.inventory().setItemB(2);
            game.debugTeleport(new Warp(0, 0, 0xF4, 24, 43, -1));
            h.frames(20);
            var rooms = h.d().roomSession().rooms();
            assertEquals(0xBA, rooms.requireActiveRoom().roomObjectsArea()[0x22]);
            h.press("b");
            h.frames(145);
            assertEquals(0xE1, rooms.requireActiveRoom().roomObjectsArea()[0x22]);
            var position = h.d().link().position();
            game.headlessButton("right", true);
            for (int i = 0; i < 40 && position.romEntityX() < 24; i++) h.frames(1);
            game.headlessButton("right", false);
            hold(h, "up", 40);
            h.frames(110);
            assertEquals(
                    0xF5,
                    rooms.currentRoomId(),
                    () -> "Link at " + position.romEntityX() + "," + position.romEntityY());
            hold(h, "right", 6);
            hold(h, "up", 68);
            h.press("a");
            finish(h, 0x221, 0);
            finish(h, 0x227, 0);
            assertEquals(2, p.inventory().itemB());
        }
    }

    private static void hold(TradeSequenceHarness h, String button, int frames) {
        h.game.headlessButton(button, true);
        h.frames(frames);
        h.game.headlessButton(button, false);
        h.frames(2);
    }

    private static void enter(TradeSequenceHarness h) {
        h.frames(2);
        h.d().roomSession().rooms().loadIndoorFromSavedPosition(0x1F, 0xF5, 0);
        h.frames(30);
        var objects = h.d().roomSession().rooms().requireActiveRoom().roomObjectsArea();
        assertEquals(h.d().playerState().progression().tradeSequenceItem() == 14, objects[0x11 + 0x24] == 0x9B);
    }

    private static void talk(TradeSequenceHarness h) {
        h.frames(32);
        var npc = h.entity(0x8F);
        assertNotNull(npc);
        assertEquals(80, npc.x());
        assertTrue(npc.spriteDefinition().supported());
        h.d().link().position().setRoomEntryRomPosition(npc.x(), npc.y() + 22);
        h.d().link().animation().setDirection(Direction.UP.javaIndex());
        h.press("a");
    }

    private static void finish(TradeSequenceHarness h, int id, int choice) {
        assertTrue(h.runUntilDialog(180), () -> "Expected " + Integer.toHexString(id));
        assertEquals(id, h.d().dialogController().romDialogId());
        h.finishDialog(choice);
    }
}
