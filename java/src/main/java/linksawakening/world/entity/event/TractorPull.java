package linksawakening.world.entity.event;

/** Temporary signed speeds from the tractor handler and the device position used for capture. */
public record TractorPull(int speedX, int speedY, int deviceX, int deviceY, int spinDirection)
        implements EntityRequest {}
