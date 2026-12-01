package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_HIDING_SLIME_KEY;

import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntityPickupController.SlimeKeyTransitionUpdate;
import linksawakening.world.entity.EntityRoomInspection;
import linksawakening.world.entity.EntitySlotExecution;
import linksawakening.world.entity.EntitySlotLifecycle;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.LinkHeldItemPoseRequest;
import linksawakening.world.entity.event.LinkMotionBlockRequest;

/** ROM handler stages for HidingSlimeKey. */
final class HidingSlimeKeyHandler {
    static void install(EntityHandlerRegistry registry) {
        registry.registerTick(
                ENTITY_HIDING_SLIME_KEY,
                EntityTickStage.PHASE_2_BEFORE_RECOIL_APPLICATION,
                3,
                frame -> phase2HidingSlimeKey(frame.slotFrame(), frame.roomInspection(), frame.lifecycle()));
        registry.registerTick(
                ENTITY_HIDING_SLIME_KEY,
                EntityTickStage.PHASE_2_BEFORE_RECOIL_APPLICATION,
                5,
                HidingSlimeKeyHandler::phase2HidingSlimeKey2);
        registry.registerTick(
                ENTITY_HIDING_SLIME_KEY,
                EntityTickStage.PHASE_2_BEFORE_INITIALIZE,
                0,
                frame -> phase2HidingSlimeKey3(frame.slotFrame(), frame.roomInspection(), frame.lifecycle()));
    }

    private static boolean phase2HidingSlimeKey(
            EntitySlotExecution slotState, EntityRoomInspection roomInspection, EntitySlotLifecycle lifecycle) {
        if (slotState.status() == EntityStatus.ACTIVE
                && !slotState.wasInitializing()
                && (roomInspection.entityRoomStatus() & 0x10) != 0) {
            // HidingSlimeKeyEntityHandler checks ROOM_STATUS_EVENT_1 before
            // calling the shared reveal helper and unloads without touching
            // the source persistence mask.
            lifecycle.disableEntityWithoutPersistence(slotState.entity().slot());
            return false;
        }
        return true;
    }

    private static boolean phase2HidingSlimeKey2(EntityFrameExecution state) {
        var slotState = state.slotFrame();
        var frameInput = state.inputs();

        if (slotState.status() == EntityStatus.ACTIVE && !slotState.wasInitializing()) {
            int slot = slotState.entity().slot();
            SlimeKeyTransitionUpdate keyUpdate = state.pickups()
                    .advanceHidingSlimeKey(
                            slotState.updated(),
                            slot,
                            frameInput.linkEntityX(),
                            frameInput.linkEntityY(),
                            frameInput.linkZ());
            state.slot().setTransitionCountdown(slot, keyUpdate.nextTransitionCountdown());
            if (keyUpdate.reward() != null) {
                state.emit(keyUpdate.reward());
                state.emit(new DialogRequest(0, keyUpdate.reward().dialogLowId()));
            }
            if (keyUpdate.unload()) {
                state.lifecycle().disableEntityWithoutPersistence(slot);
                return false;
            }
            slotState.keyDropTransitionActive(keyUpdate.holdAboveLink());
            if (keyUpdate.holdAboveLink()) {
                state.emit(new LinkMotionBlockRequest(slot));
                state.emit(new LinkHeldItemPoseRequest(slot));
            }
            slotState.updated(keyUpdate.entity());
        }
        return true;
    }

    private static boolean phase2HidingSlimeKey3(
            EntitySlotExecution slotState, EntityRoomInspection roomInspection, EntitySlotLifecycle lifecycle) {
        if ((roomInspection.entityRoomStatus() & 0x10) != 0) {
            // The handler's first instruction is the completed-room
            // gate, including the INIT dispatch path.
            lifecycle.disableEntityWithoutPersistence(slotState.entity().slot());
            return false;
        }
        return true;
    }
}
