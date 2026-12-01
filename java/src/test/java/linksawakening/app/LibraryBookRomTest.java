package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import linksawakening.render.RenderScreen;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.save.SaveRamStore;
import linksawakening.testing.RequiresRom;
import linksawakening.testing.TestRom;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@RequiresRom
final class LibraryBookRomTest {
    @Test
    void darkSecretsEarnsOnePersistentRoute(@TempDir Path directory) throws Exception {
        var h = TradeSequenceHarness.start();
        try (var game = h.game) {
            enterAndApproach(h, 136);
            var progress = h.d().playerState().progression();
            var dungeon = h.d().roomSession().dungeon();
            progress.setTradeSequenceItem(14);
            read(h, 0x20D, 1);
            h.frames(36);
            assertFalse(h.d().dialogController().isActive());
            assertEquals(0, dungeon.indoorARoomStatusSnapshot()[0xFA] & 0x20);
            progress.setTradeSequenceItem(13);
            read(h, 0x20D, 0);
            finish(h, 0x20E, 0);
            progress.setTradeSequenceItem(14);
            progress.setExchangingTradeSequenceItem(1);
            read(h, 0x20D, 0);
            finish(h, 0x20E, 0);
            assertEquals(0, dungeon.indoorARoomStatusSnapshot()[0xFA] & 0x20);

            progress.setExchangingTradeSequenceItem(0);
            read(h, 0x20D, 0);
            assertTrue(h.runUntilDialog(60));
            int offset = dungeon.eggMazeSequenceOffset();
            int dialog = 0x217 + offset / 8;
            assertEquals(dialog, h.d().dialogController().romDialogId());
            assertVisibleRoute(h, offset);
            h.finishDialog(0);
            assertEquals(0x20, dungeon.indoorARoomStatusSnapshot()[0xFA] & 0x20);
            read(h, 0x20D, 0);
            finish(h, dialog, 0);

            var path = directory.resolve("library.sav");
            var store = SaveRamStore.open(path);
            store.createNewGame(0, new int[] {1, 0, 0, 0, 0});
            game.saveState().saveRamStore = store;
            game.state().screens().selectSaveSlot(0);
            game.flows().saves().saveCurrentPlayerState();
            var saved = SaveRamStore.open(path).readSlot(0);
            assertEquals(offset, saved.eggMazeSequenceOffset());
            dungeon.setEggMazeSequenceOffset(offset ^ 0x18);
            game.flows().saves().startSavedGame(saved);
            assertEquals(offset, dungeon.eggMazeSequenceOffset());
            enterAndApproach(h, 136);
            read(h, 0x20D, 0);
            assertTrue(h.runUntilDialog(60));
            assertEquals(dialog, h.d().dialogController().romDialogId());
            List<String> route = assertVisibleRoute(h, offset);
            h.finishDialog(0);
            EggMazeGameplayTest.walkFromOpenEgg(game, route);
        }
    }

    @Test
    void readsOrdinaryBookAndOpensIslandMap() throws Exception {
        var h = TradeSequenceHarness.start();
        try (var game = h.game) {
            enterAndApproach(h, 56);
            read(h, 0x208, 0);
            finish(h, 0x209, 0);
            enterAndApproach(h, 104);
            read(h, 0x20C, 0);
            h.frames(60);
            assertEquals(RenderScreen.WORLD_MAP, game.renderer().currentRenderScreen());
            h.press("b");
            h.frames(60);
            assertEquals(RenderScreen.OVERWORLD, game.renderer().currentRenderScreen());
            assertEquals(0xFA, h.d().roomSession().rooms().currentRoomId());
        }
    }

    private static List<String> assertVisibleRoute(TradeSequenceHarness h, int offset) throws Exception {
        var arrows = new StringBuilder();
        try (var stream = TestRom.open()) {
            var rom = Rom.of(stream.readAllBytes());
            // ROM charmap order for DIRECTION_RIGHT, LEFT, UP, DOWN.
            char[] glyphs = {0xF3, 0xF2, 0xF0, 0xF1};
            for (int direction : rom.u8Table(RomSymbols.WindFishEggMazeSequence.plus(offset), 8)) {
                arrows.append(glyphs[direction]).append(' ');
            }
        }
        var dialog = h.d().dialogController();
        for (int frame = 0; frame < 1000 && dialog.isActive(); frame++) {
            if (dialog.visibleText().contains(arrows)) {
                var route = new ArrayList<String>();
                for (char glyph : dialog.visibleText().toCharArray()) {
                    switch (glyph) {
                        case 0xF0 -> route.add("up");
                        case 0xF1 -> route.add("down");
                        case 0xF2 -> route.add("left");
                        case 0xF3 -> route.add("right");
                    }
                }
                assertEquals(8, route.size());
                return route;
            }
            if (dialog.isWaitingForPageAdvance()) h.press("a");
            h.frames(1);
        }
        return fail("Expected eight visible arrows matching the selected WindFishEggMazeSequence entry");
    }

    private static void enterAndApproach(TradeSequenceHarness h, int x) {
        h.game.debugTeleport(new Warp(0, 0, 0xB0, 56, 56, -1));
        h.frames(20);
        hold(h, "up", 40);
        h.frames(120);
        assertEquals(0xFA, h.d().roomSession().rooms().currentRoomId());
        hold(h, "up", 10);
        int dx = x - h.d().link().position().romEntityX();
        hold(h, dx > 0 ? "right" : "left", Math.abs(dx));
        hold(h, "up", 18);
    }

    private static void hold(TradeSequenceHarness h, String button, int frames) {
        h.game.headlessButton(button, true);
        h.frames(frames);
        h.game.headlessButton(button, false);
        h.frames(2);
    }

    private static void read(TradeSequenceHarness h, int prompt, int choice) {
        h.frames(36);
        h.press("a");
        finish(h, prompt, choice);
    }

    private static void finish(TradeSequenceHarness h, int id, int choice) {
        assertTrue(
                h.runUntilDialog(100),
                () -> "Expected " + Integer.toHexString(id) + " at "
                        + h.d().link().position().romEntityX() + ","
                        + h.d().link().position().romEntityY());
        assertEquals(id, h.d().dialogController().romDialogId());
        h.finishDialog(choice);
    }
}
