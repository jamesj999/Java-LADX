package linksawakening.world.entity.motion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.RoomEntity;
import org.junit.jupiter.api.Test;

final class FireballShooterMotionTest {
    private static RoomEntity shooter() {
        return new RoomEntity(
                3,
                0,
                FireballShooterMotion.ENTITY_TYPE,
                0x40,
                0x40,
                EntityStatus.ACTIVE,
                EntitySpriteDefinition.unsupported(FireballShooterMotion.ENTITY_TYPE),
                -1,
                0,
                0,
                0,
                -1,
                false);
    }

    @Test
    void counterFiresOnEvery128thStepOutsideTheWindow() {
        FireballShooterMotion motion = new FireballShooterMotion();
        motion.initialize(3, () -> 0x7E);
        RoomEntity entity = shooter();
        assertFalse(motion.advance(entity, 0x40, 0x80));
        assertTrue(motion.advance(entity, 0x40, 0x80));
        assertEquals(0x80, motion.counter(3));
        for (int i = 0; i < 0x7F; i++) assertFalse(motion.advance(entity, 0x40, 0x80));
        assertTrue(motion.advance(entity, 0x40, 0x80));
    }

    @Test
    void linkInsideBothAxisWindowsFreezesTheCounter() {
        FireballShooterMotion motion = new FireballShooterMotion();
        motion.initialize(3, () -> 0x7F);
        RoomEntity entity = shooter();
        // $20 + distance must reach $40 on one axis; -$20..+$1F is inside.
        assertFalse(motion.advance(entity, 0x40 + 0x1F, 0x40 - 0x20));
        assertEquals(0x7F, motion.counter(3));
        assertTrue(motion.advance(entity, 0x40 + 0x20, 0x40));
    }

    @Test
    void romVectorTowardsLinkMatchesTheDivisionLoop() {
        int vector = RomVectorMath.vectorTowardsLink(0x40, 0x40, 0, 0x40, 0x80, 0x14);
        assertEquals(0x00, RomVectorMath.vectorX(vector));
        assertEquals(0x14, RomVectorMath.vectorY(vector));
        vector = RomVectorMath.vectorTowardsLink(0x40, 0x40, 0, 0x00, 0x00, 0x14);
        assertEquals(0xEC, RomVectorMath.vectorX(vector));
        assertEquals(0xEC, RomVectorMath.vectorY(vector));
    }
}
