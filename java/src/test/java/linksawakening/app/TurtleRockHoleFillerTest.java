package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.testing.RequiresRom;
import linksawakening.world.room.ActiveRoom;
import linksawakening.world.room.RoomConstants;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class TurtleRockHoleFillerTest {
    @Test
    void steerAroundTheLavaAndRevealTheChest() {
        try (var game = new GameSession((pcm, rate) -> {})) {
            var room = steer(
                    game, 0x4D, 116, 64, 0x36, 0x35, 0x34, 0x33, 0x32, 0x22, 0x12, 0x11, 0x21, 0x31, 0x41, 0x51, 0x61);
            assertEquals(0xA0, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x28]);
        }
    }

    @Test
    void fillingTheSoutheastRoomDropsItsSmallKey() {
        try (var game = new GameSession((pcm, rate) -> {})) {
            var room = steer(
                    game, 0x5A, 132, 80, 0x47, 0x46, 0x45, 0x35, 0x34, 0x24, 0x23, 0x13, 0x12, 0x11, 0x21, 0x22, 0x32,
                    0x33, 0x43, 0x44, 0x54, 0x55, 0x65, 0x66, 0x56, 0x57, 0x67, 0x68);
            assertTrue(room.entities().loadedEntities().stream().anyMatch(entity -> entity.type() == 0x30));
        }
    }

    private static ActiveRoom steer(GameSession game, int roomId, int x, int y, int start, int... cells) {
        game.initializeHeadlessNewGame();
        game.debugTeleport(new Warp(1, 7, roomId, x, y, -1));
        var room = game.diagnostics().roomSession().rooms().requireActiveRoom();
        String held = direction(start, cells[0]);
        game.headlessButton(held, true);
        int waypoint = 0;
        for (int frame = 0; frame < cells.length * 32 + 48; frame++) {
            var filler = room.entities().slots().getFirst();
            if (!filler.loaded() || filler.type() != 0xB1) break;
            if (waypoint + 1 < cells.length) {
                int target = cells[waypoint];
                int dx = filler.x() - ((target & 15) * 16 + 8);
                int dy = filler.y() - ((target & 0xF0) + 16);
                if (Math.abs(dx) + Math.abs(dy) == 1) {
                    String next = direction(target, cells[++waypoint]);
                    if (!held.equals(next)) {
                        game.headlessButton(held, false);
                        held = next;
                        game.headlessButton(held, true);
                    }
                }
            }
            game.headlessFrame();
        }
        game.headlessButton(held, false);
        assertEquals(cells.length - 1, waypoint);
        assertFalse(room.entities().loadedEntities().stream().anyMatch(e -> e.type() == 0xB1));
        for (int cell : cells)
            assertEquals(
                    0x0D, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + cell], Integer.toHexString(cell));
        for (int i = 0; i < 90; i++) game.headlessFrame();
        return room;
    }

    private static String direction(int from, int to) {
        return switch (to - from) {
            case 1 -> "right";
            case -1 -> "left";
            case 16 -> "down";
            case -16 -> "up";
            default -> throw new AssertionError("Nonadjacent route cells");
        };
    }
}
