package linksawakening.world.entity.motion;

import linksawakening.world.entity.RoomEntity;

public final class ThwompMotion {
    public enum Phase {
        WAITING,
        FALLING,
        RETURNING
    }

    public static final class Slot {
        public Phase phase = Phase.WAITING;
        public int homeY;
        public int speed;
        private int fraction;

        public int step() {
            int next = fraction + speed;
            fraction = next & 15;
            return next >> 4;
        }
    }

    private final Slot[] slots = new Slot[RoomEntity.SLOT_COUNT];

    public Slot slot(int index) {
        if (slots[index] == null) slots[index] = new Slot();
        return slots[index];
    }

    public void clear(int index) {
        slots[index] = null;
    }
}
