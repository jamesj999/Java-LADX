package linksawakening.world.entity.event;

/** A counterweight crossed a metatile boundary and extended or retracted its chain. */
public record WeightChainCell(int location, boolean extended) implements EntityRequest {}
