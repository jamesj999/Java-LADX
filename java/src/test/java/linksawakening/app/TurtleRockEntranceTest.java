package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import linksawakening.save.SaveRamStore;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.EntityRomConstants;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@RequiresRom
final class TurtleRockEntranceTest {
    @Test
    void frogSongWakesTheHeadAndItsDefeatOpensTheDungeonApproach(@TempDir Path dir) throws Exception {
        var save = dir.resolve("turtle.sav");
        var outside = new Warp(0, 0, 0x10, 88, 80, -1);
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            var store = SaveRamStore.open(save);
            store.createNewGame(0, new int[] {1, 0, 0, 0, 0});
            game.saveState().saveRamStore = store;
            game.state().screens().selectSaveSlot(0);
            game.debugTeleport(outside);
            var d = game.diagnostics();
            var player = d.playerState();
            player.inventory().setItemB(9);
            player.inventory().setItemA(1);
            player.equipmentLevels().setSwordLevel(1);
            player.progression().setOcarinaSongFlags(7);
            player.progression().setSelectedSongIndex(0);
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
            d.link().position().setRoomEntryRomPosition(88, 80);
            player.progression().setSelectedSongIndex(2);
            game.headlessFrame();
            game.headlessButton("b", true);
            game.headlessFrame();
            game.headlessButton("b", false);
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
                        .anyMatch(
                                e -> e.type() == EntityRomConstants.ENTITY_TURTLE_ROCK_HEAD && e.sourceLoadOrder() < 0))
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
            assertEquals(24, player.vitals().health());
            game.headlessButton("up", true);
            for (int frame = 0; frame < 220 && rooms.rooms().requireActiveRoom().mapId() != 7; frame++)
                game.headlessFrame();
            assertEquals(0x5d, rooms.rooms().requireActiveRoom().roomId());
            game.headlessButton("up", false);
            for (int i = 0; i < 120; i++) game.headlessFrame();
            game.flows().saves().saveCurrentPlayerState();
        }
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessIntro();
            var reopened = SaveRamStore.open(save);
            game.saveState().saveRamStore = reopened;
            game.flows().saves().startSavedGame(reopened.readSlot(0));
            var rooms = game.diagnostics().roomSession();
            game.debugTeleport(outside);
            for (int i = 0; i < 16; i++) game.headlessFrame();
            assertEquals(0x20, rooms.dungeon().overworldRoomStatusSnapshot()[0x10] & 0x20);
            assertTrue(rooms.rooms().requireActiveRoom().entities().loadedEntities().stream()
                    .noneMatch(e -> e.type() == EntityRomConstants.ENTITY_TURTLE_ROCK_HEAD));
        }
    }
}
