package linksawakening.world.entity;

import java.util.Optional;
import linksawakening.world.entity.event.EntityProjectileEvent;
import linksawakening.world.entity.motion.EnemyRecoilMotion;

/**
 * Pure implementation of bank $03's CheckLinkCollisionWithProjectile.
 *
 * <p>This class intentionally owns only the shared projectile paths. Generic
 * enemy hitboxes remain in
 * {@link RoomEntityCombatRules}; the projectile entity types are excluded
 * from that pass in the ROM.</p>
 */
public final class EnemyProjectileCollision {
    static final int ENTITY_OCTOROK_ROCK = 0x0A;
    static final int ENTITY_MOBLIN_ARROW = 0x0C;
    static final int ENTITY_WIZROBE_PROJECTILE = 0x22;
    static final int ENTITY_PAIRODD_PROJECTILE = 0x58;
    static final int ENTITY_LASER_BEAM = 0x2B;
    public static final int LINK_MOTION_NON_INTERACTIVE = 0x02;
    static final int COLLISION_NONE = 0x00;
    static final int COLLISION_PROJECTILE = 0xFF;
    static final int JINGLE_SHIELD_TING = 0x16;
    static final int JINGLE_SWORD_POKE = 0x07;
    static final int JINGLE_ENEMY_BUMP = 0x09;
    static final int WAVE_LINK_HURT = 0x03;
    static final int LINK_IGNORE_COLLISION_COUNTDOWN = 0x0C;
    static final int LINK_KNOCKBACK_LENGTH = 0x14;

    // HitboxPositions._00 at home/entities.asm:$3AAA. Pairodd's projectile
    // uses the normal hitbox flags, just like the regular Pairodd entity.
    private static final int NORMAL_HITBOX_X = 0x08;
    private static final int NORMAL_HITBOX_WIDTH = 0x05;
    private static final int NORMAL_HITBOX_Y = 0x08;
    private static final int NORMAL_HITBOX_HEIGHT = 0x05;

    /* ReversedDirectionsTable at bank $03:$6BD6. */
    private static final int[] REVERSED_DIRECTIONS = {1, 0, 3, 2};
    private static final int[] LASER_LINK_SPEED_X = {0xF8, 0x08, 0x00, 0x00};
    private static final int[] LASER_LINK_SPEED_Y = {0x00, 0x00, 0x08, 0xF8};

    private EnemyProjectileCollision() {}

    /**
     * Applies the ROM's pre-movement projectile collision check.
     *
     * @return one event when the projectile touches Link, otherwise empty
     */
    public static Optional<EntityProjectileEvent> check(
            RoomEntity projectile, int projectileDirection, LinkState link) {
        return check(
                projectile,
                projectileDirection,
                link,
                projectile == null ? 0 : RoomEntityCombatRules.contactDamage(projectile.type()));
    }

    public static Optional<EntityProjectileEvent> check(
            RoomEntity projectile, int projectileDirection, LinkState link, int contactDamage) {
        if (projectile == null || link == null) {
            throw new IllegalArgumentException("Projectile collision inputs cannot be null");
        }
        int type = projectile.type() & 0xFF;
        if (type != ENTITY_OCTOROK_ROCK
                && type != ENTITY_MOBLIN_ARROW
                && type != ENTITY_WIZROBE_PROJECTILE
                && type != ENTITY_PAIRODD_PROJECTILE
                && type != EntityRomConstants.ENTITY_EVIL_EAGLE
                && type != ENTITY_LASER_BEAM) {
            return Optional.empty();
        }
        int direction = type == ENTITY_LASER_BEAM
                ? checkedLaserDirection(projectileDirection)
                : checkedDirection(projectileDirection);

        // CheckLinkCollisionWithProjectile returns before touching any entity
        // collision state when Link is non-interactive or airborne.
        if (link.motionState() >= LINK_MOTION_NON_INTERACTIVE || link.z() != 0) {
            return Optional.empty();
        }

        // hActiveEntityVisualPosY is copied as entity Y minus entity Z by
        // CopyEntityPositionToActivePosition.
        int projectileVisualY = (projectile.y() - projectile.z()) & 0xFF;
        if (!withinRomWindow(link.x(), projectile.x()) || !withinRomWindow(link.y(), projectileVisualY)) {
            return Optional.empty();
        }

        if (type == ENTITY_LASER_BEAM) {
            return checkLaserBeam(projectile, direction, link, contactDamage);
        }

        if (link.usingShield() && link.direction() == REVERSED_DIRECTIONS[direction]) {
            boolean pairoddProjectile = type == ENTITY_PAIRODD_PROJECTILE;
            boolean wizrobeProjectile = type == ENTITY_WIZROBE_PROJECTILE;
            int swordPokeX = pairoddProjectile ? projectile.x() : 0;
            int swordPokeY = pairoddProjectile ? projectileVisualY : 0;
            return Optional.of(new EntityProjectileEvent(
                    projectile.slot(),
                    type,
                    EntityProjectileEvent.Kind.SHIELD_BLOCK,
                    COLLISION_PROJECTILE,
                    0,
                    EntityProjectileEvent.SoundChannel.JINGLE,
                    JINGLE_SHIELD_TING,
                    pairoddProjectile || wizrobeProjectile,
                    pairoddProjectile,
                    swordPokeX,
                    swordPokeY,
                    0,
                    0,
                    0));
        }

        // func_003_6CC0 reaches ApplyLinkCollisionWithEnemy for these generic
        // projectile types. Moblin arrows then jump to UnloadEntityAndReturn;
        // Octorok rocks retain the $FF collision byte and enter the shared
        // wall-transition path; Pairodd's bank-$04 handler clears its slot
        // after consuming the same collision byte.
        boolean pairoddProjectile = type == ENTITY_PAIRODD_PROJECTILE;
        boolean wizrobeProjectile = type == ENTITY_WIZROBE_PROJECTILE;
        boolean remove = type == ENTITY_MOBLIN_ARROW || pairoddProjectile || wizrobeProjectile;
        int collisionValue = pairoddProjectile || wizrobeProjectile
                ? COLLISION_PROJECTILE
                : (remove ? COLLISION_NONE : COLLISION_PROJECTILE);
        int swordPokeX = pairoddProjectile ? projectile.x() : 0;
        int swordPokeY = pairoddProjectile ? projectileVisualY : 0;
        return Optional.of(linkDamageEvent(
                projectile,
                type,
                collisionValue,
                remove,
                pairoddProjectile,
                swordPokeX,
                swordPokeY,
                link,
                contactDamage));
    }

    /**
     * Mirrors the `$58` branch of EnemyCollidedWithSword in bank $03. This is
     * deliberately separate from RoomEntityCombatRules: Pairodd projectiles
     * are not part of the generic enemy combat pass.
     */
    public static Optional<EntityProjectileEvent> checkSwordCollision(
            RoomEntity projectile,
            boolean swordCollisionActive,
            int swordX,
            int swordWidth,
            int swordY,
            int swordHeight) {
        if (projectile == null) {
            throw new IllegalArgumentException("Projectile cannot be null");
        }
        if ((projectile.type() & 0xFF) != ENTITY_PAIRODD_PROJECTILE
                || !swordCollisionActive
                || swordWidth <= 0
                || swordHeight <= 0) {
            return Optional.empty();
        }

        int projectileVisualY = (projectile.y() - projectile.z()) & 0xFF;
        int xDistance = unsignedByteAbs(projectile.x() + NORMAL_HITBOX_X - swordX);
        if (xDistance >= NORMAL_HITBOX_WIDTH + swordWidth) {
            return Optional.empty();
        }
        int yDistance = unsignedByteAbs(projectileVisualY + NORMAL_HITBOX_Y - swordY);
        if (yDistance >= NORMAL_HITBOX_HEIGHT + swordHeight) {
            return Optional.empty();
        }

        return Optional.of(new EntityProjectileEvent(
                projectile.slot(),
                ENTITY_PAIRODD_PROJECTILE,
                EntityProjectileEvent.Kind.SWORD_HIT,
                COLLISION_PROJECTILE,
                0,
                EntityProjectileEvent.SoundChannel.JINGLE,
                JINGLE_ENEMY_BUMP,
                true,
                true,
                projectile.x(),
                projectileVisualY,
                0,
                0,
                LINK_IGNORE_COLLISION_COUNTDOWN));
    }

    private static Optional<EntityProjectileEvent> checkLaserBeam(
            RoomEntity projectile, int projectileDirection, LinkState link, int contactDamage) {
        if (link.usingShield()
                && link.shieldLevel() >= 2
                && reflectsFromMirrorShield(projectileDirection, link.direction())) {
            return Optional.of(new EntityProjectileEvent(
                    projectile.slot(),
                    ENTITY_LASER_BEAM,
                    EntityProjectileEvent.Kind.SHIELD_BLOCK,
                    0x02,
                    0,
                    EntityProjectileEvent.SoundChannel.JINGLE,
                    JINGLE_SWORD_POKE,
                    false,
                    true,
                    projectile.x(),
                    projectile.y(),
                    LASER_LINK_SPEED_X[link.direction()],
                    LASER_LINK_SPEED_Y[link.direction()],
                    0x10));
        }

        // A beam that is not reflected is unloaded by the bank-$15 handler;
        // its source damage group supplies eight points of Link damage.
        return Optional.of(
                linkDamageEvent(projectile, ENTITY_LASER_BEAM, COLLISION_NONE, true, false, 0, 0, link, contactDamage));
    }

    /** Mirrors ApplyLinkCollisionWithEnemy's generic Link response. */
    private static EntityProjectileEvent linkDamageEvent(
            RoomEntity projectile,
            int type,
            int collisionValue,
            boolean remove,
            boolean swordPokeVfx,
            int swordPokeX,
            int swordPokeY,
            LinkState link,
            int contactDamage) {
        // $03:6D56 precedes invincibility and health. The projectile still
        // follows its own unload or bounce path after the damage helper.
        boolean collisionProtected = link.ignoringContactCollisions() || link.invincibilityCounter() != 0;
        if (collisionProtected) {
            return new EntityProjectileEvent(
                    projectile.slot(),
                    type,
                    EntityProjectileEvent.Kind.LINK_DAMAGE,
                    collisionValue,
                    0,
                    EntityProjectileEvent.SoundChannel.NONE,
                    -1,
                    remove,
                    swordPokeVfx,
                    swordPokeX,
                    swordPokeY,
                    0,
                    0,
                    0);
        }

        EnemyRecoilMotion.Vector vector = EnemyRecoilMotion.vectorTowardsLinkForLinkCollision(
                projectile.x(), projectile.y(), projectile.z(), link.x(), link.y(), LINK_KNOCKBACK_LENGTH);
        return new EntityProjectileEvent(
                projectile.slot(),
                type,
                EntityProjectileEvent.Kind.LINK_DAMAGE,
                collisionValue,
                contactDamage,
                EntityProjectileEvent.SoundChannel.WAVE,
                WAVE_LINK_HURT,
                remove,
                swordPokeVfx,
                swordPokeX,
                swordPokeY,
                vector.x() & 0xFF,
                vector.y() & 0xFF,
                0x10);
    }

    /* Data_003_6BDA: expected beam direction for Link right/left/up/down. */
    private static final int[] MIRROR_SHIELD_DIRECTIONS = {0x02, 0x0A, 0x0E, 0x06};

    private static boolean reflectsFromMirrorShield(int beamDirection, int linkDirection) {
        int expected = MIRROR_SHIELD_DIRECTIONS[linkDirection];
        return ((beamDirection - expected) & 0x0F) < 0x05;
    }

    private static boolean withinRomWindow(int linkPosition, int projectilePosition) {
        // The CPU performs an unsigned 8-bit subtraction, adds $06, and
        // rejects values >= $0C.  Keep the wrap explicit; Math.abs is not an
        // equivalent at the screen's byte boundaries.
        return ((linkPosition - projectilePosition + 0x06) & 0xFF) < 0x0C;
    }

    private static int unsignedByteAbs(int value) {
        int difference = value & 0xFF;
        return difference < 0x80 ? difference : 0x100 - difference;
    }

    private static int checkedDirection(int direction) {
        if (direction < 0 || direction > 3) {
            throw new IllegalArgumentException("Projectile direction out of range: " + direction);
        }
        return direction;
    }

    private static int checkedLaserDirection(int direction) {
        if (direction < 0 || direction > 0x0F) {
            throw new IllegalArgumentException("Laser direction out of range: " + direction);
        }
        return direction;
    }

    /** ROM-equivalent Link fields needed by CheckLinkCollisionWithProjectile. */
    public record LinkState(
            int x,
            int y,
            int z,
            int motionState,
            int direction,
            boolean usingShield,
            int shieldLevel,
            int invincibilityCounter,
            boolean ignoringContactCollisions,
            int physicsModifier,
            int animationState) {
        public LinkState(
                int x,
                int y,
                int z,
                int motionState,
                int direction,
                boolean usingShield,
                int shieldLevel,
                int invincibilityCounter,
                boolean ignoringContactCollisions,
                int physicsModifier) {
            this(
                    x,
                    y,
                    z,
                    motionState,
                    direction,
                    usingShield,
                    shieldLevel,
                    invincibilityCounter,
                    ignoringContactCollisions,
                    physicsModifier,
                    0);
        }

        public LinkState(
                int x,
                int y,
                int z,
                int motionState,
                int direction,
                boolean usingShield,
                int shieldLevel,
                int invincibilityCounter,
                boolean ignoringContactCollisions) {
            this(
                    x,
                    y,
                    z,
                    motionState,
                    direction,
                    usingShield,
                    shieldLevel,
                    invincibilityCounter,
                    ignoringContactCollisions,
                    0);
        }

        public LinkState(
                int x,
                int y,
                int z,
                int motionState,
                int direction,
                boolean usingShield,
                int shieldLevel,
                int invincibilityCounter) {
            this(x, y, z, motionState, direction, usingShield, shieldLevel, invincibilityCounter, false);
        }

        public LinkState(int x, int y, int z, int motionState, int direction, boolean usingShield) {
            this(x, y, z, motionState, direction, usingShield, 0, 0);
        }

        public LinkState {
            x &= 0xFF;
            y &= 0xFF;
            z &= 0xFF;
            motionState &= 0xFF;
            if (direction < 0 || direction > 3) {
                throw new IllegalArgumentException("Link direction out of range: " + direction);
            }
            if (shieldLevel < 0 || shieldLevel > 0xFF) {
                throw new IllegalArgumentException("Shield level out of range: " + shieldLevel);
            }
            if (invincibilityCounter < 0 || invincibilityCounter > 0xFF) {
                throw new IllegalArgumentException("Invincibility counter out of range: " + invincibilityCounter);
            }
        }

        /** Existing runtime callers without Link state must not collide. */
        public static LinkState nonInteractive() {
            return new LinkState(0, 0, 0, LINK_MOTION_NON_INTERACTIVE, 0, false, 0, 0);
        }
    }
}
