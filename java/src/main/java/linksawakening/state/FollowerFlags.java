package linksawakening.state;

/** Companion flags stored in a player save slot. */
public record FollowerFlags(
        boolean roosterFollowing,
        int ghostFollowingState,
        boolean marinFollowing,
        boolean db10,
        boolean ghostSeeksGrave) {
    public FollowerFlags(boolean roosterFollowing, int ghostFollowingState, boolean marinFollowing, boolean db10) {
        this(roosterFollowing, ghostFollowingState, marinFollowing, db10, false);
    }
}
