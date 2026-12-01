package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.testing.RequiresRom;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class EggMazeGameplayTest {
    @Test
    void walksFromTheEggEntranceThroughTheMazeAndIntoTheNightmareArena() throws Exception {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            var session = game.diagnostics().roomSession();
            var dungeon = session.dungeon();
            var overworld = dungeon.overworldRoomStatusSnapshot();
            overworld[6] |= 0x10; // Previously opened by the instruments.
            session.story()
                    .restoreRoomStatuses(
                            overworld,
                            dungeon.indoorARoomStatusSnapshot(),
                            dungeon.indoorBRoomStatusSnapshot(),
                            dungeon.colorDungeonRoomStatusSnapshot());
            game.debugTeleport(new Warp(0, 0, 6, 88, 88, -1));
            walkUntilRoom(game, "up", 0x70);
            var dialog = game.diagnostics().dialogController();
            for (int i = 0; i < 180 && !dialog.isActive(); i++) game.headlessFrame();
            assertTrue(dialog.isActive());
            for (int i = 0; i < 400 && dialog.isActive(); i++) {
                game.headlessButton("a", i % 12 == 0);
                game.headlessFrame();
            }
            game.headlessButton("a", false);
            walkUntilRoom(game, "up", 0x71);
            // One correct exit, a wrong exit, then retrace the complete route from its beginning.
            for (String exit :
                    new String[] {"left", "up", "left", "left", "up", "right", "right", "up", "left", "up"}) {
                assertEquals(0x71, game.diagnostics().roomSession().rooms().currentRoomId());
                center(game);
                game.headlessButton(exit, true);
                for (int i = 0;
                        i < 220 && !game.diagnostics().scrollController().isActive();
                        i++) game.headlessFrame();
                assertTrue(
                        game.diagnostics().scrollController().isActive(),
                        () -> exit + " at " + game.diagnostics().headlessState());
                game.headlessButton(exit, false);
                settle(game);
            }
            assertEquals(0x73, game.diagnostics().roomSession().rooms().currentRoomId());
            walkUntilRoom(game, "up", 0x74);
        }
    }

    private static void center(GameSession game) {
        var pos = game.diagnostics().link().position();
        for (int axis = 0; axis < 2; axis++) {
            for (int i = 0; i < 180; i++) {
                int delta = (axis == 0 ? pos.romEntityX() : pos.romEntityY()) - 80;
                if (Math.abs(delta) <= 1) break;
                String button = axis == 0 ? (delta < 0 ? "right" : "left") : (delta < 0 ? "down" : "up");
                game.headlessButton(button, true);
                game.headlessFrame();
                game.headlessButton(button, false);
            }
        }
    }

    private static void walkUntilRoom(GameSession game, String button, int target) {
        game.headlessButton(button, true);
        for (int i = 0; i < 1400 && game.diagnostics().roomSession().rooms().currentRoomId() != target; i++)
            game.headlessFrame();
        game.headlessButton(button, false);
        assertEquals(target, game.diagnostics().roomSession().rooms().currentRoomId(), () -> game.diagnostics()
                .headlessState()
                .toString());
        settle(game);
    }

    private static void settle(GameSession game) {
        for (int i = 0; i < 110; i++) game.headlessFrame();
    }
}
