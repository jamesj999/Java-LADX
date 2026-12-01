package linksawakening.world.entity;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_BOMB;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_DODONGO_SNAKE;

import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;
import linksawakening.vfx.TransientVfxType;
import linksawakening.world.entity.event.EntityCombatEvent.SoundChannel;
import linksawakening.world.entity.event.TransientVfxRequest;

/** Bank $05, EntityInitDodongoSnake and DodongoSnakeEntityHandler. */
public final class DodongoSnakeController {
    private final Rom rom;
    private final EntitySpriteHandlerCatalog catalog;
    private final EntitySpriteDefinition normal, swollen, exploding;
    private final Snake[] snakes = new Snake[RoomEntity.SLOT_COUNT];

    private static final class Snake {
        private final DungeonBossFrame.Motion motion = new DungeonBossFrame.Motion();
        private final int[] x = new int[64], y = new int[64];
        private int index, turns, meals, digestion;
        private int direction = 3;
        private int intro = 64;
        private boolean turning;
        private boolean retryDirection;
    }

    public DodongoSnakeController(Rom rom) {
        this.rom = rom;
        catalog = new EntitySpriteHandlerCatalog(rom);
        normal = rectangle(RomSymbols.DodongoSnakeFullbodySpriteVariants, 4);
        swollen = rectangle(RomSymbols.DodongoSnakeModeratelyExplodedSpriteVariants, 10);
        exploding = rectangle(RomSymbols.DodongoSnakeVeryExplodedSpriteVariants, 10);
    }

    private EntitySpriteDefinition rectangle(RomAddress address, int parts) {
        return catalog.decodeRectangle(ENTITY_DODONGO_SNAKE, address.bank(), address.address(), 4, parts, 0);
    }

    public boolean advance(EntityFrameExecution f) {
        RoomEntity entity = f.slotFrame().entity();
        int slot = entity.slot();
        if (entity.status() == EntityStatus.INIT) {
            f.slot().setOptions1Override(slot, rom.u8(RomSymbols.Options1ForEntity.plus(ENTITY_DODONGO_SNAKE)));
            if (!f.lifecycle().initializeBossBattle(entity)) return false;
            Snake snake = new Snake();
            snakes[slot] = snake;
            snake.motion.setSpeedY(6);
            f.slot().setHitboxFlags(slot, rom.u8(RomSymbols.HitboxFlagsForEntity.plus(ENTITY_DODONGO_SNAKE)));
            f.slot().setTransitionCountdown(slot, 64);
            var active = EntitySnapshots.withStatus(entity, EntityStatus.ACTIVE);
            f.replaceEntity(EntitySnapshots.withDefinition(active, normal, snake.direction));
            return false;
        }
        if (entity.status() != EntityStatus.ACTIVE) return false;
        Snake snake = snakes[slot];
        int previousDigestion = snake.digestion;
        if (f.gates().projectileTimersInteractive()) {
            if (snake.intro > 0) snake.intro--;
            if (snake.digestion > 0) snake.digestion--;
        }
        if (!f.gates().handlerInteractive()) return false;
        DungeonBossFrame.intro(f, entity);
        RoomEntity moved = entity;
        if (previousDigestion != 0) {
            if (digest(f, entity, snake)) return false;
        } else if (snake.turning) {
            if (snake.retryDirection || f.slot().transitionCountdown(slot) == 0) turn(f, entity, snake);
        } else {
            snake.turning = f.slot().transitionCountdown(slot) == 0;
            snake.index = (snake.index + 1) & 63;
            snake.x[snake.index] = entity.x();
            snake.y[snake.index] = entity.y();
            moved = snake.motion.moveAgainstWalls(f, entity, false);
            for (int other = RoomEntity.SLOT_COUNT - 1; other > 0; other--) {
                RoomEntity bomb = f.entityAt(other);
                if (bomb.type() == ENTITY_BOMB
                        && bomb.status() == EntityStatus.ACTIVE
                        && bomb.z() == 0
                        && f.slot().transitionCountdown(other) >= 0x38
                        && ((entity.x() - bomb.x() + 6) & 255) < 12
                        && ((entity.y() - bomb.y() + 6) & 255) < 12) {
                    f.lifecycle().disableEntityWithoutPersistence(other);
                    snake.meals++;
                    snake.digestion = 0x60;
                    f.slot().setFlashCountdown(slot, 12);
                    f.events().sound(slot, entity.type(), SoundChannel.JINGLE, 0x2A);
                    break;
                }
            }
        }
        f.replaceEntity(present(moved, snake));
        return false;
    }

    private void turn(EntityFrameExecution f, RoomEntity entity, Snake snake) {
        var random = f.inputs().randomByteSupplier();
        int next;
        if (snake.retryDirection) {
            next = random.getAsInt() & 3;
        } else {
            f.slot().setTransitionCountdown(entity.slot(), 64 + (random.getAsInt() & 31));
            snake.turns++;
            next = (snake.turns & 3) == 0
                    ? EntityMotionMath.directionFromLinkToEntity(
                                    entity, f.inputs().linkEntityX(), f.inputs().linkEntityY())
                            ^ 1
                    : random.getAsInt() & 3;
        }
        // GetRandomByte samples rLY on each retry. Java holds its scanline fixed for
        // one frame, so a complete cycle of its byte seed can contain no legal turn.
        for (int tries = 0; ((next ^ snake.direction) & 2) == 0; tries++) {
            if (tries == 256) {
                snake.retryDirection = true;
                return;
            }
            next = random.getAsInt() & 3;
        }
        snake.retryDirection = false;
        snake.direction = next;
        snake.motion.setSpeed(
                rom.s8(RomSymbols.DodongoSnakeSpeedXPerDirection.plus(next)),
                rom.s8(RomSymbols.DodongoSnakeSpeedYPerDirection.plus(next)));
        snake.turning = false;
    }

    private boolean digest(EntityFrameExecution f, RoomEntity e, Snake snake) {
        int d = snake.direction;
        switch (snake.digestion) {
            case 0 -> {
                snake.turning = true;
                f.slot().setTransitionCountdown(e.slot(), 0x30);
            }
            case 0x24 -> f.events().sound(e.slot(), e.type(), SoundChannel.NOISE, 0x0C);
            case 4 -> f.emit(new TransientVfxRequest(
                    TransientVfxType.POOF,
                    (e.x() + rom.s8(RomSymbols.DodongoSnakeBurpVfxOffsetXPerDirection.plus(d))) & 255,
                    (e.y() + rom.s8(RomSymbols.DodongoSnakeBurpVfxOffsetYPerDirection.plus(d))) & 255));
            case 0x20 -> {
                if (snake.meals == 3
                        && f.enemySpawns()
                                        .spawnEnemyBomb(
                                                (e.x()
                                                                + rom.s8(
                                                                        RomSymbols
                                                                                .DodongoSnakeDeathExplosionOffsetXPerDirection
                                                                                .plus(d)))
                                                        & 255,
                                                (e.y()
                                                                + rom.s8(
                                                                        RomSymbols
                                                                                .DodongoSnakeDeathExplosionOffsetYPerDirection
                                                                                .plus(d)))
                                                        & 255,
                                                0,
                                                0x17)
                                >= 0) {
                    DungeonBossFrame.finishBankFivePairedBoss(f, e);
                    return true;
                }
            }
            default -> {}
        }
        return false;
    }

    private RoomEntity present(RoomEntity e, Snake s) {
        if (s.intro != 0 || s.digestion != 0) {
            EntitySpriteDefinition sprites = normal;
            if (s.digestion >= 8 && s.digestion < 0x28) {
                sprites = s.digestion >= 0x0E && s.digestion < 0x22 ? exploding : swollen;
            }
            return EntitySnapshots.withDefinition(e, sprites, s.direction);
        }
        int phase = (s.index >> 2) & 3;
        int head = (s.index - rom.u8(RomSymbols.DodongoSnakeHeadPositionHistoryOffset.plus(phase))) & 63;
        int body = (s.index - rom.u8(RomSymbols.DodongoSnakeBodyPositionHistoryOffset.plus(phase))) & 63;
        return EntitySnapshots.withDefinition(
                e,
                catalog.forDodongoSegments(
                        s.direction, s.x[head] - e.x(), s.y[head] - e.y(), s.x[body] - e.x(), s.y[body] - e.y()),
                0);
    }
}
