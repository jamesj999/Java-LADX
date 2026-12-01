package linksawakening.world.entity;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_CUE_BALL;

import java.util.Objects;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.event.EntityCombatEvent.SoundChannel;

/** Bank 06 CueBallEntityHandler. The two splash entities share the boss type byte. */
public final class CueBallController {
    private final Rom rom;
    private final EntitySpriteDefinition splash;
    private final DungeonBossFrame.Motion[] motion = new DungeonBossFrame.Motion[RoomEntity.SLOT_COUNT];
    private int direction;
    private int turn;
    private int beforeSpin;
    private boolean spinning;

    public CueBallController(Rom rom) {
        this.rom = Objects.requireNonNull(rom);
        var table = RomSymbols.CueBallSpriteVariants;
        splash = new EntitySpriteHandlerCatalog(rom).decodePair(ENTITY_CUE_BALL, table.bank(), table.address(), 4, 0);
    }

    static final class Guard {
        private int armoredDirection;
        private boolean spinning;

        int options(RoomEntity entity, int linkX, int linkY) {
            int dx = (byte) (linkX - entity.x());
            int dy = (byte) (linkY - entity.y());
            int facing = Math.abs(dx) > Math.abs(dy) ? (dx < 0 ? 1 : 0) : (dy < 0 ? 2 : 3);
            return spinning || facing == armoredDirection ? 0xC4 : 0x84;
        }
    }

    public boolean advance(EntityFrameExecution f) {
        RoomEntity entity = f.slotFrame().entity();
        int slot = entity.slot();
        if (entity.status() == EntityStatus.INIT) {
            if (!f.lifecycle().initializeBossBattle(entity)) return false;
            motion[slot] = new DungeonBossFrame.Motion();
            direction = 0;
            turn = 1;
            spinning = false;
            f.slot().setHealth(slot, 8);
            f.slot().setOptions1Override(slot, rom.u8(RomSymbols.Options1ForEntity.plus(ENTITY_CUE_BALL)));
            f.slot().setHitboxFlags(slot, rom.u8(RomSymbols.HitboxFlagsForEntity.plus(ENTITY_CUE_BALL)));
            f.replaceEntity(EntitySnapshots.withStatus(entity, EntityStatus.ACTIVE));
            publishGuard(f);
            return false;
        }
        if (entity.status() != EntityStatus.ACTIVE) return true;
        if (!f.gates().handlerInteractive()) return false;
        int timer = f.slot().transitionCountdown(slot);
        if (entity.sourceLoadOrder() < 0) {
            if (timer == 0) f.lifecycle().disableEntityWithoutPersistence(slot);
            else if (timer == 6) f.replaceEntity(motion[slot].move(entity));
            return false;
        }
        DungeonBossFrame.intro(f, entity);
        DungeonBossFrame.decrementIgnoreHits(f, slot);
        DungeonBossFrame.Motion speed = motion[slot];
        RoomEntity moved = speed.move(entity);
        if (spinning) {
            if (timer == 0) {
                direction = beforeSpin ^ 2;
                spinning = false;
            } else {
                if ((timer & 3) == 0) direction = (direction + 1) & 3;
                moved = animate(f, moved);
                speed.speedX = speed.speedY = 0;
            }
        } else {
            boolean hit = f.slot().flashCountdown(slot) != 0;
            if (hit || timer == 0) {
                if (moved.x() < 0x20 || moved.x() >= 0x80 || moved.y() < 0x28 || moved.y() >= 0x68) {
                    moved = moved.x() < 0x20 || moved.x() >= 0x80
                            ? moved.withPosition(entity.x(), moved.y())
                            : moved.withPosition(moved.x(), entity.y());
                    f.slot().setTransitionCountdown(slot, 0x15);
                    speed.speedX = speed.speedY = 0;
                } else moved = animate(f, moved);
            } else if (timer == 1) {
                direction = (direction + turn) & 3;
                moved = animate(f, moved);
            }
            if (hit) {
                spinning = true;
                beforeSpin = direction;
                f.slot().setTransitionCountdown(slot, 0x58);
                if ((f.inputs().randomByteSupplier().getAsInt() & 1) == 0) turn = -turn;
                speed.speedX = speed.speedY = 0;
            }
        }
        publishGuard(f);
        f.replaceEntity(moved);
        return false;
    }

    private void publishGuard(EntityFrameExecution f) {
        Guard guard = f.motion(Guard.class, Guard::new);
        guard.spinning = spinning;
        guard.armoredDirection = rom.u8(RomSymbols.Data_006_4B76.plus(direction));
    }

    private RoomEntity animate(EntityFrameExecution f, RoomEntity entity) {
        var speed = motion[entity.slot()];
        speed.speedX = rom.s8(RomSymbols.Data_006_4BE8.plus(direction));
        speed.speedY = rom.s8(RomSymbols.Data_006_4BEC.plus(direction));
        int index = direction * 2;
        int variant = rom.u8(RomSymbols.Data_006_4BF0.plus(index + ((f.inputs().frame() >> 2) & 1)));
        if ((f.inputs().frame() & 15) == 0) {
            f.events().sound(entity.slot(), ENTITY_CUE_BALL, SoundChannel.NOISE, 0x2F);
            for (int i = index + 1; i >= index; i--) {
                int child = DungeonBossFrame.spawn(
                        f,
                        15,
                        ENTITY_CUE_BALL,
                        entity.x() + rom.s8(RomSymbols.Data_006_4BF8.plus(i)),
                        entity.y() + rom.s8(RomSymbols.Data_006_4C00.plus(i)),
                        splash,
                        rom.u8(RomSymbols.Data_006_4C18.plus(i)),
                        0xC2,
                        0);
                if (child < 0) break;
                motion[child] = new DungeonBossFrame.Motion();
                motion[child].speedX = rom.s8(RomSymbols.Data_006_4C08.plus(i));
                motion[child].speedY = rom.s8(RomSymbols.Data_006_4C10.plus(i));
                f.slot().setTransitionCountdown(child, 0x0C);
            }
        }
        return entity.withSpriteVariant(variant);
    }
}
