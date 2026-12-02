package linksawakening.world.entity.motion;

import linksawakening.world.entity.RoomEntity;

/** Fixed-point movement and private state for the bank $19 jumping fish. */
public final class JumpingCheepCheepMotion {
    private final Fish[] fish = new Fish[RoomEntity.SLOT_COUNT];

    public void initialize(int slot) {
        fish[slot] = new Fish();
    }

    public Fish fish(int slot) {
        return fish[slot];
    }

    public static final class Fish {
        public int state;
        public int surfaceY;
        public int turnCountdown;
        public int speedX;
        public int speedY;
        private int fractionX;
        private int fractionY;

        public int moveX(int x) {
            int next = fractionX + speedX;
            fractionX = next & 15;
            return (x + (next >> 4)) & 255;
        }

        public int moveY(int y) {
            int next = fractionY + speedY;
            fractionY = next & 15;
            return (y + (next >> 4)) & 255;
        }

        public void stomp() {
            state = 5;
            speedX = 0;
            speedY = 0;
        }
    }
}
