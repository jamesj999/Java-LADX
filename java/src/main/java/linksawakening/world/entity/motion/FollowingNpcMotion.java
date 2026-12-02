package linksawakening.world.entity.motion;

import linksawakening.world.entity.EntityRoomLoader;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.FollowingNpcState;
import linksawakening.world.entity.LinkPositionHistory;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.RoomEntityBackgroundCollision;

/**
 * The ordinary overworld follow movement shared by the bank-$19 Ghost and
 * Rooster handlers. It ports their frame gates, direction display selection,
 * vector approximation, fixed-point position accumulator, and the Ghost's
 * eight-frame Z bob without introducing a general entity CPU.
 */
public final class FollowingNpcMotion {
    private FollowingNpcState followingNpcState = FollowingNpcState.none();

    public FollowingNpcState readFollowingNpcState() {
        return followingNpcState;
    }

    public FollowingNpcState writeFollowingNpcState(FollowingNpcState value) {
        followingNpcState = value;
        return followingNpcState;
    }

    private LinkPositionHistory followingLinkPositionHistory = new LinkPositionHistory();

    public LinkPositionHistory readFollowingLinkPositionHistory() {
        return followingLinkPositionHistory;
    }

    public LinkPositionHistory writeFollowingLinkPositionHistory(
            /* Optional room geometry/history; null preserves the path without that room input. */ LinkPositionHistory
                    value) {
        followingLinkPositionHistory = value;
        return followingLinkPositionHistory;
    }

    private static final int ENTITY_GHOST = 0xD4;
    private static final int ENTITY_ROOSTER = 0xD5;
    private static final int ENTITY_MARIN_AT_THE_SHORE = 0xC1;

    // Data_018_59E4 in 18_marin_as_follower.asm. The table maps the ROM's
    // four direction values to the first variant in each directional pair.
    private static final int[] MARIN_DIRECTION_VARIANTS = {6, 4, 2, 0};

    private static final int[] GHOST_Z = {0x0C, 0x0D, 0x0E, 0x0F, 0x0F, 0x0E, 0x0D, 0x0C};

    private final int[] speedX = new int[EntityRoomLoader.MAX_ENTITIES];
    private final int[] speedY = new int[EntityRoomLoader.MAX_ENTITIES];
    private final int[] speedXAccumulator = new int[EntityRoomLoader.MAX_ENTITIES];
    private final int[] speedYAccumulator = new int[EntityRoomLoader.MAX_ENTITIES];
    private final boolean[] roosterReleased = new boolean[EntityRoomLoader.MAX_ENTITIES];
    private final int[] roosterSpeedZ = new int[EntityRoomLoader.MAX_ENTITIES];
    private final int[] roosterZAccumulator = new int[EntityRoomLoader.MAX_ENTITIES];

    private final int[] marinInertia = new int[EntityRoomLoader.MAX_ENTITIES];
    // ROM wEntitiesPrivateState1Table: handler-dependent register; a narrower meaning has not been established.
    private final int[] marinPrivateState1 = new int[EntityRoomLoader.MAX_ENTITIES];
    private final int[] marinDisplayDirection = new int[EntityRoomLoader.MAX_ENTITIES];
    private final int[] marinLastLinkX = new int[EntityRoomLoader.MAX_ENTITIES];
    private final int[] marinLastLinkY = new int[EntityRoomLoader.MAX_ENTITIES];
    private final boolean[] marinLinkInitialized = new boolean[EntityRoomLoader.MAX_ENTITIES];
    private final LinkPositionHistory fallbackHistory = new LinkPositionHistory();

    public void initialize(int slot, int type) {
        clear(slot);
    }

    public RoomEntity advance(
            RoomEntity entity,
            int frameCounter,
            int linkEntityX,
            int linkEntityY,
            RoomEntityBackgroundCollision backgroundCollision) {
        backgroundCollision = RoomEntityBackgroundCollision.orOpen(backgroundCollision);
        return advance(new FollowingNpcFrame(
                entity, frameCounter, linkEntityX, linkEntityY, 0, 0, 0, null, backgroundCollision));
    }

    public RoomEntity advance(FollowingNpcFrame inputs) {
        RoomEntity entity = inputs.entity();
        int frameCounter = inputs.frameCounter();
        int linkEntityX = inputs.linkEntityX();
        int linkEntityY = inputs.linkEntityY();
        int linkEntityZ = inputs.linkEntityZ();
        int linkDirection = inputs.linkDirection();
        int entityYOffset = inputs.entityYOffset();
        LinkPositionHistory linkPositionHistory = inputs.linkPositionHistory();
        RoomEntityBackgroundCollision backgroundCollision = inputs.backgroundCollision();
        return switch (entity.type()) {
            case ENTITY_GHOST -> advanceGhost(entity, frameCounter, linkEntityX, linkEntityY, backgroundCollision);
            case ENTITY_ROOSTER -> advanceRooster(entity, frameCounter, linkEntityX, linkEntityY, backgroundCollision);
            case ENTITY_MARIN_AT_THE_SHORE -> advanceMarin(
                    entity,
                    frameCounter,
                    linkEntityX,
                    linkEntityY,
                    linkEntityZ,
                    linkDirection,
                    entityYOffset,
                    linkPositionHistory == null ? fallbackHistory : linkPositionHistory);
            default -> entity;
        };
    }

    public void releaseRooster(int slot, int direction, boolean sideView) {
        // The rooster uses the non-bomb rows of Data_014_5313/5323/5333.
        speedX[slot] = switch (direction) {
            case 0 -> 0x30;
            case 1 -> 0xD0;
            default -> 0;
        };
        speedY[slot] = switch (direction) {
            case 2 -> 0xD0;
            case 3 -> sideView ? 0 : 0x30;
            default -> sideView ? 0xF4 : 0;
        };
        speedXAccumulator[slot] = 0;
        speedYAccumulator[slot] = 0;
        roosterSpeedZ[slot] = sideView ? 0 : 4;
        roosterZAccumulator[slot] = 0;
        roosterReleased[slot] = true;
    }

    public boolean roosterReleaseInFlight(int slot) {
        return roosterReleased[slot];
    }

    public void clear(int slot) {
        roosterReleased[slot] = false;
        speedX[slot] = 0;
        speedY[slot] = 0;
        speedXAccumulator[slot] = 0;
        speedYAccumulator[slot] = 0;
        marinInertia[slot] = 0;
        marinPrivateState1[slot] = 0;
        marinDisplayDirection[slot] = 0;
        marinLastLinkX[slot] = 0;
        marinLastLinkY[slot] = 0;
        marinLinkInitialized[slot] = false;
    }

    private RoomEntity advanceGhost(
            RoomEntity entity,
            int frameCounter,
            int linkEntityX,
            int linkEntityY,
            RoomEntityBackgroundCollision backgroundCollision) {
        // GhostEntityHandler writes the current bob height before aiming ($19:5E56).
        int z = GHOST_Z[(frameCounter >>> 3) & 0x07];
        int variant = ghostVariant(entity.x(), entity.y(), linkEntityX, linkEntityY, frameCounter);
        boolean outsideFollowWindow = !withinGhostWindow(entity.x(), entity.y(), linkEntityX, linkEntityY);
        int x = entity.x();
        int y = entity.y();
        if (outsideFollowWindow) {
            if ((frameCounter & 0x03) == 0) {
                // The handler temporarily adds $0C only for its proximity
                // check, restores hLinkPositionY, then aims at the original
                // Link coordinate.
                Vector vector = vectorTowardsLink(x, y, z, linkEntityX, linkEntityY, 0x08);
                speedX[entity.slot()] = vector.x() & 0xFF;
                speedY[entity.slot()] = vector.y() & 0xFF;
            }
            int[] position = move(entity, x, y, backgroundCollision);
            x = position[0];
            y = position[1];
        }
        return withPositionAndVariant(entity, x, y, z, variant);
    }

    private RoomEntity advanceRooster(
            RoomEntity entity,
            int frameCounter,
            int linkEntityX,
            int linkEntityY,
            RoomEntityBackgroundCollision backgroundCollision) {
        int slot = entity.slot();
        if (roosterReleased[slot]) {
            // $19:5A0D applies Z first, and $19:5A85 damps planar motion until landing.
            int z = addSpeedToPosition(entity.z(), roosterSpeedZ[slot], roosterZAccumulator, slot);
            roosterSpeedZ[slot] = (roosterSpeedZ[slot] - 1) & 0xFF;
            if ((z & 0x80) == 0) {
                speedX[slot] = dampRoosterSpeed(speedX[slot]);
                speedY[slot] = dampRoosterSpeed(speedY[slot]);
                int[] position = move(entity, entity.x(), entity.y(), backgroundCollision);
                return withPositionAndVariant(entity, position[0], position[1], z, entity.spriteVariant());
            }
            roosterReleased[slot] = false;
        }
        int direction = directionToLink(entity.x(), entity.y(), linkEntityX, linkEntityY);
        int variant = direction * 2 + ((frameCounter >>> 3) & 0x01);
        boolean outsideFollowWindow = !withinRoosterWindow(entity.x(), entity.y(), linkEntityX, linkEntityY);
        int x = entity.x();
        int y = entity.y();
        if (outsideFollowWindow) {
            if ((frameCounter & 0x07) == 0) {
                // The rooster temporarily clears its Z for this call ($19:5A77).
                Vector vector = vectorTowardsLink(x, y, 0, linkEntityX, linkEntityY, 0x0C);
                speedX[entity.slot()] = vector.x() & 0xFF;
                speedY[entity.slot()] = vector.y() & 0xFF;
            }
            int[] position = move(entity, x, y, backgroundCollision);
            x = position[0];
            y = position[1];
        }
        return withPositionAndVariant(entity, x, y, 0, variant);
    }

    /**
     * Ports the ordinary {@code label_018_5C6A} branch. The game records the
     * current Link position into one history ring entry, then displays Marin
     * from the following position and Z entries. Position-history and Z-history
     * use separate indices in the original WRAM tables.
     */
    private RoomEntity advanceMarin(
            RoomEntity entity,
            int frameCounter,
            int linkEntityX,
            int linkEntityY,
            int linkEntityZ,
            int linkDirection,
            int entityYOffset,
            /* Optional room geometry/history; null preserves the path without that room input. */ LinkPositionHistory
                    history) {
        int slot = entity.slot();
        int currentPositionIndex = marinInertia[slot] & 0x0F;
        int currentZIndex = marinPrivateState1[slot] & 0x0F;
        int adjustedLinkY = (linkEntityY + entityYOffset) & 0xFF;
        int previousDirection = history.directionAt(currentPositionIndex) & 0x03;

        history.writePositionAndDirection(currentPositionIndex, linkEntityX, adjustedLinkY, linkDirection);
        history.writeZ(currentZIndex, linkEntityZ);

        if (!marinLinkInitialized[slot]) {
            marinDisplayDirection[slot] = previousDirection;
            marinLastLinkX[slot] = linkEntityX & 0xFF;
            marinLastLinkY[slot] = adjustedLinkY;
            marinLinkInitialized[slot] = true;
        }

        int displayDirection = marinDisplayDirection[slot] & 0x03;
        int variant = MARIN_DIRECTION_VARIANTS[displayDirection] + ((frameCounter >>> 3) & 0x01);
        int nextPositionIndex = (currentPositionIndex + 1) & 0x0F;
        int nextZIndex = (currentZIndex + 1) & 0x0F;
        int x = history.xAt(nextPositionIndex);
        int y = history.yAt(nextPositionIndex);
        int z = history.zAt(nextZIndex);
        marinDisplayDirection[slot] = history.directionAt(nextPositionIndex) & 0x03;

        // The source increments wEntitiesInertia only while Link has speed.
        // RoomSession calls this handler after Link movement, so a changed ROM
        // coordinate is the host-side equivalent for this history cadence.
        if (marinLastLinkX[slot] != (linkEntityX & 0xFF) || marinLastLinkY[slot] != adjustedLinkY) {
            marinInertia[slot] = (currentPositionIndex + 1) & 0x0F;
        }
        marinPrivateState1[slot] = nextZIndex;
        marinLastLinkX[slot] = linkEntityX & 0xFF;
        marinLastLinkY[slot] = adjustedLinkY;
        return withPositionAndVariant(entity, x, y, z, variant);
    }

    private static int dampRoosterSpeed(int speed) {
        return (speed + ((speed & 0x80) != 0 ? 1 : -1)) & 0xFF;
    }

    private int[] move(RoomEntity entity, int x, int y, RoomEntityBackgroundCollision backgroundCollision) {
        int slot = entity.slot();
        int nextX = addSpeedToPosition(x, speedX[slot], speedXAccumulator, slot);
        if (nextX != x) {
            int direction = signedByte(speedX[slot]) < 0 ? 1 : 0;
            if (backgroundCollision.blocks(entity, direction, nextX, y)) {
                nextX = x;
                speedX[slot] = 0;
            }
        }
        int nextY = addSpeedToPosition(y, speedY[slot], speedYAccumulator, slot);
        if (nextY != y) {
            int direction = signedByte(speedY[slot]) < 0 ? 2 : 3;
            if (backgroundCollision.blocks(entity, direction, nextX, nextY)) {
                nextY = y;
                speedY[slot] = 0;
            }
        }
        return new int[] {nextX, nextY};
    }

    private static boolean withinGhostWindow(int entityX, int entityY, int linkX, int linkY) {
        int dx = signedByte((linkX - entityX) & 0xFF);
        int dy = signedByte((linkY + 0x0C - entityY) & 0xFF);
        return inSignedWindow(dx, 0x18) && inSignedWindow(dy, 0x18);
    }

    private static boolean withinRoosterWindow(int entityX, int entityY, int linkX, int linkY) {
        int dx = signedByte((linkX - entityX) & 0xFF);
        int dy = signedByte((linkY - entityY) & 0xFF);
        return inSignedWindow(dx, 0x12) && inSignedWindow(dy, 0x12);
    }

    private static boolean inSignedWindow(int distance, int halfOpen) {
        return distance >= -halfOpen && distance < halfOpen;
    }

    private static int ghostVariant(int entityX, int entityY, int linkX, int linkY, int frameCounter) {
        int distanceX = signedByte((linkX - entityX) & 0xFF);
        int distanceY = signedByte((linkY - entityY) & 0xFF);
        int base;
        if (Math.abs(distanceY) >= Math.abs(distanceX) && distanceY < 0) {
            base = 4;
        } else {
            base = distanceX < 0 ? 2 : 0;
        }
        return base + ((frameCounter >>> 4) & 0x01);
    }

    private static int directionToLink(int entityX, int entityY, int linkX, int linkY) {
        int distanceX = signedByte((linkX - entityX) & 0xFF);
        int distanceY = signedByte((linkY - entityY) & 0xFF);
        if (Math.abs(distanceY) >= Math.abs(distanceX)) {
            return distanceY < 0 ? 2 : 3;
        }
        return distanceX < 0 ? 1 : 0;
    }

    private static Vector vectorTowardsLink(int entityX, int entityY, int entityZ, int linkX, int linkY, int length) {
        int distanceX = signedByte((linkX - entityX) & 0xFF);
        int distanceY = signedByte((linkY - entityY + entityZ) & 0xFF);
        int absoluteX = Math.abs(distanceX);
        int absoluteY = Math.abs(distanceY);
        int result = divideComponent(Math.min(absoluteX, absoluteY), Math.max(absoluteX, absoluteY), length);
        int x = absoluteX >= absoluteY ? length : result;
        int y = absoluteY > absoluteX ? length : result;
        if (distanceX < 0) {
            x = -x;
        }
        if (distanceY < 0) {
            y = -y;
        }
        return new Vector(x, y);
    }

    private static int divideComponent(int smaller, int larger, int length) {
        int result = 0;
        int remainder = 0;
        // GetVectorTowardsLink's divide loop runs exactly `length` iterations,
        // using the smaller distance as its remainder increment.
        for (int count = 0; count < length; count++) {
            int sum = remainder + smaller;
            if (sum >= larger) {
                sum -= larger;
                result++;
            }
            remainder = sum;
        }
        return result;
    }

    private static int addSpeedToPosition(int position, int speed, int[] accumulator, int slot) {
        speed &= 0xFF;
        if (speed == 0) {
            return position & 0xFF;
        }
        int fractionalSum = accumulator[slot] + ((speed << 4) & 0xF0);
        accumulator[slot] = fractionalSum & 0xFF;
        int signedSpeed = signedByte(speed);
        int delta = signedSpeed >> 4;
        if (fractionalSum > 0xFF) {
            delta++;
        }
        return (position + delta) & 0xFF;
    }

    private static int signedByte(int value) {
        value &= 0xFF;
        return value < 0x80 ? value : value - 0x100;
    }

    private static RoomEntity withPositionAndVariant(RoomEntity entity, int x, int y, int z, int variant) {
        return EntitySnapshots.withMotion(entity, x, y, variant, entity.entityFlipAttribute(), z, -1, false);
    }

    private record Vector(int x, int y) {}

    public record FollowingNpcFrame(
            RoomEntity entity,
            int frameCounter,
            int linkEntityX,
            int linkEntityY,
            int linkEntityZ,
            int linkDirection,
            int entityYOffset,
            // Optional room geometry/history; null preserves the path without that room input.
            LinkPositionHistory linkPositionHistory,
            RoomEntityBackgroundCollision backgroundCollision) {
        public FollowingNpcFrame {
            backgroundCollision = RoomEntityBackgroundCollision.orOpen(backgroundCollision);
        }
    }
}
