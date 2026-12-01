package linksawakening.world.entity.motion;

import java.util.function.IntSupplier;
import linksawakening.world.entity.EntityRoomLoader;
import linksawakening.world.entity.RoomEntity;

/**
 * Bank-$07 FireballShooterEntityHandler ($07:711C). The invisible shooter uses
 * its sprite-variant byte as a 128-frame counter while Link is at least 32
 * pixels away on either axis.
 */
public final class FireballShooterMotion {
    public static final int ENTITY_TYPE = 0x9E;
    /** The handler loads $14 and compares it with $0A; the per-map table is never reached. */
    public static final int PROJECTILE_SPEED = 0x14;

    // ROM wEntitiesSpriteVariantTable, which this handler never renders.
    private final int[] counter = new int[EntityRoomLoader.MAX_ENTITIES];

    /** EntityInitFireballShooter: GetRandomByte into the sprite-variant byte. */
    public void initialize(int slot, IntSupplier randomByteSupplier) {
        counter[slot] = randomByteSupplier.getAsInt() & 0xFF;
    }

    /** Returns true on the frame the ROM proceeds to its spawn-eligibility scan. */
    public boolean advance(RoomEntity entity, int linkEntityX, int linkEntityY) {
        int slot = entity.slot();
        if (RomVectorMath.withinWindow((linkEntityX - entity.x()) & 0xFF, 0x20)
                && RomVectorMath.withinWindow((linkEntityY - entity.y()) & 0xFF, 0x20)) {
            return false;
        }
        counter[slot] = (counter[slot] + 1) & 0xFF;
        return (counter[slot] & 0x7F) == 0;
    }

    public int counter(int slot) {
        return counter[slot];
    }

    public void clear(int slot) {
        counter[slot] = 0;
    }
}
