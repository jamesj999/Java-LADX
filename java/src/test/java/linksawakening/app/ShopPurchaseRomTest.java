package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.state.Direction;
import linksawakening.state.InventoryItem;
import linksawakening.testing.RequiresRom;
import org.junit.jupiter.api.Test;

/** Runs the ROM's IndoorsBA1Entities room, button input, dialogs, resource ticks and stock on re-entry. */
@RequiresRom
final class ShopPurchaseRomTest {
    @Test
    void purchasesRestockAccordingToInventoryAndDebitTheDisplayedBalance() throws Exception {
        var h = TradeSequenceHarness.start();
        var p = h.d().playerState();
        p.inventory().setItemA(InventoryItem.SWORD.romValue());
        p.inventory().setItemB(0);
        p.inventory().setSubscreenItems(new int[10]);
        p.wallet().setRupees(200);
        enter(h);
        pick(h, 0x1D, 1);
        // Carry the shovel across the floor using the normal motion and equipment phases.
        var owner = h.entity(0x4D);
        h.game.headlessButton("down", true);
        for (int i = 0; i < 60 && h.d().link().position().romEntityY() < owner.y(); i++) h.frames(1);
        h.game.headlessButton("down", false);
        h.game.headlessButton("right", true);
        for (int i = 0; i < 120 && h.d().link().position().romEntityX() < owner.x() - 30; i++) h.frames(1);
        h.game.headlessButton("right", false);
        confirmAtCounter(h, 0x30, 0);
        assertTrue(h.showsDialog(0x35), h.lastComparison);
        assertEquals(InventoryItem.SHOVEL.romValue(), p.inventory().itemB());
        finish(h);
        assertEquals(0, p.wallet().rupees());
        enter(h);
        pick(h, 0x1D, 5);
        p.wallet().setRupees(979);
        offer(h, 0x2C, 0);
        assertTrue(h.showsDialog(0x34), h.lastComparison);
        finish(h);
        assertEquals(979, p.wallet().rupees());
        pick(h, 0x1D, 5);
        offer(h, 0x2C, 1);
        assertEquals(0, h.d().roomSession().rooms().shopItemInHand());
        pick(h, 0x1D, 5);
        p.wallet().setRupees(980);
        offer(h, 0x2C, 0);
        assertTrue(h.showsDialog(0x35), h.lastComparison);
        assertEquals(InventoryItem.BOW.romValue(), p.inventory().subscreenItem(0));
        assertEquals(20, p.ammunition().arrowCount());
        finish(h);
        assertEquals(0, p.wallet().rupees());
        enter(h);
        p.wallet().setRupees(10);
        p.ammunition().setMaxArrows(30);
        p.ammunition().setArrowCount(29);
        pick(h, 0x1D, 6);
        offer(h, 0x2D, 0);
        assertEquals(39, p.ammunition().arrowCount());
        finish(h);
        assertEquals(0, p.wallet().rupees());
    }

    @Test
    void returnsToOriginalShelfAndRefusesFullHealthBeforeCheckingMoney() throws Exception {
        var h = TradeSequenceHarness.start();
        var p = h.d().playerState();
        p.wallet().setRupees(0);
        p.vitals().setHealth(p.vitals().maxHearts() * 8);
        enter(h);
        int[] tiles = h.d().roomSession().rooms().requireActiveRoom().tileIds();
        int priceTile = 3 * 20 + 7;
        int before = tiles[priceTile];
        pick(h, 0x3D, 2);
        assertNotEquals(before, tiles[priceTile]);
        h.frames(1);
        h.press("b");
        assertEquals(0, h.d().roomSession().rooms().shopItemInHand());
        assertEquals(before, tiles[priceTile]);
        pick(h, 0x3D, 2);
        offer(h, 0x31, 0);
        assertTrue(h.showsDialog(0x29), h.lastComparison);
        finish(h);
        assertEquals(before, tiles[priceTile]);
        p.wallet().setRupees(10);
        p.vitals().setHealth(8);
        pick(h, 0x3D, 2);
        offer(h, 0x31, 0);
        finish(h);
        assertEquals(32, p.vitals().health());
        assertEquals(0, p.wallet().rupees());
    }

    @Test
    void secondInstrumentUnlocksBombsAndTheShieldAndAmmunitionChecksUseInventory() throws Exception {
        var h = TradeSequenceHarness.start();
        var p = h.d().playerState();
        p.inventory().setItemA(0);
        p.inventory().setItemB(0);
        p.inventory().setSubscreenItems(new int[10]);
        var dungeon = h.d().roomSession().dungeon();
        byte[] progress = dungeon.dungeonProgressFlagsSnapshot();
        progress[1] = 0;
        dungeon.restoreDungeonProgressFlags(progress);
        enter(h);
        pick(h, 0x7D, 0);
        progress[1] = 2;
        dungeon.restoreDungeonProgressFlags(progress);
        enter(h);
        p.wallet().setRupees(30);
        pick(h, 0x5D, 3);
        offer(h, 0x32, 0);
        finish(h);
        assertEquals(InventoryItem.SHIELD.romValue(), p.inventory().itemB());
        assertEquals(10, p.wallet().rupees());
        p.ammunition().setMaxBombs(30);
        p.ammunition().setBombCount(29);
        pick(h, 0x7D, 4);
        offer(h, 0x33, 0);
        finish(h);
        assertEquals(InventoryItem.BOMBS.romValue(), p.inventory().itemA());
        assertEquals(39, p.ammunition().bombCount());
        assertEquals(0, p.wallet().rupees());
        enter(h);
        pick(h, 0x5D, 3);
        offer(h, 0x32, 0);
        assertTrue(h.showsDialog(0x29), h.lastComparison);
        finish(h);
        pick(h, 0x7D, 4);
        offer(h, 0x33, 0);
        assertTrue(h.showsDialog(0x29), h.lastComparison);
    }

    @Test
    void theftThroughFrontDoorAndPunishmentOnReturn() throws Exception {
        var h = TradeSequenceHarness.start();
        var p = h.d().playerState();
        var rooms = h.d().roomSession().rooms();
        var pos = h.d().link().position();
        p.inventory().setItemA(InventoryItem.SWORD.romValue());
        p.inventory().setItemB(0);
        p.inventory().setSubscreenItems(new int[10]);
        p.equipmentLevels().setSwordLevel(1);
        p.wallet().setRupees(37);
        p.vitals().setHealth(24);
        p.progression().setMedicineCount(1);
        rooms.loadOverworld(0x93);
        pos.setRoomEntryRomPosition(0x48, 0x62);
        walk(h, "up", 20);
        h.frames(120);
        assertEquals(0xA1, rooms.requireActiveRoom().roomId());
        pick(h, 0x1D, 1);
        pos.setRoomEntryRomPosition(0x50, 0x74);
        h.frames(140);
        walk(h, "down", 12);
        assertTrue(h.showsDialog(0x2F), h.lastComparison);
        assertEquals(0x79, pos.romEntityY());
        assertEquals(1, rooms.shopItemInHand());
        assertEquals(0, p.progression().thiefCount());
        assertFalse(p.inventory().owns(InventoryItem.SHOVEL.romValue()));
        h.finishDialog(0);
        pos.setRoomEntryRomPosition(0x5A, 0x40);
        for (int i = 0; i < 256 && h.d().frameCounter() != 0x21; i++) h.frames(1);
        walk(h, "left", 10);
        walk(h, "down", 80);
        h.frames(120);
        assertEquals(0x93, rooms.requireActiveRoom().roomId());
        assertTrue(h.showsDialog(0x36), h.lastComparison);
        assertEquals(1, p.progression().shopTheftPending());
        assertEquals(1, p.progression().thiefCount());
        assertEquals(0x40, p.progression().photos1());
        assertTrue(p.inventory().owns(InventoryItem.SHOVEL.romValue()));
        assertEquals(37, p.wallet().rupees());
        assertEquals(0, p.wallet().subtractRupeeBuffer());
        var image = linksawakening.save.SaveRamImage.empty();
        image.writePlayerState(0, p);
        var restored = new linksawakening.state.PlayerState();
        restored.playerSaveLoader().applySavedGame(image.readSlot(0));
        assertEquals(1, restored.progression().shopTheftPending());
        assertEquals(1, restored.progression().thiefCount());
        assertEquals(0x40, restored.progression().photos1());
        h.finishDialog(0);
        walk(h, "up", 18);
        h.frames(150);
        assertTrue(h.showsDialog(0x38), h.lastComparison);
        assertEquals(0x74, pos.romEntityY());
        assertEquals(0x50, h.entity(0x4D).x());
        assertEquals(0x40, h.entity(0x4D).y());
        h.finishDialog(0);
        walk(h, "down", 100);
        assertEquals(0x74, pos.romEntityY());
        assertEquals(0, p.vitals().health());
        assertFalse(p.progression().hasMedicine());
        assertFalse(h.d().link().status().isPassingOut());
        h.frames(100);
        assertTrue(h.d().link().status().isPassingOut());
        assertEquals(0, p.progression().shopTheftPending());
        assertEquals(1, p.progression().thiefCount());
        for (int i = 0; i < 600 && h.d().link().status().gameOverStage() != 4; i++) h.frames(1);
        assertEquals(4, h.d().link().status().gameOverStage());
        h.press("up");
        h.frames(2);
        h.press("a"); // Continue without saving.
        h.frames(100);
        assertEquals(0xA1, rooms.requireActiveRoom().roomId());
        pick(h, 0x1D, 5); // The stolen shovel advances the first shelf to the bow.
        assertEquals(37, p.wallet().rupees());
        var dialog = h.d().dialogController();
        dialog.open("#####");
        for (int i = 0; i < 100; i++) dialog.tick();
        assertEquals("THIEF", dialog.visibleText().strip());
    }

    private static void walk(TradeSequenceHarness h, String button, int frames) {
        h.game.headlessButton(button, true);
        h.frames(frames);
        h.game.headlessButton(button, false);
    }

    private static void enter(TradeSequenceHarness h) {
        h.d().roomSession().rooms().loadIndoorFromSavedPosition(0x0E, 0xA1, 0);
        h.frames(3);
        assertNotNull(h.entity(0x4D));
        assertEquals(0, h.d().roomSession().rooms().shopItemInHand());
    }

    private static void pick(TradeSequenceHarness h, int x, int item) {
        h.d().link().position().setRoomEntryRomPosition(x, 0x45);
        h.d().link().animation().setDirection(Direction.UP.javaIndex());
        h.frames(1);
        h.press("b");
        assertEquals(item, h.d().roomSession().rooms().shopItemInHand());
    }

    private static void offer(TradeSequenceHarness h, int dialog, int choice) {
        var owner = h.entity(0x4D);
        h.d().link().position().setRoomEntryRomPosition(owner.x() - 24, owner.y());
        h.d().link().animation().setDirection(Direction.RIGHT.javaIndex());
        h.frames(20);
        confirmAtCounter(h, dialog, choice);
    }

    private static void confirmAtCounter(TradeSequenceHarness h, int dialog, int choice) {
        h.press("a");
        assertTrue(h.showsDialog(dialog), () -> h.lastComparison);
        var controller = h.d().dialogController();
        for (int i = 0; i < 1000 && !controller.isChoicePrompt(); i++) {
            h.frames(5);
            if (!controller.isChoicePrompt()) h.press("a");
        }
        assertTrue(controller.isChoicePrompt());
        if (choice == 1) h.press("right");
        assertEquals(choice, controller.choiceSelectionIndex());
        h.frames(1);
        h.press("a");
        for (int i = 0; i < 12; i++) h.frames(1);
    }

    private static void finish(TradeSequenceHarness h) {
        h.finishDialog(0);
        h.frames(600);
        assertFalse(h.d().dialogController().isActive());
        assertEquals(0, h.d().roomSession().rooms().shopItemInHand());
    }
}
