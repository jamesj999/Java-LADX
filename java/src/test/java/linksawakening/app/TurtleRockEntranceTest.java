package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import linksawakening.render.RenderScreen;
import linksawakening.save.SaveRamStore;
import linksawakening.state.InventoryItem;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.EntityRomConstants;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@RequiresRom
final class TurtleRockEntranceTest {
    private static final Warp APPROACH = new Warp(0, 0, 0x10, 88, 80, -1);

    @Test
    void balladLeavesTheHeadAsleepAndTheEntranceBlocked() throws Exception {
        var h = TradeSequenceHarness.newGame();
        try (var game = h.game) {
            game.debugTeleport(APPROACH);
            var d = h.d();
            var player = d.playerState();
            player.inventory().setItemB(InventoryItem.OCARINA.romValue());
            player.progression().setOcarinaSongFlags(4);
            game.headlessFrame();
            game.headlessButton("b", true);
            game.headlessFrame();
            game.headlessButton("b", false);
            for (int i = 0; i < 260; i++) game.headlessFrame();
            assertEquals(1, d.roomSession().entityState().entityHealth(0));
            d.link().position().setRoomEntryRomPosition(88, 48);
            game.headlessButton("up", true);
            for (int i = 0; i < 80; i++) game.headlessFrame();
            game.headlessButton("up", false);
            assertEquals(0x10, d.roomSession().rooms().requireActiveRoom().roomId());
        }
    }

    @Test
    void paidFrogSongSurvivesReloadAndOpensTurtleRock(@TempDir Path dir) throws Exception {
        var save = dir.resolve("turtle.sav");
        buyAndSaveFrogSong(save);
        try (var game = reopenSlot(save)) {
            var d = game.diagnostics();
            var player = d.playerState();
            assertEquals(47, player.wallet().rupees());
            assertEquals(5, player.progression().ocarinaSongFlags());
            assertEquals(2, player.progression().selectedSongIndex());
            assertEquals(InventoryItem.OCARINA.romValue(), player.inventory().itemB());
            wakeTurtleHead(game);
            assertEquals(0, d.roomSession().dungeon().overworldRoomStatusSnapshot()[0x10] & 0x20);
            game.flows().saves().saveCurrentPlayerState();
        }
        try (var game = reopenSlot(save)) {
            // A reload before the fight is won should restore a sleeping head.
            wakeTurtleHead(game);
            int healthBeforeFight = game.diagnostics().playerState().vitals().health();
            defeatAwakenedHead(game);
            assertEquals(
                    healthBeforeFight, game.diagnostics().playerState().vitals().health());
            game.flows().saves().saveCurrentPlayerState();
        }
        try (var game = reopenSlot(save)) {
            var rooms = game.diagnostics().roomSession();
            game.debugTeleport(APPROACH);
            for (int i = 0; i < 16; i++) game.headlessFrame();
            assertEquals(0x20, rooms.dungeon().overworldRoomStatusSnapshot()[0x10] & 0x20);
            assertTrue(rooms.rooms().requireActiveRoom().entities().loadedEntities().stream()
                    .noneMatch(e -> e.type() == EntityRomConstants.ENTITY_TURTLE_ROCK_HEAD));
            game.headlessButton("up", true);
            for (int frame = 0; frame < 220 && rooms.rooms().requireActiveRoom().mapId() != 7; frame++)
                game.headlessFrame();
            assertEquals(7, rooms.rooms().requireActiveRoom().mapId());
            assertEquals(0x5D, rooms.rooms().requireActiveRoom().roomId());
        }
    }

    static void defeatAwakenedHead(GameSession game) {
        var d = game.diagnostics();
        int fragments = 0, lastHealth = 16, hits = 0;
        int approachUntil = 0;
        boolean deflected = false;
        var rooms = d.roomSession();
        for (int frame = 0; frame < 4200; frame++) {
            var entities = rooms.rooms().requireActiveRoom().entities().loadedEntities();
            var head = entities.stream()
                    .filter(e -> e.type() == EntityRomConstants.ENTITY_TURTLE_ROCK_HEAD && e.sourceLoadOrder() >= 0)
                    .findFirst()
                    .orElse(null);
            if (head == null) break;
            if (entities.stream()
                    .anyMatch(e -> e.type() == EntityRomConstants.ENTITY_TURTLE_ROCK_HEAD && e.sourceLoadOrder() < 0))
                fragments++;
            int hp = rooms.entityState().entityHealth(head.slot());
            if (hp < lastHealth) {
                hits++;
                lastHealth = hp;
            }
            int y = d.link().position().romEntityY();
            if (hp == 16 && y >= 88) deflected = true;
            if (frame > 780 && frame % 16 == 0 && y > 76) approachUntil = frame + Math.min(5, y - 75);
            game.headlessButton("up", frame < approachUntil);
            game.headlessButton("a", frame > 785 && frame % 16 >= 3 && frame % 16 < 7 && hp > 0);
            game.headlessFrame();
        }
        assertTrue(fragments > 0);
        assertTrue(deflected, "The armored head knocks Link back before taking damage");
        assertEquals(16, hits);
        assertEquals(0x20, rooms.dungeon().overworldRoomStatusSnapshot()[0x10] & 0x20);
        game.headlessButton("a", false);
        game.headlessButton("up", false);
    }

    private static void wakeTurtleHead(GameSession game) {
        game.debugTeleport(APPROACH);
        var rooms = game.diagnostics().roomSession();
        game.headlessFrame();
        var head = rooms.rooms().requireActiveRoom().entities().loadedEntities().stream()
                .filter(e -> e.type() == EntityRomConstants.ENTITY_TURTLE_ROCK_HEAD)
                .findFirst()
                .orElse(null);
        assertNotNull(head);
        assertEquals(1, rooms.entityState().entityHealth(head.slot()));
        game.headlessButton("b", true);
        game.headlessFrame();
        game.headlessButton("b", false);
        game.headlessFrame();
        assertEquals(16, rooms.entityState().entityHealth(head.slot()));
    }

    private static void buyAndSaveFrogSong(Path save) throws Exception {
        var h = TradeSequenceHarness.start();
        try (var game = h.game) {
            var store = SaveRamStore.open(save);
            store.createNewGame(0, new int[] {1, 0, 0, 0, 0});
            game.saveState().saveRamStore = store;
            game.state().screens().selectSaveSlot(0);
            var player = h.d().playerState();
            player.inventory().setItemA(InventoryItem.SWORD.romValue());
            player.inventory().setItemB(InventoryItem.OCARINA.romValue());
            player.inventory().giveInventoryItem(InventoryItem.SHIELD.romValue());
            player.equipmentLevels().setSwordLevel(1);
            player.equipmentLevels().setShieldLevel(2);
            player.progression().setOcarinaSongFlags(4);
            player.wallet().setRupees(347);
            MamuLessonTest.approach(h, 0xDC);
            h.finishDialog(0);
            for (int dialog : new int[] {0xDD, 0xDF, 0xE0}) {
                assertTrue(h.runUntilDialog(2050), "Waiting for Mamu dialog " + Integer.toHexString(dialog));
                assertTrue(h.showsDialog(dialog), () -> h.lastComparison);
                h.finishDialog(0);
            }
            assertEquals(47, player.wallet().rupees());
            game.flows().saves().saveCurrentPlayerState();
        }
    }

    private static GameSession reopenSlot(Path save) throws Exception {
        var store = SaveRamStore.open(save);
        var game = new GameSession((pcm, rate) -> {});
        game.initializeHeadlessIntro();
        game.saveState().saveRamStore = store;
        game.flows().router().startFileSelection();
        game.headlessFrame();
        game.headlessButton("a", true);
        game.headlessFrame();
        game.headlessButton("a", false);
        for (int frame = 0; frame < 56; frame++) game.headlessFrame();
        assertEquals(
                RenderScreen.OVERWORLD, game.state().screens().currentScreen.renderScreen());
        assertEquals(0, game.state().screens().currentSaveSlot());
        return game;
    }
}
