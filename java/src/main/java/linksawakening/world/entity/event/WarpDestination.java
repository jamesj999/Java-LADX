package linksawakening.world.entity.event;

/** ROM dungeon warp destination. */
public record WarpDestination(int category, int mapId, int roomId, int x, int y, int tileLocation) {
    public WarpDestination(int mapId, int roomId, int x, int y) {
        this(1, mapId, roomId, x, y, 0x34);
    }
}
