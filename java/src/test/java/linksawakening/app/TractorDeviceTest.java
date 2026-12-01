package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.testing.RequiresRom;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class TractorDeviceTest {
    @Test
    void groundedCaptureUsesTheAuthoredDungeonEntranceAndArrivalHeight() {
        try (var game = new GameSession((samples, rate) -> {})) {
            game.initializeHeadlessNewGame();
            game.debugTeleport(new Warp(1, 1, 0x26, 24, 112, -1));
            for (int i = 0; i < 240; i++) {
                game.headlessFrame();
                var state = game.diagnostics().headlessState();
                if (state.room() == 0x36) {
                    assertEquals(80, state.x());
                    assertEquals(124, state.y());
                    assertEquals(0x70, state.z());
                    return;
                }
            }
            throw new AssertionError("Tractor failed to return Link to Bottle Grotto's entrance");
        }
    }

    @Test
    void reverseDevicePushesAwayAfterItsRestIntervalAndPreservesWalkingSpeed() {
        try (var game = new GameSession((samples, rate) -> {})) {
            game.initializeHeadlessNewGame();
            game.debugTeleport(new Warp(1, 2, 0x53, 104, 64, -1));
            for (int i = 0; i < 58; i++) game.headlessFrame();
            assertEquals(104, game.diagnostics().headlessState().x());
            for (int i = 0; i < 24; i++) game.headlessFrame();
            var state = game.diagnostics().headlessState();
            assertTrue(state.x() < 90);
            assertEquals(64, state.y());
            assertEquals(0, state.speedX());
        }
    }
}
