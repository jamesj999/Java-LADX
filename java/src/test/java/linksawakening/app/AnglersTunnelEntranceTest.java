package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import linksawakening.save.SaveRamStore;
import linksawakening.testing.RequiresRom;
import linksawakening.world.room.RoomConstants;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@RequiresRom
final class AnglersTunnelEntranceTest {
    private static final Warp KEYHOLE = new Warp(0, 0, 0x2B, 0x48, 0x68, -1);
    private static final Warp UPPER_CLIFF = new Warp(0, 0, 0x1B, 0x48, 0x58, -1);

    @Test
    void withoutKeyWaterfallAndCliffStayClosed() {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            game.debugTeleport(UPPER_CLIFF);
            assertEquals(0xE9, object(game, 0x64));
            game.debugTeleport(KEYHOLE);
            holdUp(game, 20);
            assertTrue(game.diagnostics().headlessState().dialog());
            assertEquals(0, game.diagnostics().roomSession().dungeon().overworldRoomStatusSnapshot()[0x2B] & 0x10);
            assertFalse(
                    game.diagnostics().roomSession().rooms().requireActiveRoom().hasWarps());
            assertEquals(0xE9, object(game, 0x14));
        }
    }

    @Test
    void drainWaterfallEnterDungeonAndReopenSave(@TempDir Path dir) throws Exception {
        var path = dir.resolve("angler.sav");
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            var store = SaveRamStore.open(path);
            store.createNewGame(0, new int[] {1, 0, 0, 0, 0});
            game.saveState().saveRamStore = store;
            game.state().screens().selectSaveSlot(0);
            game.debugTeleport(KEYHOLE);
            game.diagnostics().playerState().progression().setAnglerKeyCount(1);
            var rooms = game.diagnostics().roomSession();
            game.headlessButton("up", true);
            for (int i = 0; i < 24 && !rooms.doors().tailCaveKeyholeSequenceActive(); i++) game.headlessFrame();
            game.headlessButton("up", false);
            assertTrue(rooms.doors().tailCaveKeyholeSequenceActive());
            assertEquals(0x10, rooms.dungeon().overworldRoomStatusSnapshot()[0x2B] & 0x10);
            advance(game, 168);
            assertEquals(0xE9, object(game, 0x04));
            advance(game, 1);
            assertEquals(0xD6, object(game, 0x04));
            assertEquals(0xE9, object(game, 0x14));
            advance(game, 64);
            assertEquals(0xE1, object(game, 0x14));
            advance(game, 64);
            assertEquals(0xC6, object(game, 0x26));
            advance(game, 191);
            assertTrue(rooms.doors().tailCaveKeyholeSequenceActive());
            advance(game, 2);
            assertFalse(rooms.doors().tailCaveKeyholeSequenceActive());
            enterDrainedDungeon(game);
            game.flows().saves().saveCurrentPlayerState();
        }
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessIntro();
            var reopened = SaveRamStore.open(path);
            game.saveState().saveRamStore = reopened;
            game.flows().saves().startSavedGame(reopened.readSlot(0));
            assertEquals(1, game.diagnostics().playerState().progression().anglerKeyCount());
            enterDrainedDungeon(game);

            game.diagnostics().playerState().progression().setHasFlippers(true);
            game.debugTeleport(new Warp(0, 0, 0x2B, 104, 67, -1));
            var rooms = game.diagnostics().roomSession().rooms();
            game.headlessButton("up", true);
            for (int i = 0; i < 160 && rooms.currentRoomId() == 0x2B; i++) game.headlessFrame();
            game.headlessButton("up", false);
            assertEquals(0x1F, rooms.mapId());
            assertEquals(0xE9, rooms.currentRoomId());
            assertEquals(40, game.diagnostics().headlessState().x());
            assertEquals(32, game.diagnostics().headlessState().y());
        }
    }

    private static void enterDrainedDungeon(GameSession game) {
        game.debugTeleport(UPPER_CLIFF);
        assertEquals(0x4A, object(game, 0x64));
        game.headlessButton("down", true);
        advance(game, 75);
        game.headlessButton("down", false);
        var rooms = game.diagnostics().roomSession().rooms();
        assertEquals(
                0x2B, rooms.currentRoomId(), game.diagnostics().headlessState().toString());
        assertEquals(
                new Warp(1, 3, 0x7A, 0x50, 0x7C, 0x14),
                rooms.requireActiveRoom().firstWarp());
        holdUp(game, 80);
        assertEquals(3, rooms.mapId());
        assertEquals(0x7A, rooms.currentRoomId());
    }

    private static int object(GameSession game, int position) {
        return game.diagnostics()
                .roomSession()
                .rooms()
                .requireActiveRoom()
                .roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + position];
    }

    private static void holdUp(GameSession game, int frames) {
        game.headlessButton("up", true);
        advance(game, frames);
        game.headlessButton("up", false);
    }

    private static void advance(GameSession game, int frames) {
        for (int i = 0; i < frames; i++) game.headlessFrame();
    }
}
