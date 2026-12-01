package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import linksawakening.save.SaveRamStore;
import linksawakening.state.InventoryItem;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.FollowingNpcState;
import linksawakening.world.room.RoomConstants;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@RequiresRom
final class BirdKeyEntranceTest {
    private static final Warp KEY_CAVE = new Warp(1, 10, 0x7A, 0x48, 0x63, -1);
    private static final Warp TOWER = new Warp(0, 0, 0x0E, 0x38, 0x64, -1);

    @Test
    void frogSongRevivesTheRoosterAndSavesTheFollower(@TempDir Path dir) throws Exception {
        var save = dir.resolve("rooster.sav");
        var grave = new Warp(1, 0x1F, 0xE4, 88, 96, -1);
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            var store = SaveRamStore.open(save);
            store.createNewGame(0, new int[] {1, 0, 0, 0, 0});
            game.saveState().saveRamStore = store;
            game.state().screens().selectSaveSlot(0);
            game.debugTeleport(new Warp(0, 0, 0x92, 88, 104, -1));
            var d = game.diagnostics();
            var rooms = d.roomSession();
            var player = d.playerState();
            player.inventory().setItemB(InventoryItem.OCARINA.romValue());
            player.progression().setOcarinaSongFlags(5);
            player.equipmentLevels().setPowerBraceletLevel(2);
            player.inventory().setItemA(InventoryItem.POWER_BRACELET.romValue());
            game.headlessButton("up", true);
            for (int i = 0; i < 550 && rooms.rooms().currentRoomId() != 0xE4; i++) game.headlessFrame();
            game.headlessButton("up", false);
            frames(game, 100);
            assertEquals(0xE4, rooms.rooms().currentRoomId());
            player.progression().setSelectedSongIndex(0);
            walk(game, "b", 2);
            frames(game, 280);
            assertFalse(rooms.story().followerFlags().roosterFollowing());
            player.progression().setSelectedSongIndex(2);
            walk(game, "b", 2);
            int spiritFrame = -1, bombFrame = -1;
            for (int i = 0; i < 1250 && !d.headlessState().dialog(); i++) {
                game.headlessFrame();
                for (var e : rooms.rooms().requireActiveRoom().entities().loadedEntities()) {
                    if (e.sourceLoadOrder() < 0 && e.type() == 0xDC && spiritFrame < 0) spiritFrame = i + 4;
                    if (e.type() == 2 && bombFrame < 0) bombFrame = i + 4;
                }
            }
            assertTrue(spiritFrame > 0);
            assertTrue(bombFrame > spiritFrame);
            assertTrue(d.headlessState().dialog());
            assertFalse(rooms.story().followerFlags().roosterFollowing());
            for (int i = 0; i < 100 && !rooms.story().followerFlags().roosterFollowing(); i++) walk(game, "a", 4);
            assertTrue(rooms.story().followerFlags().roosterFollowing());
            assertTrue(rooms.rooms().requireActiveRoom().entities().loadedEntities().stream()
                    .anyMatch(e -> e.type() == 0xD5));
            frames(game, 45);
            walk(game, "up", 28);
            walk(game, "a", 110);
            assertTrue(d.link().actions().isRoosterCarryActive());
            game.flows().saves().saveCurrentPlayerState();
        }
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessIntro();
            game.saveState().saveRamStore = SaveRamStore.open(save);
            game.flows().saves().startSavedGame(game.saveState().saveRamStore.readSlot(0));
            var rooms = game.diagnostics().roomSession();
            assertTrue(rooms.story().followerFlags().roosterFollowing());
            game.debugTeleport(grave);
            frames(game, 3);
            assertTrue(rooms.rooms().requireActiveRoom().entities().loadedEntities().stream()
                    .noneMatch(e -> e.type() == 0xDC));
            assertTrue(rooms.rooms().requireActiveRoom().entities().loadedEntities().stream()
                    .anyMatch(e -> e.type() == 0xD5));
        }
    }

    @Test
    void readTheInscriptionOnTheClosedWeatherVane() {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            game.debugTeleport(new Warp(0, 0, 0x92, 88, 104, -1));
            walk(game, "up", 30);
            walk(game, "a", 1);
            frames(game, 55);
            assertTrue(game.diagnostics().headlessState().dialog());
            assertTrue(game.diagnostics().headlessState().text().contains("Here Sleeps"));
        }
    }

    @Test
    void pushingTheWeatherVaneOpensTheRoosterGrave() {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            var village = new Warp(0, 0, 0x92, 88, 104, -1);
            game.debugTeleport(village);
            var levels = game.diagnostics().playerState().equipmentLevels();
            levels.setPowerBraceletLevel(1);
            walk(game, "up", 75);
            assertEquals(0x5E, object(game, 0x45));
            levels.setPowerBraceletLevel(2);
            game.headlessButton("up", true);
            int elapsed = 0;
            while (object(game, 0x45) != 0xC6 && elapsed < 75) {
                frames(game, 1);
                elapsed++;
            }
            assertEquals(0x0C, object(game, 0x35));
            assertEquals(0, game.diagnostics().roomSession().dungeon().overworldRoomStatusSnapshot()[0x92] & 0x20);
            frames(game, 64);
            assertEquals(0x5E, object(game, 0x35));
            frames(game, 130);
            game.headlessButton("up", false);
            var rooms = game.diagnostics().roomSession();
            assertEquals(
                    0xF4,
                    rooms.rooms().currentRoomId(),
                    game.diagnostics().headlessState().toString());
            assertEquals(0x1F, rooms.rooms().mapId());
            assertEquals(0x20, rooms.dungeon().overworldRoomStatusSnapshot()[0x92] & 0x20);
            game.debugTeleport(village);
            assertEquals(0x91, object(game, 0x25));
            assertEquals(0x5E, object(game, 0x35));
            assertEquals(0xC6, object(game, 0x45));
        }
    }

    @Test
    void roosterCarriesLinkAcrossBothCaveRoomsToTheBirdKey() {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            game.debugTeleport(new Warp(1, 10, 0x7B, 104, 112, -1));
            var player = game.diagnostics().playerState();
            player.inventory().setItemA(InventoryItem.POWER_BRACELET.romValue());
            player.equipmentLevels().setPowerBraceletLevel(2);
            game.diagnostics()
                    .roomSession()
                    .story()
                    .setFollowingNpcState(new FollowingNpcState(true, 0, false, false, 0, 0, false), 104, 112, 0, 0, 0);
            walk(game, "a", 110);
            assertTrue(game.diagnostics().link().actions().isRoosterCarryActive());
            walk(game, "up", 76);
            walk(game, "left", 85);
            walk(game, "down", 46);
            walk(game, "left", 95);
            walk(game, "a", 2);
            walk(game, "left", 34);
            frames(game, 64);
            assertEquals(0x7A, game.diagnostics().roomSession().rooms().currentRoomId());
            walk(game, "down", 8);
            walk(game, "a", 60);
            assertTrue(game.diagnostics().link().actions().isRoosterCarryActive());
            walk(game, "left", 156);
            walk(game, "a", 2);
            walk(game, "up", 100);
            frames(game, 110);
            assertEquals(1, player.progression().birdKeyCount());
            assertEquals(0x10, game.diagnostics().roomSession().dungeon().indoorBRoomStatusSnapshot()[0x7A] & 0x10);
        }
    }

    @Test
    void noKeyShowsHintAndLeavesTowerClosed() {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            approachKeyhole(game);
            assertTrue(game.diagnostics().headlessState().dialog());
            assertEquals(0, game.diagnostics().roomSession().dungeon().overworldRoomStatusSnapshot()[14] & 16);
            assertEquals(0x74, object(game, 0x25));
        }
    }

    @Test
    void walkToKeyThenOpenAndEnterTower(@TempDir Path dir) throws Exception {
        var save = dir.resolve("slot.sav");
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            var store = SaveRamStore.open(save);
            store.createNewGame(0, new int[] {1, 0, 0, 0, 0});
            game.saveState().saveRamStore = store;
            game.state().screens().selectSaveSlot(0);
            var rooms = game.diagnostics().roomSession();
            game.debugTeleport(KEY_CAVE);
            walk(game, "up", 90);
            frames(game, 110);
            assertEquals(1, game.diagnostics().playerState().progression().birdKeyCount());
            assertEquals(0x10, rooms.dungeon().indoorBRoomStatusSnapshot()[0x7A] & 0x10);
            for (int i = 0; i < 80 && game.diagnostics().headlessState().dialog(); i++) walk(game, "a", 2);
            frames(game, 24);
            assertFalse(rooms.rooms().requireActiveRoom().entities().loadedEntities().stream()
                    .anyMatch(e -> e.type() == 0x30));
            approachKeyhole(game);
            assertEquals(0x10, rooms.dungeon().overworldRoomStatusSnapshot()[14] & 0x10);
            assertEquals(0x74, object(game, 0x25));
            frames(game, 570);
            assertEquals(0xE1, object(game, 0x25));
            assertEquals(0x77, object(game, 0x35));
            assertEquals(0x77, object(game, 0x45));
            assertEquals(3, object(game, 0x51));
            walk(game, "down", 10);
            walk(game, "right", 68);
            walk(game, "up", 100);
            frames(game, 130);
            assertEquals(
                    6, rooms.rooms().mapId(), game.diagnostics().headlessState().toString());
            assertEquals(0x0E, rooms.rooms().currentRoomId());
            game.flows().saves().saveCurrentPlayerState();
        }
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessIntro();
            var store = SaveRamStore.open(save);
            game.saveState().saveRamStore = store;
            game.flows().saves().startSavedGame(store.readSlot(0));
            assertEquals(1, game.diagnostics().playerState().progression().birdKeyCount());
            game.debugTeleport(KEY_CAVE);
            assertFalse(
                    game.diagnostics().roomSession().rooms().requireActiveRoom().entities().loadedEntities().stream()
                            .anyMatch(e -> e.type() == 0x30));
            assertEquals(0x10, game.diagnostics().roomSession().dungeon().indoorBRoomStatusSnapshot()[0x7A] & 0x10);
            game.debugTeleport(TOWER);
            assertEquals(0xE1, object(game, 0x25));
            assertEquals(0x77, object(game, 0x45));
        }
    }

    private static void approachKeyhole(GameSession game) {
        game.debugTeleport(TOWER);
        var player = game.diagnostics().playerState();
        player.inventory().setItemA(InventoryItem.POWER_BRACELET.romValue());
        player.equipmentLevels().setPowerBraceletLevel(2);
        walk(game, "left", 32);
        game.headlessButton("a", true);
        frames(game, 4);
        walk(game, "right", 30);
        game.headlessButton("a", false);
        frames(game, 1);
        assertEquals(3, object(game, 0x51), game.diagnostics().headlessState().toString());
        walk(game, "a", 2);
        frames(game, 30);
        walk(game, "left", 48);
        walk(game, "up", 28);
    }

    private static int object(GameSession game, int loc) {
        return game.diagnostics()
                .roomSession()
                .rooms()
                .requireActiveRoom()
                .roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + loc];
    }

    private static void walk(GameSession game, String key, int duration) {
        game.headlessButton(key, true);
        frames(game, duration);
        game.headlessButton(key, false);
        frames(game, 1);
    }

    private static void frames(GameSession game, int duration) {
        for (int i = 0; i < duration; i++) game.headlessFrame();
    }
}
