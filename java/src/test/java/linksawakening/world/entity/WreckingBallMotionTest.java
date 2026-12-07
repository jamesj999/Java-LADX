package linksawakening.world.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.world.entity.event.LiftedEntityState;
import org.junit.jupiter.api.Test;

final class WreckingBallMotionTest {
    @Test
    void fullRoomStillCommitsPillarDestruction() {
        int pillarSlot = 0;
        int ballSlot = 15;
        int pillarType = 0xA7;
        int ballType = EntityRomConstants.ENTITY_WRECKING_BALL;
        var slots = new RoomEntity[RoomEntity.SLOT_COUNT];
        Arrays.setAll(slots, slot -> new RoomEntityBuilder()
                .slot(slot)
                .type(0xFF)
                .spriteDefinition(EntitySpriteDefinition.unsupported(0xFF))
                .build());
        slots[pillarSlot] = new RoomEntityBuilder()
                .slot(pillarSlot)
                .sourceLoadOrder(0)
                .type(pillarType)
                .at(72, 64)
                .spriteDefinition(EntitySpriteDefinition.unsupported(pillarType))
                .build();
        slots[ballSlot] = new RoomEntityBuilder()
                .slot(ballSlot)
                .type(ballType)
                .at(54, 64)
                .spriteDefinition(EntitySpriteDefinition.unsupported(ballType))
                .build();

        var runtime = new RoomEntityRuntimeBuilder(new RoomEntitySnapshot(Arrays.asList(slots)))
                .indoorRoom(true)
                .build();
        runtime.commands().resumeWreckingBallCarry(ballSlot, new LiftedEntityState(ballSlot, ballType, 0, 0, 1, 0, 0));
        assertTrue(runtime.commands().throwLiftedEntity(0));

        for (int frame = 0; frame < 250; frame++) {
            assertEquals(
                    RoomEntity.SLOT_COUNT,
                    runtime.inspection().snapshot().loadedEntities().size());
            runtime.tick(EntityTestFrames.frame(runtime, frame, 40, 64, () -> 0));
            if (!runtime.inspection().snapshot().slots().get(pillarSlot).loaded()) break;
        }
        assertEquals(0x20, runtime.outbox().consumePendingRoomStatusMask());
    }
}
