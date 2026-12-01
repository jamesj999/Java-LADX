package linksawakening.world.entity;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_FLAME_SHOOTER;

import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.entity.event.EntityProjectileEvent;
import linksawakening.world.entity.motion.EnemyRecoilMotion;

/** Bank $15 FlameShooterEntityHandler, including its two kinds of spawned $E2 slots. */
public final class FlameShooter {
    private final EntitySpriteDefinition nozzle, stream, fragments;
    private final int[] offsets, speeds;
    private final int physics, options;
    private final boolean[] split = new boolean[RoomEntity.SLOT_COUNT];

    private FlameShooter(Rom rom) {
        var catalog = new EntitySpriteHandlerCatalog(rom);
        var base = RomSymbols.FlameShooterSpriteVariants;
        nozzle = catalog.decodePair(ENTITY_FLAME_SHOOTER, base.bank(), base.address(), 2, 0);
        base = RomSymbols.Unknown045SpriteVariants;
        stream = catalog.decodePair(ENTITY_FLAME_SHOOTER, base.bank(), base.address(), 3, 0);
        base = RomSymbols.Unknown046SpriteVariants;
        fragments = catalog.decodePair(ENTITY_FLAME_SHOOTER, base.bank(), base.address(), 2, 0);
        offsets = rom.s8Table(RomSymbols.Data_015_4DB1, 2);
        speeds = rom.s8Table(RomSymbols.Data_015_4DB3, 2);
        physics = rom.u8(RomSymbols.PhysicsFlagsForEntity.plus(ENTITY_FLAME_SHOOTER));
        options = rom.u8(RomSymbols.Options1ForEntity.plus(ENTITY_FLAME_SHOOTER));
    }

    public static void install(EntityHandlerRegistry registry, Rom rom) {
        var handler = new FlameShooter(rom);
        registry.registerTick(ENTITY_FLAME_SHOOTER, EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES, handler::tick);
    }

    private boolean tick(EntityFrameExecution f) {
        RoomEntity e = f.slotFrame().entity();
        if (e.status() == EntityStatus.INIT) {
            f.replaceEntity(
                    EntitySnapshots.withDefinition(EntitySnapshots.withStatus(e, EntityStatus.ACTIVE), nozzle, 0));
            return false;
        }
        if (!f.gates().handlerInteractive()) return false;
        if (e.sourceLoadOrder() >= 0) fire(f, e);
        else advanceChild(f, e);
        return false;
    }

    private void fire(EntityFrameExecution f, RoomEntity e) {
        int phase = (f.physicsTables().readEntityInertia(e.slot()) + 1) & 255;
        f.physicsTables().writeEntityInertia(e.slot(), phase);
        int variant = f.slot().transitionCountdown(e.slot()) > 0 ? 1 : 0;
        if ((phase & 15) == 0) {
            f.slot().setTransitionCountdown(e.slot(), 8);
            if (spawn(f, e.x(), e.y() + 4, stream, 0, 0x30) >= 0)
                f.events().sound(e.slot(), e.type(), EntityCombatEvent.SoundChannel.NOISE, 0x12);
        }
        f.replaceEntity(EntitySnapshots.withDefinition(e, nozzle, variant));
    }

    private int spawn(EntityFrameExecution f, int x, int y, EntitySpriteDefinition sprite, int variant, int lifetime) {
        int slot = DungeonBossFrame.spawn(f, 15, ENTITY_FLAME_SHOOTER, x, y, sprite, variant, physics, options);
        if (slot >= 0) {
            split[slot] = false;
            f.slot().setTransitionCountdown(slot, lifetime);
        }
        return slot;
    }

    private void advanceChild(EntityFrameExecution f, RoomEntity e) {
        int slot = e.slot(), timer = f.slot().transitionCountdown(slot);
        e = EntitySnapshots.withFlipAttribute(e, (f.inputs().frame() << 2) & 0x10);
        if (e.spriteDefinition() == fragments) {
            int x = f.physicsTables().advanceFallingX(e.x(), speeds[e.spriteVariant()], slot);
            int y = f.physicsTables().advanceFallingY(e.y(), 0x0C, slot);
            e = e.withPosition(x, y);
        } else {
            boolean previouslyBlocked = split[slot];
            checkContact(f, e);
            e = e.withPosition(e.x(), (e.y() + 1) & 255);
            // hActiveEntityState was latched before this tick's shield check.
            if (previouslyBlocked) {
                for (int side = 0; side < 2; side++) {
                    if (spawn(f, e.x() + offsets[side], e.y(), fragments, side, 0x20) < 0) break;
                }
                f.lifecycle().disableEntityWithoutPersistence(slot);
                return;
            }
            if (timer == 0x20 || timer == 0x10) e = e.withSpriteVariant(Math.min(2, e.spriteVariant() + 1));
        }
        if (timer == 0) f.lifecycle().disableEntityWithoutPersistence(slot);
        else f.replaceEntity(e);
    }

    private void checkContact(EntityFrameExecution f, RoomEntity e) {
        var link = f.inputs().projectileLinkState();
        if (!f.gates().handlerLinkCollisionEnabled()
                || link.motionState() >= EnemyProjectileCollision.LINK_MOTION_NON_INTERACTIVE) return;
        if (link.usingShield()
                && link.shieldLevel() == 2
                && link.direction() == 2
                && !f.inputs().swordCollisionActive()
                && EnemyAttackContext.shieldOverlapsDefaultHitbox(e, link)) {
            split[e.slot()] = true;
            f.inputs()
                    .projectileEvents()
                    .add(EntityProjectileEvent.builder(e.slot(), e.type(), EntityProjectileEvent.Kind.SHIELD_BLOCK)
                            .linkSpeedX(f.context().linkSpeedX() & 255)
                            .linkSpeedY(4)
                            .linkIgnoreCollisionCountdown(8)
                            .build());
        } else if (link.z() == 0
                && !link.ignoringContactCollisions()
                && link.invincibilityCounter() == 0
                && RoomEntityCombatRules.overlapsDefaultLinkHitbox(e, link.x(), link.y())) {
            var recoil = EnemyRecoilMotion.vectorTowardsLink(e.x(), e.y(), 0, link.x(), link.y(), 0x14);
            var flame = EnemyRecoilMotion.vectorTowardsLink(e.x(), e.y(), 0, link.x(), link.y(), 0x30);
            f.inputs()
                    .projectileEvents()
                    .add(EntityProjectileEvent.builder(e.slot(), e.type(), EntityProjectileEvent.Kind.LINK_DAMAGE)
                            .linkDamage(f.slotProperties().contactDamage(e.slot()))
                            .soundChannel(EntityProjectileEvent.SoundChannel.WAVE)
                            .soundId(3)
                            .linkSpeedX(recoil.x() & 255)
                            .linkSpeedY(flame.y() & 255)
                            .linkIgnoreCollisionCountdown(0x10)
                            .build());
        }
    }
}
