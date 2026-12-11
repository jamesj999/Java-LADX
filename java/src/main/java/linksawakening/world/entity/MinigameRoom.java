package linksawakening.world.entity;

import linksawakening.state.PlayerState;
import linksawakening.world.transition.Warp;

/** The room's minigame actor and the session state shared by the raft shop and course. */
public record MinigameRoom(PlayerState player, RaftRide raft, Kind kind, Warp pondWarp) {
    public static final int POND_MAP = 0x0F;
    public static final int POND_ROOM = 0xB1;
    public static final int RAFT = 0x6A;

    public static boolean isPond(int category, int map, int room) {
        return category == Warp.CATEGORY_SIDESCROLL && map == POND_MAP && room == POND_ROOM;
    }

    public enum Kind {
        FISHERMAN,
        POND,
        RAFT_SHOP,
        RAPIDS
    }

    public static final class RaftRide {
        private int ready;
        private boolean nearby;
        private boolean mounted;

        int ready() {
            return ready;
        }

        void setReady(int value) {
            ready = value;
        }

        void updateMotion(boolean riding, boolean inMountRange) {
            mounted = riding;
            nearby = inMountRange;
        }

        public boolean mounted() {
            return mounted;
        }

        public boolean nearby() {
            return nearby;
        }

        public void leaveCourse() {
            mounted = false;
            nearby = false;
        }

        public void reset() {
            leaveCourse();
            ready = 0;
        }
    }
}
