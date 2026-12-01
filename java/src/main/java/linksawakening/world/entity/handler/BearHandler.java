package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_BEAR;

import java.util.ArrayList;
import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.DialogRequest;

/** BearEntityHandler ($07:4BB5): the Animal Village chef trades the Honeycomb for the Pineapple. */
final class BearHandler {
    static final int TRADING_ITEM_HONEYCOMB = 0x06;
    static final int TRADING_ITEM_PINEAPPLE = 0x07;
    private static final int WALRUS_ROOM = 0xFD;
    // Bank $07 display lists (operands at $07:4BBC, $07:4BC6, $07:4BDB, $07:4BE9 and $07:4BEF).
    private static final int BEAR1_SPRITE_VARIANTS = 0x4BAD;
    private static final int BEAR2_SPRITE_VARIANTS = 0x4BB1;
    private static final int DATA_007_4BAB = 0x4BAB;
    private static final int DATA_007_4B6B = 0x4B6B;
    private static final int DATA_007_4B8B = 0x4B8B;

    private BearHandler() {}

    static void install(EntityHandlerRegistry registry) {
        registry.registerTick(ENTITY_BEAR, EntityTickStage.PHASE_4_BEFORE_FOLLOWER, BearHandler::tick);
    }

    private static final class Slots {
        private final int[] state = new int[RoomEntity.SLOT_COUNT];
        private final int[] variant = new int[RoomEntity.SLOT_COUNT];
        // Absent until first presentation; offsets depend on the bear's fixed room position.
        private final EntitySpriteDefinition[] definitions = new EntitySpriteDefinition[RoomEntity.SLOT_COUNT];
    }

    private static boolean tick(EntityFrameExecution frame) {
        var slotState = frame.slotFrame();
        if (slotState.status() != EntityStatus.ACTIVE || slotState.wasInitializing()) return true;
        Slots slots = frame.motion(Slots.class, Slots::new);
        RoomEntity entity = slotState.updated();
        int slot = entity.slot();
        var story = frame.story();
        int trade = story.tradeSequenceItem();

        // The rectangle uses last frame's variant; zero chooses Data_007_4B6B.
        int presentation = (slots.variant[slot] != 0 ? 1 : 0) + (trade == TRADING_ITEM_HONEYCOMB ? 2 : 0);
        if (slots.definitions[slot] == null) slots.definitions[slot] = definition(frame, entity);
        if (slots.definitions[slot].supported()) {
            slotState.updated(frame.sprites().present(entity, slots.definitions[slot], presentation));
            entity = slotState.updated();
        }
        slots.variant[slot] = 0;
        if (!frame.gates().handlerInteractive()) return true; // ReturnIfNonInteractive_07
        slots.variant[slot] = frame.inputs().frame() & 0x20;
        TradeNpcSupport.pushLinkOut(frame, entity);
        switch (slots.state[slot]) {
            case 0 -> {
                // func_007_7D36: the $38-pixel window; bank 07 exempts the bear from the facing test.
                if (!TradeNpcSupport.talkRequested(frame, entity, 0x38, false)) return true;
                if ((story.savedRoomStatus().overworld(WALRUS_ROOM) & 0x30) != 0) {
                    openDialog(frame, 0x1D3);
                } else if (trade == TRADING_ITEM_HONEYCOMB) {
                    openDialog(frame, 0x1CF);
                    slots.state[slot] = 1;
                } else if (story.followingNpcState().marinFollowing()) {
                    openDialog(frame, 0x1D4);
                } else {
                    openDialog(frame, trade == TRADING_ITEM_PINEAPPLE ? 0x1D2 : 0x1CE);
                }
            }
            case 1 -> {
                if (frame.link().dialogActive()) return true;
                if (frame.link().dialogAskSelectionIndex() != 0) {
                    slots.state[slot] = 0;
                    openDialog(frame, 0x1D1);
                } else {
                    slots.state[slot] = 2;
                    story.writeTradeSequenceItem(slot, TRADING_ITEM_PINEAPPLE, true);
                    frame.enemySpawns()
                            .spawnTradingItem(
                                    entity,
                                    frame.inputs().linkEntityX(),
                                    frame.inputs().linkEntityY());
                    frame.slot().setTransitionCountdown(slot, 0x70);
                }
            }
            default -> {
                if (frame.slot().transitionCountdown(slot) != 0 || frame.link().dialogActive()) return true;
                openDialog(frame, 0x1D2);
                slots.state[slot] = 0;
            }
        }
        return true;
    }

    /** BearOpenDialog ($07:4C83): table-1 dialog placed as if hLinkPositionY were $10. */
    private static void openDialog(EntityFrameExecution frame, int globalDialogId) {
        frame.emit(DialogRequest.atLinkY(globalDialogId >>> 8, globalDialogId & 0xFF, 0x10));
    }

    /**
     * $07:4BB5-$07:4BF4 in call order: Bear1 at Y $4A, Bear2 at X $68/Y $4A, the honeycomb single at
     * ($74,$38) while the Honeycomb is held, then the eight-sprite body. Variant bit 0 selects
     * Data_007_4B8B, bit 1 adds the honeycomb.
     */
    private static EntitySpriteDefinition definition(EntityFrameExecution frame, RoomEntity entity) {
        var sprites = frame.sprites();
        var bear1 = sprites.decodePair(ENTITY_BEAR, 0x07, BEAR1_SPRITE_VARIANTS, 1);
        var bear2 = sprites.decodePair(ENTITY_BEAR, 0x07, BEAR2_SPRITE_VARIANTS, 1);
        var honeycomb = sprites.decodeSingle(ENTITY_BEAR, 0x07, DATA_007_4BAB, 1, 0);
        var still = sprites.decodeRectangle(ENTITY_BEAR, 0x07, DATA_007_4B6B, 1, 8);
        var moving = sprites.decodeRectangle(ENTITY_BEAR, 0x07, DATA_007_4B8B, 1, 8);
        int visualY = (entity.y() - entity.z()) & 0xFF;
        int pairY = 0x4A - visualY;
        List<TradeNpcSprites> presentations = new ArrayList<>(4);
        for (int variant = 0; variant < 4; variant++) {
            var list = new TradeNpcSprites().pair(bear1, 0, pairY, 0).pair(bear2, 0, pairY, 0x68 - entity.x());
            if ((variant & 2) != 0) list.single(honeycomb, 0, 0x38 - visualY, 0x74 - entity.x());
            list.rectangle((variant & 1) != 0 ? moving : still, 0, 0, 0);
            presentations.add(list);
        }
        return TradeNpcSprites.definition(ENTITY_BEAR, 0x07, DATA_007_4B6B, presentations);
    }
}
