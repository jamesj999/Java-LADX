package linksawakening.world.entity.event;

import linksawakening.rom.RomAddress;

/** Object and column-ordered draw data written when a Facade tile or pot lifts. */
public record FacadeFloor(int location, int object, RomAddress tileColumns) implements EntityRequest {}
