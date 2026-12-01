package linksawakening.world.entity;

/**
 * The persistent follower flags consumed by CreateFollowingNpcEntity in
 * bank $01. Values are kept in the same byte-shaped form as the WRAM flags so
 * event code can eventually bind this value object directly to save state.
 */
public record FollowingNpcState(
        boolean roosterFollowing,
        int ghostFollowingState,
        boolean marinFollowing,
        boolean bowWowFollowing,
        int instrument4Flags,
        int powerBraceletLevel,
        boolean db10,
        boolean ghostSeeksGrave) {
    public FollowingNpcState(
            boolean roosterFollowing,
            int ghostFollowingState,
            boolean marinFollowing,
            boolean bowWowFollowing,
            int instrument4Flags,
            int powerBraceletLevel,
            boolean db10) {
        this(
                roosterFollowing,
                ghostFollowingState,
                marinFollowing,
                bowWowFollowing,
                instrument4Flags,
                powerBraceletLevel,
                db10,
                false);
    }

    public FollowingNpcState withGhostQuest(int following, boolean seeksGrave) {
        return new FollowingNpcState(
                roosterFollowing,
                following,
                marinFollowing,
                bowWowFollowing,
                instrument4Flags,
                powerBraceletLevel,
                db10,
                seeksGrave);
    }

    public FollowingNpcState afterFourthInstrument(int instrument, int bracelet) {
        return new FollowingNpcState(
                roosterFollowing, 2, marinFollowing, bowWowFollowing, instrument, bracelet, db10, false);
    }

    public FollowingNpcState {
        if (ghostFollowingState < 0 || ghostFollowingState > 2) {
            throw new IllegalArgumentException("Ghost following state must be 0, 1, or 2");
        }
        if ((instrument4Flags & ~0xFF) != 0) {
            throw new IllegalArgumentException("Instrument flags must be an unsigned byte");
        }
        if (powerBraceletLevel < 0 || powerBraceletLevel > 0xFF) {
            throw new IllegalArgumentException("Power Bracelet level must be an unsigned byte");
        }
    }

    public static FollowingNpcState none() {
        return new FollowingNpcState(false, 0, false, false, 0, 0, false);
    }

    public FollowingNpcState withMarinFollowing(boolean following) {
        return new FollowingNpcState(
                roosterFollowing,
                ghostFollowingState,
                following,
                bowWowFollowing,
                instrument4Flags,
                powerBraceletLevel,
                db10,
                ghostSeeksGrave);
    }

    public FollowingNpcState withBowWowFollowing(boolean following) {
        return new FollowingNpcState(
                roosterFollowing,
                ghostFollowingState,
                marinFollowing,
                following,
                instrument4Flags,
                powerBraceletLevel,
                db10,
                ghostSeeksGrave);
    }

    public FollowingNpcState withRoosterFollowing(boolean following) {
        return new FollowingNpcState(
                following,
                ghostFollowingState,
                marinFollowing,
                bowWowFollowing,
                instrument4Flags,
                powerBraceletLevel,
                db10,
                ghostSeeksGrave);
    }

    public FollowingNpcState withGhostFollowingState(int state) {
        return new FollowingNpcState(
                roosterFollowing,
                state,
                marinFollowing,
                bowWowFollowing,
                instrument4Flags,
                powerBraceletLevel,
                db10,
                ghostSeeksGrave);
    }
}
