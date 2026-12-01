package linksawakening.world.entity.event;

import linksawakening.world.entity.RoomEntity;

/**
 * A trading-sequence write made by an entity handler.
 *
 * <p>The ROM writes {@code wTradeSequenceItem} ($DB0E), {@code wExchangingTradeSequenceItem} ($DB7F),
 * {@code hReplaceTiles} and the room-status tables directly. The entity runtime mirrors those bytes
 * immediately for later handlers in the same frame; this event carries the same write to the player
 * state and the saved room tables.
 */
public record TradeSequenceEvent(int sourceSlot, Kind kind, int value, int roomId) implements EntityRequest {
    /** The original RAM write represented by an event. */
    public enum Kind {
        /** {@code ld [wTradeSequenceItem], a} without a tile replacement request. */
        TRADE_ITEM,
        /** {@code ld [wTradeSequenceItem], a} followed by {@code hReplaceTiles = REPLACE_TILES_TRADING_ITEM}. */
        TRADE_ITEM_WITH_TILES,
        /** {@code ld [wExchangingTradeSequenceItem], a}. */
        EXCHANGING,
        /** OR into the current room's saved byte and hRoomStatus (SetRoomStatus20, $18:7FB9). */
        CURRENT_ROOM_STATUS,
        /** OR into the current room's saved byte only; hRoomStatus keeps its loaded value (func_007_560D). */
        CURRENT_ROOM_TABLE,
        /** OR into {@code wOverworldRoomStatus + roomId}. */
        OVERWORLD_ROOM_STATUS
    }

    public TradeSequenceEvent {
        if (sourceSlot < 0 || sourceSlot >= RoomEntity.SLOT_COUNT) {
            throw new IllegalArgumentException("Trade event source slot out of range: " + sourceSlot);
        }
        if (kind == null) throw new IllegalArgumentException("Trade event kind cannot be null");
        if ((value & ~0xFF) != 0) throw new IllegalArgumentException("Trade event value must be a byte: " + value);
        if ((roomId & ~0xFF) != 0) throw new IllegalArgumentException("Trade event room must be a byte: " + roomId);
    }

    public static TradeSequenceEvent tradeItem(int sourceSlot, int item, boolean replaceTiles) {
        return new TradeSequenceEvent(sourceSlot, replaceTiles ? Kind.TRADE_ITEM_WITH_TILES : Kind.TRADE_ITEM, item, 0);
    }

    public static TradeSequenceEvent exchanging(int sourceSlot, int value) {
        return new TradeSequenceEvent(sourceSlot, Kind.EXCHANGING, value, 0);
    }

    public static TradeSequenceEvent currentRoomStatus(int sourceSlot, int mask) {
        return new TradeSequenceEvent(sourceSlot, Kind.CURRENT_ROOM_STATUS, mask, 0);
    }

    public static TradeSequenceEvent currentRoomTable(int sourceSlot, int mask) {
        return new TradeSequenceEvent(sourceSlot, Kind.CURRENT_ROOM_TABLE, mask, 0);
    }

    public static TradeSequenceEvent overworldRoomStatus(int sourceSlot, int roomId, int mask) {
        return new TradeSequenceEvent(sourceSlot, Kind.OVERWORLD_ROOM_STATUS, mask, roomId);
    }
}
