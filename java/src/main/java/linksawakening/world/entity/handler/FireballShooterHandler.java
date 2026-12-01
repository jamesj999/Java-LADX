package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_FIREBALL_SHOOTER;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_GOPONGA_FLOWER_PROJECTILE;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_PHYSICS_HARMLESS;

import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.motion.FireballShooterMotion;
import linksawakening.world.entity.motion.GiantGopongaMotion;
import linksawakening.world.entity.motion.RomVectorMath;

/** FireballShooterEntityHandler ($07:711C): fires a $7D projectile while another enemy is alive. */
final class FireballShooterHandler {
    // The scan at $07:713E skips $82, $9E and $7D in addition to harmless entities.
    private static final int ENTITY_TYPE_82 = 0x82;

    static void install(EntityHandlerRegistry registry) {
        registry.registerInitializer(ENTITY_FIREBALL_SHOOTER, (entity, random) -> registry.motion(
                        FireballShooterMotion.class, FireballShooterMotion::new)
                .initialize(entity.slot(), random));
        registry.registerTick(
                ENTITY_FIREBALL_SHOOTER, EntityTickStage.PHASE_4_BEFORE_FOLLOWER, 0, FireballShooterHandler::tick);
    }

    private static boolean tick(EntityFrameExecution state) {
        var slotState = state.slotFrame();
        if (slotState.status() != EntityStatus.ACTIVE
                || slotState.wasInitializing()
                || !state.gates().handlerInteractive()) {
            return true;
        }
        RoomEntity shooter = slotState.entity();
        var frameInput = state.inputs();
        boolean cadence = state.motion(FireballShooterMotion.class, FireballShooterMotion::new)
                .advance(shooter, frameInput.linkEntityX(), frameInput.linkEntityY());
        if (!cadence || !anotherEnemyActive(state)) return true;
        if (state.roomInspection().roomEventEffectExecuted()) return true;
        int vector = RomVectorMath.vectorTowardsLink(
                shooter.x(),
                shooter.y(),
                shooter.z(),
                frameInput.linkEntityX(),
                frameInput.linkEntityY(),
                FireballShooterMotion.PROJECTILE_SPEED);
        state.enemySpawns()
                .spawnGopongaProjectile(
                        shooter,
                        new GiantGopongaMotion.ProjectileSpawn(
                                shooter.x(),
                                shooter.y(),
                                RomVectorMath.vectorX(vector),
                                RomVectorMath.vectorY(vector)));
        return true;
    }

    private static boolean anotherEnemyActive(EntityFrameExecution state) {
        var entities = state.entities();
        for (int slot = entities.size() - 1; slot >= 0; slot--) {
            RoomEntity candidate = entities.get(slot);
            int type = candidate.type();
            if (type == ENTITY_TYPE_82 || type == ENTITY_FIREBALL_SHOOTER || type == ENTITY_GOPONGA_FLOWER_PROJECTILE) {
                continue;
            }
            if ((state.slot().physicsFlags(slot) & ENTITY_PHYSICS_HARMLESS) != 0) continue;
            if (candidate.status() == EntityStatus.ACTIVE) return true;
        }
        return false;
    }
}
