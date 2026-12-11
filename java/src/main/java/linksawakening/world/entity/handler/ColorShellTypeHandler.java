package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.MAP_COLOR_DUNGEON;
import static linksawakening.world.entity.EntitySnapshots.withStatus;
import static linksawakening.world.entity.EntityTypeRules.persistentClearMask;

import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.motion.ColorShellMotion;
import linksawakening.world.entity.motion.ColorShellMotion.ColorShellFrame;

/** ROM handler stages for ColorShellType. */
final class ColorShellTypeHandler {
    static void install(EntityHandlerRegistry registry) {
        registry.registerTick(0xE9, EntityTickStage.PHASE_2_FALLING, 0, ColorShellTypeHandler::phase2ColorShellType);
        registry.registerTick(0xEA, EntityTickStage.PHASE_2_FALLING, 0, ColorShellTypeHandler::phase2ColorShellType);
        registry.registerTick(0xEB, EntityTickStage.PHASE_2_FALLING, 0, ColorShellTypeHandler::phase2ColorShellType);
        registry.registerTick(
                0xE9, EntityTickStage.PHASE_2_AFTER_INITIALIZE, 11, ColorShellTypeHandler::phase2ColorShellType2);
        registry.registerTick(
                0xEA, EntityTickStage.PHASE_2_AFTER_INITIALIZE, 11, ColorShellTypeHandler::phase2ColorShellType2);
        registry.registerTick(
                0xEB, EntityTickStage.PHASE_2_AFTER_INITIALIZE, 11, ColorShellTypeHandler::phase2ColorShellType2);
        registry.registerTick(
                0xE9, EntityTickStage.PHASE_5_BEFORE_COMMIT, 1, ColorShellTypeHandler::phase5ColorShellType);
        registry.registerTick(
                0xEA, EntityTickStage.PHASE_5_BEFORE_COMMIT, 1, ColorShellTypeHandler::phase5ColorShellType);
        registry.registerTick(
                0xEB, EntityTickStage.PHASE_5_BEFORE_COMMIT, 1, ColorShellTypeHandler::phase5ColorShellType);
    }

    private static boolean phase2ColorShellType(EntityFrameExecution state) {
        var slotState = state.slotFrame();

        if (state.roomInspection().entityMapId() == MAP_COLOR_DUNGEON) {
            state.motion(ColorShellMotion.class, ColorShellMotion::new).enterState6(slotState.entity());
            RoomEntity activeShell = state.slotProperties()
                    .refreshColorShellDisplay(withStatus(slotState.entity(), EntityStatus.ACTIVE), EntityStatus.ACTIVE);
            state.replaceEntity(activeShell);
            return false;
        }
        return true;
    }

    private static boolean phase2ColorShellType2(EntityFrameExecution state) {
        var slotState = state.slotFrame();

        state.motion(ColorShellMotion.class, ColorShellMotion::new)
                .initialize(slotState.entity().slot());

        return true;
    }

    private static boolean phase5ColorShellType(EntityFrameExecution state) {
        var slotState = state.slotFrame();
        var frameInput = state.inputs();

        if (slotState.status() == EntityStatus.ACTIVE && !slotState.wasInitializing()) {
            var motion = state.motion(ColorShellMotion.class, ColorShellMotion::new);
            ColorShellMotion.Update shellUpdate = motion.advance(new ColorShellFrame(
                    slotState.entity(),
                    frameInput.frame(),
                    frameInput.linkEntityX(),
                    frameInput.linkEntityY(),
                    frameInput.randomByteSupplier(),
                    frameInput.backgroundCollision(),
                    state.slot().ignoreHits(slotState.entity().slot()),
                    state.roomInspection().colorShellWorld(),
                    state.entities()));
            slotState.updated(shellUpdate.entity());
            int slot = slotState.entity().slot();
            state.slot().setIgnoreHits(slot, shellUpdate.nextIgnoreHitsCountdown());
            // Bank $36 sets flags on the live entity, including no damage and no projectile hits
            // after seating a shell. Keep the ROM-authored shadow and collision radius.
            state.slot().setPhysicsFlags(slot, (state.slot().physicsFlags(slot) & 0x1F) | motion.physicsFlags(slot));
            if (shellUpdate.unloadRequested()) {
                state.lifecycle().requestPersistentClearMask(persistentClearMask(slotState.entity()));
                state.lifecycle()
                        .disableEntityWithoutPersistence(slotState.entity().slot());
                return false;
            }
        }
        return true;
    }
}
