package linksawakening.world.entity.motion;

/**
 * Shared byte arithmetic from the bank-$00/$03 movement helpers used by the
 * dungeon trap and enemy ports. Results are unsigned bytes.
 */
public final class RomVectorMath {
    private RomVectorMath() {}

    /**
     * ApplyVectorTowardsLink: writes a speed pair of the given length aimed at
     * Link, using the ROM's repeated-subtraction division. The Y distance uses
     * the entity's visual position (Y minus Z).
     *
     * @return {@code speedX | speedY << 8}
     */
    public static int vectorTowardsLink(int entityX, int entityY, int entityZ, int linkX, int linkY, int length) {
        int distanceY = signedByte(linkY - entityY + entityZ);
        int distanceX = signedByte(linkX - entityX);
        int absoluteY = Math.abs(distanceY);
        int absoluteX = Math.abs(distanceX);
        boolean swapped = absoluteX < absoluteY;
        int smaller = Math.min(absoluteX, absoluteY);
        int larger = Math.max(absoluteX, absoluteY);
        int result = 0;
        int remainder = 0;
        for (int count = 0; count < length; count++) {
            int sum = remainder + smaller;
            if (sum > 0xFF || sum >= larger) {
                sum -= larger;
                result++;
            }
            remainder = sum & 0xFF;
        }
        int x = swapped ? result : length;
        int y = swapped ? length : result;
        if (distanceX < 0) x = -x;
        if (distanceY < 0) y = -y;
        return (x & 0xFF) | ((y & 0xFF) << 8);
    }

    public static int vectorX(int packed) {
        return packed & 0xFF;
    }

    public static int vectorY(int packed) {
        return (packed >>> 8) & 0xFF;
    }

    /** UpdateEntityPosWithSpeed for one axis: 4.4 fixed-point speed with a byte accumulator. */
    public static int addSpeedToPosition(int position, int speed, int[] accumulator, int slot) {
        speed &= 0xFF;
        if (speed == 0) return position & 0xFF;
        int fractionalSum = accumulator[slot] + ((speed << 4) & 0xF0);
        accumulator[slot] = fractionalSum & 0xFF;
        int delta = signedByte(speed) >> 4;
        if (fractionalSum > 0xFF) delta++;
        return (position + delta) & 0xFF;
    }

    public static int signedByte(int value) {
        value &= 0xFF;
        return value < 0x80 ? value : value - 0x100;
    }

    /** Unsigned byte comparison {@code (value + radius) < 2 * radius} used by the ROM window tests. */
    public static boolean withinWindow(int distance, int radius) {
        return ((distance + radius) & 0xFF) < ((radius * 2) & 0x1FF);
    }
}
