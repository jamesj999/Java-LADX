package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.room.RoomConstants;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class FaceShrineStatueGameplayTest {
    @Test
    void throwTheLeftStatueAndExitThroughTheSouthShutter() throws Exception {
        try (var game = new GameSession((pcm, rate) -> {})) {
            liftLeftStatue(game);
            step(game, 30, "right");
            step(game, 23, "down");
            assertEquals(0x37, southDoor(game));
            step(game, 1, "b");
            step(game, 10);
            var pieces = rubble(game);
            assertEquals(6, pieces.size());
            assertEquals(10, pieces.getFirst().z());
            step(game, 25);
            assertEquals(0x8C, southDoor(game));
            step(game, 80, "down");
            assertEquals(0xC5, game.diagnostics().roomSession().rooms().currentRoomId());
        }
    }

    @Test
    void aFloorImpactLeavesTheShutterClosedAndRubblePassesThroughZeroHeight() throws Exception {
        try (var game = new GameSession((pcm, rate) -> {})) {
            liftLeftStatue(game);
            step(game, 1, "right");
            step(game, 1, "b");
            step(game, 18);
            var pieces = rubble(game);
            assertEquals(6, pieces.size());
            assertEquals(0xFF, pieces.getFirst().z());
            step(game, 1);
            assertEquals(6, rubble(game).size());
            assertEquals(0, rubble(game).getFirst().z());
            step(game, 35);
            assertEquals(0, rubble(game).size());
            assertEquals(0x37, southDoor(game));
        }
    }

    private static void liftLeftStatue(GameSession game) throws Exception {
        game.initializeHeadlessNewGame();
        game.debugTeleport(new Warp(1, 5, 0xBD, 55, 64, -1));
        game.diagnostics().playerState().inventory().setItemB(3);
        game.diagnostics().playerState().equipmentLevels().setPowerBraceletLevel(2);
        step(game, 4, "left");
        game.headlessButton("b", true);
        step(game, 3);
        step(game, 8, "right");
        game.headlessButton("b", false);
        step(game, 20);
        assertEquals(
                1, game.diagnostics().roomSession().rooms().liftedEntityState().carryState());
    }

    private static int southDoor(GameSession game) {
        return game.diagnostics()
                .roomSession()
                .rooms()
                .requireActiveRoom()
                .roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x74];
    }

    private static List<RoomEntity> rubble(GameSession game) {
        return game.diagnostics().roomSession().rooms().requireActiveRoom().entities().loadedEntities().stream()
                .filter(e -> e.type() == 0x9D && e.sourceLoadOrder() < 0)
                .toList();
    }

    private static void step(GameSession game, int frames, String... buttons) {
        for (var button : buttons) game.headlessButton(button, true);
        for (int i = 0; i < frames; i++) game.headlessFrame();
        for (var button : buttons) game.headlessButton(button, false);
    }
}
