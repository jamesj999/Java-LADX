package linksawakening.app;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_MAD_BATTER;
import static linksawakening.world.entity.RoomEntityCombatRules.ENTITY_CRAZY_TRACY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import linksawakening.save.SaveRamStore;
import linksawakening.save.SaveSlotState;
import linksawakening.state.Direction;
import linksawakening.state.InventoryItem;
import linksawakening.state.PlayerState;
import linksawakening.testing.RequiresRom;
import linksawakening.ui.HudOverlay;
import linksawakening.ui.InventorySubscreenOverlay;
import linksawakening.ui.InventoryTilemapLoader;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.room.RoomSessionInspection;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Real room and input paths with dialogs and sprites sourced from the locally supplied ROM. */
@RequiresRom
final class CrazyTracyAndMadBatterTest {
    private static final int TRACY_MAP = 0x0E;
    private static final int TRACY_ROOM = 0xAD;
    private static final int BATTER_MAP = 0x1F;
    private static final int FOREST_CAVE = 0xE1;
    private static final int BAY_CAVE = 0xE0;
    private static final int MOUNTAIN_CAVE = 0xE2;

    @Test
    void crazyTracyRefusesAnUnaffordableEvenOfferAndHonorsAnOddOffer(@TempDir Path dir) throws Exception {
        var h = start();
        try (var game = h.game) {
            var player = player(h);
            enterTracy(h, 0);
            player.wallet().setRupees(27);
            openTracyOffer(h, 0x018);
            reply(h, 0, 0x01B);
            h.finishDialog(0);
            assertEquals(27, player.wallet().rupees());
            assertFalse(player.progression().hasMedicine());
            assertEquals(0, player.progression().purchasedMedicineCount());

            enterTracy(h, 1);
            player.wallet().setRupees(42);
            player.vitals().setHealth(8);
            openTracyOffer(h, 0x019);
            reply(h, 1, 0x01D);
            h.finishDialog(0);
            assertEquals(42, player.wallet().rupees());
            openTracyOffer(h, 0x019);
            reply(h, 0, 0x01A);
            assertTrue(player.progression().hasMedicine());
            h.finishDialog(0);
            expectDialog(h, 0x19A, 100);
            h.finishDialog(0);
            h.frames(120);
            assertEquals(24, player.vitals().health());
            assertEquals(0, player.wallet().rupees());
            assertEquals(1, player.progression().purchasedMedicineCount());

            h.press("up"); // The item pose leaves Link facing down.
            openTracyOffer(h, 0x01C);
            h.finishDialog(0);
            h.frames(28);
            var saved = saveAndReopen(h, dir.resolve("medicine.sav"));
            assertEquals(1, saved.medicineCount());
            assertEquals(1, saved.purchasedMedicineCount());
            game.flows().saves().startNewGame();
            game.flows().saves().startSavedGame(saved);
            assertTrue(player.progression().hasMedicine());
            assertEquals(1, player.progression().purchasedMedicineCount());

            // Unarmed Link takes a real spear Moblin contact hit in ROM overworld room $52.
            h.d().roomSession().rooms().loadOverworld(0x52);
            h.d().link().position().setRoomEntryRomPosition(0x30, 0x60);
            h.frames(1);
            RoomEntity moblin = h.entity(0x0B);
            assertNotNull(moblin);
            h.d().link().position().setRoomEntryRomPosition(moblin.x(), moblin.y());
            player.vitals().setHealth(4);
            player.vitals().setInvincibilityCounter(0);
            for (int i = 0; i < 120 && player.progression().hasMedicine(); i++) h.frames(1);
            assertFalse(player.progression().hasMedicine());
            assertEquals(8, player.vitals().health());
            assertTrue(player.vitals().invincibilityCounter() >= 0x9F);
            for (int i = 0; i < 120 && player.vitals().health() < 24; i++) h.frames(1);
            assertEquals(24, player.vitals().health());
            assertFalse(h.d().link().status().isPassingOut());
            assertEquals(0, h.d().link().status().gameOverStage());
        }
    }

    @Test
    void crazyTracyCharges28AndDiscountsTheEighthSaleAfterReload(@TempDir Path dir) throws Exception {
        var h = start();
        try (var game = h.game) {
            var player = player(h);
            enterTracy(h, 0);
            player.wallet().setRupees(28);
            openTracyOffer(h, 0x018);
            reply(h, 0, 0x01A);
            h.finishDialog(0);
            h.frames(120);
            assertEquals(0, player.wallet().rupees());

            Path path = dir.resolve("discount.sav");
            saveAndReopen(h, path);
            var store = SaveRamStore.open(path);
            // Seed the preceding seven purchases in the original SRAM field.
            var raw = store.readSlot(0).rawSlot();
            raw[
                    linksawakening.save.SaveRamLayout.mainOffset()
                            + linksawakening.save.SaveRamLayout.MAIN_PURCHASED_MEDICINE_COUNT_OFFSET] = 7;
            game.flows().saves().startSavedGame(withRawSlot(raw));
            enterTracy(h, 1);
            player.progression().setHasMedicine(false);
            player.wallet().setRupees(7);
            openTracyOffer(h, 0x019);
            reply(h, 0, 0x01E);
            assertFalse(player.progression().hasMedicine());
            reply(h, 0, 0x01A);
            h.finishDialog(0);
            h.frames(120);
            assertTrue(player.progression().hasMedicine());
            assertEquals(0, player.wallet().rupees());
            assertEquals(0, player.progression().purchasedMedicineCount());
        }
    }

    @Test
    void madBatterRefillsAllThreeUpgradesAndPersistsTheUsedAltars(@TempDir Path dir) throws Exception {
        var h = start();
        try (var game = h.game) {
            var player = player(h);
            var ammo = player.ammunition();
            player.inventory().setItemB(InventoryItem.MAGIC_POWDER.romValue());
            player.inventory().setItemA(InventoryItem.BOMBS.romValue());
            player.inventory().giveInventoryItem(InventoryItem.BOW.romValue());
            ammo.setMagicPowderCount(4);

            upgrade(h, FOREST_CAVE, 0xE2);
            assertEquals(40, ammo.maxMagicPowder());
            assertEquals(40, ammo.magicPowderCount());
            assertEquals(30, ammo.maxBombs());
            assertEquals(30, ammo.maxArrows());
            assertUsedCave(h, FOREST_CAVE);

            upgrade(h, BAY_CAVE, 0xE3);
            assertEquals(60, ammo.maxBombs());
            assertEquals(60, ammo.bombCount());
            assertEquals(30, ammo.maxArrows());

            upgrade(h, MOUNTAIN_CAVE, 0xE4);
            assertEquals(60, ammo.maxArrows());
            assertEquals(60, ammo.arrowCount());
            var saved = saveAndReopen(h, dir.resolve("batter.sav"));
            for (int cave : new int[] {FOREST_CAVE, BAY_CAVE, MOUNTAIN_CAVE})
                assertEquals(0x20, saved.indoorARoomStatus()[cave] & 0x20);
            game.flows().saves().startNewGame();
            game.flows().saves().startSavedGame(saved);
            assertEquals(40, ammo.maxMagicPowder());
            assertEquals(60, ammo.maxBombs());
            assertEquals(60, ammo.maxArrows());
            assertEquals(37, ammo.magicPowderCount()); // Three sprinkles after the powder refill.
            assertEquals(60, ammo.bombCount());
            assertEquals(60, ammo.arrowCount());
            ammo.setMagicPowderCount(99);
            ammo.setBombCount(99);
            ammo.setArrowCount(99);
            assertEquals(40, ammo.magicPowderCount());
            assertEquals(60, ammo.bombCount());
            assertEquals(60, ammo.arrowCount());
            assertDisplayedAmmo(player);
            for (int cave : new int[] {FOREST_CAVE, BAY_CAVE, MOUNTAIN_CAVE}) assertUsedCave(h, cave);
        }
    }

    @Test
    void madBatterOffersPowderInAnyCaveAndCyclesWhenDeclined() throws Exception {
        var h = start();
        try (h.game) {
            var p = player(h);
            p.inventory().setItemB(InventoryItem.MAGIC_POWDER.romValue());
            p.ammunition().setMagicPowderCount(2);
            wakeBatter(h, MOUNTAIN_CAVE);
            reply(h, 0, 0xE2);
            reply(h, 1, 0xE3);
            reply(h, 1, 0xE4);
            reply(h, 1, 0xE2);
            assertEquals(20, p.ammunition().maxMagicPowder());
        }
    }

    private static void assertDisplayedAmmo(PlayerState player) {
        int width = InventoryTilemapLoader.WIDTH;
        int[] tiles = new int[width * 18];
        HudOverlay.apply(tiles, player);
        assertEquals(0xB4, tiles[width + 2]); // B-slot powder, 40.
        assertEquals(0xB0, tiles[width + 3]);
        assertEquals(0xB6, tiles[width + 7]); // A-slot bombs, 60.
        assertEquals(0xB0, tiles[width + 8]);
        InventorySubscreenOverlay.apply(tiles, new int[tiles.length], player, 0, false);
        assertEquals(0xB6, tiles[4 * width + 2]); // First subscreen slot, arrows 60.
        assertEquals(0xB0, tiles[4 * width + 3]);
    }

    private static TradeSequenceHarness start() throws Exception {
        var h = TradeSequenceHarness.newGame(false);
        h.game.state().opening().clear();
        return h;
    }

    private static PlayerState player(TradeSequenceHarness h) {
        return h.game.services().player().playerState();
    }

    private static void enterTracy(TradeSequenceHarness h, int killCount) {
        enter(h, TRACY_MAP, TRACY_ROOM, 0x48, 0x40);
        RoomSessionInspection.setPieceOfPowerKillCount(h.d().roomSession(), killCount);
        var tracy = h.entity(ENTITY_CRAZY_TRACY);
        assertNotNull(tracy);
        assertEquals(0x28, tracy.y());
        h.d().link().animation().setDirection(Direction.UP.javaIndex());
    }

    private static void openTracyOffer(TradeSequenceHarness h, int offer) {
        h.frames(28);
        h.press("a");
        expectDialog(h, 0x017, 5);
        h.finishDialog(0);
        h.frames(28);
        h.press("a");
        expectDialog(h, offer, 5);
    }

    private static void upgrade(TradeSequenceHarness h, int room, int offerDialog) {
        wakeBatter(h, room);
        reply(h, 0, offerDialog);
        h.finishDialog(0);
        expectDialog(h, 0xE5, 260);
        h.finishDialog(0);
        h.frames(100);
        assertNull(h.entity(ENTITY_MAD_BATTER));
        assertFalse(h.d().roomSession().rooms().scriptedInteractionLocked());
    }

    private static void wakeBatter(TradeSequenceHarness h, int room) {
        enter(h, BATTER_MAP, room, 0x48, 0x50);
        var batter = h.entity(ENTITY_MAD_BATTER);
        assertNotNull(batter);
        assertFalse(batter.spriteDefinition().supported());
        h.d().link().position().setRoomEntryRomPosition(batter.x(), batter.y() + 12);
        h.d().link().animation().setDirection(Direction.UP.javaIndex());
        int before = player(h).ammunition().magicPowderCount();
        h.press("b");
        assertEquals(before - 1, player(h).ammunition().magicPowderCount());
        h.frames(40);
        assertTrue(h.entity(ENTITY_MAD_BATTER).spriteDefinition().supported());
        expectDialog(h, 0xE1, 340);
    }

    private static void assertUsedCave(TradeSequenceHarness h, int room) {
        enter(h, BATTER_MAP, room, 0x48, 0x50);
        assertNull(h.entity(ENTITY_MAD_BATTER));
        h.d().link().animation().setDirection(Direction.UP.javaIndex());
        h.press("b");
        assertFalse(h.runUntilDialog(350));
        assertNull(h.entity(ENTITY_MAD_BATTER));
    }

    private static void enter(TradeSequenceHarness h, int map, int room, int x, int y) {
        h.d().roomSession().rooms().loadIndoorFromSavedPosition(map, room, 0);
        h.d().link().position().setRoomEntryRomPosition(x, y);
        h.frames(3);
    }

    private static void reply(TradeSequenceHarness h, int choice, int dialog) {
        h.finishDialog(choice);
        expectDialog(h, dialog, 15);
    }

    private static void expectDialog(TradeSequenceHarness h, int dialog, int limit) {
        assertTrue(h.runUntilDialog(limit), () -> "Dialog $" + Integer.toHexString(dialog) + " did not open");
        assertEquals(dialog, h.d().dialogController().romDialogId());
    }

    private static SaveSlotState saveAndReopen(TradeSequenceHarness h, Path path) throws Exception {
        var store = SaveRamStore.open(path);
        store.createNewGame(0, new int[] {1, 0, 0, 0, 0});
        h.game.saveState().saveRamStore = store;
        h.game.state().screens().selectSaveSlot(0);
        h.game.flows().saves().saveCurrentPlayerState();
        return SaveRamStore.open(path).readSlot(0);
    }

    private static SaveSlotState withRawSlot(byte[] raw) {
        var image = linksawakening.save.SaveRamImage.empty();
        byte[] bytes = image.bytes();
        System.arraycopy(raw, 0, bytes, linksawakening.save.SaveRamLayout.slotOffset(0), raw.length);
        return linksawakening.save.SaveRamImage.fromBytes(bytes).readSlot(0);
    }
}
