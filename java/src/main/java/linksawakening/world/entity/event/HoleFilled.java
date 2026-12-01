package linksawakening.world.entity.event;

/** A grid-aligned hole filler laid floor at the packed room-object location. */
public record HoleFilled(int location, boolean stopped) implements EntityRequest {}
