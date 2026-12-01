package linksawakening.world.entity.motion;

import linksawakening.world.entity.RoomEntity;

/** Private state bytes and rotation sequence shared by the three rotoswitch types. */
public final class RotoswitchMotion {
    public static final int IDLE = 0;
    public static final int WAITING = 1;
    public static final int TURNING = 2;
    public static final int SOLVED = 0x80;

    private final int[] states = new int[RoomEntity.SLOT_COUNT];

    public int state(int slot) {
        return states[slot];
    }

    public void setState(int slot, int state) {
        states[slot] = state & 0xFF;
    }

    public static boolean turnsWith(RoomEntity hit, RoomEntity neighbor, int room) {
        int dx = Math.abs((byte) (hit.x() - neighbor.x()));
        int dy = Math.abs((byte) (hit.y() - neighbor.y()));
        return room == 0x0A ? (dx == 0 && dy == 0x20) || (dy == 0 && dx == 0x20) : dx == 0 || dy == 0;
    }

    public static int nextVariant(int variant, int room) {
        int next = variant + 1;
        if (room != 0x08 && next == 2) return 6;
        return next == 12 ? 0 : next;
    }
}
