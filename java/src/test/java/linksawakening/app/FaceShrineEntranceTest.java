package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import linksawakening.save.SaveRamStore;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.room.ActiveRoom;
import linksawakening.world.room.RoomConstants;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@RequiresRom
final class FaceShrineEntranceTest {
    private static final Warp BELOW_KEYHOLE = new Warp(0, 0, 0x8C, 0x78, 0x48, -1);

    @Test
    void walkingIntoKeyholeWithoutFaceKeyShowsHint() {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            game.debugTeleport(BELOW_KEYHOLE);
            walkUp(game, 35);
            var state = game.diagnostics().headlessState();
            assertTrue(state.dialog(), state.toString());
            var rooms = game.diagnostics().roomSession();
            assertFalse(rooms.rooms().requireActiveRoom().hasWarps());
            assertEquals(0, rooms.dungeon().overworldRoomStatusSnapshot()[0x8C] & 0x10);
        }
    }

    @Test
    void faceKeyRaisesEnterableShrineAndPersistsAcrossSave(@TempDir Path dir) throws Exception {
        var path = dir.resolve("slot.sav");
        int[] tiles;
        int lowerLeftRoofTile = 5 * RoomConstants.ROOM_TILE_WIDTH + 6;
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            var store = SaveRamStore.open(path);
            store.createNewGame(0, new int[] {1, 0, 0, 0, 0});
            game.saveState().saveRamStore = store;
            game.state().screens().selectSaveSlot(0);
            game.debugTeleport(BELOW_KEYHOLE);
            var rooms = game.diagnostics().roomSession();
            var room = rooms.rooms().requireActiveRoom();
            var progress = game.diagnostics().playerState().progression();
            progress.setFaceKeyCount(1);
            game.headlessButton("up", true);
            for (int i = 0; i < 35 && !rooms.doors().tailCaveKeyholeSequenceActive(); i++) game.headlessFrame();
            game.headlessButton("up", false);
            assertEquals(0x10, rooms.dungeon().overworldRoomStatusSnapshot()[0x8C] & 0x10);
            assertFalse(room.hasWarps());
            advance(game, 160);
            assertTrue(dust(room).isEmpty());
            advance(game, 32);
            var steadyDust = dust(room);
            assertTrue(steadyDust.size() >= 4 && steadyDust.size() <= 5, steadyDust.toString());
            assertTrue(steadyDust.stream().anyMatch(entity -> entity.spriteVariant() == 1));
            assertTrue(steadyDust.stream()
                    .allMatch(entity -> Set.of(0x18, 0x58, 0x28, 0x48, 0x38, 0x20, 0x50, 0x40)
                                    .contains(entity.x())
                            && entity.y() >= 0x47
                            && entity.y() <= 0x4E
                            && entity.z() == 0));
            assertFalse(room.hasWarps());
            assertEquals(0x10, rooms.dungeon().overworldRoomStatusSnapshot()[0x8C] & 0x30);
            advance(game, 132);
            assertTrue(room.hasWarps());
            assertFalse(dust(room).isEmpty());
            advance(game, 26);
            assertTrue(dust(room).isEmpty());
            assertEquals(0x30, rooms.dungeon().overworldRoomStatusSnapshot()[0x8C] & 0x30);
            assertEquals(1, progress.faceKeyCount());
            assertEquals(0xE3, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x33]);
            assertEquals(new Warp(1, 5, 0xD4, 0x50, 0x7C, 0x33), room.firstWarp());
            tiles = room.tileIds().clone();
            // Final live draw command at $19:67ED.
            assertEquals(1, room.tileAttrs()[lowerLeftRoofTile]);
            // The keyhole and the entrance occupy separate paths. Remain in the live room.
            game.diagnostics().link().position().setRoomEntryPixelPosition(0x30, 0x40);
            walkUp(game, 80);
            assertEquals(5, rooms.rooms().mapId());
            assertEquals(0xD4, rooms.rooms().currentRoomId());
            game.flows().saves().saveCurrentPlayerState();
        }

        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessIntro();
            var reopened = SaveRamStore.open(path);
            game.saveState().saveRamStore = reopened;
            game.flows().saves().startSavedGame(reopened.readSlot(0));
            game.debugTeleport(BELOW_KEYHOLE);
            var room = game.diagnostics().roomSession().rooms().requireActiveRoom();
            assertEquals(1, game.diagnostics().playerState().progression().faceKeyCount());
            assertEquals(0x33, room.firstWarp().tileLocation());
            assertArrayEquals(tiles, room.tileIds());
            // On reload, object $E7 supplies attributes [1, 1, 0, 0].
            assertEquals(0, room.tileAttrs()[lowerLeftRoofTile]);
        }
    }

    private static List<RoomEntity> dust(ActiveRoom room) {
        return room.entities().slots().stream()
                .filter(entity -> entity.loaded() && entity.type() == 0xA7)
                .toList();
    }

    private static void advance(GameSession game, int frames) {
        for (int i = 0; i < frames; i++) game.headlessFrame();
    }

    private static void walkUp(GameSession game, int frames) {
        game.headlessButton("up", true);
        advance(game, frames);
        game.headlessButton("up", false);
    }
}
