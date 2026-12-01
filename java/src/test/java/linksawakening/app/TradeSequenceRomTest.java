package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import linksawakening.save.SaveRamStore;
import linksawakening.state.Direction;
import linksawakening.testing.RequiresRom;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Trading-sequence steps driven through production room loading, dialogs, inventory and saves. */
@RequiresRom
final class TradeSequenceRomTest {
    private static final int ENTITY_TRADING_ITEM = 0xAF;
    private static final int MAP_CAVE_B = 0x0A;

    private static void talkFromBelow(TradeSequenceHarness h, int type, int distance) {
        h.frames(0x18);
        var npc = h.entity(type);
        assertNotNull(npc);
        assertTrue(npc.spriteDefinition().supported());
        h.d().link().position().setRoomEntryRomPosition(npc.x(), npc.y() + distance);
        h.d().link().animation().setDirection(Direction.UP.javaIndex());
        h.press("a");
    }

    private static void expectDialog(TradeSequenceHarness h, int id) {
        assertTrue(h.runUntilDialog(300), () -> "Missing dialog " + Integer.toHexString(id));
        assertTrue(h.showsDialog(id), () -> "Expected dialog " + Integer.toHexString(id) + ": " + h.lastComparison);
    }

    @Test
    void papahlsWifeExchangesTheDollOnlyAfterLinkAccepts() throws Exception {
        var h = TradeSequenceHarness.start();
        var rooms = h.d().roomSession().rooms();
        var progress = h.d().playerState().progression();
        progress.setTradeSequenceItem(1);
        rooms.loadIndoorFromSavedPosition(0x10, 0xA6, 0);
        talkFromBelow(h, 0x74, 16);
        expectDialog(h, 0x12B);
        h.finishDialog(1);
        expectDialog(h, 0x127);
        assertEquals(1, progress.tradeSequenceItem());
        h.finishDialog(0);
        talkFromBelow(h, 0x74, 16);
        expectDialog(h, 0x12B);
        h.finishDialog(0);
        expectDialog(h, 0x128);
        assertEquals(2, progress.tradeSequenceItem());
        h.finishDialog(0);
        expectDialog(h, 0x129);
        h.finishDialog(0);
        rooms.loadIndoorFromSavedPosition(0x10, 0xA6, 0);
        talkFromBelow(h, 0x74, 16);
        expectDialog(h, 0x12C);
    }

    @Test
    void kikiBuildsACrossableBridgeAndLeavesTheStick(@TempDir Path directory) throws Exception {
        var h = TradeSequenceHarness.start();
        try (var game = h.game) {
            var player = h.d().playerState().progression();
            var rooms = h.d().roomSession().rooms();
            player.setTradeSequenceItem(4);
            player.setHasFlippers(false);
            game.debugTeleport(new Warp(0, 0, 0x7B, 88, 96, -1));
            var room = rooms.requireActiveRoom();
            for (int row = 1; row <= 3; row++) assertEquals(0xD7 + row, room.roomObjectsArea()[0x11 + row * 16 + 4]);
            talkFromBelow(h, 0xAD, 16);
            expectDialog(h, 0x165);
            h.finishDialog(1);
            expectDialog(h, 0x161);
            assertEquals(4, player.tradeSequenceItem());
            h.finishDialog(0);
            talkFromBelow(h, 0xAD, 16);
            expectDialog(h, 0x165);
            h.finishDialog(0);
            expectDialog(h, 0x162);
            h.finishDialog(0);
            int peak = 0, mask = 0;
            for (int frame = 0; frame < 600 && !h.d().dialogController().isActive(); frame++) {
                h.frames(1);
                peak = Math.max(peak, (int) rooms.activeRoomOrNull().entities().loadedEntities().stream()
                        .filter(e -> e.type() == 0xAD)
                        .count());
                int next = 0;
                for (int row = 1; row <= 3; row++) if (room.tileIds()[row * 2 * 20 + 8] == 0x0C) next |= 1 << (row - 1);
                if (next != mask) {
                    assertEquals(mask == 0 ? 1 : mask == 1 ? 5 : 7, next);
                    for (int row = 1; row <= 3; row++) assertEquals(0xDB, room.roomObjectsArea()[0x11 + row * 16 + 4]);
                    mask = next;
                }
            }
            expectDialog(h, 0x163);
            assertEquals(8, peak);
            assertEquals(7, mask);
            assertEquals(5, player.tradeSequenceItem());
            assertEquals(1, player.exchangingTradeSequenceItem());
            h.finishDialog(0);
            var stick = h.entity(ENTITY_TRADING_ITEM);
            h.d().link().position().setRoomEntryRomPosition(stick.x(), stick.y());
            expectDialog(h, 0x164);
            h.finishDialog(0);
            h.frames(32);
            assertEquals(0, player.exchangingTradeSequenceItem());
            h.d().link().position().setRoomEntryRomPosition(72, 82);
            crossKikiBridge(h);
            var save = directory.resolve("bridge.sav");
            var store = SaveRamStore.open(save);
            store.createNewGame(0, new int[] {1, 0, 0, 0, 0});
            game.saveState().saveRamStore = store;
            game.state().screens().selectSaveSlot(0);
            game.flows().saves().saveCurrentPlayerState();
            var saved = SaveRamStore.open(save).readSlot(0);
            assertEquals(0x30, saved.overworldRoomStatus()[0x7B] & 0x30);
            game.flows().saves().startSavedGame(saved);
            game.debugTeleport(new Warp(0, 0, 0x7B, 72, 82, -1));
            h.frames(12);
            assertNull(h.entity(0xAD));
            assertNull(h.entity(ENTITY_TRADING_ITEM));
            for (int row = 1; row <= 3; row++)
                assertEquals(0xDB, rooms.requireActiveRoom().gbcOverlay()[row * 10 + 4]);
            crossKikiBridge(h);
            assertEquals(5, player.tradeSequenceItem());
        }
    }

    private static void crossKikiBridge(TradeSequenceHarness h) {
        var rooms = h.d().roomSession().rooms();
        h.game.headlessButton("up", true);
        for (int frame = 0; frame < 160 && rooms.currentRoomId() == 0x7B; frame++) h.frames(1);
        h.game.headlessButton("up", false);
        assertEquals(0x6B, rooms.currentRoomId());
        h.frames(96); // Finish the scroll before saving on the north bank.
    }

    @Test
    void tarinAndTheHiveLeaveACollectableHoneycombAcrossRoomEntries() throws Exception {
        var h = TradeSequenceHarness.start();
        try (var game = h.game) {
            var session = h.d().roomSession();
            var player = h.d().playerState().progression();
            var flags = session.dungeon().dungeonProgressFlagsSnapshot();
            flags[2] = 0;
            session.dungeon().restoreDungeonProgressFlags(flags);
            player.setTradeSequenceItem(5);
            var entry = new Warp(0, 0, 0x87, 96, 104, -1);
            game.debugTeleport(entry);
            h.frames(24);
            assertNull(h.entity(0xB4));
            assertNotNull(h.entity(0xB3));
            flags[2] = 2;
            session.dungeon().restoreDungeonProgressFlags(flags);
            game.debugTeleport(entry);
            talkFromBelow(h, 0xB4, 16);
            expectDialog(h, 0x1C0);
            h.finishDialog(1);
            expectDialog(h, 0x1C2);
            assertEquals(0, session.dungeon().overworldRoomStatusSnapshot()[0x87] & 0x60);
            assertEquals(5, player.tradeSequenceItem());
            assertEquals(0, player.exchangingTradeSequenceItem());
            h.finishDialog(0);
            talkFromBelow(h, 0xB4, 16);
            expectDialog(h, 0x1C0);
            h.finishDialog(0);
            int peak = 0;
            boolean reachedHive = false, fledWithBees = false;
            for (int i = 0; i < 820 && h.entity(0xB4) != null; i++) {
                h.frames(1);
                var actors = session.rooms().requireActiveRoom().entities().loadedEntities();
                peak = Math.max(peak, (int)
                        actors.stream().filter(e -> e.type() == 0xB3).count());
                var tarin = h.entity(0xB4);
                if (tarin != null && tarin.x() == 93 && tarin.y() == 70) reachedHive = true;
                if (tarin != null && tarin.x() < 40 && peak == 7) {
                    fledWithBees |=
                            actors.stream().anyMatch(e -> e.type() == 0xB3 && e.sourceLoadOrder() < 0 && e.x() < 40);
                }
            }
            assertEquals(7, peak); // One hive plus six bees.
            assertTrue(reachedHive);
            assertTrue(fledWithBees);
            assertNull(h.entity(0xB4));
            h.frames(120);
            var fallen = h.entity(0xB3);
            assertEquals(80, fallen.x());
            assertEquals(72, fallen.y());
            assertEquals(0, fallen.z());
            assertEquals(0x40, session.dungeon().overworldRoomStatusSnapshot()[0x87] & 0x60);
            assertEquals(5, player.tradeSequenceItem());
            assertEquals(2, player.exchangingTradeSequenceItem());

            game.debugTeleport(entry);
            h.frames(32);
            assertNull(h.entity(0xB4));
            fallen = h.entity(0xB3);
            assertEquals(72, fallen.y());
            h.d().link().position().setRoomEntryRomPosition(fallen.x(), fallen.y());
            expectDialog(h, 0x1C1);
            assertEquals(6, player.tradeSequenceItem());
            assertEquals(0, player.exchangingTradeSequenceItem());
            h.finishDialog(0);
            h.frames(32);
            assertEquals(0x60, session.dungeon().overworldRoomStatusSnapshot()[0x87] & 0x60);
            game.debugTeleport(entry);
            h.frames(32);
            assertNull(h.entity(0xB3));
            assertNull(h.entity(0xB4));
            assertNull(h.entity(ENTITY_TRADING_ITEM));
        }
    }

    @Test
    void chefAndMountainPapahlTradeThroughTheirPlacedActorsAndItemPickups() throws Exception {
        var h = TradeSequenceHarness.start();
        var player = h.d().playerState().progression();
        var rooms = h.d().roomSession().rooms();
        player.setTradeSequenceItem(6);
        rooms.loadIndoorFromSavedPosition(0x10, 0xD7, 0);
        talkFromBelow(h, 0xB5, 0x20);
        expectDialog(h, 0x1CF);
        h.finishDialog(1);
        expectDialog(h, 0x1D1);
        assertEquals(6, player.tradeSequenceItem());
        h.finishDialog(0);
        talkFromBelow(h, 0xB5, 0x20);
        expectDialog(h, 0x1CF);
        h.finishDialog(0);
        expectDialog(h, 0x1D0);
        assertEquals(7, player.tradeSequenceItem());
        h.finishDialog(0);
        expectDialog(h, 0x1D2);
        h.finishDialog(0);
        assertEquals(0x20, h.d().roomSession().dungeon().indoorBRoomStatusSnapshot()[0xD7] & 0x20);

        rooms.loadOverworld(0x19);
        talkFromBelow(h, 0xB6, 0x10);
        expectDialog(h, 0x170);
        h.finishDialog(0);
        expectDialog(h, 0x172);
        assertEquals(7, player.tradeSequenceItem());
        h.finishDialog(0);
        expectDialog(h, 0x173);
        assertEquals(8, player.tradeSequenceItem());
        h.finishDialog(0);
        expectDialog(h, 0x174);
        h.finishDialog(0);
        h.frames(16);
        assertEquals(0x20, h.d().roomSession().dungeon().overworldRoomStatusSnapshot()[0x19] & 0x20);
        rooms.loadOverworld(0x19);
        h.frames(3);
        assertNull(h.entity(0xB6));
        rooms.loadIndoorFromSavedPosition(0x10, 0xA6, 0);
        talkFromBelow(h, 0xB6, 0x10);
        expectDialog(h, 0x176);
    }

    @Test
    void bridgeDiveAndBothTradesProduceTheSavedScale(@TempDir Path directory) throws Exception {
        var h = TradeSequenceHarness.start();
        try (var game = h.game) {
            var player = h.d().playerState().progression();
            var rooms = h.d().roomSession().rooms();
            var link = h.d().link();
            player.setTradeSequenceItem(0x0B);
            player.setHasFlippers(true);
            game.debugTeleport(new Warp(0, 0, 0xEA, 0x68, 0x30, -1));
            h.frames(36);
            assertTrue(link.motion().isSwimming());
            h.press("b");
            for (int i = 0; i < 120 && rooms.currentRoomId() == 0xEA; i++) h.frames(1);
            assertEquals(Warp.CATEGORY_SIDESCROLL, rooms.mapCategory());
            assertEquals(0xF5, rooms.currentRoomId());
            h.frames(40);

            // Place Link on the raft facing the fisherman, then use normal action edges.
            var fisherman = h.entity(0xB8);
            link.position().setRoomEntryRomPosition(fisherman.x() + 12, fisherman.y());
            h.frames(6);
            link.animation().setDirection(Direction.LEFT.javaIndex());
            h.press("a");
            expectDialog(h, 0x1E8);
            h.finishDialog(1);
            expectDialog(h, 0x1EA);
            assertEquals(0x0B, player.tradeSequenceItem());
            h.finishDialog(0);
            h.frames(24);
            link.animation().setDirection(Direction.LEFT.javaIndex());
            h.press("a");
            expectDialog(h, 0x1E8);
            h.finishDialog(0);
            expectDialog(h, 0x1E9);
            assertEquals(1, player.exchangingTradeSequenceItem());
            h.finishDialog(0);
            expectDialog(h, 0x1EB);
            assertEquals(0x0B, player.tradeSequenceItem());
            h.finishDialog(0);
            for (int i = 0; i < 64 && h.entity(0x54) == null; i++) h.frames(1);
            assertNotNull(h.entity(0x54));
            assertEquals(0x0C, player.tradeSequenceItem());
            expectDialog(h, 0x1EC);
            assertEquals(0x0B, h.entity(ENTITY_TRADING_ITEM).spriteVariant());
            assertEquals(0x6C, link.animation().romAnimationState());
            h.finishDialog(0);
            h.frames(20);
            assertEquals(0, player.exchangingTradeSequenceItem());
            assertEquals(0x20, h.d().roomSession().dungeon().indoorBRoomStatusSnapshot()[0xF5] & 0x20);

            game.debugTeleport(new Warp(0, 0, 0xC9, 0x78, 0x70, -1));
            talkFromBelow(h, 0xB7, 0x10);
            expectDialog(h, 0x1F2);
            h.finishDialog(1);
            expectDialog(h, 0x1F4);
            assertEquals(0x0C, player.tradeSequenceItem());
            h.finishDialog(0);
            talkFromBelow(h, 0xB7, 0x10);
            expectDialog(h, 0x1F2);
            h.finishDialog(0);
            expectDialog(h, 0x1F3);
            assertEquals(0x0C, player.tradeSequenceItem());
            h.finishDialog(0);
            expectDialog(h, 0x1F5);
            assertEquals(0x0C, h.entity(ENTITY_TRADING_ITEM).spriteVariant());
            assertEquals(0x6C, link.animation().romAnimationState());
            assertEquals(
                    link.position().romEntityY() - 12,
                    h.entity(ENTITY_TRADING_ITEM).y());
            h.finishDialog(0);
            h.frames(450);
            assertNull(h.entity(0xB7));
            var path = directory.resolve("trade.sav");
            var store = SaveRamStore.open(path);
            store.createNewGame(0, new int[] {1, 0, 0, 0, 0});
            game.saveState().saveRamStore = store;
            game.state().screens().selectSaveSlot(0);
            game.flows().saves().saveCurrentPlayerState();
            var saved = SaveRamStore.open(path).readSlot(0);
            assertEquals(0x0D, saved.tradeSequenceItem());
            assertEquals(0x20, saved.indoorBRoomStatus()[0xF5] & 0x20);
            assertEquals(0x20, saved.overworldRoomStatus()[0xC9] & 0x20);
            game.flows().saves().startSavedGame(saved);
            assertEquals(0x0D, player.tradeSequenceItem());
            rooms.loadOverworld(0xC9);
            h.frames(6);
            assertNull(h.entity(0xB7));
        }
    }

    @Test
    void statueOpensThePassageAndLensCavePickupFinishesTheExchange() throws Exception {
        var h = TradeSequenceHarness.start();
        var player = h.d().playerState().progression();
        var rooms = h.d().roomSession().rooms();
        rooms.loadOverworld(0xE9);
        player.setTradeSequenceItem(0x0C);
        h.frames(4);
        var statue = h.entity(0xCE);
        h.d().link().position().setRoomEntryRomPosition(statue.x() + 0x18, statue.y());
        h.game.headlessButton("left", true);
        h.frames(32);
        h.game.headlessButton("left", false);
        h.frames(80);
        assertEquals(0xE9, rooms.currentRoomId(), "The statue blocks its stairs until the scale is placed");
        talkFromBelow(h, 0xCE, 0x10);
        expectDialog(h, 0x19C);
        h.finishDialog(0);
        player.setTradeSequenceItem(0x0D);
        int startX = h.entity(0xCE).x();
        talkFromBelow(h, 0xCE, 0x10);
        expectDialog(h, 0x116);
        assertEquals(0x0E, player.tradeSequenceItem());
        assertEquals(1, player.exchangingTradeSequenceItem());
        h.finishDialog(0);
        h.frames(0x60);
        assertEquals(startX - 0x10, h.entity(0xCE).x());
        rooms.loadOverworld(0xE9);
        h.frames(4);
        assertEquals(startX - 0x10, h.entity(0xCE).x());
        h.d().link()
                .position()
                .setRoomEntryRomPosition(startX + 0x18, h.entity(0xCE).y());
        h.game.headlessButton("left", true);
        h.frames(32);
        h.game.headlessButton("left", false);
        h.frames(100);
        assertEquals(0x98, rooms.currentRoomId(), "Walking onto the exposed stairs enters the cave");

        // Room 97 is through the north doorway of the entry room (MapLayout10).
        h.d().link().position().setRoomEntryRomPosition(0x48, 0x28);
        h.game.headlessButton("up", true);
        for (int i = 0; i < 80 && rooms.currentRoomId() == 0x98; i++) h.frames(1);
        h.game.headlessButton("up", false);
        h.frames(64);
        assertEquals(0x97, rooms.currentRoomId());
        h.frames(1);
        var item = h.entity(ENTITY_TRADING_ITEM);
        assertNotNull(item, "IndoorsB97Entities places the trading item");
        assertEquals(0x0D, item.spriteVariant(), "TradingItem3SpriteVariants + (lens - 1) * 4");

        h.d().link().position().setRoomEntryRomPosition(item.x(), item.y());
        assertTrue(h.runUntilDialog(200));
        assertTrue(h.showsDialog(0x09D), () -> "TradingItemDialogs[$0D] opens Dialog09D: " + h.lastComparison);
        var held = h.entity(ENTITY_TRADING_ITEM);
        assertEquals(0x6C, h.d().link().animation().romAnimationState(), "LINK_ANIMATION_STATE_GOT_ITEM");
        assertEquals(h.d().link().position().romEntityX(), held.x());

        h.finishDialog(0);
        h.frames(0x10);
        assertNull(h.entity(ENTITY_TRADING_ITEM));
        assertEquals(0, player.exchangingTradeSequenceItem());
        assertEquals(0x0E, player.tradeSequenceItem());
        assertEquals(0x20, h.d().roomSession().dungeon().indoorBRoomStatusSnapshot()[0x97] & 0x20);
        assertFalse(h.d().dialogController().isActive());

        // ROOM_STATUS_EVENT_2 keeps the collected item away on re-entry.
        h.d().roomSession().rooms().loadIndoorFromSavedPosition(MAP_CAVE_B, 0x97, 0);
        h.frames(2);
        assertNull(h.entity(ENTITY_TRADING_ITEM));
    }
}
