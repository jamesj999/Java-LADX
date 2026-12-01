package linksawakening.world.entity.motion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.world.entity.RoomEntity;
import org.junit.jupiter.api.Test;

final class RotoswitchMotionTest {
    @Test
    void denseRoomOnlyTurnsSwitchesTwoTilesAwayInTheSameRowOrColumn() {
        RoomEntity hit = RoomEntity.disabled(0).withPosition(0x48, 0x50);
        RoomEntity adjacent = RoomEntity.disabled(1).withPosition(0x28, 0x50);
        RoomEntity distant = RoomEntity.disabled(2).withPosition(0x88, 0x50);
        RoomEntity diagonal = RoomEntity.disabled(3).withPosition(0x28, 0x30);
        assertTrue(RotoswitchMotion.turnsWith(hit, adjacent, 0x0A));
        assertFalse(RotoswitchMotion.turnsWith(hit, distant, 0x0A));
        assertFalse(RotoswitchMotion.turnsWith(hit, diagonal, 0x0A));
        assertTrue(RotoswitchMotion.turnsWith(hit, distant, 0x08));
    }

    @Test
    void onlyRoom08TraversesTheRedToYellowFrames() {
        assertEquals(2, RotoswitchMotion.nextVariant(1, 0x08));
        assertEquals(6, RotoswitchMotion.nextVariant(1, 0x0F));
        assertEquals(0, RotoswitchMotion.nextVariant(11, 0x0A));
    }
}
