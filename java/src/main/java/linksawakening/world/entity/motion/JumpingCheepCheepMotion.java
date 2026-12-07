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
        private static final int STOMPED = 5;

        private int state;
        private int surfaceY;
        private int turnCountdown;
        private int speedX;
        private int speedY;
        private int fractionX;
        private int fractionY;

        public int state() {
            return state;
        }

        public void setState(int state) {
            this.state = state;
        }

        public int surfaceY() {
            return surfaceY;
        }

        public void setSurfaceY(int surfaceY) {
            this.surfaceY = surfaceY;
        }

        public void tickTurnCountdown() {
            if (turnCountdown > 0) turnCountdown--;
        }

        public boolean readyToTurn() {
            return turnCountdown == 0;
        }

        public void turn(int countdown) {
            turnCountdown = countdown;
            speedX = -speedX;
        }

        public boolean movesLeft() {
            return speedX < 0;
        }

        public void setSpeedX(int speedX) {
            this.speedX = speedX;
        }

        public void setSpeedY(int speedY) {
            this.speedY = speedY;
        }

        public int applyJumpGravity() {
            return ++speedY;
        }

        public void updateStompFall(boolean airborne) {
            speedY = airborne ? (byte) (speedY + 1) : 6;
        }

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

        public boolean isStomped() {
            return state == STOMPED;
        }

        public void stomp() {
            state = STOMPED;
            speedX = 0;
            speedY = 0;
        }
    }
}
