package linksawakening.world.entity;

import java.util.Objects;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.event.EntityCombatEvent.SoundChannel;
import linksawakening.world.entity.motion.EnemyRecoilMotion;

/** Bank 05 GhomaEntityHandler. Each room crab independently owns its timers and attack choice. */
public final class GhomaController {
    private final Rom rom;
    private final Crab[] crabs = new Crab[RoomEntity.SLOT_COUNT];

    private static final class Crab {
        private final DungeonBossFrame.Motion motion = new DungeonBossFrame.Motion();
        private int state, direction, animation, private1, private2, private3, originY, targetY, death;
        private boolean returning, wall;
    }

    public GhomaController(Rom rom) {
        this.rom = Objects.requireNonNull(rom);
    }

    public boolean advance(EntityFrameExecution f) {
        RoomEntity e = f.slotFrame().entity();
        int slot = e.slot();
        if (e.status() == EntityStatus.INIT) {
            if (!f.lifecycle().initializeBossBattle(e)) return false;
            crabs[slot] = new Crab();
            // EntityInitWithRandomDirection consumes a byte even though state 0 chooses a new heading.
            crabs[slot].direction = f.inputs().randomByteSupplier().getAsInt() & 3;
            f.slot().setHitboxFlags(slot, rom.u8(RomSymbols.HitboxFlagsForEntity.plus(e.type())));
            f.slot().setOptions1Override(slot, rom.u8(RomSymbols.Options1ForEntity.plus(e.type())));
            f.replaceEntity(EntitySnapshots.withStatus(e, EntityStatus.ACTIVE));
            return false;
        }
        Crab c = crabs[slot];
        if (f.gates().projectileTimersInteractive()) {
            if (c.private1 > 0) c.private1--;
            if (c.private2 > 0) c.private2--;
            if (c.private3 > 0) c.private3--;
        }
        if (f.link().linkPlayingOcarinaCountdown() == 1) {
            openEye(c);
            e = e.withSpriteVariant(1);
            f.replaceEntity(e);
        }
        if (e.status() == EntityStatus.DYING) {
            die(f, e, c);
            return false;
        }
        if (e.status() != EntityStatus.ACTIVE || !f.gates().handlerInteractive()) return false;
        DungeonBossFrame.intro(f, e);
        DungeonBossFrame.decrementIgnoreHits(f, slot);
        RoomEntity moved = c.motion.move(e);
        var collision = f.inputs().backgroundCollision();
        c.wall = collision.blocks(e, (byte) c.motion.speedX() < 0 ? 1 : 0, moved.x(), e.y());
        if (c.wall) moved = moved.withPosition(e.x(), moved.y());
        if (collision.blocks(e, (byte) c.motion.speedY() < 0 ? 2 : 3, moved.x(), moved.y()))
            moved = moved.withPosition(moved.x(), e.y());
        int variant =
                switch (c.state) {
                    case 0 -> {
                        c.direction = f.inputs().randomByteSupplier().getAsInt() & 1;
                        c.motion.setSpeedX(rom.s8(RomSymbols.Data_005_7B51.plus(c.direction)));
                        c.state = 1;
                        yield e.spriteVariant();
                    }
                    case 1 -> patrol(f, moved, c);
                    case 2 -> charge(f, moved, c);
                    default -> shoot(f, moved, c);
                };
        f.replaceEntity(EntitySnapshots.withFlipAttribute(
                moved.withSpriteVariant(variant), (f.slot().flashCountdown(slot) << 2) & 0x10));
        return false;
    }

    private static void openEye(Crab c) {
        c.state = 3;
        c.motion.setSpeed(0, 0);
        c.private2 = 0x40;
    }

    private int patrol(EntityFrameExecution f, RoomEntity e, Crab c) {
        if (c.private2 != 0) return e.spriteVariant();
        if (c.private1 == 0) {
            int timer = f.slot().transitionCountdown(e.slot());
            if (timer == 1) {
                int side = (byte) (f.inputs().linkEntityX() - e.x()) < 0 ? 1 : 0;
                c.motion.setSpeedX(rom.s8(RomSymbols.Data_005_7B53.plus(side)));
                c.motion.setSpeedY(0);
                c.private1 = (f.inputs().randomByteSupplier().getAsInt() & 63) + 0x60;
            } else if (timer != 0 || ((e.y() + 8) & 255) >= f.inputs().linkEntityY()) {
                if (timer == 0) {
                    f.slot().setTransitionCountdown(e.slot(), 0x60);
                }
                c.motion.setSpeedY(0);
                c.motion.setSpeedX((timer & 4) == 0 ? 8 : -8);
                return animate(f, c, 7);
            } else if (((f.inputs().linkEntityY() - e.y()) & 255) < 0x28 && c.private3 == 0) {
                c.private3 = (f.inputs().randomByteSupplier().getAsInt() & 127) + 0x40;
                if ((c.private3 & 3) == 0) {
                    f.slot().setTransitionCountdown(e.slot(), 0x60);
                    c.state = 2;
                    c.returning = false;
                    c.direction = 0;
                    c.originY = e.y();
                    return animate(f, c, 15);
                }
                if ((c.private3 & 3) == 1) {
                    openEye(c);
                    return 1;
                }
            }
        }
        if (c.private1 != 0) {
            if (c.wall) c.motion.setSpeedX(c.motion.speedX() ^ 0xF0);
            return animate(f, c, 7);
        }
        if (c.wall) c.direction ^= 1;
        c.motion.setSpeedX(rom.s8(RomSymbols.Data_005_7B51.plus(c.direction)));
        return animate(f, c, 15);
    }

    private static int charge(EntityFrameExecution f, RoomEntity e, Crab c) {
        int timer = f.slot().transitionCountdown(e.slot());
        if (c.returning) {
            if (c.originY >= e.y()) stopCharge(c);
        } else if (timer >= 2) {
            c.motion.setSpeedX((timer & 4) == 0 ? 8 : -8);
        } else if (timer == 1) {
            c.targetY = f.inputs().linkEntityY();
            if ((f.inputs().randomByteSupplier().getAsInt() & 2) != 0) {
                c.motion.setSpeedX(0);
                c.motion.setSpeedY(16);
            } else {
                var v = EnemyRecoilMotion.vectorTowardsLink(
                        e.x(), e.y(), 0, f.inputs().linkEntityX(), c.targetY, 16);
                c.motion.setSpeedX(v.x());
                c.motion.setSpeedY(v.y());
            }
            if (((e.y() + 8) & 255) >= c.targetY) stopCharge(c);
        } else if (((c.targetY - 8) & 255) < e.y()) {
            c.returning = true;
            c.motion.setSpeedX(0);
            c.motion.setSpeedY(-16);
            f.events().sound(e.slot(), e.type(), SoundChannel.WAVE, 0x16);
        }
        return animate(f, c, 15);
    }

    private static void stopCharge(Crab c) {
        c.motion.setSpeed(0, 0);
        c.state = 1;
        c.direction = c.returning ? 1 : 0;
    }

    private static int animate(EntityFrameExecution f, Crab c, int mask) {
        if ((f.inputs().frame() & mask) == 0) c.animation = (c.animation + 1) % 3;
        return c.animation;
    }

    private static int shoot(EntityFrameExecution f, RoomEntity e, Crab c) {
        if (c.private2 != 0) return e.spriteVariant();
        if (c.private1 == 1) {
            f.slot().setHitboxFlags(e.slot(), 0x80);
            c.state = 1;
            c.private2 = 0x40;
            return 1;
        }
        if (c.private1 == 0) c.private1 = 0x30;
        else if (c.private1 == 0x18) {
            var v = EnemyRecoilMotion.vectorTowardsLink(
                    e.x(), e.y(), 0, f.inputs().linkEntityX(), f.inputs().linkEntityY(), 0x18);
            f.enemySpawns()
                    .spawnFlashingGopongaProjectile(
                            e.x(),
                            e.y(),
                            v.x(),
                            v.y(),
                            f.slotProperties().initialHealth(EntityRomConstants.ENTITY_GOPONGA_FLOWER_PROJECTILE));
        }
        f.slot().setHitboxFlags(e.slot(), 0);
        return 4;
    }

    private static void die(EntityFrameExecution f, RoomEntity e, Crab c) {
        int slot = e.slot(), timer = f.slot().transitionCountdown(slot);
        if (c.death == 0 || (c.death == 1 && timer == 0)) {
            f.slot().setTransitionCountdown(slot, c.death == 0 ? 0xA0 : 0xC0);
            f.slot().setFlashCountdown(slot, 255);
            c.death++;
        } else if (c.death == 2 && timer == 0) {
            f.events().sound(slot, e.type(), SoundChannel.NOISE, 0x1A);
            f.bossRewards().handleTerminalEnemyDeath(e, f.inputs().randomByteSupplier());
            for (RoomEntity other : f.entities()) {
                if (other.loaded() && (f.slotProperties().options1(other.slot()) & 0x80) != 0) {
                    if (f.roomInspection().entityMapId() < 5) {
                        var room = f.roomVariables();
                        room.writePendingRoomStatusMask(room.readPendingRoomStatusMask() | 0x20);
                    }
                    return;
                }
            }
            f.requestMusic(f.roomInspection().defaultMusicTrack());
        } else if (c.death == 2 && (timer & 7) == 0) {
            int x = e.x() + (f.inputs().randomByteSupplier().getAsInt() & 31) - 16;
            int y = e.y() + (f.inputs().randomByteSupplier().getAsInt() & 31) - 16;
            if (f.gates().handlerInteractive()) f.bossRewards().createMoldormPoof(e, x & 255, y & 255);
        }
    }
}
