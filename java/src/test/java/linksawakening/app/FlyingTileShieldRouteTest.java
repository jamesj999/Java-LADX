package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import linksawakening.testing.RequiresRom;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class FlyingTileShieldRouteTest {
    @Test
    void holdShieldThroughTheWaveAndWalkThroughTheNorthShutter() throws Exception {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            game.debugTeleport(new Warp(1, 5, 0xD6, 24, 32, -1));
            var player = game.diagnostics().playerState();
            player.inventory().setItemB(4);
            player.equipmentLevels().setShieldLevel(1);
            step(game, "b", 1450);
            assertEquals(24, player.vitals().health());
            assertEquals(
                    0,
                    game.diagnostics().roomSession().rooms().requireActiveRoom().shutterDoorMask());
            step(game, "down", 28);
            step(game, "right", 59);
            step(game, "up", 44);
            for (int i = 0; i < 100; i++) game.headlessFrame();
            assertEquals(0xD0, game.diagnostics().roomSession().rooms().currentRoomId());
            assertEquals(24, player.vitals().health());
        }
    }

    private static void step(GameSession game, String button, int frames) {
        game.headlessButton(button, true);
        for (int i = 0; i < frames; i++) game.headlessFrame();
        game.headlessButton(button, false);
        game.headlessFrame();
        game.headlessFrame();
    }
}
