package linksawakening.world.entity.motion;

import static org.junit.jupiter.api.Assertions.assertEquals;

import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.RoomEntityBackgroundCollision;
import org.junit.jupiter.api.Test;

final class ThwimpMotionTest {
    private static RoomEntity thwimp(int y) {
        return new RoomEntity(
                2,
                0,
                ThwimpMotion.ENTITY_TYPE,
                0x40,
                y,
                EntityStatus.ACTIVE,
                EntitySpriteDefinition.unsupported(ThwimpMotion.ENTITY_TYPE),
                0,
                0,
                0,
                0,
                -1,
                false);
    }

    @Test
    void triggerWindowsUseUnsignedXDistance() {
        ThwimpMotion motion = new ThwimpMotion();
        motion.initialize(2);
        // Within $28 only: shows the falling pose next frame but stays armed.
        ThwimpMotion.Update update = motion.advance(thwimp(0x30), 0, 0x40 + 0x20, RoomEntityBackgroundCollision.OPEN);
        assertEquals(1, motion.state(2));
        assertEquals(0, update.entity().spriteVariant());
        update = motion.advance(update.entity(), 0, 0x40 - 0x18, RoomEntityBackgroundCollision.OPEN);
        assertEquals(1, update.entity().spriteVariant(), "The handler renders the previous frame's variant");
        assertEquals(2, motion.state(2));
        assertEquals(0x08, update.transitionCountdown());
    }

    @Test
    void fallAcceleratesByThreeAndLandsOnCollision() {
        ThwimpMotion motion = new ThwimpMotion();
        motion.initialize(2);
        RoomEntity entity = thwimp(0x30);
        motion.advance(entity, 0, 0x40, RoomEntityBackgroundCollision.OPEN);
        ThwimpMotion.Update update = motion.advance(entity, 1, 0x40, RoomEntityBackgroundCollision.OPEN);
        assertEquals(ThwimpMotion.JINGLE_FALL_DOWN, update.jingle());
        for (int i = 0; i < 6; i++) {
            update = motion.advance(update.entity(), 0, 0x40, RoomEntityBackgroundCollision.OPEN);
        }
        assertEquals(0x12, motion.speedY(2));
        int beforeLanding = update.entity().y();
        update = motion.advance(update.entity(), 0, 0x40, (e, direction, x, y) -> direction == 3);
        assertEquals(beforeLanding, update.entity().y(), "The ROM restores hActiveEntityPosY");
        assertEquals(ThwimpMotion.JINGLE_BUMP, update.jingle());
        assertEquals(0x30, update.transitionCountdown());
        assertEquals(3, motion.state(2));
    }
}
