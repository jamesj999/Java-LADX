package linksawakening.world.entity;

import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.event.EntityCombatEvent.SoundChannel;
import linksawakening.world.entity.motion.EnemyRecoilMotion;
import linksawakening.world.entity.motion.ThrownEntityMotion;

/** Bank 06 SmasherEntityHandler. The two slots share one ball which either combatant can lift. */
public final class SmasherController {
    private static final int TYPE = EntityRomConstants.ENTITY_SMASHER;

    private enum Ball {
        FREE,
        BOSS_HELD,
        LINK_HELD,
        LINK_THROW,
        BOSS_THROW
    }

    private final Rom rom;
    private final EntitySpriteDefinition ballSprite;
    private DungeonBossFrame.Motion walk, roll;
    private Ball owner;
    private int ballSlot, bossSlot, state, direction, hopSpeed, hopFraction, ballZSpeed, ballZFraction;

    public SmasherController(Rom rom) {
        this.rom = rom;
        var data = RomSymbols.SmasherSpriteVariants;
        ballSprite = new EntitySpriteHandlerCatalog(rom).decodePair(TYPE, data.bank(), data.address(), 1, 0);
    }

    public boolean advance(EntityFrameExecution f) {
        var e = f.slotFrame().entity();
        if (e.sourceLoadOrder() < 0) {
            if (e.status() == EntityStatus.LIFTED) return true;
            if (f.gates().handlerInteractive()) advanceBall(f, e);
            return false;
        }
        if (e.status() == EntityStatus.INIT) {
            if (!f.lifecycle().initializeBossBattle(e)) return false;
            bossSlot = e.slot();
            ballSlot = -1;
            walk = new DungeonBossFrame.Motion();
            roll = new DungeonBossFrame.Motion();
            owner = Ball.FREE;
            state = direction = hopSpeed = hopFraction = ballZSpeed = ballZFraction = 0;
            f.slot().setHealth(bossSlot, f.slotProperties().initialHealth(TYPE));
            f.slot().setHitboxFlags(bossSlot, rom.u8(RomSymbols.HitboxFlagsForEntity.plus(TYPE)));
            f.slot().setOptions1Override(bossSlot, rom.u8(RomSymbols.Options1ForEntity.plus(TYPE)));
            f.replaceEntity(EntitySnapshots.withStatus(e, EntityStatus.ACTIVE));
            return false;
        }
        if (e.status() != EntityStatus.ACTIVE) return true;
        if (!f.gates().handlerInteractive()) return false;
        DungeonBossFrame.intro(f, e);
        if (ballSlot < 0) {
            ballSlot = DungeonBossFrame.spawn(f, 15, TYPE, e.x() + 48, e.y() + 16, ballSprite, 0, 0x92, 0);
            if (ballSlot < 0) return false;
            f.slot().setHitboxFlags(ballSlot, rom.u8(RomSymbols.HitboxFlagsForEntity.plus(TYPE)));
        }
        if (f.slot().ignoreHits(bossSlot) > 0) {
            var recoil = f.motion(EnemyRecoilMotion.class, EnemyRecoilMotion::new);
            if (recoil.isActive(bossSlot)) f.slot().decrementIgnoreHits(bossSlot);
            f.replaceEntity(
                    recoil.advance(e, f.inputs().backgroundCollision(), false).entity());
            if (f.slot().ignoreHits(bossSlot) == 0) recoil.clear(bossSlot);
            return false;
        }
        int zSum = hopFraction + hopSpeed;
        hopFraction = zSum & 15;
        int z = e.z() + (zSum >> 4);
        hopSpeed -= 3;
        boolean landed = z < 0;
        if (landed) hopSpeed = 0;
        e = EntitySnapshots.withZ(e, Math.max(0, z));
        var ball = f.entityAt(ballSlot);
        int timer = f.slot().transitionCountdown(bossSlot);
        int variant = direction & 1;
        switch (state) {
            case 0 -> {
                if (owner == Ball.FREE) {
                    aim(walk, e, ball.x(), ball.y(), 16);
                    e = move(f, e, walk);
                    direction = e.x() > ball.x() ? 1 : 0;
                    if (near(e.x() - ball.x(), 12) && near(e.y() - ball.y(), 12)) {
                        owner = Ball.BOSS_HELD;
                        roll.setSpeed(0, 0);
                        state = 2;
                        f.slot().setTransitionCountdown(bossSlot, 31);
                        f.events().sound(bossSlot, TYPE, SoundChannel.WAVE, 0x1C);
                    }
                } else state = 1;
                if (landed) hopSpeed = 16;
                variant = direction & 1;
            }
            case 1 -> {
                if (owner == Ball.FREE) state = 0;
                if (timer == 0) {
                    timer = 16 + (f.inputs().randomByteSupplier().getAsInt() & 31);
                    f.slot().setTransitionCountdown(bossSlot, timer);
                    direction = timer & 3;
                    walk.setSpeed(
                            rom.s8(RomSymbols.Data_006_45FA.plus(direction)),
                            rom.s8(RomSymbols.Data_006_45FE.plus(direction)));
                }
                if (landed) hopSpeed = 16;
                variant = (direction & 1) | ((f.inputs().frame() >> 2) & 2);
                e = move(f, e, walk);
            }
            case 2 -> {
                variant = (direction & 1) | 2;
                if (timer == 0) {
                    state++;
                    f.slot().setTransitionCountdown(bossSlot, 32);
                } else hold(f, e, ball, ((direction & 1) << 3) | ((timer >> 2) & 7));
            }
            case 3 -> {
                hold(f, e, ball, 0);
                if (timer == 0) {
                    state++;
                    f.slot().setTransitionCountdown(bossSlot, 32);
                    owner = Ball.BOSS_THROW;
                    var thrown = f.entityAt(ballSlot);
                    aim(roll, thrown, f.inputs().linkEntityX(), f.inputs().linkEntityY(), 32);
                    ballZSpeed = 24;
                    hopSpeed = 32;
                    f.slot().setPhysicsFlags(ballSlot, 0x12);
                    f.events().sound(bossSlot, TYPE, SoundChannel.JINGLE, 8);
                } else {
                    if (landed) hopSpeed = 16;
                    direction = e.x() > f.inputs().linkEntityX() ? 1 : 0;
                    aim(walk, e, f.inputs().linkEntityX(), f.inputs().linkEntityY(), 4);
                    e = move(f, e, walk);
                }
                variant = (direction & 1) | 2;
            }
            case 4 -> {
                if (timer == 0) state = 0;
            }
        }
        f.replaceEntity(EntitySnapshots.withFlipAttribute(
                e.withSpriteVariant(variant), (f.slot().flashCountdown(bossSlot) << 2) & 16));
        return false;
    }

    private void hold(EntityFrameExecution f, RoomEntity e, RoomEntity ball, int index) {
        var at = ball.withPosition(e.x() + rom.s8(RomSymbols.Data_006_4650.plus(index)), e.y() + 2);
        f.slots().replace(ballSlot, EntitySnapshots.withZ(at, e.z() - rom.s8(RomSymbols.Data_006_4660.plus(index))));
    }

    private static boolean near(int delta, int radius) {
        return delta >= -radius && delta < radius;
    }

    private static void aim(DungeonBossFrame.Motion speed, RoomEntity from, int x, int y, int length) {
        var v = EnemyRecoilMotion.vectorTowardsLink(from.x(), from.y(), from.z(), x, y, length);
        speed.setSpeed(v.x(), v.y());
    }

    private static RoomEntity move(EntityFrameExecution f, RoomEntity e, DungeonBossFrame.Motion speed) {
        return resolveWalls(f, e, speed, speed.move(e));
    }

    private static RoomEntity resolveWalls(
            EntityFrameExecution f, RoomEntity e, DungeonBossFrame.Motion speed, RoomEntity m) {
        var bg = f.inputs().backgroundCollision();
        int x = bg.blocks(e, (byte) speed.speedX() < 0 ? 1 : 0, m.x(), e.y()) ? e.x() : m.x();
        int y = bg.blocks(e, (byte) speed.speedY() < 0 ? 2 : 3, x, m.y()) ? e.y() : m.y();
        return m.withPosition(x, y);
    }

    private void advanceBall(EntityFrameExecution f, RoomEntity e) {
        if (owner == Ball.BOSS_HELD) return;
        if (e.status() == EntityStatus.THROWN) {
            var thrown = f.motion(ThrownEntityMotion.class, ThrownEntityMotion::new);
            owner = Ball.LINK_THROW;
            roll.setSpeed((byte) thrown.speedX(ballSlot), (byte) thrown.speedY(ballSlot));
            thrown.clear(ballSlot);
            ballZSpeed = 4;
            ballZFraction = 0;
            e = EntitySnapshots.withStatus(e, EntityStatus.ACTIVE);
        }
        int sum = ballZFraction + ballZSpeed;
        ballZFraction = sum & 15;
        int z = e.z() + (sum >> 4);
        ballZSpeed -= 2;
        var next = roll.move(e);
        var moved = resolveWalls(f, e, roll, next);
        boolean wallX = moved.x() != next.x();
        boolean wallY = moved.y() != next.y();
        moved = EntitySnapshots.withZ(moved, Math.max(0, z));
        if (owner == Ball.LINK_THROW) {
            var boss = f.entityAt(bossSlot);
            if (near(moved.x() - boss.x(), 12) && near(moved.y() - moved.z() - boss.y(), 12)) {
                int health = Math.max(0, f.slot().health(bossSlot) - 2);
                f.slot().setHealth(bossSlot, health);
                f.slot().setIgnoreHits(bossSlot, 16);
                f.slot().setFlashCountdown(bossSlot, 32);
                f.motion(EnemyRecoilMotion.class, EnemyRecoilMotion::new)
                        .configureFromSpeed(bossSlot, roll.speedX(), roll.speedY());
                roll.setSpeed(-roll.speedX() >> 1, -roll.speedY() >> 1);
                f.events().sound(bossSlot, TYPE, SoundChannel.WAVE, health == 0 ? 0x10 : 7);
                if (health == 0) {
                    f.slots().replace(bossSlot, EntitySnapshots.withStatus(boss, EntityStatus.DYING));
                    f.lifecycle().disableEntityWithoutPersistence(ballSlot);
                    return;
                }
                owner = Ball.FREE;
            }
        }
        if (z < 0 || wallX || wallY) {
            owner = Ball.FREE;
            f.slot().setPhysicsFlags(ballSlot, 0x92);
            if (z < 0) {
                int rebound = ~(ballZSpeed >> 1);
                ballZSpeed = rebound < 7 ? 0 : 9;
                if (ballZSpeed != 0) f.events().sound(ballSlot, TYPE, SoundChannel.JINGLE, 9);
                roll.setSpeed(roll.speedX() >> 2, roll.speedY() >> 2);
            } else
                roll.setSpeed(wallX ? -roll.speedX() >> 1 : roll.speedX(), wallY ? -roll.speedY() >> 1 : roll.speedY());
        }
        f.replaceEntity(moved);
        if (owner == Ball.FREE
                && f.link().linkAttackStepAnimationCountdown() == 0
                && f.liftThrow().sideViewPotPowerBraceletHeld()
                && near(f.inputs().linkEntityX() - moved.x(), 12)
                && near(f.inputs().linkEntityY() - (moved.y() - moved.z()), 12)
                && f.liftThrow().beginLift(ballSlot, f.inputs().romLinkDirection())) {
            owner = Ball.LINK_HELD;
            f.events().sound(ballSlot, TYPE, SoundChannel.WAVE, 2);
        }
    }
}
