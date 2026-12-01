package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.app.screen.GameplayScreen;
import linksawakening.app.screen.RoomPictureScreen;
import linksawakening.state.InventoryItem;
import linksawakening.testing.RequiresRom;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class AncientMuralTest {
    @Test
    void readingInTheDarkDoesNotMarkTheShrine() {
        try (var game = approach()) {
            hold(game, "up", 200);
            hold(game, "a", 2);
            assertEquals(0xE6, game.diagnostics().dialogController().romDialogId());
            assertEquals(0, shrineFlag(game));
        }
    }

    static void readLitMuralAndHearOwl(GameSession game) throws Exception {
        var d = game.diagnostics();
        var rooms = d.roomSession().rooms();
        game.headlessButton("up", true);
        for (int i = 0; i < 240; i++) {
            SessionTestAccess.step(game);
            if (rooms.currentRoomId() == 0x6F
                    && !d.scrollController().isActive()
                    && d.link().position().romEntityY() <= 99) break;
        }
        game.headlessButton("up", false);
        SessionTestAccess.step(game);
        assertEquals(0x6F, rooms.currentRoomId());
        hold(game, "left", 12);
        hold(game, "b", 2);
        waitFrames(game, 48);
        assertEquals(0xAC, rooms.requireActiveRoom().roomObjectsArea()[0x64]);
        assertEquals(0xAB, rooms.requireActiveRoom().roomObjectsArea()[0x67]);
        hold(game, "right", 22);
        hold(game, "b", 2);
        waitFrames(game, 45);
        assertEquals(0xAC, rooms.requireActiveRoom().roomObjectsArea()[0x67]);
        assertEquals(8, d.playerState().ammunition().magicPowderCount());
        hold(game, "left", 12);
        hold(game, "up", 85);
        assertEquals(0, shrineFlag(game));
        hold(game, "a", 2);
        var scene =
                assertInstanceOf(RoomPictureScreen.class, game.state().screens().currentScreen());
        assertEquals(0x10, shrineFlag(game));
        for (int i = 0; i < 300 && scene.dialogId() < 0; i++) SessionTestAccess.step(game);
        assertEquals(0xE7, scene.dialogId());
        for (int i = 0; i < 1800 && scene.subtype() != 5; i++) {
            game.headlessButton("a", scene.dialogId() >= 0 && i % 13 < 5);
            SessionTestAccess.step(game);
        }
        game.headlessButton("a", false);
        assertEquals(5, scene.subtype());
        var digest = java.security.MessageDigest.getInstance("SHA-256");
        byte[] rgba = game.headlessFrame();
        for (int i = 0; i < rgba.length; i += 4) {
            for (int channel = 0; channel < 3; channel++) {
                digest.update((byte) (Byte.toUnsignedInt(rgba[i + channel]) >> 3));
            }
        }
        assertEquals(
                "abba6877d6f525a31a71f178308ee1c337e5b5d6678e09d4bac6011a0761843b",
                java.util.HexFormat.of().formatHex(digest.digest()));
        hold(game, "start", 2);
        waitFrames(game, 100);
        assertInstanceOf(GameplayScreen.class, game.state().screens().currentScreen());
        assertEquals(0x6F, rooms.currentRoomId());
        assertEquals(0xAC, rooms.requireActiveRoom().roomObjectsArea()[0x64]);
        int y = d.link().position().romEntityY();
        hold(game, "down", 6);
        assertTrue(d.link().position().romEntityY() > y);
        game.headlessButton("down", true);
        for (int i = 0; i < 900 && rooms.currentRoomId() != 0xAC; i++) SessionTestAccess.step(game);
        game.headlessButton("down", false);
        assertEquals(0xAC, rooms.currentRoomId(), d.headlessState().toString());
        for (int i = 0; i < 360 && !d.dialogController().isActive(); i++) SessionTestAccess.step(game);
        assertEquals(0xC8, d.dialogController().romDialogId());
        for (int i = 0; i < 1600; i++) {
            game.headlessButton("a", d.dialogController().isActive() && i % 13 < 5);
            SessionTestAccess.step(game);
            if ((d.roomSession().dungeon().overworldRoomStatusSnapshot()[0xAC] & 0x20) != 0) break;
        }
        game.headlessButton("a", false);
        assertEquals(0x30, d.roomSession().dungeon().overworldRoomStatusSnapshot()[0xAC] & 0x30);
        waitFrames(game, 300);
        assertTrue(
                rooms.requireActiveRoom().entities().loadedEntities().stream().noneMatch(e -> e.type() == 0x41));
        int exitY = d.link().position().romEntityY();
        hold(game, "down", 8);
        assertTrue(d.link().position().romEntityY() > exitY);
    }

    private static GameSession approach() {
        var game = new GameSession((pcm, rate) -> {});
        game.initializeHeadlessNewGame();
        var d = game.diagnostics();
        var rooms = d.roomSession();
        var flags = rooms.dungeon();
        var indoor = flags.indoorBRoomStatusSnapshot();
        indoor[0x7F] = (byte) 0x9C;
        rooms.story()
                .restoreRoomStatuses(
                        flags.overworldRoomStatusSnapshot(),
                        flags.indoorARoomStatusSnapshot(),
                        indoor,
                        flags.colorDungeonRoomStatusSnapshot());
        d.playerState().equipmentLevels().setSwordLevel(1);
        d.playerState().progression().setFaceKeyCount(1);
        d.playerState().inventory().setItemB(InventoryItem.MAGIC_POWDER.romValue());
        d.playerState().ammunition().setMagicPowderCount(10);
        game.debugTeleport(new Warp(1, 0x16, 0x7F, 80, 40, -1));
        return game;
    }

    private static int shrineFlag(GameSession game) {
        return game.diagnostics().roomSession().dungeon().overworldRoomStatusSnapshot()[0xAC] & 0x10;
    }

    private static void hold(GameSession game, String button, int frames) {
        game.headlessButton(button, true);
        waitFrames(game, frames);
        game.headlessButton(button, false);
        SessionTestAccess.step(game);
    }

    private static void waitFrames(GameSession game, int frames) {
        for (int i = 0; i < frames; i++) SessionTestAccess.step(game);
    }
}
