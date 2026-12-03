package linksawakening.world.entity;

import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.EntityCombatEvent.SoundChannel;
import linksawakening.world.entity.event.LinkMotionBlockRequest;

/** Bank 05 rooftop encounter. The placed entity is the rider, the bird has its own HP and slot. */
public final class EvilEagleController {
    private static final int TYPE = EntityRomConstants.ENTITY_EVIL_EAGLE;
    private final Rom rom;
    private final EntitySpriteDefinition[] body = new EntitySpriteDefinition[2];
    private final EntitySpriteDefinition bat, feather;
    private final DungeonBossFrame.Motion[] motions = new DungeonBossFrame.Motion[RoomEntity.SLOT_COUNT];
    private final boolean[] bounced = new boolean[RoomEntity.SLOT_COUNT];
    private int rider, bird, stage, direction, pattern, hits, passes, wing, death, windFraction;
    private boolean mounted;

    public EvilEagleController(Rom rom) {
        this.rom = rom;
        var sprites = new EntitySpriteHandlerCatalog(rom);
        for (int i = 0; i < 2; i++) {
            var table = i == 0 ? RomSymbols.Data_005_6062 : RomSymbols.Data_005_6122;
            body[i] = sprites.decodeRectangle(TYPE, table.bank(), table.address(), 4, 12, 0);
        }
        bat = pair(sprites, RomSymbols.EvilEagle2SpriteVariants, 2);
        feather = pair(sprites, RomSymbols.EvilEagle3SpriteVariants, 4);
    }

    private static EntitySpriteDefinition pair(EntitySpriteHandlerCatalog sprites, RomAddress table, int count) {
        return sprites.decodePair(TYPE, table.bank(), table.address(), count, 0);
    }

    public boolean advance(EntityFrameExecution f) {
        var e = f.slotFrame().entity();
        int s = e.slot();
        if (e.status() == EntityStatus.INIT) {
            if (!f.lifecycle().initializeBossBattle(e)) return false;
            rider = s;
            bird = -1;
            stage = direction = hits = passes = wing = death = windFraction = 0;
            pattern = 2;
            mounted = false;
            f.requestMusic(0x5C);
            f.slot().setPhysicsFlags(s, 0xC2);
            f.slot().setOptions1Override(s, 0x10);
            f.slot().setTransitionCountdown(s, 0x43);
            motions[s] = new DungeonBossFrame.Motion();
            f.replaceEntity(EntitySnapshots.withStatus(e, EntityStatus.ACTIVE));
            for (int dx : new int[] {-16, 16}) spawn(f, 15, e.x() + dx, e.y() - 16, bat, 0, 0xC2, 0);
            return false;
        }
        if (!f.gates().handlerInteractive()) return false;
        int timer = f.slot().transitionCountdown(s);
        if (s == rider) {
            if (bird < 0) {
                f.emit(new LinkMotionBlockRequest(s));
                if (timer == 32) f.emit(DialogRequest.atLinkY(0, 0xBA, 16));
                if (timer == 0) {
                    bird = spawn(f, 15, 0xD0, 0x18, body[0], 0, 0x42, 0x90);
                    if (bird >= 0) {
                        f.requestMusic(0x54);
                        motions[bird].setSpeed(-32, 0);
                        f.slot().setHealth(bird, 12);
                        f.slot().setTransitionCountdown(bird, 128);
                        f.events().sound(s, TYPE, SoundChannel.NOISE, 0x22);
                    }
                }
            } else if (stage == 4) {
                var m = motions[s];
                f.replaceEntity(m.move(e));
                m.setSpeedY(m.speedY() + 2);
            } else if (mounted && e.spriteVariant() >= 0) f.replaceEntity(e.withSpriteVariant(-1));
        } else if (s == bird) {
            if (e.status() == EntityStatus.DYING) advanceDeath(f, e, timer);
            else {
                // $05:5B78 advances the bird's cooldown even when a projectile set generic recoil.
                if (!f.gates().ignoreHitsDecrementedBeforeHandler() && f.slot().ignoreHits(s) > 0) {
                    f.slot().decrementIgnoreHits(s);
                }
                advanceBird(f, e, timer);
            }
        } else if (e.spriteDefinition() == bat) {
            int frame = f.inputs().frame();
            var m = motions[s];
            if (stage >= 3) {
                e = m.move(e);
                m.setSpeed(Math.max(-64, m.speedX() - 1), Math.max(-16, m.speedY() - 1));
                if (e.x() >= 224) {
                    f.lifecycle().disableEntityWithoutPersistence(s);
                    return false;
                }
            } else {
                int x = e.x() + flutter(frame, s), y = e.y() + flutter(frame + 7, s);
                e = e.withPosition(x, y);
                f.emit(new LinkMotionBlockRequest(s));
            }
            f.replaceEntity(e.withSpriteVariant((frame >> 3) & 1));
        } else if (e.spriteDefinition() == feather) {
            if (e.status() != EntityStatus.ACTIVE) return true;
            var beforeMove = e;
            var m = motions[s];
            e = m.move(e);
            if (!bounced[s]) {
                // $05:62DB calls the shared projectile check using the cached position.
                var collision = EnemyProjectileCollision.check(
                        beforeMove,
                        beforeMove.spriteVariant(),
                        f.inputs().projectileLinkState(),
                        f.slotProperties().contactDamage(s));
                if (collision.isPresent()) {
                    f.inputs().projectileEvents().add(collision.orElseThrow());
                    m.setSpeedY(-32);
                    bounced[s] = true;
                    f.slot().setPhysicsFlags(s, 0xC2);
                    e = e.withSpriteVariant(e.spriteVariant() + 2);
                }
                m.setSpeedY(m.speedY() - 1);
            }
            if (e.x() >= 168) f.lifecycle().disableEntityWithoutPersistence(s);
            else f.replaceEntity(e);
        }
        return false;
    }

    private static int flutter(int frame, int slot) {
        if ((frame & 3) != 0) return 0;
        return (((frame >> 4) ^ slot) & 1) == 0 ? -1 : 1;
    }

    private int spawn(
            EntityFrameExecution f,
            int highest,
            int x,
            int y,
            EntitySpriteDefinition sprite,
            int variant,
            int physics,
            int options) {
        int s = DungeonBossFrame.spawn(f, highest, TYPE, x, y, sprite, variant, physics, options);
        if (s >= 0) {
            motions[s] = new DungeonBossFrame.Motion();
            bounced[s] = false;
        }
        return s;
    }

    private int flap(int rate) {
        wing += rate;
        return rom.u8(RomSymbols.Data_005_5CA9.plus((wing >> 3) & 3));
    }

    private void advanceBird(EntityFrameExecution f, RoomEntity e, int timer) {
        var m = motions[bird];
        int variant = e.spriteVariant();
        if (stage != 14 && f.slot().flashCountdown(bird) > 0) {
            hits = Math.min(hits + 1, 8);
            pattern = rom.u8(RomSymbols.Data_005_5B60.plus(hits));
            stage = 14;
            f.slot().setFlashCountdown(bird, 80);
            f.slot().setPhysicsFlags(bird, 0x42);
            m.setSpeed(0, 0);
            f.events().sound(bird, TYPE, SoundChannel.NOISE, 0x31);
        }
        switch (stage) {
                // Intro flybys
            case 0 -> {
                e = m.move(e);
                if (timer == 0) {
                    stage++;
                    setTimer(f, 32);
                    variant = -1;
                }
            }
            case 1 -> {
                if (timer == 0) {
                    variant = 0;
                    e = e.withPosition(e.x(), e.y() + 20);
                    m.setSpeedX(-m.speedX());
                    direction ^= 1;
                    if (++passes == 2) {
                        stage = 2;
                        setTimer(f, 48);
                    } else {
                        stage = 0;
                        setTimer(f, 128);
                    }
                }
            }
                // Land and skid
            case 2 -> {
                e = m.move(e);
                if (timer == 0) {
                    m.setSpeedX(m.speedX() + 1);
                    if (m.speedX() == 0) {
                        stage++;
                        setTimer(f, 64);
                    }
                    variant = 1 + ((++wing >> 2) & 1);
                }
            }
            case 3, 4, 5 -> {
                f.emit(new LinkMotionBlockRequest(bird));
                variant = stage == 5 ? flap(1) : 1 + ((++wing >> 2) & 1);
                if (timer == 0) {
                    if (stage == 3) {
                        setTimer(f, 40);
                        motions[rider].setSpeed(18, -48);
                    }
                    if (stage == 4) {
                        mounted = true;
                        setTimer(f, 32);
                    }
                    stage++;
                }
            }
                // Take off with the rider
            case 6 -> {
                e = m.move(e);
                if (m.speedX() != -44) {
                    m.setSpeedX(m.speedX() - 2);
                    variant = flap(3);
                } else if ((e.x() & 0xF8) == 0xC0) waitForAttack(f);
                else {
                    m.setSpeedY(m.speedY() - 1);
                    variant = 0;
                }
            }
                // Select the next attack
            case 7 -> {
                if (timer == 0) {
                    boolean fromLeft = f.inputs().linkEntityX() >= 80;
                    if (pattern == 0) {
                        pattern = random(f) & 3;
                        stage = 8;
                        e = e.withPosition(fromLeft ? 248 : 168, 0);
                        m.setSpeed(fromLeft ? 48 : -48, 32);
                    } else if (pattern == 1 || pattern == 4) {
                        stage = 11;
                        setTimer(f, 48);
                        e = e.withPosition(fromLeft ? 48 : 112, 240);
                        m.setSpeed(0, 16);
                    } else {
                        fromLeft = (random(f) & 1) == 0;
                        stage = 13;
                        setTimer(f, 112);
                        int passY = (random(f) & 63) + 24;
                        // $05:5DD9–5DE0 aims at Link's height when he is on the rooftop ladder.
                        if (f.inputs().projectileLinkState().physicsModifier() != 0)
                            passY = f.inputs().linkEntityY();
                        e = e.withPosition(fromLeft ? 248 : 168, passY);
                        m.setSpeed(fromLeft ? 32 : -32, 0);
                    }
                    direction = fromLeft ? 1 : 0;
                    variant = 0;
                }
            }
                // Brake at the edge of the arena
            case 8 -> {
                variant = 1;
                e = m.move(e);
                m.setSpeedY(m.speedY() - 1);
                if (m.speedY() == 0) {
                    stage++;
                    setTimer(f, 255);
                } else m.setSpeedX(m.speedX() - Integer.signum(m.speedX()));
            }
                // Hover, blow Link and shed feathers
            case 9 -> {
                if (timer == 0) {
                    stage++;
                    setTimer(f, 80);
                } else {
                    int frame = f.inputs().frame();
                    if ((frame & 3) == 0) e = e.withPosition(e.x(), e.y() + ((frame & 32) == 0 ? -1 : 1));
                    variant = flap(2);
                    int wind = windFraction + (direction == 0 ? -18 : 18);
                    windFraction = wind & 15;
                    f.emit(new LinkMotionBlockRequest(bird, wind >> 4, 0, 0));
                    if (timer < 192 && (frame & 15) == 0) {
                        int s = spawn(
                                f, 3, e.x() + (direction == 0 ? 16 : -16), e.y() + 12, feather, direction ^ 1, 0x82, 0);
                        if (s >= 0) {
                            int i = direction * 8 + (random(f) & 7);
                            motions[s].setSpeed(
                                    rom.s8(RomSymbols.Data_005_5E1D.plus(i)), rom.s8(RomSymbols.Data_005_5E2D.plus(i)));
                            f.slot().setHealthGroup(s, 2);
                        }
                    }
                }
            }
                // Leave the arena
            case 10 -> {
                e = m.move(e);
                int target = direction == 0 ? -32 : 32;
                if (m.speedX() != target) {
                    m.setSpeedX(m.speedX() + Integer.signum(target - m.speedX()));
                    variant = flap(2);
                } else {
                    variant = 0;
                    if ((f.inputs().frame() & 1) == 0) m.setSpeedY(m.speedY() - 1);
                }
                if (timer == 0) waitForAttack(f);
            }
                // Descend for a dive
            case 11 -> {
                variant = flap(1);
                e = m.move(e);
                if (timer == 0) {
                    stage++;
                    setTimer(f, 48);
                    m.setSpeed(0, 0);
                }
            }
                // Pause, then dive across the platform
            case 12 -> {
                e = m.move(e);
                if (timer == 1) m.setSpeed(direction == 0 ? -36 : 36, 52);
                variant = timer == 0 ? 1 : flap(3);
                if (timer == 0 && e.y() >= 176) waitForAttack(f);
            }
                // Horizontal pass
            case 13 -> {
                variant = 0;
                e = m.move(e);
                if (timer == 0) waitForAttack(f);
            }
                // Recover from a hit and climb away
            case 14 -> {
                int flash = f.slot().flashCountdown(bird);
                if (flash < 48) variant = flap(flash == 0 ? 3 : 2);
                if (flash == 0) {
                    m.setSpeedY(Math.max(-48, m.speedY() - 1));
                    e = m.move(e);
                    if ((e.y() & 0xF0) == 0xC0) waitForAttack(f);
                }
            }
        }
        boolean contact = stage == 13 || (stage == 12 && timer == 0);
        // Only the dive and horizontal pass call the body/sword handler. During the
        // attack cycle other projectiles can also reach the bird between passes.
        int physics = contact ? 2 : 0x82;
        if (stage < 7 || stage == 14) physics = 0xC2;
        f.slot().setPhysicsFlags(bird, physics);
        f.replaceEntity(EntitySnapshots.withFlipAttribute(
                EntitySnapshots.withDefinition(e, body[direction], variant).withSpriteVariant(variant),
                (f.slot().flashCountdown(bird) << 2) & 16));
    }

    private void waitForAttack(EntityFrameExecution f) {
        stage = 7;
        setTimer(f, pattern == 4 ? 16 : 128);
    }

    private static int random(EntityFrameExecution f) {
        return f.inputs().randomByteSupplier().getAsInt();
    }

    private void setTimer(EntityFrameExecution f, int value) {
        f.slot().setTransitionCountdown(bird, value);
    }

    private void advanceDeath(EntityFrameExecution f, RoomEntity e, int timer) {
        if (death == 0) {
            death++;
            f.emit(DialogRequest.atLinkY(0, 0xB9, 16));
            f.requestMusic(0x5E);
            setTimer(f, 160);
        } else if (timer == 0 && death == 1) {
            death++;
            setTimer(f, 192);
        } else if (timer == 0) {
            f.bossRewards().dropSideViewHeart(0x48, 0x10);
            f.lifecycle().disableEntityWithoutPersistence(bird);
            f.lifecycle().disableEntityWithoutPersistence(rider);
            f.bossRewards().writeInBossBattle(false);
            f.events().sound(bird, TYPE, SoundChannel.NOISE, 0x1A);
        } else if (death == 2 && (timer & 7) == 0) {
            f.bossRewards()
                    .createMoldormPoof(e, (e.x() + (random(f) & 31) - 16) & 255, (e.y() + (random(f) & 31) - 16) & 255);
        }
    }
}
