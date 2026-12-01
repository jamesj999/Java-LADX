package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.state.Direction;
import linksawakening.testing.RequiresRom;
import linksawakening.world.room.RoomConstants;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class SignpostMazeTest {
    @Test
    void readingTheFourteenSignsOpensTheStairsToMamu() throws Exception {
        var h = TradeSequenceHarness.start();
        try (var game = h.game) {
            var d = game.diagnostics();
            d.playerState().progression().setOcarinaSongFlags(4);
            // Capture order from the cartridge, including the same cell on opposite sides of a scroll.
            int[] rooms = {0xC4, 0xC5, 0xD5, 0xD4, 0xC4, 0xC5, 0xD5, 0xD5, 0xC5, 0xC4, 0xC4, 0xC5, 0xD5, 0xD4};
            int[] cells = {0x65, 0x64, 0x54, 0x52, 0x22, 0x22, 0x32, 0x37, 0x37, 0x37, 0x57, 0x56, 0x26, 0x21};
            int[] dialogs = {0xAB, 0xA9, 0xAC, 0xAA, 0xAB, 0xA9, 0xAB, 0xAA, 0xAC, 0xA9, 0xAB, 0xA9, 0xAC, 0xAE};
            sign(h, rooms[0], cells[0], 0xAB);
            sign(h, rooms[0], cells[0], 0xAD);
            sign(h, rooms[0], cells[0], 0xAB);
            game.debugTeleport(new Warp(0, 0, 0xB4, 72, 80, -1));
            sign(h, rooms[1], cells[1], 0xAD);
            for (int i = 0; i < rooms.length; i++) {
                if (i == 5) {
                    // From the fifth sign, follow the upper path east and descend behind the sixth.
                    walk(h, "right", 40);
                    walk(h, "up", 30);
                    walk(h, "right", 113);
                    h.frames(80);
                    walk(h, "right", 59);
                    walk(h, "down", 33);
                    walk(h, "left", 15);
                    walk(h, "up", 4);
                    assertEquals(0xC5, d.roomSession().rooms().currentRoomId());
                    readSign(h, 0xA9);
                } else sign(h, rooms[i], cells[i], dialogs[i]);
            }
            var session = d.roomSession();
            assertEquals(0xC6, object(h, 0x28));
            assertEquals(0x28, session.rooms().requireActiveRoom().firstWarp().tileLocation());
            assertEquals(0x10, session.dungeon().overworldRoomStatusSnapshot()[0xD4] & 0x10);
            walk(h, "right", 24);
            walk(h, "up", 29);
            walk(h, "right", 99);
            walk(h, "down", 30);
            h.frames(100);
            assertEquals(0x11, session.rooms().mapId());
            assertEquals(0xFB, session.rooms().currentRoomId());
            walk(h, "up", 25);
            walk(h, "down", 55);
            h.frames(150);
            assertEquals(0xD4, session.rooms().currentRoomId());
            assertEquals(0x1B, object(h, 0x28));
            d.playerState().progression().setOcarinaSongFlags(5);
            sign(h, rooms[0], cells[0], 0xAF);
        }
    }

    private static int object(TradeSequenceHarness h, int cell) {
        return h.d().roomSession()
                .rooms()
                .requireActiveRoom()
                .roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + cell];
    }

    private static void sign(TradeSequenceHarness h, int room, int cell, int expected) {
        int x = (cell & 15) * 16 + 8, y = (cell & 0xF0) + 26;
        h.game.debugTeleport(new Warp(0, 0, room, x, y, -1));
        h.d().link().animation().setDirection(Direction.UP.javaIndex());
        h.frames(2);
        readSign(h, expected);
    }

    private static void readSign(TradeSequenceHarness h, int expected) {
        h.press("a");
        assertTrue(h.showsDialog(0x100 + expected), () -> h.d().headlessState() + " " + h.lastComparison);
        h.finishDialog(0);
        h.frames(20);
    }

    private static void walk(TradeSequenceHarness h, String key, int frames) {
        h.game.headlessButton(key, true);
        h.frames(frames);
        h.game.headlessButton(key, false);
        h.frames(1);
    }
}
