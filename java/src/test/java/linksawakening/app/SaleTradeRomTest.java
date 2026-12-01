package linksawakening.app;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_BANANAS_SCHULE_SALE;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_TRADING_ITEM;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.state.Direction;
import linksawakening.testing.RequiresRom;
import org.junit.jupiter.api.Test;

@RequiresRom
final class SaleTradeRomTest {
    @Test
    void beachDoorLeadsToSaleAndAcceptedOfferAwardsBananasAfterTheHandoff() throws Exception {
        var h = TradeSequenceHarness.start();
        var game = h.game;
        try (game) {
            var roomSession = h.d().roomSession();
            var rooms = roomSession.rooms();
            var progress = h.d().playerState().progression();
            progress.setTradeSequenceItem(3);
            rooms.loadOverworld(0xE3);
            h.d().link().position().setRoomEntryRomPosition(72, 48);
            game.headlessButton("up", true);
            h.frames(24);
            game.headlessButton("up", false);
            h.frames(100);
            assertEquals(0xFE, rooms.currentRoomId());
            assertEquals(0x10, rooms.mapId());
            var sale = h.entity(ENTITY_BANANAS_SCHULE_SALE);
            assertNotNull(sale);
            assertEquals(120, sale.x());
            assertEquals(64, sale.y());
            assertTrue(sale.spriteDefinition().supported());

            faceSale(h);
            h.press("a");
            assertTrue(h.showsDialog(0x1C7));
            h.finishDialog(0);
            assertTrue(h.runUntilDialog(12));
            assertTrue(h.showsDialog(0x1C8));
            assertEquals(3, progress.tradeSequenceItem());
            h.finishDialog(0);

            h.frames(12);
            var food = rooms.activeRoomOrNull().entities().loadedEntities().stream()
                    .filter(e -> e.type() == ENTITY_BANANAS_SCHULE_SALE && e.slot() != sale.slot())
                    .findFirst()
                    .orElseThrow();
            assertEquals(118, food.x());
            assertEquals(64, food.y());
            assertTrue(food.z() > 0);
            assertTrue(food.spriteDefinition().supported());
            h.press("start");
            game.headlessButton("down", true);
            h.frames(24);
            game.headlessButton("down", false);
            assertTrue(h.d().inventoryMenu().isFullyClosed());
            assertEquals(78, h.d().link().position().romEntityY());
            assertEquals(3, progress.tradeSequenceItem());
            assertTrue(h.runUntilDialog(200));
            assertTrue(h.showsDialog(0x1CA));
            assertEquals(3, progress.tradeSequenceItem());
            h.finishDialog(0);
            assertEquals(3, progress.tradeSequenceItem());
            h.frames(12);
            assertEquals(4, progress.tradeSequenceItem());
            assertNotNull(h.entity(ENTITY_TRADING_ITEM));
            assertTrue(h.runUntilDialog(120));
            assertTrue(h.showsDialog(0x1CB));
            assertEquals(0, roomSession.dungeon().indoorBRoomStatusSnapshot()[0xFE] & 0x20);
            h.finishDialog(0);
            h.frames(36);
            assertFalse(roomSession.entityState().saleTradeInProgress());
            assertEquals(0x20, roomSession.dungeon().indoorBRoomStatusSnapshot()[0xFE] & 0x20);

            faceSale(h);
            h.press("a");
            assertTrue(h.showsDialog(0x1CC), () -> h.lastComparison);
            h.finishDialog(0);

            rooms.loadIndoorFromSavedPosition(0x10, 0xFE, 0);
            faceSale(h);
            h.frames(32);
            h.press("a");
            assertTrue(h.showsDialog(0x1CD));
            h.finishDialog(0);
            h.frames(32);
            h.press("start");
            h.frames(60);
            assertTrue(h.d().inventoryMenu().isFullyOpen());
            assertEquals(4, progress.tradeSequenceItem());
        }
    }

    @Test
    void saleRequiresDogFoodAndRefusalLeavesItAvailableForAnotherOffer() throws Exception {
        var h = TradeSequenceHarness.start();
        var game = h.game;
        try (game) {
            var progress = h.d().playerState().progression();
            progress.setTradeSequenceItem(2);
            h.d().roomSession().rooms().loadIndoorFromSavedPosition(0x10, 0xFE, 0);
            faceSale(h);
            h.frames(32);
            h.press("a");
            assertTrue(h.showsDialog(0x1C6));
            h.finishDialog(0);
            h.frames(32);

            progress.setTradeSequenceItem(3);
            h.d().link().animation().setDirection(Direction.DOWN.javaIndex());
            h.press("a");
            assertFalse(h.d().dialogController().isActive());
            faceSale(h);
            h.press("a");
            assertTrue(h.showsDialog(0x1C7));
            h.finishDialog(1);
            assertTrue(h.runUntilDialog(12));
            assertTrue(h.showsDialog(0x1C9));
            h.finishDialog(0);
            h.frames(32);
            assertEquals(3, progress.tradeSequenceItem());
            assertFalse(h.d().roomSession().entityState().saleTradeInProgress());
            h.press("a");
            assertTrue(h.showsDialog(0x1C7));
        }
    }

    private static void faceSale(TradeSequenceHarness h) {
        h.d().link().position().setRoomEntryRomPosition(120, 78);
        h.d().link().animation().setDirection(Direction.UP.javaIndex());
    }
}
