package linksawakening.entity;

/** Moving parts positioned by bank 07 before the next state update. */
public record MasterStalfosPose(
        int sword,
        int upper,
        int lower,
        int shieldX,
        int shieldY,
        int swordX,
        int swordY,
        int upperY,
        int direction,
        boolean slash,
        int z) {}
