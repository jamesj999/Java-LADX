package linksawakening.app;

import static linksawakening.world.transition.Warp.CATEGORY_INDOOR;
import static linksawakening.world.transition.Warp.CATEGORY_OVERWORLD;
import static linksawakening.world.transition.Warp.CATEGORY_SIDESCROLL;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import linksawakening.save.SaveRamStore;
import linksawakening.testing.RequiresRom;
import linksawakening.world.room.RoomSession;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@RequiresRom
final class MapCaveBRespawnTest {
    private static final int MAP_CAVE_B = 0x0A;

    @Test
    void continueFromF9ScrollsEastToFa() {
        try (var game = new GameSession((pcm, rate) -> {})) {
            enterF9(game);

            continueAfterGameOver(game);

            assertCaveRoom(game, 0xF9, 0x16);
            scrollEastFromF9(game);
        }
    }

    @Test
    void continueFromB9PreservesItsLayoutPositionAndTheStairsLeadToBa() {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            game.debugTeleport(new Warp(CATEGORY_INDOOR, MAP_CAVE_B, 0xB9, 104, 56, -1));

            continueAfterGameOver(game);

            assertCaveRoom(game, 0xB9, 0x03);
            // The route to $BA is the staircase at cell $46 in $B9.
            walkUntilRoom(game, "down", 0xBA);
            assertCaveRoom(game, 0xBA, 0x12);
        }
    }

    @Test
    void f9SaveRestoresTheLayoutPositionAfterRelaunch(@TempDir Path directory) throws Exception {
        Path path = directory.resolve("azle.sav");
        try (var game = new GameSession((pcm, rate) -> {})) {
            enterF9(game);
            SaveRamStore store = SaveRamStore.open(path);
            store.createNewGame(0, new int[] {1, 0, 0, 0, 0});
            game.saveState().saveRamStore = store;
            game.state().screens().selectSaveSlot(0);
            game.flows().saves().saveCurrentPlayerState();
        }

        SaveRamStore reopened = SaveRamStore.open(path);
        assertEquals(0x16, reopened.readSlot(0).spawnIndoorRoom());
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessIntro();
            game.saveState().saveRamStore = reopened;
            game.flows().router().startFileSelection();
            game.headlessButton("a", true);
            game.headlessFrame();
            game.headlessButton("a", false);
            for (int frame = 0; frame < 56; frame++) game.headlessFrame();

            assertCaveRoom(game, 0xF9, 0x16);
            scrollEastFromF9(game);
        }
    }

    @ParameterizedTest
    @CsvSource({"0x00, 0x13, 0x17, 0x7C, 0x3B", "0xFF, 0x00, 0x12, 0x5C, 0x3A"})
    void dungeonWarpsContinueAtTheEntrance(
            int map, int destination, int entrance, int entranceY, int entrancePosition) {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            game.debugTeleport(new Warp(CATEGORY_INDOOR, map, destination, 40, 64, -1));
            var room = room(game);
            assertEquals(destination, room.rooms().currentRoomId());
            assertEquals(
                    new Warp(CATEGORY_INDOOR, map, entrance, 0x50, entranceY, -1),
                    room.progress().respawnPoint());

            continueAfterGameOver(game);

            assertEquals(map, room.rooms().mapId());
            assertEquals(entrance, room.rooms().currentRoomId());
            assertEquals(entrancePosition, room.rooms().indoorRoomPositionForSave());
        }
    }

    @Test
    void sideViewWarpKeepsThePreviousRespawn() {
        try (var game = new GameSession((pcm, rate) -> {})) {
            enterF9(game);
            var room = room(game);
            Warp spawn = room.progress().respawnPoint();
            game.debugTeleport(new Warp(CATEGORY_SIDESCROLL, 0, 0x18, 40, 16, -1));
            assertEquals(CATEGORY_SIDESCROLL, room.rooms().mapCategory());
            assertEquals(spawn, room.progress().respawnPoint());

            continueAfterGameOver(game);

            assertCaveRoom(game, 0xF9, 0x16);
        }
    }

    @ParameterizedTest
    @CsvSource({"0x0E, 0xA1", "0x10, 0xA3", "0x1F, 0xF3"})
    void mapsWithoutLayoutsKeepThePreviousSpawnIndex(int map, int destination) {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            game.debugTeleport(new Warp(CATEGORY_INDOOR, 0, 0x17, 80, 124, -1));
            var room = room(game);
            var warp = new Warp(CATEGORY_INDOOR, map, destination, 80, 124, -1);
            game.debugTeleport(warp);
            assertEquals(-1, room.rooms().indoorRoomPositionForSave());
            assertEquals(warp, room.progress().respawnPoint());

            continueAfterGameOver(game);

            assertEquals(map, room.rooms().mapId());
            assertEquals(destination, room.rooms().currentRoomId());
            assertEquals(0x3B, room.rooms().indoorRoomPositionForSave());
        }
    }

    @Test
    void roomMissingFromAnExistingLayoutUsesTheRomSearchLimit() {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            game.debugTeleport(new Warp(CATEGORY_INDOOR, MAP_CAVE_B, 0xA0, 80, 124, -1));
            assertEquals(0x40, room(game).progress().respawnIndoorRoom());
        }
    }

    private static void enterF9(GameSession game) {
        game.initializeHeadlessNewGame();
        // Seed $3B, whose east neighbor in MapLayout10 is the old erroneous $F6.
        game.debugTeleport(new Warp(CATEGORY_INDOOR, 0, 0x17, 80, 124, -1));
        var approach = new Warp(CATEGORY_OVERWORLD, 0, 0x1D, 24, 48, -1);
        game.debugTeleport(approach);
        assertEquals(approach, room(game).progress().respawnPoint());
        assertEquals(0x3B, room(game).progress().respawnIndoorRoom());
        walkUntilRoom(game, "up", 0xF9);
        // Let the entry fade finish before taking a save or continuing.
        for (int frame = 0; frame < 40; frame++) game.headlessFrame();
    }

    private static void continueAfterGameOver(GameSession game) {
        game.services().player().playerState().vitals().setHealth(0);
        game.flows().saves().finishGameOver(2);
    }

    private static void scrollEastFromF9(GameSession game) {
        // Stage the east seam after restore, then let normal input select the neighbor.
        game.services().player().link().position().setRoomEntryRomPosition(148, 26);
        walkUntilRoom(game, "right", 0xFA);
        assertCaveRoom(game, 0xFA, 0x17);
    }

    private static void walkUntilRoom(GameSession game, String button, int destination) {
        var rooms = room(game).rooms();
        int source = rooms.currentRoomId();
        game.headlessButton(button, true);
        for (int frame = 0; frame < 100 && rooms.currentRoomId() == source; frame++) game.headlessFrame();
        game.headlessButton(button, false);
        assertEquals(destination, rooms.currentRoomId());
    }

    private static void assertCaveRoom(GameSession game, int roomId, int position) {
        var rooms = room(game).rooms();
        assertEquals(CATEGORY_INDOOR, rooms.mapCategory());
        assertEquals(MAP_CAVE_B, rooms.mapId());
        assertEquals(roomId, rooms.currentRoomId());
        assertEquals(position, rooms.indoorRoomPositionForSave());
    }

    private static RoomSession room(GameSession game) {
        return game.services().world().roomSession();
    }
}
