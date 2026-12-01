package linksawakening.app;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_MR_WRITE;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_TRADING_ITEM;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.testing.RequiresRom;
import org.junit.jupiter.api.Test;

@RequiresRom
final class ChristineTradeRomTest {
    @Test
    void walkInRefuseThenAcceptAndReceiveTheLetter() throws Exception {
        var h = TradeSequenceHarness.start();
        var game = h.game;
        try (game) {
            var progress = h.d().playerState().progression();
            var session = h.d().roomSession();
            progress.setTradeSequenceItem(8);
            h.d().playerState().equipmentLevels().setSwordLevel(1);
            session.rooms().loadOverworld(0xCD);
            h.d().link().position().setRoomEntryRomPosition(40, 80);
            walk(h, "up", 32);
            h.frames(120);
            assertEquals(0x10, session.rooms().mapId());
            assertEquals(0xD9, session.rooms().currentRoomId());
            assertEquals(0x37, session.entityState().entityDefaultMusicTrack());
            var actor = h.entity(ENTITY_MR_WRITE);
            assertNotNull(actor);
            assertEquals(112, actor.x());
            assertEquals(80, actor.y());

            walk(h, "up", 44);
            walk(h, "right", 24);
            h.frames(6);
            assertPresentation(h, 3, 0x7E);
            h.press("a");
            assertTrue(h.showsDialog(0x167));
            h.finishDialog(1);
            assertTrue(h.runUntilDialog(12));
            assertTrue(h.showsDialog(0x169));
            h.finishDialog(0);
            h.frames(40);
            assertEquals(8, progress.tradeSequenceItem());
            assertNull(h.entity(ENTITY_TRADING_ITEM));

            h.press("a");
            assertTrue(h.showsDialog(0x167));
            h.finishDialog(0);
            assertTrue(h.runUntilDialog(12));
            assertTrue(h.showsDialog(0x168));
            assertEquals(8, progress.tradeSequenceItem());
            assertNull(h.entity(ENTITY_TRADING_ITEM));
            h.finishDialog(0);
            assertTrue(h.runUntilDialog(128));
            assertTrue(h.showsDialog(0x16A));
            assertEquals(9, progress.tradeSequenceItem());
            assertEquals(8, h.entity(ENTITY_TRADING_ITEM).spriteVariant());
            assertPresentation(h, 7, 0x7A);
            assertEquals(0, session.dungeon().indoorBRoomStatusSnapshot()[0xD9] & 0x20);
            h.finishDialog(0);
            h.frames(40);
            assertEquals(0x20, session.dungeon().indoorBRoomStatusSnapshot()[0xD9] & 0x20);
            assertNull(h.entity(ENTITY_TRADING_ITEM));
            walk(h, "right", 2);
            h.press("a");
            assertTrue(h.showsDialog(0x16B));
        }
    }

    @Test
    void earlierTradeItemGetsEtiquetteGreeting() throws Exception {
        var h = TradeSequenceHarness.start();
        var game = h.game;
        try (game) {
            h.d().playerState().progression().setTradeSequenceItem(7);
            h.d().roomSession().rooms().loadIndoorFromSavedPosition(0x10, 0xD9, 0);
            h.d().link().position().setRoomEntryRomPosition(80, 80);
            h.frames(40);
            walk(h, "right", 24);
            h.press("a");
            assertTrue(h.showsDialog(0x166));
            assertEquals(7, h.d().playerState().progression().tradeSequenceItem());
        }
    }

    private static void assertPresentation(TradeSequenceHarness h, int pose, int tile) {
        var actor = h.entity(ENTITY_MR_WRITE);
        assertEquals(pose, actor.spriteVariant());
        var parts = actor.spriteDefinition().dynamicVariant(pose);
        assertEquals(6, parts.size());
        assertEquals(24, parts.get(4).xOffset());
        assertEquals(8, parts.get(4).yOffset());
        assertEquals(tile, parts.get(4).oam().tile());
    }

    private static void walk(TradeSequenceHarness h, String direction, int frames) {
        h.game.headlessButton(direction, true);
        h.frames(frames);
        h.game.headlessButton(direction, false);
        h.frames(1);
    }
}
