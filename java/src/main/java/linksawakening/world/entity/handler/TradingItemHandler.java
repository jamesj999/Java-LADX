package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_TRADING_ITEM;

import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.LinkAttackClearRequest;
import linksawakening.world.entity.event.LinkHeldItemPoseRequest;
import linksawakening.world.entity.event.LinkMotionBlockRequest;

/**
 * TradingItemEntityHandler ($07:5510): the received trade item, shown on Link's touch and then held
 * above his head until its "You got" dialog closes. Spawned by CreateTradingItemEntity ($00:0C0C)
 * or placed by the room entity lists.
 */
final class TradingItemHandler {
    static final int MUSIC_OBTAIN_ITEM = 0x10;
    private static final int ROOM_OW_KANALET_KIKI_BRIDGE_NORTH = 0x6B;
    private static final int ROOM_OW_KANALET_MOAT_EAST_OF_GATE = 0x7A;
    private static final int ROOM_OW_SEASHELL_MANSION_EAST_SHELL = 0x8B;
    private static final int ROOM_OW_KANALET_KIKI_BRIDGE = 0x7B;
    private static final int ROOM_OW_SIREN = 0xC9;
    private static final int OW_ROOM_STATUS_CHANGED = 0x10;
    private static final int ROOM_STATUS_EVENT_2 = 0x20;

    private TradingItemHandler() {}

    static void install(EntityHandlerRegistry registry) {
        registry.registerTick(ENTITY_TRADING_ITEM, EntityTickStage.PHASE_4_BEFORE_FOLLOWER, TradingItemHandler::tick);
    }

    private static boolean tick(EntityFrameExecution frame) {
        var slotState = frame.slotFrame();
        if (slotState.status() != EntityStatus.ACTIVE) return true;
        RoomEntity entity = slotState.updated();
        int slot = entity.slot();
        var room = frame.roomInspection();
        var story = frame.story();

        if (!room.indoorRoom()) {
            int roomId = room.entityRoomId();
            boolean kikiBridgeRoom = roomId == ROOM_OW_KANALET_KIKI_BRIDGE_NORTH
                    || roomId == ROOM_OW_KANALET_MOAT_EAST_OF_GATE
                    || roomId == ROOM_OW_SEASHELL_MANSION_EAST_SHELL
                    || roomId == ROOM_OW_KANALET_KIKI_BRIDGE;
            // $07:5528: until Kiki's bridge exists the item is neither drawn nor collectable.
            if (kikiBridgeRoom
                    && (story.savedRoomStatus().overworld(ROOM_OW_KANALET_KIKI_BRIDGE) & OW_ROOM_STATUS_CHANGED) == 0) {
                slotState.updated(withVariant(entity, -1));
                return true;
            }
        }
        if ((room.entityRoomStatus() & ROOM_STATUS_EVENT_2) != 0) {
            frame.lifecycle().disableEntityWithoutPersistence(slot);
            return false;
        }

        // $07:5545: on GBC the pair comes from TradingItem3SpriteVariants + (item - 1) * 4.
        int item = story.tradeSequenceItem();
        entity = withVariant(entity, (item - 1) & 0xFF);
        slotState.updated(entity);

        int countdown = frame.slot().transitionCountdown(slot);
        int linkX = frame.inputs().linkEntityX();
        int linkY = frame.inputs().linkEntityY();
        if (countdown == 0) {
            if (story.pickupOverlapsLink(entity, linkX, linkY)) {
                frame.requestMusic(MUSIC_OBTAIN_ITEM);
                frame.slot().setTransitionCountdown(slot, 0x68);
                story.startItemGetLock(0x66);
                frame.emit(new LinkAttackClearRequest(slot)); // ResetSpinAttack ($00:0CAF)
            }
            return true;
        }
        if (countdown == 0x10) {
            frame.slot().setTransitionCountdown(slot, 0x0F);
            int dialog = story.tradingItemDialog(item);
            if (dialog >= 0) TradeNpcSupport.dialog(frame, dialog);
        } else if (countdown == 0x01) {
            story.writeTradeSequenceExchanging(slot, 0);
            story.orCurrentRoomTable(slot, ROOM_STATUS_EVENT_2);
            frame.lifecycle().disableEntityWithoutPersistence(slot);
            return false;
        }

        // $07:55CD: follow Link's head; the Siren room forces wC13B to 4 first.
        int yOffset = room.entityRoomId() == ROOM_OW_SIREN ? 4 : frame.inputs().entityYOffset();
        RoomEntity held = entity.withPosition(linkX, (linkY + yOffset - 0x10) & 0xFF);
        slotState.updated(EntitySnapshots.withZ(held, frame.inputs().linkZ() & 0xFF));
        frame.emit(new LinkHeldItemPoseRequest(slot));
        frame.emit(new LinkMotionBlockRequest(slot));
        frame.emit(new LinkAttackClearRequest(slot));
        return true;
    }

    private static RoomEntity withVariant(RoomEntity entity, int variant) {
        int bounded = entity.spriteDefinition().supported()
                        && (variant < 0 || variant >= entity.spriteDefinition().variantCount())
                ? -1
                : variant;
        return entity.spriteVariant() == bounded ? entity : entity.withSpriteVariant(bounded);
    }
}
