package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_F2;
import static org.lwjgl.glfw.GLFW.GLFW_PRESS;

import linksawakening.config.AppConfig;
import linksawakening.testing.RequiresRom;
import linksawakening.testing.TestRom;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class VillageRoomResourceSessionTest {
    @Test
    void productionFramesApplyDebitsAndRetainTheConfirmedChoiceInTheShopRoom() throws Exception {
        try (var rom = TestRom.open()) {
            assertNotNull(rom);
        }
        try (var game = new GameSession((pcm, sampleRate) -> {})) {
            game.initializeHeadlessIntro();
            game.state().options().replace(AppConfig.parse("{\"debugEnabled\":true}"));
            game.onKeyEvent(GLFW_KEY_F2, GLFW_PRESS);
            game.debugTeleport(new Warp(Warp.CATEGORY_INDOOR, 0x10, 0xA1, 72, 96, -1));
            var diagnostics = game.diagnostics();
            assertEquals(0xA1, diagnostics.roomSession().rooms().currentRoomId());
            var wallet = diagnostics.playerState().wallet();
            wallet.setRupees(100);
            wallet.queueRupeeDebit(63);

            var dialog = diagnostics.dialogController();
            dialog.openPreformatted("Choose?<ask>");
            game.frameClock().seed(1);
            game.headlessFrame();
            assertEquals(100, wallet.rupees());
            for (int frame = 0; frame < 32 && !dialog.isChoicePrompt(); frame++) game.headlessFrame();
            assertTrue(dialog.isChoicePrompt());
            int rupeesBeforeSelection = wallet.rupees();
            game.frameClock().seed(1);
            game.headlessButton("right", true);
            game.headlessFrame();
            game.headlessButton("right", false);
            assertEquals(1, dialog.choiceSelectionIndex());
            assertEquals(rupeesBeforeSelection - 2, wallet.rupees());

            game.headlessButton("a", true);
            game.headlessFrame();
            game.headlessButton("a", false);
            game.headlessButton("left", true);
            game.headlessFrame();
            game.headlessButton("left", false);
            assertTrue(dialog.isActive());
            assertFalse(dialog.isChoicePrompt());
            assertEquals(1, dialog.choiceSelectionIndex());
            assertEquals(rupeesBeforeSelection - 2, wallet.rupees());
        }
    }
}
