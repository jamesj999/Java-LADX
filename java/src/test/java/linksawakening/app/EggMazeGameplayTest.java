package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.testing.RequiresRom;
import linksawakening.testing.TestRom;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@RequiresRom
final class EggMazeGameplayTest {
    @ParameterizedTest
    @ValueSource(ints = {0, 8, 16, 24})
    void walksFromTheEggEntranceThroughTheMazeAndIntoTheNightmareArena(int offset) throws Exception {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            game.diagnostics().roomSession().dungeon().setEggMazeSequenceOffset(offset);
            List<String> route;
            try (var stream = TestRom.open()) {
                var rom = Rom.of(stream.readAllBytes());
                var buttons = List.of("right", "left", "up");
                route = new ArrayList<>();
                for (int direction : rom.u8Table(RomSymbols.WindFishEggMazeSequence.plus(offset), 8)) {
                    route.add(buttons.get(direction));
                }
            }
            walkFromOpenEgg(game, route);
        }
    }

    static void walkFromOpenEgg(GameSession game, List<String> route) {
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
        List<String> exits = new ArrayList<>();
        exits.add(route.getFirst());
        exits.add(route.get(1).equals("up") ? "right" : "up");
        exits.addAll(route);
        for (String exit : exits) {
            assertEquals(0x71, game.diagnostics().roomSession().rooms().currentRoomId());
            center(game);
            game.headlessButton(exit, true);
            for (int i = 0; i < 220 && !game.diagnostics().scrollController().isActive(); i++) game.headlessFrame();
            assertTrue(
                    game.diagnostics().scrollController().isActive(),
                    () -> exit + " at " + game.diagnostics().headlessState());
            game.headlessButton(exit, false);
            settle(game);
        }
        assertEquals(0x73, game.diagnostics().roomSession().rooms().currentRoomId());
        walkUntilRoom(game, "up", 0x74);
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
