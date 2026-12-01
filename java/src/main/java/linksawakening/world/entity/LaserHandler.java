package linksawakening.world.entity;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_LASER;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_LASER_BEAM;

import linksawakening.vfx.TransientVfxType;
import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.entity.event.EntityProjectileEvent;
import linksawakening.world.entity.event.TransientVfxRequest;
import linksawakening.world.entity.motion.LaserMotion;

/** Dispatches the existing Beamos parent, sensor and beam at their slot-pipeline stage. */
final class LaserHandler {
    private LaserHandler() {}

    static void install(EntityHandlerRegistry registry) {
        registry.registerTick(ENTITY_LASER, EntityTickStage.PHASE_3_LASER, LaserHandler::advanceLaser);
        registry.registerTick(ENTITY_LASER_BEAM, EntityTickStage.PHASE_3_LASER, LaserHandler::advanceLaserBeam);
    }

    private static boolean advanceLaser(EntityFrameExecution state) {
        var motion = state.motion(LaserMotion.class, LaserMotion::new);
        advanceLaserParent(state, motion);
        return advanceLaserSensor(state, motion);
    }

    private static void advanceLaserParent(EntityFrameExecution state, LaserMotion resolvedLaserMotion) {
        var slotState = state.slotFrame();
        if (slotState.status() == EntityStatus.ACTIVE
                && !slotState.wasInitializing()
                && resolvedLaserMotion.isParent(slotState.entity().slot())) {
            LaserMotion.ParentUpdate laserUpdate = resolvedLaserMotion.advanceParent(slotState.entity());
            slotState.updated(laserUpdate.entity());
            if (laserUpdate.spawnSensor()) {
                state.enemySpawns().spawnLaserSensor(slotState.entity());
            }
            if (laserUpdate.spawnBeam()) {
                if (state.enemySpawns().spawnLaserBeam(slotState.entity())) {
                    state.events()
                            .sound(
                                    slotState.entity().slot(),
                                    slotState.entity().type(),
                                    EntityCombatEvent.SoundChannel.NOISE,
                                    0x08);
                }
            }
        }
    }

    private static boolean advanceLaserSensor(EntityFrameExecution state, LaserMotion resolvedLaserMotion) {
        var slotState = state.slotFrame();
        var frameInput = state.inputs();
        if (slotState.status() == EntityStatus.ACTIVE
                && !slotState.wasInitializing()
                && resolvedLaserMotion.isSensor(slotState.entity().slot())) {
            int ownerSlot = resolvedLaserMotion.parentSlot(slotState.entity().slot());
            RoomEntity owner = ownerSlot >= 0 && ownerSlot < state.slots().size()
                    ? state.slots().get(ownerSlot)
                    : null;
            LaserMotion.SensorUpdate sensorUpdate = resolvedLaserMotion.advanceSensor(
                    slotState.entity(),
                    owner,
                    frameInput.linkEntityX(),
                    frameInput.linkEntityY(),
                    frameInput.projectileLinkState().invincibilityCounter());
            if (sensorUpdate.triggeredParent()
                    && ownerSlot >= 0
                    && ownerSlot < state.slots().size()) {
                // LaserLinkSensorHandler starts the parent's visible
                // pre-fire flash at the same time as its $20 countdown.
                state.combatTables().writeEnemyFlashCountdown(ownerSlot, 0x10);
            }
            if (sensorUpdate.unloaded()) {
                state.lifecycle()
                        .disableEntityWithoutPersistence(slotState.entity().slot());
                return false;
            }
            slotState.updated(sensorUpdate.entity());
        }
        return true;
    }

    private static boolean advanceLaserBeam(EntityFrameExecution state) {
        var resolvedLaserMotion = state.motion(LaserMotion.class, LaserMotion::new);

        var slotState = state.slotFrame();
        var frameInput = state.inputs();
        if (slotState.status() == EntityStatus.ACTIVE
                && !slotState.wasInitializing()
                && resolvedLaserMotion.isBeam(slotState.entity().slot())) {
            var collisionEvent = EnemyProjectileCollision.check(
                    slotState.entity(),
                    resolvedLaserMotion.direction(slotState.entity().slot()),
                    frameInput.projectileLinkState(),
                    state.slotProperties().contactDamage(slotState.entity().slot()));
            if (collisionEvent.isPresent()) {
                EntityProjectileEvent event = collisionEvent.orElseThrow();
                frameInput.projectileEvents().add(event);
                if (event.remove()) {
                    state.lifecycle()
                            .disableEntityWithoutPersistence(slotState.entity().slot());
                    return false;
                }
                // Bank-$15 moves the beam before consuming the collision
                // byte.  A reflected beam therefore advances once in
                // this frame, then reverses the selected speed axis.
                LaserMotion.BeamUpdate beamUpdate =
                        resolvedLaserMotion.advanceBeam(slotState.entity(), frameInput.backgroundCollision());
                if (beamUpdate.unloaded()) {
                    state.lifecycle()
                            .disableEntityWithoutPersistence(slotState.entity().slot());
                    return false;
                }
                slotState.updated(beamUpdate.entity());
                resolvedLaserMotion.reflectBeam(
                        slotState.entity().slot(),
                        frameInput.projectileLinkState().direction());
                if (event.swordPokeVfx()) {
                    state.events()
                            .vfx(new TransientVfxRequest(
                                    TransientVfxType.SWORD_POKE,
                                    slotState.updated().x(),
                                    slotState.updated().y()));
                }
            } else {
                LaserMotion.BeamUpdate beamUpdate =
                        resolvedLaserMotion.advanceBeam(slotState.entity(), frameInput.backgroundCollision());
                if (beamUpdate.unloaded()) {
                    state.lifecycle()
                            .disableEntityWithoutPersistence(slotState.entity().slot());
                    return false;
                }
                slotState.updated(beamUpdate.entity());
                state.events()
                        .vfx(new TransientVfxRequest(
                                TransientVfxType.LASER_BEAM,
                                slotState.updated().x() + 0x04,
                                slotState.updated().y()));
            }
        }
        return true;
    }
}
