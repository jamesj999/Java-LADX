package linksawakening.world.entity.event;

/** Replace a room object and redraw its metatile for the current visit. */
public record RoomObjectChange(int location, int objectId) implements EntityRequest {}
