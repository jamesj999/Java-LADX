package linksawakening.world.entity;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_ANGLER_FISH;

import java.util.Objects;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.event.EntityCombatEvent.SoundChannel;
import linksawakening.world.entity.event.ScreenShakeRequest;

/** AnglerFishEntityHandler ($05:5576). Child roles are selected by private state 3. */
public final class AnglerFishController {
    private static final int ROCK = 1;
    private static final int BUBBLE = 2;
    private static final int FRY = 3;

    private final Rom rom;
    private final EntitySpriteDefinition[][] body = new EntitySpriteDefinition[2][2];
    private final EntitySpriteDefinition[] child = new EntitySpriteDefinition[4];
    private final DungeonBossFrame.Motion[] speed = new DungeonBossFrame.Motion[RoomEntity.SLOT_COUNT];
    private final int[] role = new int[RoomEntity.SLOT_COUNT];
    private final int[] inertia = new int[RoomEntity.SLOT_COUNT];
    private final int[] state = new int[RoomEntity.SLOT_COUNT];
    private int spawnClock;
    private int rockX;
    private int rockTimer;
    private int targetX;
    private int direction;
    private int bodyVariant;
    private boolean dying;

    public AnglerFishController(Rom rom) {
        this.rom = Objects.requireNonNull(rom);
        var sprites = new EntitySpriteHandlerCatalog(rom);
        for (int parity = 0; parity < 2; parity++) {
            var base = parity == 0 ? RomSymbols.Data_005_579C : RomSymbols.Data_005_5838;
            for (int variant = 0; variant < 2; variant++) {
                // $58D4 advances 80 bytes even though the renderer consumes only 19 entries.
                body[parity][variant] = sprites.decodeRectangle(
                        ENTITY_ANGLER_FISH, base.bank(), base.plus(variant * 80).address(), 1, 19, 0);
            }
        }
        child[ROCK] = pair(sprites, RomSymbols.Unknown013SpriteVariants);
        child[FRY] = pair(sprites, RomSymbols.Unknown014SpriteVariants);
        var bubbles = RomSymbols.Data_005_58FD;
        child[BUBBLE] = sprites.decodeSingle(ENTITY_ANGLER_FISH, bubbles.bank(), bubbles.address(), 2, 0);
    }

    private static EntitySpriteDefinition pair(EntitySpriteHandlerCatalog sprites, RomAddress table) {
        return sprites.decodePair(ENTITY_ANGLER_FISH, table.bank(), table.address(), 2, 0);
    }

    public boolean advance(EntityFrameExecution f) {
        RoomEntity e = f.slotFrame().entity();
        int s = e.slot();
        if (e.status() == EntityStatus.INIT) {
            if (!f.lifecycle().initializeBossBattle(e)) return false;
            speed[s] = new DungeonBossFrame.Motion();
            state[s] = role[s] = inertia[s] = 0;
            spawnClock = rockTimer = direction = bodyVariant = 0;
            dying = false;
            rockX = 0x18;
            f.slot().setSlowTransitionCountdown(s, 0xC0);
            f.physicsTables().writeSlowTimerInitialized(s, true);
            f.replaceEntity(EntitySnapshots.withStatus(e, EntityStatus.ACTIVE));
            return false;
        }
        if (role[s] != 0) {
            if (e.status() != EntityStatus.ACTIVE) return true;
            if (f.gates().handlerInteractive()) {
                if (role[s] != BUBBLE) DungeonBossFrame.decrementIgnoreHits(f, s);
                advanceChild(f, e);
            }
            return false;
        }
        if (!f.link().inventoryAppearing() && !f.roomInspection().roomTransitionActive()) DungeonBossFrame.intro(f, e);
        e = EntitySnapshots.withDefinition(e, body[f.inputs().frame() & 1][bodyVariant], 0);
        e = EntitySnapshots.withFlipAttribute(e, (f.slot().flashCountdown(s) << 2) & 0x10);
        f.replaceEntity(e);
        if (f.gates().projectileTimersInteractive()) {
            f.lifecycle().decrementSlowTransitionCountdown(s, f.inputs().frame());
            if (rockTimer > 0) rockTimer--;
        }
        if (e.status() == EntityStatus.DYING) {
            advanceDeath(f, e);
        } else if (e.status() == EntityStatus.ACTIVE && f.gates().handlerInteractive()) {
            spawnChildren(f, e);
            DungeonBossFrame.decrementIgnoreHits(f, s);
            bodyVariant = (inertia[s] >> 3) & 1;
            inertia[s] = (inertia[s] + 1) & 255;
            f.slot().setHitboxFlags(s, 0x14);
            f.replaceEntity(moveBoss(f, e));
        }
        return false;
    }

    private RoomEntity moveBoss(EntityFrameExecution f, RoomEntity e) {
        int s = e.slot();
        var motion = speed[s];
        switch (state[s]) {
            case 0 -> {
                if (f.slot().slowTransitionCountdown(s) == 0) {
                    state[s] = 1;
                    f.slot().setTransitionCountdown(s, 0x80);
                    targetX = (random(f) & 31) + 0x60;
                    return e;
                }
                int previous = direction;
                if (e.y() == rom.u8(RomSymbols.Data_005_56F7.plus(previous))) direction ^= 1;
                motion.setSpeedY(rom.s8(RomSymbols.Data_005_56F5.plus(previous)));
                motion.setSpeedX(0);
                return motion.move(e);
            }
            case 1 -> {
                inertia[s] = (inertia[s] + 2) & 255;
                int timer = f.slot().transitionCountdown(s);
                if (timer == 0x60) f.events().sound(s, e.type(), SoundChannel.WAVE, 0x0D);
                if (timer >= 0x60) return e;
                motion.setSpeedX(-0x30);
                motion.setSpeedY(0);
                RoomEntity moved = motion.move(e);
                if (e.x() < 0x18) {
                    f.emit(new ScreenShakeRequest(s, 0x30, 0));
                    f.events().sound(s, e.type(), SoundChannel.NOISE, 0x0C);
                    rockTimer = 0xFF;
                    state[s] = 2;
                }
                return moved;
            }
            default -> {
                inertia[s] = (inertia[s] + 1) & 255;
                if (f.roomVariables().screenShakeCountdown() != 0) return e;
                motion.setSpeedX(0x20);
                motion.setSpeedY(0);
                RoomEntity moved = motion.move(e);
                if (e.x() >= targetX) {
                    f.slot().setSlowTransitionCountdown(s, (random(f) & 31) + 0x40);
                    state[s] = 0;
                }
                return moved;
            }
        }
    }

    private static int random(EntityFrameExecution f) {
        return f.inputs().randomByteSupplier().getAsInt();
    }

    private void spawnChildren(EntityFrameExecution f, RoomEntity e) {
        boolean clockRuns = true;
        if (rockTimer != 0 && (rockTimer & 63) == 0) {
            int s = spawn(f, ROCK, rockX, 0, 2, 0x40);
            clockRuns = s >= 0;
            if (clockRuns) {
                rockX += 0x20;
                if (rockX >= 0xA8) rockX = 8;
                inertia[s] = random(f) & 255;
                f.slot().setHitboxFlags(s, 0x80);
            }
        }
        if (clockRuns) {
            spawnClock = (spawnClock + 1) & 255;
            if ((spawnClock & 127) == 0) spawn(f, BUBBLE, e.x() - 0x14, e.y() - 4, 0x41, -1);
        }
        if (spawnClock == 0xC0 && f.slot().health(e.slot()) < 10) {
            int s = spawn(f, FRY, 0, 0, 2, 0);
            if (s < 0) return;
            int y = (random(f) & 63) + 0x20;
            int side = y & 1;
            f.slots().replace(s, f.entityAt(s).withPosition(rom.u8(RomSymbols.Data_005_55C6.plus(side)), y));
            speed[s].setSpeedX(rom.s8(RomSymbols.Data_005_55C8.plus(side)));
            f.slot().setHealthGroup(s, 0);
            f.slot().setHealth(s, 0);
            f.slot().setTransitionCountdown(s, 0x40);
        }
    }

    private int spawn(EntityFrameExecution f, int kind, int x, int y, int physics, int options) {
        int s = DungeonBossFrame.spawn(f, 4, ENTITY_ANGLER_FISH, x, y, child[kind], 0, physics, options);
        if (s >= 0) {
            speed[s] = new DungeonBossFrame.Motion();
            role[s] = kind;
            inertia[s] = state[s] = 0;
        }
        return s;
    }

    private void advanceChild(EntityFrameExecution f, RoomEntity e) {
        int s = e.slot();
        int frame = f.inputs().frame();
        var motion = speed[s];
        switch (role[s]) {
            case ROCK -> {
                inertia[s] = (inertia[s] + 1) & 255;
                motion.setSpeedX((inertia[s] & 16) == 0 ? -4 : 4);
                motion.setSpeedY(12);
                f.replaceEntity(motion.move(e).withSpriteVariant((inertia[s] >> 3) & 1));
                if (e.y() >= 0x8B) f.lifecycle().disableEntityWithoutPersistence(s);
            }
            case BUBBLE -> {
                inertia[s] = (inertia[s] + 1) & 255;
                motion.setSpeedY((inertia[s] & 0x30) == 0 ? 0 : -8);
                f.replaceEntity(motion.move(e).withSpriteVariant((inertia[s] >> 2) & 1));
                if (e.y() < 16) f.lifecycle().disableEntityWithoutPersistence(s);
            }
            default -> {
                if ((frame & 3) == 0) {
                    int index = state[s] & 1;
                    motion.setSpeedY((motion.speedY() + rom.s8(RomSymbols.Data_005_5980.plus(index))) & 255);
                    if (motion.speedY() == rom.u8(RomSymbols.Data_005_5982.plus(index))) state[s] ^= 1;
                }
                RoomEntity moved = motion.move(e).withSpriteVariant((frame >> 3) & 1);
                f.replaceEntity(EntitySnapshots.withFlipAttribute(moved, motion.speedX() >= 0 ? 0x20 : 0));
                if (f.slot().transitionCountdown(s) == 0 && e.x() >= 0xA8)
                    f.lifecycle().disableEntityWithoutPersistence(s);
            }
        }
    }

    private void advanceDeath(EntityFrameExecution f, RoomEntity e) {
        int s = e.slot();
        int timer = f.slot().transitionCountdown(s);
        if (!dying) {
            dying = true;
            f.slot().setTransitionCountdown(s, 255);
            f.slot().setFlashCountdown(s, 255);
        } else if (timer == 0) {
            f.bossRewards().dropAnglerHeart(e);
            f.lifecycle().disableEntityWithoutPersistence(s);
            f.events().sound(s, e.type(), SoundChannel.NOISE, 0x1A);
        } else {
            f.slot().setFlashCountdown(s, timer);
            if (timer < 0x80 && (timer & 7) == 0) {
                int x = e.x() + (random(f) & 31) - 16;
                int y = e.y() + (random(f) & 31) - 16;
                if (f.gates().handlerInteractive()) f.bossRewards().createMoldormPoof(e, x & 255, y & 255);
            }
        }
    }
}
