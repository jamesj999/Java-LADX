package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.testing.RequiresRom;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@RequiresRom
final class DiveEntranceTest {
    @ParameterizedTest
    @CsvSource({"217,40,96,17,192,48,20", "217,72,96,17,193,80,20", "234,104,48,15,245,148,82"})
    void divingAtTheEntranceLoadsItsSideViewRoom(
            int room, int x, int y, int map, int destination, int landingX, int landingY) {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            game.diagnostics().playerState().progression().setHasFlippers(true);
            game.debugTeleport(new Warp(0, 0, room, x, y, -1));
            var rooms = game.diagnostics().roomSession().rooms();
            var link = game.diagnostics().link();
            for (int i = 0; i < 36; i++) game.headlessFrame();
            assertEquals(room, rooms.currentRoomId());
            assertTrue(
                    link.motion().isSwimming(),
                    game.diagnostics().headlessState().toString());
            assertFalse(link.motion().isDiving());
            game.headlessButton("b", true);
            game.headlessFrame();
            game.headlessButton("b", false);
            for (int i = 0; i < 120 && rooms.currentRoomId() == room; i++) game.headlessFrame();
            assertEquals(
                    destination,
                    rooms.currentRoomId(),
                    game.diagnostics().headlessState().toString());
            assertEquals(map, rooms.mapId());
            assertEquals(Warp.CATEGORY_SIDESCROLL, rooms.mapCategory());
            assertEquals(landingX, link.position().romEntityX());
            assertEquals(landingY, link.position().romEntityY());
        }
    }
}
