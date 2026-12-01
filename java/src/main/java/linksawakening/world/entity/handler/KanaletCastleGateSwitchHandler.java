package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_KANALET_CASTLE_GATE_SWITCH;

import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.entity.event.LinkMotionBlockRequest;
import linksawakening.world.entity.event.ScreenShakeRequest;

/** Bank $15 gate-switch entity, armed by the floor switch in Kanalet Castle. */
final class KanaletCastleGateSwitchHandler {
    private static final int ROOM_STATUS_EVENT_2 = 0x20;

    private final int[] states = new int[RoomEntity.SLOT_COUNT];

    static void install(EntityHandlerRegistry registry) {
        var handler = new KanaletCastleGateSwitchHandler();
        registry.registerTick(
                ENTITY_KANALET_CASTLE_GATE_SWITCH, EntityTickStage.PHASE_2_AFTER_RECOIL_APPLICATION, 4, handler::tick);
    }

    private boolean tick(EntityFrameExecution frame) {
        RoomEntity entity = frame.slotFrame().entity();
        int slot = entity.slot();
        if ((frame.roomInspection().entityRoomStatus() & ROOM_STATUS_EVENT_2) != 0) {
            frame.lifecycle().disableEntityWithoutPersistence(slot);
            return false;
        }
        if (frame.slotFrame().wasInitializing()) {
            states[slot] = 0;
            frame.replaceEntity(EntitySnapshots.withStatus(entity, EntityStatus.ACTIVE));
        }
        if (!frame.gates().handlerInteractive()) return false;

        int countdown = frame.slot().transitionCountdown(slot);
        switch (states[slot]) {
            case 0 -> {
                if (frame.roomInspection().floorSwitchPressed()) {
                    states[slot] = 1;
                    frame.slot().setTransitionCountdown(slot, 0x20);
                }
            }
            case 1 -> {
                frame.emit(new LinkMotionBlockRequest(slot));
                if (countdown == 0) {
                    states[slot] = 2;
                    frame.slot().setTransitionCountdown(slot, 0x30);
                    frame.emit(new EntityCombatEvent(
                            slot,
                            ENTITY_KANALET_CASTLE_GATE_SWITCH,
                            0,
                            false,
                            EntityCombatEvent.SoundChannel.NOISE,
                            0x11));
                }
            }
            case 2 -> {
                frame.emit(new LinkMotionBlockRequest(slot));
                if (countdown != 0) {
                    frame.emit(ScreenShakeRequest.horizontalFrame(slot, (countdown & 4) == 0 ? 1 : -1));
                } else {
                    frame.emit(new DialogRequest(0, 0x39));
                    frame.lifecycle().requestRoomStatusMask(ROOM_STATUS_EVENT_2);
                    frame.lifecycle().disableEntityWithoutPersistence(slot);
                }
            }
            default -> throw new IllegalStateException("Invalid Kanalet gate switch state");
        }
        return false;
    }
}
