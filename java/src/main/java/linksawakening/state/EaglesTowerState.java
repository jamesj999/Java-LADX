package linksawakening.state;

/** WRAM $DB6F-$DB72 in save-block order. */
public record EaglesTowerState(int room, int x, int y, int pillars) {
    public static final EaglesTowerState INITIAL = new EaglesTowerState(0x16, 0x50, 0x27, 0);

    public EaglesTowerState {
        if (((room | x | y | pillars) & ~255) != 0) throw new IllegalArgumentException("Expected tower state bytes");
    }

    public EaglesTowerState withBall(int room, int x, int y) {
        return new EaglesTowerState(room, x, y, pillars);
    }

    public EaglesTowerState resetBall() {
        return withBall(INITIAL.room, INITIAL.x, INITIAL.y);
    }
}
