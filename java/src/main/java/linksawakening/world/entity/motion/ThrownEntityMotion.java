package linksawakening.world.entity.motion;

import linksawakening.world.entity.EntityRoomLoader;
import linksawakening.world.entity.EntitySideViewGravity;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.RoomEntityBackgroundCollision;

/**
 * ROM-shaped speed and fixed-point motion for the generic thrown-entity path.
 * The tables are Data_014_5313, Data_014_5323, and Data_014_5333 from bank
 * $14; the per-slot accumulators mirror the WRAM speed accumulator tables.
 */
public final class ThrownEntityMotion {
    public static final int ROM_DIRECTION_RIGHT = 0;
    static final int ROM_DIRECTION_LEFT = 1;
    static final int ROM_DIRECTION_UP = 2;
    public static final int ROM_DIRECTION_DOWN = 3;

    private static final int ENTITY_BOMB = 0x02;

    private static final int[] SPEED_X = {
        0x30, 0xD0, 0x00, 0x00, 0x18, 0xE8, 0x00, 0x00,
        0x30, 0xD0, 0x00, 0x00, 0x18, 0xE8, 0x00, 0x00
    };
    private static final int[] SPEED_Y = {
        0x00, 0x00, 0xD0, 0x30, 0x00, 0x00, 0xE8, 0x18,
        0xF4, 0xF4, 0xD0, 0x00, 0xF8, 0xF8, 0xE8, 0x00
    };
    private static final int[] SPEED_Z = {
        0x04, 0x04, 0x04, 0x04, 0x10, 0x10, 0x10, 0x10,
        0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00
    };
    // PlayerProjectileSpeedX/YPerDirection at bank $00:$13A5/$13A9.
    private static final int[] PLACED_BOMB_SPEED_X = {0x20, 0xE0, 0x00, 0x00};
    private static final int[] PLACED_BOMB_SPEED_Y = {0x00, 0x00, 0xE0, 0x20};

    private final int[] speedX = new int[EntityRoomLoader.MAX_ENTITIES];
    private final int[] speedY = new int[EntityRoomLoader.MAX_ENTITIES];
    private final int[] speedZ = new int[EntityRoomLoader.MAX_ENTITIES];
    private final int[] speedXAccumulator = new int[EntityRoomLoader.MAX_ENTITIES];
    private final int[] speedYAccumulator = new int[EntityRoomLoader.MAX_ENTITIES];
    private final int[] speedZAccumulator = new int[EntityRoomLoader.MAX_ENTITIES];
    private final boolean[] active = new boolean[EntityRoomLoader.MAX_ENTITIES];

    public record Update(RoomEntity entity, boolean blockedX, boolean blockedY) {}

    /** Mirrors func_014_53A3's table-index calculation. */
    public void start(int slot, int romDirection, int entityType, boolean sideScrolling) {
        validateSlot(slot);
        validateDirection(romDirection);
        validateByte(entityType, "Entity type");

        int tableIndex = (sideScrolling ? 8 : 0) + (entityType == ENTITY_BOMB ? 4 : 0) + romDirection;
        speedX[slot] = SPEED_X[tableIndex];
        speedY[slot] = SPEED_Y[tableIndex];
        speedZ[slot] = SPEED_Z[tableIndex];
        speedXAccumulator[slot] = 0;
        speedYAccumulator[slot] = 0;
        speedZAccumulator[slot] = 0;
        active[slot] = true;
    }

    /** Starts BombEntityHandler's placed-bomb motion from SpawnPlayerProjectile. */
    public void startPlacedBomb(int slot, int romDirection) {
        validateSlot(slot);
        validateDirection(romDirection);
        speedX[slot] = PLACED_BOMB_SPEED_X[romDirection];
        speedY[slot] = PLACED_BOMB_SPEED_Y[romDirection];
        speedZ[slot] = 0;
        speedXAccumulator[slot] = 0;
        speedYAccumulator[slot] = 0;
        speedZAccumulator[slot] = 0;
        active[slot] = true;
    }

    /** Starts BombEntityHandler's source-speed path for an enemy bomb. */
    public void startEnemyBomb(int slot, int speedXValue, int speedYValue, int speedZValue) {
        validateSlot(slot);
        validateByte(speedXValue, "Enemy bomb X speed");
        validateByte(speedYValue, "Enemy bomb Y speed");
        validateByte(speedZValue, "Enemy bomb Z speed");
        speedX[slot] = speedXValue;
        speedY[slot] = speedYValue;
        speedZ[slot] = speedZValue;
        speedXAccumulator[slot] = 0;
        speedYAccumulator[slot] = 0;
        speedZAccumulator[slot] = 0;
        active[slot] = true;
    }

    /** Bank $19 moves statues and rubble without the generic thrown object's floor rebound. */
    public RoomEntity advanceStatue(RoomEntity entity) {
        int slot = entity.slot();
        int x = addSpeedToPosition(entity.x(), speedX[slot], speedXAccumulator, slot);
        int y = addSpeedToPosition(entity.y(), speedY[slot], speedYAccumulator, slot);
        int z = addSpeedToPosition(entity.z(), speedZ[slot], speedZAccumulator, slot);
        speedZ[slot] = (speedZ[slot] - 2) & 0xFF;
        return withPosition(entity, x, y, z);
    }

    /** Applies bank-$03 BouncingEntityPhysics and BombEntityHandler.BounceOffWalls. */
    public Update advance(RoomEntity entity, boolean sideScrolling, RoomEntityBackgroundCollision backgroundCollision) {
        backgroundCollision = RoomEntityBackgroundCollision.orOpen(backgroundCollision);
        return advance(entity, sideScrolling, backgroundCollision, 0, 0);
    }

    public Update advance(
            RoomEntity entity,
            boolean sideScrolling,
            RoomEntityBackgroundCollision backgroundCollision,
            int frameCounter,
            int groundStatus) {
        backgroundCollision = RoomEntityBackgroundCollision.orOpen(backgroundCollision);
        int slot = entity.slot();
        validateSlot(slot);
        if (!active[slot]) {
            return new Update(entity, false, false);
        }

        int x = addSpeedToPosition(entity.x(), speedX[slot], speedXAccumulator, slot);
        int y = addSpeedToPosition(entity.y(), speedY[slot], speedYAccumulator, slot);
        int z = entity.z();
        if (sideScrolling) {
            EntitySideViewGravity.Speeds speeds =
                    EntitySideViewGravity.advance(speedX[slot], speedY[slot], frameCounter, groundStatus);
            speedX[slot] = speeds.x();
            speedY[slot] = speeds.y();
        } else {
            z = addSpeedToPosition(z, speedZ[slot], speedZAccumulator, slot);
            speedZ[slot] = (speedZ[slot] - 0x02) & 0xFF;
        }

        boolean blockedX = false;
        boolean blockedY = false;
        boolean floorCollision = false;
        {
            if (speedX[slot] != 0
                    && backgroundCollision.blocks(entity, horizontalDirection(speedX[slot]), x, entity.y())) {
                x = entity.x();
                blockedX = true;
            }
            if (speedY[slot] != 0 && backgroundCollision.blocks(entity, verticalDirection(speedY[slot]), x, y)) {
                floorCollision = (speedY[slot] & 0x80) == 0;
                y = entity.y();
                blockedY = true;
            }
        }

        // BouncingEntityPhysics ($60B3): landing precedes wall rebound.
        if (sideScrolling && floorCollision) {
            y = ((y & 0xF0) + 0x05) & 0xFF;
            int rebound = (signedByte(~speedY[slot] & 0xFF) >> 1) & 0xFF;
            if (rebound < 0xF8) {
                speedY[slot] = rebound;
                speedX[slot] = halvePlanarSpeed(speedX[slot]);
            } else {
                speedX[slot] = 0;
                speedY[slot] = 0;
            }
        } else if (!sideScrolling && (z & 0x80) != 0) {
            z = 0;
            int rebound = ~(signedByte(speedZ[slot]) >> 1) & 0xFF;
            if (groundStatus == 0x02 || rebound < 0x07) {
                speedX[slot] = 0;
                speedY[slot] = 0;
                speedZ[slot] = 0;
            } else {
                speedZ[slot] = rebound;
                speedX[slot] = halvePlanarSpeed(speedX[slot]);
                speedY[slot] = halvePlanarSpeed(speedY[slot]);
            }
        }
        if (blockedX) {
            speedX[slot] = bounceSpeed(speedX[slot]);
        }
        // BombEntityHandler.BounceOffWalls skips Y reversal in side view.
        if (blockedY && !sideScrolling) {
            speedY[slot] = bounceSpeed(speedY[slot]);
        }

        return new Update(withPosition(entity, x, y, z), blockedX, blockedY);
    }

    public boolean active(int slot) {
        return active[slot];
    }

    public int speedX(int slot) {
        validateSlot(slot);
        return speedX[slot];
    }

    public int speedY(int slot) {
        validateSlot(slot);
        return speedY[slot];
    }

    int speedZ(int slot) {
        validateSlot(slot);
        return speedZ[slot];
    }

    public void clear(int slot) {
        validateSlot(slot);
        speedX[slot] = 0;
        speedY[slot] = 0;
        speedZ[slot] = 0;
        speedXAccumulator[slot] = 0;
        speedYAccumulator[slot] = 0;
        speedZAccumulator[slot] = 0;
        active[slot] = false;
    }

    private static int addSpeedToPosition(int position, int speed, int[] accumulator, int slot) {
        speed &= 0xFF;
        if (speed == 0) {
            return position & 0xFF;
        }

        int fractionalSum = accumulator[slot] + ((speed << 4) & 0xF0);
        accumulator[slot] = fractionalSum & 0xFF;
        int delta = signedByte(speed) >> 4;
        if (fractionalSum > 0xFF) {
            delta++;
        }
        return (position + delta) & 0xFF;
    }

    private static int halvePlanarSpeed(int speed) {
        int halved = (signedByte(speed) >> 1) & 0xFF;
        return halved == 0xFF ? 0 : halved;
    }

    private static int bounceSpeed(int speed) {
        return (signedByte(-speed & 0xFF) >> 3) & 0xFF;
    }

    private static int horizontalDirection(int speed) {
        return (speed & 0x80) != 0 ? ROM_DIRECTION_LEFT : ROM_DIRECTION_RIGHT;
    }

    private static int verticalDirection(int speed) {
        return (speed & 0x80) != 0 ? ROM_DIRECTION_UP : ROM_DIRECTION_DOWN;
    }

    private static RoomEntity withPosition(RoomEntity entity, int x, int y, int z) {
        return EntitySnapshots.withMotion(
                entity, x, y, entity.spriteVariant(), entity.entityFlipAttribute(), z, -1, false);
    }

    private static int signedByte(int value) {
        int unsigned = value & 0xFF;
        return unsigned < 0x80 ? unsigned : unsigned - 0x100;
    }

    private static void validateSlot(int slot) {
        if (slot < 0 || slot >= EntityRoomLoader.MAX_ENTITIES) {
            throw new IllegalArgumentException("Entity slot out of range: " + slot);
        }
    }

    private static void validateDirection(int direction) {
        if (direction < ROM_DIRECTION_RIGHT || direction > ROM_DIRECTION_DOWN) {
            throw new IllegalArgumentException("ROM direction must be between 0 and 3");
        }
    }

    private static void validateByte(int value, String label) {
        if ((value & ~0xFF) != 0) {
            throw new IllegalArgumentException(label + " must be an unsigned byte");
        }
    }
}
