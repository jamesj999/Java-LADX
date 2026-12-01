package linksawakening.world.room;

public record ButtonInputs(
        boolean aHeld,
        boolean bHeld,
        boolean joypadHeld,
        int pressedMask,
        boolean braceletHeld,
        boolean bombHeld,
        boolean braceletPressed) {}
