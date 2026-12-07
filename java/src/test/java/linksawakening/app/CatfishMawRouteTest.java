package linksawakening.app;

import static linksawakening.app.CatfishMawRouteReplay.replayEntrance;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import linksawakening.app.CatfishMawRouteReplay.RouteEnd;
import linksawakening.state.InventoryItem;
import linksawakening.testing.RequiresRom;
import linksawakening.testing.RouteReplay;
import linksawakening.world.room.RoomConstants;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
@RouteReplay
final class CatfishMawRouteTest {
    @Test
    void reachesNightmareKeyFromWaterHole() throws Exception {
        var h = TradeSequenceHarness.newGame();
        try (var game = h.game) {
            var player = h.d().playerState();
            player.progression().setHasFlippers(true);
            player.inventory().setItemA(InventoryItem.HOOKSHOT.romValue());
            player.vitals().setMaxHearts(8);
            player.vitals().setHealth(64);
            game.debugTeleport(new Warp(1, 4, 0x8D, 88, 80, -1));
            h.frames(5);
            var rooms = h.d().roomSession().rooms();
            var route = CatfishMawRouteTest.class.getResourceAsStream("/catfish-maw/nightmare-key-route.txt");
            assertNotNull(route);
            try (var reader = new BufferedReader(new InputStreamReader(route, StandardCharsets.UTF_8))) {
                int command = 0;
                for (String line; (line = reader.readLine()) != null; ) {
                    var fields = line.split(" ", 2);
                    var key = fields[0];
                    if (!key.equals("-")) game.headlessButton(key, true);
                    h.frames(Integer.parseInt(fields[1]));
                    if (!key.equals("-")) game.headlessButton(key, false);
                    var state = h.d().headlessState();
                    switch (++command) {
                        case 2 -> {
                            assertEquals(0xA3, state.room());
                            assertEquals(88, state.x());
                            assertEquals(16, state.y());
                        }
                        case 7 -> {
                            assertEquals(0xA2, state.room());
                            assertEquals(94, state.y());
                        }
                        case 14 -> {
                            assertEquals(0x04, state.map());
                            assertEquals(0x86, state.room());
                            assertEquals(136, state.x());
                            assertEquals(26, state.y());
                        }
                        case 18 -> {
                            var objects = rooms.requireActiveRoom().roomObjectsArea();
                            assertEquals(0x0D, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x17]);
                            for (int location = 0x27; location <= 0x67; location += 0x10) {
                                assertEquals(0x9D, objects[RoomConstants.ROOM_OBJECTS_BASE + location]);
                            }
                            assertEquals(0xA0, objects[RoomConstants.ROOM_OBJECTS_BASE + 0x22]);
                            assertEquals(0, state.nightmareKey());
                        }
                        case 19 -> {
                            assertEquals(0x86, state.room());
                            assertEquals(105, state.y());
                        }
                        default -> {}
                    }
                }
            }
            assertEquals(0x86, h.d().headlessState().room());
            assertEquals(0xA1, rooms.requireActiveRoom().roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x22]);
            assertEquals(0xA9, h.d().dialogController().romDialogId());
            assertEquals(1, h.d().headlessState().nightmareKey());
        }
    }

    @Test
    void divingAtTheWaterHoleEntersTheSideViewPassage() throws Exception {
        var h = TradeSequenceHarness.newGame();
        try (var game = h.game) {
            h.d().playerState().progression().setHasFlippers(true);
            game.debugTeleport(new Warp(1, 4, 0x8D, 88, 80, -1));
            h.frames(5);
            assertEquals(0x8D, h.d().headlessState().room());
            h.press("b");
            h.frames(80);
            assertEquals(0xA3, h.d().headlessState().room());
            assertEquals(88, h.d().headlessState().x());
        }
    }

    @Test
    void carriesEarnedNightmareKeyToTheUpperApproachKeyhole() throws Exception {
        replayEntrance(RouteEnd.KEYHOLE);
    }

    @Test
    void earnsPowerfulBraceletFromCatfishMawEntrance() throws Exception {
        replayEntrance(RouteEnd.FIGHT);
    }

    @Test
    void earnsCoralTriangleFromCatfishMawEntrance() throws Exception {
        replayEntrance(RouteEnd.CORAL_TRIANGLE);
    }

    @Test
    void visibleTailSegmentRecoilUsesTheParentPosition() throws Exception {
        replayEntrance(RouteEnd.TAIL_CONTACT);
    }

    @Test
    void carriesFaceShrineFundsToCatfishMawChestBarrier() throws Exception {
        replayEntrance(RouteEnd.MAMU_FUNDS);
    }

    @Test
    void earnsMamuFundsThroughCatfishMawUpperSeam() throws Exception {
        replayEntrance(RouteEnd.MAMU_FUNDS_EARNED);
    }
}
