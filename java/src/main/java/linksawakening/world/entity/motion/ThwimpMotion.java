package linksawakening.world.entity.motion;

import linksawakening.world.entity.EntityRoomLoader;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.RoomEntityBackgroundCollision;

/**
 * Bank-$19 ThwimpEntityHandler ($19:56C5): wait above Link, drop with
 * accelerating speed until the floor stops it, then climb back to the saved
 * visual Y.
 */
public final class ThwimpMotion {
    public static final int ENTITY_TYPE = 0xD7;
    public static final int JINGLE_FALL_DOWN = 0x08;
    public static final int JINGLE_BUMP = 0x09;
    public static final int NO_JINGLE = -1;

    private static final int DIRECTION_DOWN = 3;
    private static final int MAX_FALL_SPEED = 0x70;
    private static final int FALL_ACCELERATION = 0x03;
    private static final int RISE_SPEED = 0xF8;

    private final int[] state = new int[EntityRoomLoader.MAX_ENTITIES];
    private final int[] speedX = new int[EntityRoomLoader.MAX_ENTITIES];
    private final int[] speedY = new int[EntityRoomLoader.MAX_ENTITIES];
    private final int[] speedYAccumulator = new int[EntityRoomLoader.MAX_ENTITIES];
    // ROM wEntitiesPrivateState1Table: the visual Y captured by state 0.
    private final int[] homeVisualY = new int[EntityRoomLoader.MAX_ENTITIES];
    // The handler renders before it writes the variant, so OAM shows the previous frame's byte.
    private final int[] variantByte = new int[EntityRoomLoader.MAX_ENTITIES];

    /** EntityInitNoop leaves the cleared slot tables in place. */
    public void initialize(int slot) {
        state[slot] = 0;
        speedX[slot] = 0;
        speedY[slot] = 0;
        speedYAccumulator[slot] = 0;
        homeVisualY[slot] = 0;
        variantByte[slot] = 0;
    }

    /** One interactive handler pass after the shared timer and damage steps. */
    public Update advance(
            RoomEntity entity, int transitionCountdown, int linkEntityX, RoomEntityBackgroundCollision collision) {
        int slot = entity.slot();
        int renderedVariant = variantByte[slot];
        int countdown = transitionCountdown & 0xFF;
        int y = entity.y();
        int jingle = NO_JINGLE;
        boolean backgroundApplied = false;
        variantByte[slot] = 0;
        switch (state[slot]) {
            case 0, 1 -> {
                if (state[slot] == 0) {
                    homeVisualY[slot] = (entity.y() - entity.z()) & 0xFF;
                    state[slot] = 1;
                }
                if (countdown == 0) {
                    int xDistance = (linkEntityX - entity.x()) & 0xFF;
                    if (((xDistance + 0x28) & 0xFF) < 0x50) {
                        variantByte[slot] = 1;
                        if (((xDistance + 0x18) & 0xFF) < 0x30) {
                            speedX[slot] = 0;
                            speedY[slot] = 0;
                            countdown = 0x08;
                            state[slot] = 2;
                        }
                    }
                }
            }
            case 2 -> {
                variantByte[slot] = 1;
                if (countdown == 1) jingle = JINGLE_FALL_DOWN;
                if (countdown == 0) {
                    int movedY = RomVectorMath.addSpeedToPosition(y, speedY[slot], speedYAccumulator, slot);
                    if (speedY[slot] < MAX_FALL_SPEED) speedY[slot] = (speedY[slot] + FALL_ACCELERATION) & 0xFF;
                    backgroundApplied = true;
                    // ApplyEntityInteractionWithBackground probes downward for a
                    // positive Y speed and restores hActiveEntityPosY on contact.
                    if (collision.blocks(entity, DIRECTION_DOWN, entity.x(), movedY)) {
                        jingle = JINGLE_BUMP;
                        countdown = 0x30;
                        state[slot] = 3;
                    } else {
                        y = movedY;
                    }
                }
            }
            case 3 -> {
                if (countdown == 0) {
                    if (((entity.y() - entity.z()) & 0xFF) == homeVisualY[slot]) {
                        state[slot] = 0;
                        countdown = 0x20;
                    } else {
                        speedY[slot] = RISE_SPEED;
                        y = RomVectorMath.addSpeedToPosition(y, speedY[slot], speedYAccumulator, slot);
                    }
                }
            }
            default -> throw new IllegalStateException("Invalid Thwimp state: " + state[slot]);
        }
        RoomEntity moved = EntitySnapshots.withMotion(
                entity, entity.x(), y, renderedVariant, entity.entityFlipAttribute(), entity.z(), -1, false);
        return new Update(moved, countdown, jingle, backgroundApplied);
    }

    public int state(int slot) {
        return state[slot];
    }

    public int speedY(int slot) {
        return speedY[slot];
    }

    public int homeVisualY(int slot) {
        return homeVisualY[slot];
    }

    public void clear(int slot) {
        initialize(slot);
    }

    /** {@code jingle} is {@link #NO_JINGLE} when the pass writes no hJingle value. */
    public record Update(RoomEntity entity, int transitionCountdown, int jingle, boolean backgroundApplied) {}
}
