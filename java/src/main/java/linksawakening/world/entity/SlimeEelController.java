package linksawakening.world.entity;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_SLIME_EEL;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.SlimeEelSprites;
import linksawakening.entity.SlimeEelSprites.Segment;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.entity.event.EntityCombatEvent.SoundChannel;
import linksawakening.world.entity.event.EntityProjectileEvent;
import linksawakening.world.entity.event.ScreenShakeRequest;
import linksawakening.world.entity.motion.EnemyRecoilMotion;

/** $05:6CDC. The room slot draws the rotating tail, while spawned slots own the mouths. */
public final class SlimeEelController {
    private static final RomAddress[] SEGMENT_ANGLES = {
        RomSymbols.Data_005_7051, RomSymbols.Data_005_7071, RomSymbols.Data_005_7091, RomSymbols.Data_005_70B1
    };
    private final Rom rom;
    private final SlimeEelSprites sprites;
    private final Mouth[] mouths = new Mouth[RoomEntity.SLOT_COUNT];
    private final int[] historyX = new int[128], historyY = new int[128];
    private int parent, stage, holes, tailClock, tailAngle, tailLength, extendTimer, rotation = 1;
    private int pulls, hits, hookslot;
    private boolean pulled;

    private static final class Mouth {
        private final DungeonBossFrame.Motion speed = new DungeonBossFrame.Motion();
        private int direction, homeX, homeY, state, variant, historyIndex, turnTimer, emergeTimer, turn;
        private boolean decoy;
    }

    public SlimeEelController(Rom rom) {
        this.rom = Objects.requireNonNull(rom);
        sprites = new SlimeEelSprites(rom, ENTITY_SLIME_EEL);
    }

    private static SlimeEelArena arena(EntityFrameExecution f) {
        return f.motion(SlimeEelArena.class, SlimeEelArena::new);
    }

    public boolean advance(EntityFrameExecution f) {
        RoomEntity e = f.slotFrame().entity();
        if (e.status() == EntityStatus.INIT) {
            if (!f.lifecycle().initializeBossBattle(e)) return false;
            parent = e.slot();
            f.physicsTables().writeSlowTimerInitialized(parent, true);
            f.slot().setTransitionCountdown(parent, 0x80);
            f.slot().setOptions1Override(parent, rom.u8(RomSymbols.Options1ForEntity.plus(ENTITY_SLIME_EEL)));
            f.replaceEntity(EntitySnapshots.withStatus(e, EntityStatus.ACTIVE).withSpriteVariant(-1));
            return false;
        }
        DungeonBossFrame.intro(f, e);
        DungeonBossFrame.decrementIgnoreHits(f, e.slot());
        if (!f.gates().handlerInteractive()) return false;
        f.lifecycle().decrementSlowTransitionCountdown(e.slot(), f.inputs().frame());
        if (e.sourceLoadOrder() >= 0) advanceArena(f, e);
        else advanceMouth(f, e, mouths[e.slot()]);
        return false;
    }

    private void advanceArena(EntityFrameExecution f, RoomEntity e) {
        if (extendTimer > 0) extendTimer--;
        int timer = f.slot().transitionCountdown(parent);
        switch (stage) {
            case 0 -> {
                if (timer != 0) return;
                stage = 1;
                f.slot().setTransitionCountdown(parent, 0x80);
                f.emit(new ScreenShakeRequest(parent, 0xFF, 4));
                f.events().sound(parent, ENTITY_SLIME_EEL, SoundChannel.NOISE, 0x3E);
            }
            case 1 -> {
                e = e.withPosition(0x48, 0x48);
                if (timer == 0x40) arena(f).setStage(1);
                if (timer == 0) {
                    stage = 2;
                    arena(f).setStage(2);
                    f.slot().setTransitionCountdown(parent, 255);
                    f.slot().setSlowTransitionCountdown(parent, 0xB0);
                    extendTimer = 0x1F;
                    smash(f, e.x(), e.y());
                    e = e.withPosition(e.x() + 16, e.y());
                    smash(f, e.x(), e.y());
                    smash(f, e.x(), e.y());
                    explosion(f, e);
                }
                f.replaceEntity(e);
            }
            default -> {
                if (pulled) f.slot().setSlowTransitionCountdown(parent, 0x20);
                if (f.slot().slowTransitionCountdown(parent) == 0) {
                    f.slot().setSlowTransitionCountdown(parent, 0x2C);
                    if (f.slots().findFree(15) >= 0)
                        spawnMouth(f, f.inputs().randomByteSupplier().getAsInt() & 3, false);
                }
                if (extendTimer != 0) tailLength = rom.u8(RomSymbols.Data_005_70DB.plus((extendTimer >> 3) & 3));
                if (!pulled && (tailClock & 7) == 0 && stage == 3) tailAngle = (tailAngle + rotation) & 31;
                int bend = 0;
                if (!pulled) {
                    tailClock = (tailClock + 1) & 255;
                    bend = (tailClock >> 2) & 31;
                }
                List<Segment> segments = new ArrayList<>(5);
                for (int i = 0; i <= tailLength; i++) {
                    var radius = rom.pointer(RomSymbols.Data_005_70D1.plus((tailLength - i) * 2), 5);
                    int angle = (tailAngle + (i == 4 ? 0 : rom.u8(SEGMENT_ANGLES[i].plus(bend)))) & 31;
                    segments.add(new Segment(
                            0x50 + rom.s8(radius.plus(angle + 8)),
                            0x48 + rom.s8(radius.plus(angle)),
                            i == 0 ? 2 : i == 4 ? 0 : 1));
                }
                tailContact(f, e, segments);
                if (stage == 2) {
                    if (timer == 0) stage = 3;
                    else if (holes < 4 && timer == 0x98 - holes * 0x30) {
                        int x = rom.u8(RomSymbols.Data_005_6D1A.plus(holes)) + 16;
                        int y = rom.u8(RomSymbols.Data_005_6D1E.plus(holes)) + 16;
                        spawnMouth(f, holes, true);
                        e = e.withPosition(x, y + (holes < 2 ? 8 : 0));
                        holes++;
                        arena(f).setStage(2 + holes);
                        smash(f, e.x(), e.y());
                        explosion(f, e);
                    }
                } else e = e.withPosition(0x50, 0x48);
                present(f, e, e, -1, segments);
            }
        }
    }

    private static void smash(EntityFrameExecution f, int x, int y) {
        f.playerSpawns().spawnLiftableRockSmash(x, y, EntityRomConstants.LIFTABLE_ROCK_SMASH_MODE_ROCK);
    }

    private static void explosion(EntityFrameExecution f, RoomEntity e) {
        f.events().sound(e.slot(), e.type(), SoundChannel.NOISE, 0x0C);
    }

    private void tailContact(EntityFrameExecution f, RoomEntity e, List<Segment> segments) {
        var link = f.inputs().projectileLinkState();
        if (link.motionState() != 0) return;
        for (Segment segment : segments) {
            if (((link.x() - segment.x() + 8) & 255) >= 16 || ((link.y() - segment.y() + 8) & 255) >= 16) continue;
            // Bank 05 checks the drawn segment, then computes recoil from the parent slot.
            var v = EnemyRecoilMotion.vectorTowardsLink(e.x(), e.y(), 0, link.x(), link.y(), 0x18);
            f.emit(EntityCombatEvent.builder(e.slot(), e.type())
                    .linkAction(EntityCombatEvent.LinkAction.HURT_BY_SPIKES)
                    .linkCollisionResponse(new EntityCombatEvent.LinkCollisionResponse(v.x() & 255, v.y() & 255, 0))
                    .build());
            return;
        }
    }

    private void spawnMouth(EntityFrameExecution f, int hole, boolean intro) {
        int x = rom.u8(RomSymbols.Data_005_70DF.plus(hole));
        int y = rom.u8(RomSymbols.Data_005_70E3.plus(hole));
        int slot = DungeonBossFrame.spawn(
                f,
                15,
                ENTITY_SLIME_EEL,
                x,
                y,
                EntitySpriteDefinition.unsupported(ENTITY_SLIME_EEL),
                -1,
                rom.u8(RomSymbols.PhysicsFlagsForEntity.plus(ENTITY_SLIME_EEL)),
                rom.u8(RomSymbols.Options1ForEntity.plus(ENTITY_SLIME_EEL)));
        if (slot < 0) return;
        Mouth m = new Mouth();
        mouths[slot] = m;
        m.homeX = x;
        m.homeY = y;
        m.direction = rom.u8(RomSymbols.Data_005_70E7.plus(hole));
        m.state = intro ? 0 : 1;
        m.variant = intro ? 0 : -1;
        f.slot().setTransitionCountdown(slot, intro ? 0x2F : 0x5F);
        f.slot().setHitboxFlags(slot, rom.u8(RomSymbols.HitboxFlagsForEntity.plus(ENTITY_SLIME_EEL)));
        if (!intro) f.slot().setHealth(slot, 255);
        arena(f).hide(slot);
    }

    private void advanceMouth(EntityFrameExecution f, RoomEntity e, Mouth m) {
        int slot = e.slot(),
                timer = f.slot().transitionCountdown(slot),
                frame = f.inputs().frame();
        int drawn = m.decoy ? m.variant & 7 : m.variant;
        List<Segment> segments = new ArrayList<>();
        RoomEntity next = e;
        if (m.decoy) {
            next = advanceDecoy(f, e, m, segments);
        } else if (m.state <= 1) {
            if (timer == 0) {
                clearMouth(f, e);
                return;
            }
            if (timer == (m.state == 0 ? 0x18 : 0x20)) f.events().sound(slot, e.type(), SoundChannel.WAVE, 0x16);
            boolean top = m.direction == 0;
            var table = m.state == 0
                    ? (top ? RomSymbols.Data_005_72F9 : RomSymbols.Data_005_72FF)
                    : (top ? RomSymbols.Data_005_732F : RomSymbols.Data_005_7347);
            m.variant = rom.u8(table.plus(timer >> (m.state == 0 ? 3 : 2)));
            if (m.state == 1 && (m.variant == 0x0B || m.variant == 0x0E)) tryHook(f, e, m);
        } else {
            int offset = rom.s8(RomSymbols.Data_005_79A5.plus(m.direction));
            int coreY = (e.y() + offset) & 255;
            for (int y = coreY; y >= 0x14 && y < 0x7C; y = (y + offset) & 255)
                segments.add(new Segment(e.x(), y, segments.isEmpty() ? 3 + ((frame >> 4) & 1) : 0));
            if (m.state < 4 && !segments.isEmpty()) {
                bodyContact(f, e, segments);
                if (f.slot().flashCountdown(slot) == 0x16 && ++hits == 8) {
                    m.state = 4;
                    arena(f).hide(slot);
                    f.lifecycle().disableEntityWithoutPersistence(parent);
                    f.slot().setTransitionCountdown(slot, 255);
                    timer = 255;
                    f.bossRewards().writeBossAgonySourceSlot(slot);
                    f.bossRewards().writeBossAgonySfxCountdown(3);
                    f.requestMusic(0x5E);
                    f.emit(new DialogRequest(0, 0xB5));
                }
            }
            if (m.state == 4) {
                if (timer == 0) {
                    f.bossRewards().dropSlimeEelHeart(e);
                    clearMouth(f, e);
                    f.events().sound(slot, e.type(), SoundChannel.NOISE, 0x1A);
                    return;
                }
                f.slot().setFlashCountdown(slot, timer);
                if (timer < 0x80 && (timer & 7) == 0) {
                    int x = (e.x() + (f.inputs().randomByteSupplier().getAsInt() & 31) - 16) & 255;
                    int y = (e.y() + (f.inputs().randomByteSupplier().getAsInt() & 31) - 16) & 255;
                    f.bossRewards().createMoldormPoof(e, x, y);
                }
            } else if (m.state == 2) {
                pulled = true;
                var hook = f.entityAt(hookslot);
                if (!hook.loaded() || f.inputs().projectileLinkState().invincibilityCounter() != 0) {
                    m.state = 3;
                    f.slot().setTransitionCountdown(slot, 0x5F);
                } else {
                    next = e.withPosition(e.x(), hook.y());
                    if (tailLength != 0 && (frame & 3) == 0) tailLength--;
                    if ((frame & 7) == 0) f.events().sound(slot, e.type(), SoundChannel.JINGLE, 0x29);
                    m.variant = m.direction;
                }
            } else {
                pulled = true;
                m.variant = m.direction == 0 ? 8 : 15;
                int speed = rom.u8(RomSymbols.Data_005_7481.plus(timer >> 2));
                var v = EnemyRecoilMotion.vectorTowardsLink(e.x(), e.y(), 0, m.homeX, m.homeY, speed);
                m.speed.setSpeed(v.x(), v.y());
                next = m.speed.move(e);
                if (((m.homeY - e.y() + 3) & 255) < 6) clearMouth(f, e);
                if ((frame & rom.u8(RomSymbols.Data_005_7499.plus(timer >> 2))) == 0 && tailLength < 4) tailLength++;
            }
        }
        if (f.entityAt(slot).loaded()) present(f, next, e, drawn, segments);
    }

    private void bodyContact(EntityFrameExecution f, RoomEntity e, List<Segment> segments) {
        var link = f.inputs().projectileLinkState();
        if (link.z() != 0
                || link.invincibilityCounter() != 0
                || !RoomEntityCombatRules.collisionCadenceMatches(f.inputs().frame(), e.slot())) return;
        for (Segment part : segments) {
            if (RoomEntityCombatRules.overlapsLink(e.withPosition(part.x(), part.y()), link.x(), link.y())) {
                var v = EnemyRecoilMotion.vectorTowardsLinkForLinkCollision(
                        part.x(), part.y(), 0, link.x(), link.y(), 0x14);
                f.inputs()
                        .projectileEvents()
                        .add(EntityProjectileEvent.builder(e.slot(), e.type(), EntityProjectileEvent.Kind.LINK_DAMAGE)
                                .linkDamage(f.slotProperties().contactDamage(e.slot()))
                                .linkSpeedX(v.x() & 255)
                                .linkSpeedY(v.y() & 255)
                                .linkIgnoreCollisionCountdown(0x10)
                                .soundChannel(EntityProjectileEvent.SoundChannel.WAVE)
                                .soundId(3)
                                .build());
                return;
            }
        }
    }

    private void tryHook(EntityFrameExecution f, RoomEntity e, Mouth m) {
        int s = f.roomInspection().hookshotSlot();
        if ((f.inputs().romLinkDirection() & 2) == 0 || s < 0) return;
        var hook = f.entityAt(s);
        if (!hook.loaded()
                || hook.type() != EntityRomConstants.ENTITY_HOOKSHOT_CHAIN
                || ((e.x() - hook.x() + 8) & 255) >= 16
                || ((e.y() - hook.y() + 12) & 255) >= 24) return;
        hookslot = s;
        pulls = (pulls + 1) & 255;
        if (pulls >= 4 && (f.inputs().randomByteSupplier().getAsInt() & 1) == 0) {
            m.decoy = true;
            f.physicsTables().writeSlowTimerInitialized(e.slot(), true);
            f.slot().setSlowTransitionCountdown(e.slot(), 0x30);
            m.emergeTimer = 0x20;
            m.speed.setSpeedY(rom.s8(RomSymbols.Data_005_735F.plus(m.direction)));
            m.state = rom.u8(RomSymbols.Data_005_7361.plus(m.direction));
            m.turn = m.homeX; // private state 2 is reused by the wander routine.
            Arrays.fill(historyY, 0);
        } else {
            m.state = 2;
            rotation = -rotation;
            arena(f).expose(e.slot(), rom.s8(RomSymbols.Data_005_79A5.plus(m.direction)));
        }
    }

    private RoomEntity advanceDecoy(EntityFrameExecution f, RoomEntity e, Mouth m, List<Segment> segments) {
        for (int n = 1; n <= 3; n++) {
            int i = (m.historyIndex - 12 * n) & 127;
            segments.add(new Segment(historyX[i], historyY[i], n == 3 ? 2 : 0));
        }
        int frame = f.inputs().frame(), slow = f.slot().slowTransitionCountdown(e.slot());
        pulled = true;
        if (m.turnTimer > 0) m.turnTimer--;
        if (m.emergeTimer > 0) m.emergeTimer--;
        if (slow < 0x10) {
            if (slow == 0) {
                extendTimer = 0x1F;
                f.enemySpawns().spawnEnemyBomb(new EnemyBombSpawn(e.x(), e.y(), 0, 0x17, 0, 0, 0, false, 1));
                explosion(f, e);
                clearMouth(f, e);
            } else f.slot().setFlashCountdown(e.slot(), frame);
            return e;
        }
        if ((frame & 7) == 0 && tailLength > 0) tailLength--;
        m.historyIndex = (m.historyIndex + 1) & 127;
        historyX[m.historyIndex] = e.x();
        historyY[m.historyIndex] = e.y();
        RoomEntity moved = m.speed.move(e);
        if (m.emergeTimer == 0) {
            bodyContact(f, e, List.of(new Segment(e.x(), e.y(), 0)));
            var collision = f.inputs().backgroundCollision();
            boolean wallX = collision.blocks(e, (byte) m.speed.speedX() < 0 ? 1 : 0, moved.x(), e.y());
            boolean wallY = collision.blocks(e, (byte) m.speed.speedY() < 0 ? 2 : 3, moved.x(), moved.y());
            if (wallX || wallY) {
                moved = moved.withPosition(wallX ? e.x() : moved.x(), wallY ? e.y() : moved.y());
                if ((f.inputs().randomByteSupplier().getAsInt() & 1) == 0) m.turn = -m.turn;
                m.state = (m.state + 8) & 15;
                f.slot().setTransitionCountdown(e.slot(), 16);
            }
            if (m.turnTimer == 0) {
                m.turnTimer = 4;
                m.state = (m.state + m.turn) & 15;
                m.speed.setSpeed(
                        rom.s8(RomSymbols.Data_005_76F2.plus(m.state)), rom.s8(RomSymbols.Data_005_76EE.plus(m.state)));
            }
            if (f.slot().transitionCountdown(e.slot()) == 0) {
                f.slot()
                        .setTransitionCountdown(
                                e.slot(), (f.inputs().randomByteSupplier().getAsInt() & 31) + 16);
                m.turn = (f.inputs().randomByteSupplier().getAsInt() & 2) - 1;
            }
        }
        m.variant = rom.u8(RomSymbols.Data_005_75C9.plus(m.state >> 1));
        return moved;
    }

    private void clearMouth(EntityFrameExecution f, RoomEntity e) {
        pulled = false;
        arena(f).hide(e.slot());
        f.lifecycle().disableEntityWithoutPersistence(e.slot());
    }

    private void present(EntityFrameExecution f, RoomEntity next, RoomEntity old, int variant, List<Segment> segments) {
        var def = sprites.compose(next.x(), next.y(), old.x(), old.y(), variant, segments);
        f.replaceEntity(EntitySnapshots.withFlipAttribute(
                EntitySnapshots.withDefinition(next, def, def.initialVariant()),
                (f.slot().flashCountdown(next.slot()) << 2) & 0x10));
    }
}
