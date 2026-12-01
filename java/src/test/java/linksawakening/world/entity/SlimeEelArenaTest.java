package linksawakening.world.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.entity.EntitySpriteDefinition;
import org.junit.jupiter.api.Test;

final class SlimeEelArenaTest {
    @Test
    void onlyTheFirstBodyPairInsideTheArenaCanTakeTheSwordHit() {
        var arena = new SlimeEelArena();
        var head = new RoomEntityBuilder()
                .slot(3)
                .type(EntityRomConstants.ENTITY_SLIME_EEL)
                .spriteDefinition(EntitySpriteDefinition.unsupported(EntityRomConstants.ENTITY_SLIME_EEL))
                .spriteVariant(-1)
                .at(48, 33)
                .build();
        arena.expose(3, -14);
        assertFalse(arena.coreOverlaps(head, 56, 1, 27, 1)); // First pair at y=19 is clipped.
        assertTrue(arena.coreOverlaps(head.withPosition(48, 34), 56, 1, 28, 1));
        arena.expose(3, 14);
        assertTrue(arena.coreOverlaps(head.withPosition(48, 109), 56, 1, 131, 1));
        assertFalse(arena.coreOverlaps(head.withPosition(48, 110), 56, 1, 132, 1));
        arena.hide(3);
        assertFalse(arena.coreOverlaps(head.withPosition(48, 109), 56, 1, 131, 1));
    }
}
