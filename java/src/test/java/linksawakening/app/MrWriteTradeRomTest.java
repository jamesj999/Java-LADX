package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.security.MessageDigest;
import java.util.HexFormat;
import linksawakening.render.RenderScreen;
import linksawakening.testing.RequiresRom;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@RequiresRom
final class MrWriteTradeRomTest {
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void letterAtTheRealHouse(boolean refuseFirst) throws Exception {
        var h = TradeSequenceHarness.start();
        var game = h.game;
        try (game) {
            var rooms = h.d().roomSession().rooms();
            var progress = h.d().playerState().progression();
            progress.setTradeSequenceItem(9);
            rooms.loadOverworld(0x30);
            h.d().link().position().setRoomEntryRomPosition(120, 52);
            enterAndApproach(h);
            h.press("a");
            finish(h, 0x134, 0);
            h.frames(100);
            h.press("select");
            h.frames(2);
            assertEquals(RenderScreen.LETTER_PICTURE, game.renderer().currentRenderScreen());
            // PyBoy CGB, settled photograph. Compare all pixels at native channel precision.
            var frame = game.headlessFrame();
            var digest = MessageDigest.getInstance("SHA-256");
            for (int i = 0; i < frame.length; i += 4) {
                for (int channel = 0; channel < 3; channel++) digest.update((byte) ((frame[i + channel] & 255) >>> 3));
            }
            assertEquals(
                    "1a506781c28f7957695aa53a19a5c42b9761f9589440ede55a7ffc78b96f752f",
                    HexFormat.of().formatHex(digest.digest()));
            h.press(refuseFirst ? "b" : "start");
            finish(h, 0x135, refuseFirst ? 1 : 0);
            if (refuseFirst) {
                finish(h, 0x137, 1);
                assertEquals(9, progress.tradeSequenceItem());
                finish(h, 0x137, 0);
            }
            h.frames(8);
            assertEquals(10, progress.tradeSequenceItem());
            assertNotNull(h.entity(0xAF));
            finish(h, 0x136, 0);
            h.frames(40);
            assertEquals(0x20, h.d().roomSession().dungeon().indoorBRoomStatusSnapshot()[0xA8] & 0x20);
            hold(h, "up", 4);
            h.press("a");
            finish(h, 0x138, 0);
            h.frames(40);
            hold(h, "down", 90);
            h.frames(100);
            assertEquals(0x30, rooms.currentRoomId());
            enterAndApproach(h);
            h.press("a");
            finish(h, 0x139, 0);
            assertEquals(10, progress.tradeSequenceItem());
        }
    }

    private static void enterAndApproach(TradeSequenceHarness h) {
        hold(h, "up", 24);
        h.frames(110);
        assertEquals(0xA8, h.d().roomSession().rooms().currentRoomId());
        assertEquals(0x10, h.d().roomSession().rooms().mapId());
        var actor = h.entity(0x76);
        assertNotNull(actor);
        assertEquals(80, actor.x());
        assertEquals(64, actor.y());
        assertTrue(actor.spriteDefinition().supported());
        hold(h, "up", 58);
    }

    private static void hold(TradeSequenceHarness h, String button, int frames) {
        h.game.headlessButton(button, true);
        h.frames(frames);
        h.game.headlessButton(button, false);
        h.frames(2);
    }

    private static void finish(TradeSequenceHarness h, int id, int choice) {
        assertTrue(h.runUntilDialog(160), () -> "Expected " + Integer.toHexString(id));
        assertEquals(id, h.d().dialogController().romDialogId());
        h.finishDialog(choice);
    }
}
