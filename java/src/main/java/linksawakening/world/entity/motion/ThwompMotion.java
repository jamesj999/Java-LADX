package linksawakening.world.entity.motion;

import linksawakening.world.entity.RoomEntity;

public final class ThwompMotion {
    public enum Phase {
        WAITING,
        FALLING,
        RETURNING
    }

    public static final class Slot {
        private Phase phase = Phase.WAITING;
        private int homeY;
        private int speed;
        private int fraction;

        public Phase phase() {
            return phase;
        }

        public void startFall(int y) {
            homeY = y;
            speed = 0;
            phase = Phase.FALLING;
        }

        public int fall() {
            int delta = step();
            if (speed < 0x70) speed += 3;
            return delta;
        }

        public void land() {
            phase = Phase.RETURNING;
        }

        public boolean atHome(int y) {
            return y == homeY;
        }

        public void finishReturn() {
            phase = Phase.WAITING;
        }

        public int rise() {
            speed = -8;
            return step();
        }

        private int step() {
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
