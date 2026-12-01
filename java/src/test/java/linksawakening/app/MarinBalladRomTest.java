package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import linksawakening.state.InventoryItem;
import linksawakening.testing.RequiresRom;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@RequiresRom
final class MarinBalladRomTest {
    @ParameterizedTest
    @ValueSource(ints = {0x92, 0xDC})
    void earnAndPlayBallad(int room) throws Exception {
        var h = TradeSequenceHarness.start();
        var game = h.game;
        try (game) {
            var player = h.d().playerState();
            var session = h.d().roomSession();
            player.equipmentLevels().setSwordLevel(1);
            player.inventory().setItemB(InventoryItem.OCARINA.romValue());
            player.progression().setOcarinaSongFlags(2);
            player.progression().setSelectedSongIndex(1);
            boolean village = room == 0xDC;
            player.progression().setMarinInAnimalVillage(village);
            session.story().setTarinFlag(2);
            session.rooms().loadOverworld(room);
            h.d().link().position().setRoomEntryRomPosition(village ? 88 : 40, village ? 84 : 100);
            h.frames(20);
            h.game.headlessButton("up", true);
            h.frames(8);
            h.game.headlessButton("up", false);
            h.frames(2);
            h.press("a");
            assertTrue(h.showsDialog(4), h.lastComparison);
            h.finishDialog(0);
            h.frames(520);
            int pose = h.d().link().animation().romAnimationState();
            assertTrue(pose == 0x75 || pose == 0x76);
            assertTrue(h.runUntilDialog(1510));
            assertTrue(h.showsDialog(0x16));
            if (!village) {
                h.finishDialog(1);
                assertTrue(h.runUntilDialog(4));
                assertTrue(h.showsDialog(0x15));
                h.finishDialog(0);
                assertTrue(h.runUntilDialog(2030));
                assertTrue(h.showsDialog(0x16));
            }
            h.finishDialog(0);
            assertTrue(h.runUntilDialog(130));
            assertTrue(h.showsDialog(0x13));
            assertEquals(2, player.progression().ocarinaSongFlags());
            h.finishDialog(0);
            assertTrue(h.runUntilDialog(10));
            assertTrue(h.showsDialog(village ? 0x193 : 0x14));
            assertEquals(6, player.progression().ocarinaSongFlags());
            assertEquals(0, player.progression().selectedSongIndex());
            h.finishDialog(0);
            h.frames(24);
            if (!village) {
                var instruments = new byte[8];
                Arrays.fill(instruments, (byte) 3);
                session.dungeon().restoreDungeonProgressFlags(instruments);
                game.debugTeleport(new Warp(0, 0, 6, 88, 88, -1));
                h.frames(8);
            }
            h.press("b");
            assertTrue(session.transitions().ocarinaPlaying());
            if (!village) {
                h.frames(3100);
                assertEquals(0x10, session.dungeon().overworldRoomStatusSnapshot()[6] & 0x10);
                h.game.headlessButton("up", true);
                h.frames(72);
                h.game.headlessButton("up", false);
                assertEquals(8, session.rooms().mapId());
                assertEquals(0x70, session.rooms().currentRoomId());
            }
        }
    }
}
