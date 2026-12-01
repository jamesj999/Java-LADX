package linksawakening.world.entity;

import java.util.Objects;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.entity.MasterStalfosPose;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.EntityCombatEvent.SoundChannel;
import linksawakening.world.entity.event.HinoxLinkEffectRequest;
import linksawakening.world.entity.motion.EnemyRecoilMotion;

/** Bank 07 MasterStalfosEntityHandler. The head, shield and sword use shared room registers. */
public final class MasterStalfosController {
    private final Rom rom;
    private final EntitySpriteHandlerCatalog sprites;
    private final DungeonBossFrame.Motion motion = new DungeonBossFrame.Motion();
    private int state, direction, zSpeed, zFraction, collapsedHits, slashTimer;
    private int sword, upper, lower, shieldX, shieldY, swordX, swordY, upperY;
    private boolean evade;

    static final class Shield {
        private int x, y, direction;
        private boolean upright;

        int x() {
            return x;
        }

        int y() {
            return y;
        }

        int direction() {
            return direction;
        }

        boolean upright() {
            return upright;
        }
    }

    public MasterStalfosController(Rom rom) {
        this.rom = Objects.requireNonNull(rom);
        sprites = new EntitySpriteHandlerCatalog(rom);
    }

    public boolean advance(EntityFrameExecution f) {
        RoomEntity e = f.slotFrame().entity();
        int slot = e.slot(), room = f.roomInspection().entityRoomId();
        if (e.status() == EntityStatus.INIT) {
            if (!f.lifecycle().initializeBossBattle(e)) return false;
            f.slot().setHitboxFlags(slot, rom.u8(RomSymbols.HitboxFlagsForEntity.plus(e.type())));
            f.slot().setOptions1Override(slot, rom.u8(RomSymbols.Options1ForEntity.plus(e.type())));
            f.slot().setTransitionCountdown(slot, 0x80);
            f.slot().setHealth(slot, room == 0x80 ? 0xC0 : 0xFF);
            stance(0);
            f.replaceEntity(EntitySnapshots.withZ(EntitySnapshots.withStatus(e, EntityStatus.ACTIVE), 0x7F));
            return false;
        }
        if (f.gates().projectileTimersInteractive() && slashTimer != 0) slashTimer--;
        var definition = sprites.forMasterStalfos(new MasterStalfosPose(
                sword, upper, lower, shieldX, shieldY, swordX, swordY, upperY, direction, slashTimer != 0, e.z()));
        e = EntitySnapshots.withDefinition(e, definition, definition.initialVariant());
        f.replaceEntity(e);
        if (e.z() < 0x70 && slashTimer != 0) strikeLink(f, e);
        if (e.status() != EntityStatus.ACTIVE) return true;
        if (!f.gates().handlerInteractive()) return false;
        DungeonBossFrame.intro(f, e);
        f.combat().applyWeaponRecoil(e);
        if (f.slot().flashCountdown(slot) == 0x16) {
            if (state < 9) {
                state = 9;
                zSpeed = 0;
                f.slot().setFlashCountdown(slot, 0);
            } else collapsedHits = (collapsedHits + 1) & 255;
        }
        if (f.slot().ignoreHits(slot) != 0) {
            DungeonBossFrame.decrementIgnoreHits(f, slot);
            e = f.motion(EnemyRecoilMotion.class, EnemyRecoilMotion::new)
                    .advance(e, f.inputs().backgroundCollision(), false)
                    .entity();
        } else {
            int sum = zFraction + (byte) zSpeed;
            zFraction = sum & 15;
            int z = (e.z() + (sum >> 4)) & 255;
            zSpeed = (zSpeed - 2) & 255;
            boolean landed = z >= 128;
            if (landed) zSpeed = z = 0;
            e = step(f, EntitySnapshots.withZ(e, z), landed);
            if (!f.entityAt(slot).loaded()) return false;
        }
        var guard = f.motion(Shield.class, Shield::new);
        guard.upright = state < 9;
        guard.direction = direction;
        guard.x = shieldX + 12;
        guard.y = shieldY + 8;
        f.replaceEntity(EntitySnapshots.withFlipAttribute(e, (f.slot().flashCountdown(slot) << 2) & 0x10));
        return false;
    }

    private RoomEntity step(EntityFrameExecution f, RoomEntity e, boolean landed) {
        int slot = e.slot(),
                timer = f.slot().transitionCountdown(slot),
                room = f.roomInspection().entityRoomId();
        int dx = (byte) (f.inputs().linkEntityX() - e.x()),
                dy = (byte) (f.inputs().linkEntityY() - e.y());
        switch (state) {
            case 0 -> {
                zSpeed = 0;
                if (timer == 0) {
                    next(f, slot, 1, 0x30);
                    return EntitySnapshots.withZ(e, 0x6F);
                }
            }
            case 1 -> {
                if (timer != 0) {
                    if (timer == 1) f.events().sound(slot, e.type(), SoundChannel.JINGLE, 8);
                    zSpeed = 0;
                } else if (landed) next(f, slot, 2, 0x40);
            }
            case 2 -> {
                if (timer == 1 && room != 0x95) f.emit(new DialogRequest(1, room == 0x80 ? 0x14 : 0x12));
                if (timer == 0) next(f, slot, 3, room == 0x95 ? 0xA0 : 0x20);
                else {
                    upperY = swordY = timer >= 0x20 ? -14 : -16;
                    shieldY = timer >= 0x20 ? -6 : -8;
                }
            }
            case 3 -> {
                if (timer == 0) next(f, slot, 4, 0x20);
                else stance((timer >> 6) & 1);
            }
            case 4, 5 -> {
                boolean waiting = state == 4;
                evade = dx >= -48 && dx < 48 && dy >= -48 && dy < 0;
                if (evade || dx < -48 || dx >= 48 || dy < -48 || dy >= 48) {
                    next(f, slot, 7, 0x20);
                    direction = dx < 0 ? 1 : 0;
                    stance(direction);
                    timer = 0x20;
                }
                if (waiting) {
                    if (timer == 0) {
                        next(f, slot, 5, (f.inputs().randomByteSupplier().getAsInt() & 31) + 0x30);
                        vector(f, e, 8);
                        direction = dx < 0 ? 1 : 0;
                        stance(direction);
                    }
                } else if (dx >= -32 && dx < 32 && dy >= -28 && dy < 28) {
                    next(f, slot, 6, 0x30);
                } else if (timer == 0) {
                    next(f, slot, 4, (f.inputs().randomByteSupplier().getAsInt() & 15) + 16);
                } else {
                    if ((timer & 15) == 0) lower ^= 1;
                    return walk(f, e);
                }
            }
            case 6 -> {
                if (timer == 0) stand(f, slot);
                else swing(f, e, timer);
            }
            case 7 -> {
                stance(direction);
                if (timer == 0) {
                    state = 8;
                    f.events().sound(slot, e.type(), SoundChannel.JINGLE, 0x24);
                    zSpeed = evade ? 0x30 : 0x28;
                    vector(f, e, evade ? 8 : 0x18);
                    if (evade) motion.setSpeedY(-16);
                } else crouch();
            }
            case 8 -> {
                if (timer != 0) {
                    if (timer == 1) stand(f, slot);
                    stance(direction);
                    crouch();
                } else {
                    if (landed) f.slot().setTransitionCountdown(slot, 0x10);
                    return walk(f, e);
                }
            }
            case 9 -> {
                if (landed) {
                    next(f, slot, 10, 0x20);
                    f.slot().setHitboxFlags(slot, f.slot().hitboxFlags(slot) & 0x7F);
                    f.slot().setOptions1Override(slot, f.slotProperties().options1(slot) | 0x40);
                    f.events().sound(slot, e.type(), SoundChannel.JINGLE, 0x28);
                }
                return walk(f, e);
            }
            case 10 -> {
                if (timer == 0) next(f, slot, 11, 0xC0);
                else {
                    shieldY = approach(shieldY, 3);
                    swordY = approach(swordY, 3);
                    if (timer < 0x14 && upperY != 0) upperY = (byte) (upperY + 1);
                }
            }
            case 11 -> {
                if (timer == 0) next(f, slot, 12, 0x30);
                else if (timer < 0x30 && (timer & 3) == 0) upperY = (byte) -(upperY + 2);
            }
            case 12 -> {
                if (upperY != -16) upperY = (byte) (upperY - 1);
                if (timer == 0) {
                    int threshold = room == 0x80 ? 255 : room == 0x95 ? 3 : 2;
                    if (collapsedHits >= threshold) {
                        f.slot().setHitboxFlags(slot, f.slot().hitboxFlags(slot) | 0x80);
                        f.emit(new DialogRequest(1, 0x13));
                        next(f, slot, 13, 4);
                    } else stand(f, slot);
                } else if (timer < 0x24) {
                    shieldY = approach(shieldY, -8);
                    swordY = approach(swordY, -16);
                }
            }
            case 13 -> {
                stance(direction);
                if (timer != 0) {
                    if (timer == 1) f.events().sound(slot, e.type(), SoundChannel.NOISE, 0x3F);
                    crouch();
                } else {
                    zSpeed = 0x30;
                    if (e.z() >= 0x78) {
                        f.requestMusic(f.roomInspection().defaultMusicTrack());
                        f.lifecycle().disableEntityWithoutPersistence(slot);
                        var vars = f.roomVariables();
                        vars.writePendingRoomStatusMask(vars.readPendingRoomStatusMask() | 0x20);
                    }
                }
            }
        }
        return e;
    }

    private void vector(EntityFrameExecution f, RoomEntity e, int length) {
        var v = EnemyRecoilMotion.vectorTowardsLink(
                e.x(), e.y(), e.z(), f.inputs().linkEntityX(), f.inputs().linkEntityY(), length);
        motion.setSpeed(v.x(), v.y());
    }

    private RoomEntity walk(EntityFrameExecution f, RoomEntity e) {
        RoomEntity moved = motion.move(e);
        var bg = f.inputs().backgroundCollision();
        int x = bg.blocks(e, (byte) motion.speedX() < 0 ? 1 : 0, moved.x(), e.y()) ? e.x() : moved.x();
        int y = bg.blocks(e, (byte) motion.speedY() < 0 ? 2 : 3, x, moved.y()) ? e.y() : moved.y();
        return moved.withPosition(x, y);
    }

    private void next(EntityFrameExecution f, int slot, int next, int timer) {
        state = next;
        f.slot().setTransitionCountdown(slot, timer);
    }

    private void stand(EntityFrameExecution f, int slot) {
        next(f, slot, 4, 0x20);
        f.slot().setHitboxFlags(slot, f.slot().hitboxFlags(slot) | 0x80);
        f.slot().setOptions1Override(slot, f.slotProperties().options1(slot) & ~0x40);
    }

    private static int approach(int from, int target) {
        return (byte) (from + Integer.signum((byte) (target - from)));
    }

    private void stance(int facing) {
        sword = lower = 0;
        upper = facing;
        shieldX = facing == 0 ? -8 : -16;
        shieldY = -8;
        swordX = 16;
        swordY = facing == 0 ? -16 : -13;
        upperY = -16;
    }

    private void crouch() {
        upperY = (byte) (upperY + 2);
        shieldY = (byte) (shieldY + 2);
        swordY = (byte) (swordY + 2);
    }

    private void swing(EntityFrameExecution f, RoomEntity e, int timer) {
        if (timer >= 0x18) {
            stance(direction);
            if (direction == 1) lower = 1;
            swordX = direction == 0 ? 8 : -8;
            swordY = direction == 0 ? -32 : -24;
            sword = direction == 0 ? 1 : 0;
        } else if (timer >= 16) {
            if (timer == 0x17) {
                slashTimer = 16;
                f.events().sound(e.slot(), e.type(), SoundChannel.NOISE, 0x27);
            }
            sword = -1;
            shieldX = -16;
            shieldY = direction == 0 ? -12 : -16;
            upper = direction ^ 1;
        } else {
            sword = direction == 0 ? 3 : 2;
            swordX = direction == 0 ? -8 : 16;
            swordY = 8;
            shieldX = -16;
            shieldY = direction == 0 ? -16 : -20;
        }
    }

    private void strikeLink(EntityFrameExecution f, RoomEntity e) {
        var input = f.inputs();
        if (input.linkAirborne() || input.projectileLinkState().invincibilityCounter() != 0) return;
        int dy = input.linkEntityY() - input.linkZ() + 8 - (e.y() - e.z() + 0x18);
        int dx = e.x() + (direction == 0 ? 8 : -8) - input.linkEntityX();
        if (((dy + 12) & 255) >= 24 || ((dx + 26) & 255) >= 52) return;
        var v = EnemyRecoilMotion.vectorTowardsLink(
                e.x(), e.y(), e.z(), input.linkEntityX(), input.linkEntityY(), 0x28);
        f.emit(new HinoxLinkEffectRequest(
                e.slot(),
                input.linkEntityX(),
                input.linkEntityY(),
                input.linkZ(),
                v.x() & 255,
                v.y() & 255,
                0x13,
                2,
                8,
                false,
                false));
        f.events().sound(e.slot(), e.type(), SoundChannel.WAVE, 3);
    }
}
