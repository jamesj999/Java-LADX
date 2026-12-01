package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.testing.RequiresRom;
import org.junit.jupiter.api.Test;

/** Trading-sequence steps driven through production room loading, dialogs, inventory and saves. */
@RequiresRom
final class TradeSequenceRomTest {
    private static final int ENTITY_TRADING_ITEM = 0xAF;
    private static final int MAP_CAVE_B = 0x0A;

    @Test
    void lensCaveTradingItemIsHeldThenOpensDialog09dAndClosesTheExchange() throws Exception {
        var h = TradeSequenceHarness.start();
        var player = h.d().playerState().progression();
        // The state left by MermaidStatueInteractiveHandler ($18:4970-4977).
        player.setTradeSequenceItem(0x0E);
        player.setExchangingTradeSequenceItem(1);
        h.d().roomSession().rooms().loadIndoorFromSavedPosition(MAP_CAVE_B, 0x97, 0);
        h.frames(1);
        var item = h.entity(ENTITY_TRADING_ITEM);
        assertNotNull(item, "IndoorsB97Entities places the trading item");
        assertEquals(0x0D, item.spriteVariant(), "TradingItem3SpriteVariants + (lens - 1) * 4");

        h.d().link().position().setRoomEntryRomPosition(item.x(), item.y());
        assertTrue(h.runUntilDialog(200));
        assertTrue(h.showsDialog(0x09D), () -> "TradingItemDialogs[$0D] opens Dialog09D: " + h.lastComparison);
        var held = h.entity(ENTITY_TRADING_ITEM);
        assertEquals(0x6C, h.d().link().animation().romAnimationState(), "LINK_ANIMATION_STATE_GOT_ITEM");
        assertEquals(h.d().link().position().romEntityX(), held.x());

        h.finishDialog(0);
        h.frames(0x10);
        assertNull(h.entity(ENTITY_TRADING_ITEM));
        assertEquals(0, player.exchangingTradeSequenceItem());
        assertEquals(0x0E, player.tradeSequenceItem());
        assertEquals(0x20, h.d().roomSession().dungeon().indoorBRoomStatusSnapshot()[0x97] & 0x20);
        assertFalse(h.d().dialogController().isActive());

        // ROOM_STATUS_EVENT_2 keeps the collected item away on re-entry.
        h.d().roomSession().rooms().loadIndoorFromSavedPosition(MAP_CAVE_B, 0x97, 0);
        h.frames(2);
        assertNull(h.entity(ENTITY_TRADING_ITEM));
    }
}
