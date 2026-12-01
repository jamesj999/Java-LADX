package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_MERMAID_STATUE;

import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.LinkMotionBlockRequest;
import linksawakening.world.entity.motion.RomVectorMath;

/**
 * MermaidStatueEntityHandler ($18:4938): the Scale opens the passage and makes the Magnifying Lens the
 * current trade item, collected later from the cave's trading item.
 */
final class MermaidStatueHandler {
    static final int TRADING_ITEM_SCALE = 0x0D;
    static final int TRADING_ITEM_MAGNIFYING_LENS = 0x0E;
    private static final int ROOM_STATUS_EVENT_2 = 0x20;
    private static final int NOISE_SFX_DOOR_UNLOCKED = 0x04;
    private static final int NOISE_SFX_RUMBLE = 0x11;
    private static final int JINGLE_PUZZLE_SOLVED = 0x02;
    private static final int DATA_018_4928 = 0x4928;

    private MermaidStatueHandler() {}

    static void install(EntityHandlerRegistry registry) {
        registry.registerTick(
                ENTITY_MERMAID_STATUE, EntityTickStage.PHASE_4_BEFORE_FOLLOWER, MermaidStatueHandler::tick);
    }

    private static final class Slots {
        private final int[] state = new int[RoomEntity.SLOT_COUNT];
        private final int[] speedXAccumulator = new int[RoomEntity.SLOT_COUNT];
        // Absent until first presentation in the room.
        private EntitySpriteDefinition definition;
    }

    private static boolean tick(EntityFrameExecution frame) {
        var slotState = frame.slotFrame();
        if (slotState.status() != EntityStatus.ACTIVE || slotState.wasInitializing()) return true;
        Slots slots = frame.motion(Slots.class, Slots::new);
        RoomEntity entity = slotState.updated();
        int slot = entity.slot();
        if (slots.definition == null) {
            slots.definition = frame.sprites().decodeRectangle(ENTITY_MERMAID_STATUE, 0x18, DATA_018_4928, 1, 4);
        }
        if (slots.definition.supported()) {
            entity = frame.sprites().present(entity, slots.definition, 0);
            slotState.updated(entity);
        }
        var story = frame.story();
        switch (slots.state[slot]) {
            case 0 -> {
                // MermaidStatueInitHandler: a statue already moved starts $10 pixels to the left.
                if ((frame.roomInspection().entityRoomStatus() & ROOM_STATUS_EVENT_2) != 0) {
                    slotState.updated(entity.withPosition((entity.x() - 0x10) & 0xFF, entity.y()));
                }
                slots.state[slot] = 1;
            }
            case 1 -> {
                TradeNpcSupport.pushLinkOut(frame, entity);
                if (story.tradeSequenceExchanging() != 0) return true;
                if (!TradeNpcSupport.talkRequested(frame, entity)) return true;
                int trade = story.tradeSequenceItem();
                if (trade == TRADING_ITEM_MAGNIFYING_LENS) return true;
                if (trade != TRADING_ITEM_SCALE) {
                    TradeNpcSupport.dialog(frame, 0x19C);
                    return true;
                }
                story.writeTradeSequenceItem(slot, TRADING_ITEM_MAGNIFYING_LENS, false);
                story.writeTradeSequenceExchanging(slot, 1);
                TradeNpcSupport.noiseSfx(frame, entity, NOISE_SFX_DOOR_UNLOCKED);
                frame.slot().setTransitionCountdown(slot, 0x60);
                story.orCurrentRoomStatus(slot, ROOM_STATUS_EVENT_2); // SetRoomStatus20
                TradeNpcSupport.dialog(frame, 0x116);
                slots.state[slot] = 2;
            }
            default -> {
                // MermaidStatueOpeningHandler: Link stays blocked while the statue slides 16 pixels left.
                frame.emit(new LinkMotionBlockRequest(slot));
                int countdown = frame.slot().transitionCountdown(slot);
                if (countdown == 0) {
                    slots.state[slot] = 1;
                    TradeNpcSupport.jingle(frame, entity, JINGLE_PUZZLE_SOLVED);
                    return true;
                }
                if (countdown == 0x40) TradeNpcSupport.noiseSfx(frame, entity, NOISE_SFX_RUMBLE);
                if (countdown >= 0x40) return true;
                int x = RomVectorMath.addSpeedToPosition(entity.x(), -4, slots.speedXAccumulator, slot);
                slotState.updated(entity.withPosition(x, entity.y()));
            }
        }
        return true;
    }
}
