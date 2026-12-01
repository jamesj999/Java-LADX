package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import linksawakening.app.screen.MarinBeachScreen;
import linksawakening.audio.sfx.SoundEffectNamespace;
import linksawakening.gameplay.GameplaySoundEvent;
import linksawakening.gameplay.GameplaySoundSink;
import linksawakening.save.SaveRamStore;
import linksawakening.testing.RequiresRom;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@RequiresRom
final class MarinJourneyRomTest {
    @Test
    void recruitWalkWithMarinAndOpenTheDesert(@TempDir Path directory) throws Exception {
        var h = TradeSequenceHarness.start();
        var game = h.game;
        try (game) {
            var path = directory.resolve("journey.sav");
            var store = SaveRamStore.open(path);
            store.createNewGame(0, new int[] {1, 0, 0, 0, 0});
            game.saveState().saveRamStore = store;
            game.state().screens().selectSaveSlot(0);
            var session = h.d().roomSession();
            var rooms = session.rooms();
            var player = h.d().playerState();
            player.progression().setTradeSequenceItem(7);
            player.equipmentLevels().setSwordLevel(1);
            session.story().setTarinFlag(2);
            rooms.loadOverworld(0xF5);
            h.d().link().position().setRoomEntryRomPosition(88, 50);
            walk(h, "down", 25);
            dialog(h, 0x1D5, 0);
            playBeachConversation(h);
            dialog(h, 0x01F, 0);
            h.frames(24);
            assertTrue(session.story().followerFlags().marinFollowing());
            assertEquals(-1, h.entity(0xC1).sourceLoadOrder());
            assertEquals(
                    0x8F, rooms.activeRoomOrNull().entities().spriteSelection().sheetValues()[0]);
            int x = h.entity(0xC1).x();
            walk(h, "right", 32);
            assertTrue(h.entity(0xC1).x() > x);
            assertTrue(h.entity(0xC1).x() < h.d().link().position().romEntityX());

            walk(h, "left", 32);
            assertEquals(4, h.entity(0xC1).spriteVariant() & ~1);
            player.inventory().setItemB(linksawakening.state.InventoryItem.ROCS_FEATHER.romValue());
            h.press("b");
            h.frames(20);
            assertTrue(h.entity(0xC1).z() > 0);
            h.frames(48);

            // Stage only the approach. Crossing FC loads the walrus and its follower normally.
            rooms.loadOverworld(0xFC);
            h.d().link().position().setRoomEntryRomPosition(140, 72);
            walk(h, "right", 60);
            h.frames(70);
            assertEquals(0xFD, rooms.currentRoomId());
            assertNotNull(h.entity(0xC1));
            assertNotNull(h.entity(0xC4));
            walk(h, "right", 140);
            dialog(h, 0x1E1, 1);
            dialog(h, 0x1E4, 0);
            assertEquals(0, session.dungeon().overworldRoomStatusSnapshot()[0xFD] & 0x20);
            assertTrue(session.story().followerFlags().marinFollowing());
            walk(h, "left", 170);
            h.frames(60);
            assertEquals(0xFC, rooms.currentRoomId());
            walk(h, "right", 260);
            dialog(h, 0x1E1, 0);
            h.frames(4);
            h.press("start");
            assertTrue(h.d().inventoryMenu().isFullyClosed());
            int waiting = 0;
            while (!h.d().dialogController().isActive() && waiting < 1200) {
                h.frames(1);
                waiting++;
            }
            System.out.println("accepted wake, frames through splash dialog " + (waiting + 5));
            dialog(h, 0x1E2, 0);
            dialog(h, 0x1E3, 0);
            assertEquals(0x20, session.dungeon().overworldRoomStatusSnapshot()[0xFD] & 0x20);
            assertFalse(player.progression().marinInAnimalVillage());
            dialog(h, 0x1E5, 0);
            int elapsed = 0;
            while (!player.progression().marinInAnimalVillage() && elapsed++ < 32) h.frames(1);
            assertTrue(session.story().followerFlags().marinFollowing());
            assertTrue(player.progression().marinInAnimalVillage());
            elapsed = 0;
            while (session.story().followerFlags().marinFollowing() && elapsed++ < 240) h.frames(1);

            h.frames(3);
            assertTrue(player.progression().marinInAnimalVillage());
            assertFalse(session.story().followerFlags().marinFollowing());
            assertNull(h.entity(0xC1));
            walk(h, "right", 140);
            h.frames(70);
            assertEquals(0xFE, rooms.currentRoomId());
            h.press("start+a+b+select");
            h.frames(44);
            h.press("down");
            h.frames(1);
            h.press("a");
            h.frames(1);
            var reopened = SaveRamStore.open(path);
            var saved = reopened.readSlot(0);
            assertTrue(saved.marinInAnimalVillage());
            assertFalse(saved.followerFlags().marinFollowing());
            assertEquals(0x20, saved.overworldRoomStatus()[0xFD] & 0x20);
            game.saveState().saveRamStore = reopened;
            game.flows().router().startFileSelection();
            h.press("a");
            h.frames(60);
            assertTrue(player.progression().marinInAnimalVillage());
            assertFalse(session.story().followerFlags().marinFollowing());
            rooms.loadOverworld(0xFD);
            h.frames(3);
            assertNull(h.entity(0xC4));
            rooms.loadOverworld(0xDC);
            h.frames(24);
            assertEquals(88, h.entity(0x3E).x());
            assertEquals(64, h.entity(0x3E).y());
        }
    }

    @Test
    void sleepyWalrusBlocksLinkAndDecliningAtShoreKeepsMarinThere() throws Exception {
        var h = TradeSequenceHarness.start();
        var game = h.game;
        try (game) {
            var rooms = h.d().roomSession().rooms();
            var p = h.d().playerState().progression();
            p.setTradeSequenceItem(6);
            rooms.loadOverworld(0xF5);
            h.frames(6);
            assertNull(h.entity(0xC1));
            rooms.loadOverworld(0xFD);
            h.d().link().position().setRoomEntryRomPosition(104, 72);
            walk(h, "right", 100);
            assertEquals(0xFD, rooms.currentRoomId());
            h.press("a");
            dialog(h, 0x1E0, 0);
            p.setTradeSequenceItem(7);
            rooms.loadOverworld(0xF5);
            h.d().link().position().setRoomEntryRomPosition(88, 48);
            walk(h, "down", 32);
            dialog(h, 0x1D5, 1);
            dialog(h, 0x1D6, 0);
            h.frames(120);
            assertFalse(h.d().roomSession().story().followerFlags().marinFollowing());
            assertNotNull(h.entity(0xC1));
            assertFalse(rooms.scriptedInteractionLocked());
        }
    }

    private static void playBeachConversation(TradeSequenceHarness h) {
        var game = h.game;
        for (int i = 0; i < 4 && !(game.state().screens().currentScreen() instanceof MarinBeachScreen); i++)
            h.frames(1);
        var beach =
                assertInstanceOf(MarinBeachScreen.class, game.state().screens().currentScreen());
        assertEquals(0x4E, game.services().audio().gameplayMusicController().currentTrackId());
        var dialogs = new ArrayList<Integer>();
        var verified = new HashSet<Integer>();
        var sounds = recordBeachSounds(game);
        int previous = -1, age = 0;
        for (int i = 0; i < 4000 && game.state().screens().currentScreen() == beach; i++) {
            int phase = beach.subtype();
            if (phase != previous) age = 0;
            int id = beach.dialogId();
            if (id >= 0 && (dialogs.isEmpty() || dialogs.getLast() != id)) dialogs.add(id);
            game.headlessButton("a", id >= 0 && i % 13 < 5);
            // One frame in each view paired with an original-ROM capture in the evidence.
            if ((phase == 5 && age == 248)
                    || (phase == 6 && age == 77)
                    || (phase == 7 && age == 48)
                    || (phase == 8 && age == 37)) {
                int expected =
                        switch (phase) {
                            case 5 -> 1756009075;
                            case 6 -> -1810854332;
                            case 7 -> -2129551140;
                            default -> 817306909;
                        };
                assertEquals(phase == 5 ? 237 : 0, beach.scrollY());
                assertEquals(expected, java.util.Arrays.hashCode(game.headlessFrame()), "beach subtype " + phase);
                verified.add(phase);
            } else SessionTestAccess.step(game);
            previous = phase;
            age++;
        }
        game.headlessButton("a", false);
        assertInstanceOf(
                linksawakening.app.screen.GameplayScreen.class,
                game.state().screens().currentScreen());
        assertEquals(Set.of(5, 6, 7, 8), verified);
        assertEquals(List.of(0x1D8, 0x1D9, 0x1DA, 0x1DB, 0x1DC), dialogs);
        assertTrue(sounds.getOrDefault(SoundEffectNamespace.JINGLE, Set.of()).contains(0x21));
        assertTrue(sounds.getOrDefault(SoundEffectNamespace.NOISE, Set.of()).contains(0x0F));
        assertTrue(h.d().roomSession().story().followerFlags().marinFollowing());
    }

    private static void walk(TradeSequenceHarness h, String direction, int frames) {
        h.game.headlessButton(direction, true);
        h.frames(frames);
        h.game.headlessButton(direction, false);
    }

    private static void dialog(TradeSequenceHarness h, int id, int choice) {
        assertTrue(
                h.runUntilDialog(1250),
                () -> "missing " + Integer.toHexString(id) + " at "
                        + h.d().link().position().romEntityX() + ","
                        + h.d().link().position().romEntityY());
        System.out.println("dialog " + Integer.toHexString(id) + " at "
                + h.d().headlessState().frame());
        assertEquals(id, h.d().dialogController().romDialogId());
        h.finishDialog(choice);
    }

    private static Map<SoundEffectNamespace, Set<Integer>> recordBeachSounds(GameSession game) {
        var sounds = new EnumMap<SoundEffectNamespace, Set<Integer>>(SoundEffectNamespace.class);
        var output = game.gameplaySounds().sink();
        game.gameplaySounds().replace(new GameplaySoundSink() {
            @Override
            public void play(GameplaySoundEvent event) {
                output.play(event);
            }

            @Override
            public void playRomSound(SoundEffectNamespace channel, int id) {
                sounds.computeIfAbsent(channel, ignored -> new HashSet<>()).add(id);
                output.playRomSound(channel, id);
            }
        });
        return sounds;
    }
}
