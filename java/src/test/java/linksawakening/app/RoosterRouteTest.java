package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import linksawakening.state.InventoryItem;
import linksawakening.testing.RequiresRom;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class RoosterRouteTest {
    @Test
    void revivedRoosterFollowsFromMabeIntoTalTalHeights() throws Exception {
        try (var game = new GameSession((pcm, rate) -> {});
                InputStream input = getClass().getResourceAsStream("/rooster/mabe-flight.tsv");
                var controls = new Scanner(input, StandardCharsets.UTF_8)) {
            game.initializeHeadlessNewGame();
            game.debugTeleport(new Warp(0, 0, 0x92, 88, 104, -1));
            var diagnostics = game.diagnostics();
            var rooms = diagnostics.roomSession();
            var player = diagnostics.playerState();
            player.inventory().setItemA(InventoryItem.POWER_BRACELET.romValue());
            player.inventory().setItemB(InventoryItem.OCARINA.romValue());
            player.equipmentLevels().setPowerBraceletLevel(2);
            player.progression().setOcarinaSongFlags(5);
            player.progression().setSelectedSongIndex(2);

            game.headlessButton("up", true);
            for (int frame = 0; frame < 550 && rooms.rooms().currentRoomId() != 0xE4; frame++) {
                game.headlessFrame();
            }
            game.headlessButton("up", false);
            assertEquals(0xE4, rooms.rooms().currentRoomId());
            frames(game, 100);
            game.headlessButton("b", true);
            frames(game, 2);
            game.headlessButton("b", false);
            frames(game, 1100);
            for (int press = 0; press < 100 && !rooms.story().followerFlags().roosterFollowing(); press++) {
                game.headlessButton("a", true);
                frames(game, 4);
                game.headlessButton("a", false);
                game.headlessFrame();
            }

            var arrivals = new ArrayList<String>();
            int previous = -1;
            while (controls.hasNext()) {
                String chord = controls.next();
                int duration = controls.nextInt();
                String[] buttons = chord.equals("-") ? new String[0] : chord.split("\\+");
                for (String button : buttons) game.headlessButton(button, true);
                for (int frame = 0; frame < duration; frame++) {
                    game.headlessFrame();
                    int room = (rooms.rooms().mapId() << 8) | rooms.rooms().currentRoomId();
                    if (room == previous) continue;
                    previous = room;
                    String arrival = "%02X:%02X".formatted(room >>> 8, room & 0xFF);
                    arrivals.add(arrival);
                    assertTrue(rooms.story().followerFlags().roosterFollowing(), arrival);
                    assertEquals(
                            1,
                            rooms.rooms().requireActiveRoom().entities().loadedEntities().stream()
                                    .filter(entity -> entity.type() == 0xD5)
                                    .count(),
                            arrival);
                }
                for (String button : buttons) game.headlessButton(button, false);
            }
            assertEquals(
                    List.of(
                            "1F:E4", "1F:F4", "00:92", "00:A2", "00:A1", "00:A0", "00:90", "00:80", "00:70", "00:60",
                            "00:61", "00:51", "00:63", "00:53", "00:52", "00:42", "00:43", "00:44", "00:45", "00:46",
                            "00:36", "00:26", "00:25", "00:24"),
                    arrivals);
            assertTrue(diagnostics.link().actions().isRoosterCarryActive());
            assertTrue(diagnostics.headlessState().z() > 0);
            assertEquals(148, diagnostics.headlessState().x());
            assertEquals(74, diagnostics.headlessState().y());
        }
    }

    private static void frames(GameSession game, int duration) {
        for (int frame = 0; frame < duration; frame++) game.headlessFrame();
    }
}
