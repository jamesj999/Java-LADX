package linksawakening.world.entity.motion;

import java.util.function.IntSupplier;
import linksawakening.world.entity.EntityRoomLoader;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.RoomEntityBackgroundCollision;

/**
 * Bank-$15 BeetleSpawnerEntityHandler ($15:750D). Type $B2 serves as both
 * the invisible spawner and its beetles; private state 3 selects the beetle
 * branch ($15:757F).
 */
public final class BeetleSpawnerMotion {
    /** The handler overwrites the ROM physics byte with {@code 2 | ENTITY_PHYSICS_SHADOW}. */
    public static final int BEETLE_PHYSICS_FLAGS = 0x12;

    public static final int BEETLE_SPAWN_SPEED = 0x08;
    public static final int BEETLE_SPAWN_COUNTDOWN = 0x18;
    public static final int HIGHEST_SPAWN_SLOT = 0x04;
    private static final int BEETLE_NO_BACKGROUND_COUNTDOWN = 0x20;

    private static final int[] BEETLE_X_SPEEDS = {0x08, 0xF8, 0x00, 0x00};
    private static final int[] BEETLE_Y_SPEEDS = {0x00, 0x00, 0xF8, 0x08};

    // ROM wEntitiesPrivateState3Table.
    private final boolean[] beetle = new boolean[EntityRoomLoader.MAX_ENTITIES];
    // ROM wEntitiesInertiaTable, the spawner's 64-frame counter.
    private final int[] inertia = new int[EntityRoomLoader.MAX_ENTITIES];
    // ROM wEntitiesPrivateCountdown1Table, decremented by UpdateEntityTimers.
    private final int[] backgroundCollisionDelay = new int[EntityRoomLoader.MAX_ENTITIES];
    private final int[] speedX = new int[EntityRoomLoader.MAX_ENTITIES];
    private final int[] speedY = new int[EntityRoomLoader.MAX_ENTITIES];
    private final int[] speedXAccumulator = new int[EntityRoomLoader.MAX_ENTITIES];
    private final int[] speedYAccumulator = new int[EntityRoomLoader.MAX_ENTITIES];
    // RenderActiveEntitySpritesPair runs before SetEntitySpriteVariant.
    private final int[] variantByte = new int[EntityRoomLoader.MAX_ENTITIES];

    /** EntityInitNoop: the room-loaded spawner keeps cleared tables. */
    public void initialize(int slot) {
        clear(slot);
    }

    private void clear(int slot) {
        beetle[slot] = false;
        inertia[slot] = 0;
        backgroundCollisionDelay[slot] = 0;
        speedX[slot] = 0;
        speedY[slot] = 0;
        speedXAccumulator[slot] = 0;
        speedYAccumulator[slot] = 0;
        variantByte[slot] = 0;
    }

    public boolean isBeetle(int slot) {
        return beetle[slot];
    }

    public void tickBackgroundCollisionDelay(int slot) {
        if (backgroundCollisionDelay[slot] > 0) backgroundCollisionDelay[slot]--;
    }

    /**
     * The spawner branch: counts while Link is inside the 32-pixel window on
     * both axes and requests a beetle on every 64th step.
     */
    public boolean advanceSpawner(RoomEntity entity, int linkEntityX, int linkEntityY) {
        int slot = entity.slot();
        if (!RomVectorMath.withinWindow((linkEntityX - entity.x()) & 0xFF, 0x20)) return false;
        // GetEntityRealYDistanceToLink_15 uses wEntitiesPosYTable, not the visual Y.
        if (!RomVectorMath.withinWindow((linkEntityY - entity.y()) & 0xFF, 0x20)) return false;
        inertia[slot] = (inertia[slot] + 1) & 0xFF;
        return (inertia[slot] & 0x3F) == 0;
    }

    /** The fields written by the spawner after SpawnNewEntityInRange succeeds. */
    public void initializeBeetle(int slot, int vectorSpeedX, int vectorSpeedY) {
        clear(slot);
        beetle[slot] = true;
        backgroundCollisionDelay[slot] = BEETLE_NO_BACKGROUND_COUNTDOWN;
        speedX[slot] = vectorSpeedX & 0xFF;
        speedY[slot] = vectorSpeedY & 0xFF;
    }

    /** The beetle branch after ApplyRecoilIfNeeded_15 found no recoil. */
    public BeetleUpdate advanceBeetle(
            RoomEntity entity,
            int frameCounter,
            int transitionCountdown,
            IntSupplier randomByteSupplier,
            RoomEntityBackgroundCollision collision) {
        int slot = entity.slot();
        int renderedVariant = variantByte[slot];
        variantByte[slot] = (frameCounter >>> 3) & 0x01;
        int x = RomVectorMath.addSpeedToPosition(entity.x(), speedX[slot], speedXAccumulator, slot);
        int y = RomVectorMath.addSpeedToPosition(entity.y(), speedY[slot], speedYAccumulator, slot);
        boolean backgroundApplied = backgroundCollisionDelay[slot] == 0;
        if (backgroundApplied) {
            // ApplyEntityInteractionWithBackground probes X, then Y, and
            // restores hActiveEntityPos on the blocked axis.
            if (speedX[slot] != 0
                    && collision.blocks(entity, RomVectorMath.signedByte(speedX[slot]) < 0 ? 1 : 0, x, y)) {
                x = entity.x();
            }
            if (speedY[slot] != 0
                    && collision.blocks(entity, RomVectorMath.signedByte(speedY[slot]) < 0 ? 2 : 3, x, y)) {
                y = entity.y();
            }
        }
        int countdown = transitionCountdown & 0xFF;
        if (countdown == 0) {
            countdown = ((randomByteSupplier.getAsInt() & 0x1F) + 0x20) & 0xFF;
            int direction = randomByteSupplier.getAsInt() & 0x03;
            speedX[slot] = BEETLE_X_SPEEDS[direction];
            speedY[slot] = BEETLE_Y_SPEEDS[direction];
        }
        RoomEntity moved = EntitySnapshots.withMotion(
                entity, x, y, renderedVariant, entity.entityFlipAttribute(), entity.z(), -1, false);
        return new BeetleUpdate(moved, countdown, backgroundApplied);
    }

    public record BeetleUpdate(RoomEntity entity, int transitionCountdown, boolean backgroundApplied) {}
}
