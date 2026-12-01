package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_BEETLE_SPAWNER;

import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.motion.BeetleSpawnerMotion;
import linksawakening.world.entity.motion.RomVectorMath;

/** BeetleSpawnerEntityHandler ($15:750D) and its beetle branch ($15:757F). */
final class BeetleSpawnerHandler {
    static void install(EntityHandlerRegistry registry) {
        registry.registerInitializer(ENTITY_BEETLE_SPAWNER, (entity, random) -> registry.motion(
                        BeetleSpawnerMotion.class, BeetleSpawnerMotion::new)
                .initialize(entity.slot()));
        registry.registerTick(ENTITY_BEETLE_SPAWNER, EntityTickStage.PHASE_1_AFTER_STATUS_TIMERS, 0, state -> {
            state.motion(BeetleSpawnerMotion.class, BeetleSpawnerMotion::new)
                    .tickBackgroundCollisionDelay(state.slotFrame().entity().slot());
            return true;
        });
        registry.registerTick(
                ENTITY_BEETLE_SPAWNER, EntityTickStage.PHASE_4_BEFORE_FOLLOWER, 0, BeetleSpawnerHandler::tick);
    }

    private static boolean tick(EntityFrameExecution state) {
        var slotState = state.slotFrame();
        if (slotState.status() != EntityStatus.ACTIVE) return true;
        var motion = state.motion(BeetleSpawnerMotion.class, BeetleSpawnerMotion::new);
        RoomEntity entity = slotState.updated();
        int slot = entity.slot();
        if (!motion.isBeetle(slot)) {
            // The spawner never renders, including on its EntityInitNoop frame.
            slotState.applyGenericGroundInteraction(false);
            slotState.updated(EntitySnapshots.withVariant(entity, -1));
            if (!slotState.wasInitializing()
                    && state.gates().handlerInteractive()
                    && motion.advanceSpawner(
                            entity, state.inputs().linkEntityX(), state.inputs().linkEntityY())) {
                spawnBeetle(state, entity, motion);
            }
            return true;
        }
        if (slotState.wasInitializing()) return true;
        slotState.applyGenericGroundInteraction(false);
        if (!state.gates().handlerInteractive()) return true;
        // ApplyRecoilIfNeeded_15 decrements a non-zero ignore-hits countdown and
        // returns from the handler. The shared recoil step has already done so
        // when a weapon recoil is active; SpawnNewEntityInRange's countdown of
        // one has no recoil vector, so its decrement happens here.
        if (slotState.ignoreHitsBeforeRecoil() != 0) {
            if (state.slot().ignoreHits(slot) == slotState.ignoreHitsBeforeRecoil()) {
                state.slot().decrementIgnoreHits(slot);
            }
            return true;
        }
        BeetleSpawnerMotion.BeetleUpdate update = motion.advanceBeetle(
                entity,
                state.inputs().frame(),
                state.slot().transitionCountdown(slot),
                state.inputs().randomByteSupplier(),
                state.inputs().backgroundCollision());
        state.slot().setTransitionCountdown(slot, update.transitionCountdown());
        slotState.updated(update.entity());
        slotState.applyGenericGroundInteraction(update.backgroundApplied());
        return true;
    }

    private static void spawnBeetle(EntityFrameExecution state, RoomEntity spawner, BeetleSpawnerMotion motion) {
        int beetleSlot = state.enemySpawns()
                .spawnInRange(
                        spawner,
                        ENTITY_BEETLE_SPAWNER,
                        BeetleSpawnerMotion.HIGHEST_SPAWN_SLOT,
                        BeetleSpawnerMotion.BEETLE_PHYSICS_FLAGS,
                        BeetleSpawnerMotion.BEETLE_SPAWN_COUNTDOWN);
        if (beetleSlot < 0) return;
        // ApplyVectorTowardsLink runs with bc set to the new beetle.
        int vector = RomVectorMath.vectorTowardsLink(
                spawner.x(),
                spawner.y(),
                spawner.z(),
                state.inputs().linkEntityX(),
                state.inputs().linkEntityY(),
                BeetleSpawnerMotion.BEETLE_SPAWN_SPEED);
        motion.initializeBeetle(beetleSlot, RomVectorMath.vectorX(vector), RomVectorMath.vectorY(vector));
    }
}
