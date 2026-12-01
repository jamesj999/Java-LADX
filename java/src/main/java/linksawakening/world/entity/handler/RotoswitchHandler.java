package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_ROTOSWITCH_BLUE;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_ROTOSWITCH_RED;
import static linksawakening.world.entity.EntityRomConstants.isRotoswitch;

import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.motion.RotoswitchMotion;

/** Color Dungeon rotoswitch dispatch, including propagation to the rest of the slot table. */
final class RotoswitchHandler {
    static void install(EntityHandlerRegistry registry) {
        for (int type = ENTITY_ROTOSWITCH_RED; type <= ENTITY_ROTOSWITCH_BLUE; type++) {
            registry.registerTick(type, EntityTickStage.PHASE_2_AFTER_RECOIL_APPLICATION, 4, RotoswitchHandler::tick);
        }
    }

    private static boolean tick(EntityFrameExecution frame) {
        RoomEntity entity = frame.slotFrame().entity();
        int slot = entity.slot();
        RotoswitchMotion motion = frame.motion(RotoswitchMotion.class, RotoswitchMotion::new);
        frame.slot().setHealth(slot, 0xFF);
        if (frame.slotFrame().wasInitializing()) {
            boolean solved = (frame.roomInspection().entityRoomStatus() & 0x10) != 0;
            motion.setState(slot, solved ? RotoswitchMotion.SOLVED : RotoswitchMotion.IDLE);
            entity = EntitySnapshots.withStatus(entity, EntityStatus.ACTIVE);
            frame.replaceEntity(entity.withSpriteVariant(solved ? 8 : (entity.type() - ENTITY_ROTOSWITCH_RED) << 2));
            return false;
        }

        if (frame.gates().handlerLinkCollisionEnabled()) {
            frame.background()
                    .requestArmosLinkPush(
                            entity,
                            frame.inputs().linkEntityX(),
                            frame.inputs().linkEntityY(),
                            frame.inputs().projectileLinkState().motionState());
        }
        if (frame.roomInspection().roomEventResolved()) {
            frame.slot().setFlashCountdown(slot, 0);
            frame.slot().setIgnoreHits(slot, 0);
            return false;
        }

        int room = frame.roomInspection().entityRoomId();
        switch (motion.state(slot)) {
            case RotoswitchMotion.IDLE -> {
                if (frame.gates().handlerInteractive()
                        && (entity.spriteVariant() & 3) == 0
                        && frame.slot().ignoreHits(slot) != 0) {
                    frame.slot().setFlashCountdown(slot, 0);
                    startTurn(frame, motion, entity);
                    for (RoomEntity other : frame.entities()) {
                        if (other.slot() == slot || !isRotoswitch(other.type())) continue;
                        if (RotoswitchMotion.turnsWith(entity, other, room)) {
                            startTurn(frame, motion, other);
                        } else {
                            motion.setState(other.slot(), RotoswitchMotion.WAITING);
                        }
                    }
                }
            }
            case RotoswitchMotion.WAITING -> {
                for (RoomEntity other : frame.entities()) {
                    if (isRotoswitch(other.type()) && motion.state(other.slot()) == RotoswitchMotion.IDLE) {
                        finishTurn(frame, motion, slot);
                        break;
                    }
                }
            }
            case RotoswitchMotion.TURNING -> {
                if (frame.slot().transitionCountdown(slot) == 0) {
                    int variant = RotoswitchMotion.nextVariant(entity.spriteVariant(), room);
                    frame.replaceEntity(entity.withSpriteVariant(variant));
                    if ((variant & 3) == 0) finishTurn(frame, motion, slot);
                    frame.slot().setTransitionCountdown(slot, 4);
                }
            }
            default -> {}
        }
        return false;
    }

    private static void startTurn(EntityFrameExecution frame, RotoswitchMotion motion, RoomEntity entity) {
        frame.replaceEntityInSlot(entity.withSpriteVariant(entity.spriteVariant() + 1));
        frame.slot().setTransitionCountdown(entity.slot(), 4);
        motion.setState(entity.slot(), RotoswitchMotion.TURNING);
    }

    private static void finishTurn(EntityFrameExecution frame, RotoswitchMotion motion, int slot) {
        frame.slot().setIgnoreHits(slot, 0);
        motion.setState(slot, RotoswitchMotion.IDLE);
    }
}
