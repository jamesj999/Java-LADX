package linksawakening.world.room;

interface DungeonOpening {
    int tick(RoomContents contents, RoomDoorInteractions.Dependencies dependencies, int frameCounter);
}
