package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.Arrays;
import linksawakening.save.SaveRamStore;
import linksawakening.state.InventoryItem;
import linksawakening.testing.RequiresRom;
import linksawakening.world.room.RoomConstants;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@RequiresRom
final class EggSongGameplayTest {
    private static final Warp EGG = new Warp(0, 0, 6, 88, 88, -1);

    private static void start(GameSession game, int count) {
        game.initializeHeadlessNewGame();
        var d = game.diagnostics();
        var p = d.playerState();
        p.inventory().setItemB(InventoryItem.OCARINA.romValue());
        p.progression().setOcarinaSongFlags(4);
        p.progression().setSelectedSongIndex(0);
        var flags = new byte[8];
        Arrays.fill(flags, 0, count, (byte) 3);
        d.roomSession().dungeon().restoreDungeonProgressFlags(flags);
        game.debugTeleport(EGG);
        for (int i = 0; i < 8; i++) game.headlessFrame();
        assertEquals(0xAA, object(game, 0x35));
        game.headlessButton("b", true);
        game.headlessFrame();
        game.headlessButton("b", false);
        assertTrue(d.roomSession().transitions().ocarinaPlaying());
    }

    private static int object(GameSession game, int cell) {
        return game.diagnostics()
                .roomSession()
                .rooms()
                .requireActiveRoom()
                .roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + cell];
    }

    private static int track(GameSession game) {
        return game.services().audio().gameplayMusicController().currentTrackId();
    }

    private static int ensemble(GameSession game, int expected, int count) {
        var room = game.diagnostics().roomSession().rooms().requireActiveRoom();
        int visible = 0;
        int frame = 0;
        while (track(game) != expected && frame < 610) {
            game.headlessFrame();
            frame++;
            for (var e : room.entities().loadedEntities()) {
                if (e.type() == 0xDE && e.sourceLoadOrder() < 0 && e.spriteVariant() >= 0) {
                    assertTrue(e.spriteDefinition().supported());
                    visible |= 1 << e.spriteVariant();
                }
            }
        }
        assertEquals((1 << count) - 1, visible);
        assertEquals(expected, track(game));
        System.out.printf("Egg %d instruments track $%02X frame %d%n", count, expected, frame);
        return frame;
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"a", "b"})
    void threeInstrumentBalladCancelsAndReleasesLink(String cancel) {
        try (var game = new GameSession((pcm, rate) -> {})) {
            start(game, 3);
            ensemble(game, 0x42, 3);
            game.headlessButton(cancel, true);
            game.headlessFrame();
            game.headlessButton(cancel, false);
            var d = game.diagnostics();
            assertFalse(d.roomSession().transitions().ocarinaPlaying());
            assertFalse(d.roomSession().rooms().scriptedInteractionLocked());
            assertNotEquals(0x42, track(game));
            var position = d.link().position();
            int x = position.romEntityX();
            game.headlessButton("left", true);
            for (int i = 0; i < 10; i++) game.headlessFrame();
            assertTrue(position.romEntityX() < x);
            assertEquals(0, d.roomSession().dungeon().overworldRoomStatusSnapshot()[6] & 0x10);
            assertEquals(0xAA, object(game, 0x35));
        }
    }

    @Test
    void fullEnsembleOpensLiveDoorAndPersists(@TempDir Path dir) throws Exception {
        var save = dir.resolve("egg.sav");
        try (var game = new GameSession((pcm, rate) -> {})) {
            start(game, 8);
            var store = SaveRamStore.open(save);
            store.createNewGame(0, new int[] {1, 0, 0, 0, 0});
            game.saveState().saveRamStore = store;
            game.state().screens().selectSaveSlot(0);
            var d = game.diagnostics();
            var pos = d.link().position();
            int x = pos.romEntityX();
            game.headlessButton("right", true);
            int frame = ensemble(game, 0x47, 8);
            var pixels = java.security.MessageDigest.getInstance("SHA-256");
            var tiles = d.roomSession().rooms().requireActiveRoom().entities().spriteTiles();
            for (int i = 0x50; i < 0x70; i++) {
                var tile = tiles.readOnlyTile(i);
                for (int y = 0; y < 8; y++)
                    for (int col = 0; col < 8; col++) pixels.update((byte) tile.getPixel(col, y));
            }
            assertEquals(
                    "adf9abd76767a8d6a5244a429c55d66579fead7c1c34fb708e23e1d2d0f6e19a",
                    java.util.HexFormat.of().formatHex(pixels.digest()));
            game.headlessButton("a", true);
            game.headlessFrame();
            frame++;
            game.headlessButton("a", false);
            int shake = 0, shakeAt = 0;
            while (object(game, 0x35) == 0xAA && frame < 3100) {
                game.headlessFrame();
                frame++;
                int offset = d.scrollController().screenShakeHorizontal();
                if (offset != 0 && shakeAt == 0) shakeAt = frame;
                shake |= offset == -1 ? 1 : offset == 1 ? 2 : 0;
            }
            assertEquals(x, pos.romEntityX());
            game.headlessButton("right", false);
            assertEquals(3, shake);
            assertEquals(0xC1, object(game, 0x25));
            assertEquals(0xCB, object(game, 0x35));
            int opened = frame;
            while ((d.roomSession().dungeon().overworldRoomStatusSnapshot()[6] & 0x10) == 0 && frame < 3200) {
                game.headlessFrame();
                frame++;
            }
            assertEquals(0x10, d.roomSession().dungeon().overworldRoomStatusSnapshot()[6] & 0x10);
            int persisted = frame;
            game.flows().saves().saveCurrentPlayerState();
            game.headlessButton("up", true);
            while (d.roomSession().rooms().currentRoomId() == 6 && frame < 3500) {
                game.headlessFrame();
                frame++;
            }
            assertEquals(0x70, d.roomSession().rooms().currentRoomId());
            assertEquals(8, d.roomSession().rooms().requireActiveRoom().mapId());
            System.out.printf(
                    "Egg shook %d, opened %d, persisted %d, entered $08:$70 %d%n", shakeAt, opened, persisted, frame);
        }
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessIntro();
            game.saveState().saveRamStore = SaveRamStore.open(save);
            game.flows().saves().startSavedGame(game.saveState().saveRamStore.readSlot(0));
            assertEquals(0x10, game.diagnostics().roomSession().dungeon().overworldRoomStatusSnapshot()[6] & 0x10);
            game.debugTeleport(EGG);
            assertEquals(0xCB, object(game, 0x35));
        }
    }
}
