package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.nio.file.Path;
import linksawakening.app.screen.GameplayScreen;
import linksawakening.app.screen.RoomPictureScreen;
import linksawakening.save.SaveRamStore;
import linksawakening.state.Direction;
import linksawakening.state.EaglesTowerState;
import linksawakening.testing.RequiresRom;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@RequiresRom
final class EaglesTowerGameplayTest {
    @Test
    void braceletButtonsBreakTheLastPillarAndTheSavedTowerReopens(@TempDir Path dir) throws Exception {
        var path = dir.resolve("tower.sav");
        var lastPillar = new Warp(1, 6, 0x14, 0x40, 0x40, -1);
        EaglesTowerState result;
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            var store = SaveRamStore.open(path);
            store.createNewGame(0, new int[5]);
            game.saveState().saveRamStore = store;
            game.state().screens().selectSaveSlot(0);
            var rooms = game.diagnostics().roomSession();
            byte[] flags = rooms.dungeon().indoorBRoomStatusSnapshot();
            for (int room : new int[] {0x15, 0x18, 0x19}) flags[room] |= 0x20;
            rooms.story()
                    .restoreRoomStatuses(
                            rooms.dungeon().overworldRoomStatusSnapshot(),
                            rooms.dungeon().indoorARoomStatusSnapshot(),
                            flags,
                            rooms.dungeon().colorDungeonRoomStatusSnapshot());
            rooms.dungeon().restoreEaglesTower(new EaglesTowerState(0x15, 8, 0x68, 3));
            game.debugTeleport(new Warp(1, 6, 0x15, 8, 0x68, -1));
            game.diagnostics().playerState().inventory().setItemB(3);
            game.diagnostics().playerState().equipmentLevels().setPowerBraceletLevel(1);
            game.diagnostics().link().animation().setDirection(Direction.RIGHT.javaIndex());
            game.headlessButton("b", true);
            for (int i = 0; i < 40; i++) game.headlessFrame();
            assertEquals(
                    1,
                    rooms.rooms().liftedEntityState().carryState(),
                    game.diagnostics().headlessState() + " "
                            + game.diagnostics().headlessEntityPositions());
            game.headlessButton("b", false);
            game.headlessButton("left", true);
            for (int i = 0; i < 30 && rooms.rooms().currentRoomId() == 0x15; i++) game.headlessFrame();
            game.headlessButton("left", false);
            assertEquals(
                    0x14,
                    rooms.rooms().currentRoomId(),
                    game.diagnostics().headlessState().toString());
            for (int i = 0; i < 120 && game.diagnostics().scrollController().isActive(); i++) game.headlessFrame();
            assertEquals(1, rooms.rooms().liftedEntityState().carryState());
            // Position the carrier at the throw checkpoint in the loaded room.
            game.diagnostics().link().position().setRoomEntryRomPosition(0x40, 0x40);
            game.diagnostics().link().animation().setDirection(Direction.RIGHT.javaIndex());
            game.headlessFrame();
            game.headlessButton("b", true);
            game.headlessFrame();
            game.headlessButton("b", false);
            var screens = game.state().screens();
            for (int i = 0; i < 400 && screens.currentScreen() instanceof GameplayScreen; i++) game.headlessFrame();
            assertInstanceOf(RoomPictureScreen.class, screens.currentScreen());
            assertEquals(0, rooms.dungeon().dungeonProgressFlagsSnapshot()[6] & 4);
            for (int i = 0; i < 600 && screens.currentScreen() instanceof RoomPictureScreen; i++) game.headlessFrame();
            assertInstanceOf(GameplayScreen.class, screens.currentScreen());
            // The final pillar resumes its countdown when gameplay returns.
            for (int i = 0; i < 60 && (rooms.dungeon().view().progressFlag(6) & 4) == 0; i++) game.headlessFrame();
            result = rooms.dungeon().eaglesTower();
            // The west-side throw rebounds into the room $14 pit.
            assertEquals(new EaglesTowerState(0x16, 0x50, 0x27, 4), result);
            assertEquals(4, rooms.dungeon().dungeonProgressFlagsSnapshot()[6] & 4);
            game.flows().saves().saveCurrentPlayerState();
        }
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessIntro();
            var store = SaveRamStore.open(path);
            game.saveState().saveRamStore = store;
            game.flows().saves().startSavedGame(store.readSlot(0));
            var rooms = game.diagnostics().roomSession();
            assertEquals(result, rooms.dungeon().eaglesTower());
            assertEquals(4, rooms.dungeon().dungeonProgressFlagsSnapshot()[6] & 4);
            game.debugTeleport(lastPillar);
            var entities = rooms.rooms().requireActiveRoom().entities().loadedEntities();
            assertFalse(entities.stream().anyMatch(e -> e.type() == 0xA7));
            assertFalse(entities.stream().anyMatch(e -> e.type() == 0xA8));
            game.debugTeleport(new Warp(1, 6, 0x16, 0x50, 0x27, -1));
            var ball = rooms.rooms().requireActiveRoom().entities().loadedEntities().stream()
                    .filter(e -> e.type() == 0xA8)
                    .findFirst()
                    .orElseThrow();
            assertEquals(result.x(), ball.x());
            assertEquals(result.y(), ball.y());
        }
    }
}
