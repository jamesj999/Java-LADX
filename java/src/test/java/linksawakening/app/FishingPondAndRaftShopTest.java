package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.function.BooleanSupplier;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomRoutineCpu;
import linksawakening.rom.RomSymbols;
import linksawakening.save.SaveRamStore;
import linksawakening.state.Direction;
import linksawakening.state.InventoryItem;
import linksawakening.state.PlayerState;
import linksawakening.testing.RequiresRom;
import linksawakening.testing.TestRom;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Executes local ROM routines against staged memory, with dialog and rendering intercepted. */
@RequiresRom
final class FishingPondAndRaftShopTest {
    private static final int ENTITY_STATE = 0xC290;
    private static final int DIALOG_CHOICE = 0xC177;
    private static final int RUPEES_HIGH = 0xDB5D;
    private static final int RUPEES_LOW = 0xDB5E;
    private static final int RUPEES_TO_ADD = 0xDB90;
    private static final int RUPEES_TO_SUBTRACT = 0xDB92;
    private static final int RAFT_READY = 0xD477;
    private static final int HEART_PIECES = 0xDB5C;
    private static final int POND_ROOM = 0xB1;
    private static final int POND_SAVED_STATUS = 0xDA00 + POND_ROOM;
    private static final int MAP_ROOM = 0xFFF6;
    private static final int ROOM_STATUS = 0xFFF8;
    private static final int LINK_X = 0xFF98;
    private static final int LINK_Y = 0xFF99;
    private static final int LINK_MOTION = 0xC11C;

    @Test
    void fishermanOfferDeclinesRefusesAndQueuesTenRupeesBeforePondEntry() throws IOException {
        var machine = openRom();
        machine.prepareConversation();
        machine.write8(0xDB95, 0x0B); // GAMEPLAY_WORLD
        machine.run(RomSymbols.FishermanIdleHandler);
        assertEquals(0x045, machine.dialog);
        assertEquals(1, machine.read8(ENTITY_STATE));

        machine.write8(DIALOG_CHOICE, 1);
        machine.run(RomSymbols.FishermanProposingHandler);
        assertEquals(0x046, machine.dialog);
        assertEquals(0, machine.read8(ENTITY_STATE));
        assertEquals(0, machine.read8(RUPEES_TO_SUBTRACT));

        machine.run(RomSymbols.FishermanIdleHandler);
        machine.write8(DIALOG_CHOICE, 0);
        machine.write8(RUPEES_LOW, 0x09);
        machine.run(RomSymbols.FishermanProposingHandler);
        assertEquals(0x04E, machine.dialog);
        assertEquals(0, machine.read8(ENTITY_STATE));
        assertEquals(0, machine.read8(RUPEES_TO_SUBTRACT));

        machine.run(RomSymbols.FishermanIdleHandler);
        machine.write8(RUPEES_LOW, 0x10);
        machine.run(RomSymbols.FishermanProposingHandler);
        assertEquals(0x047, machine.dialog);
        assertEquals(10, machine.read8(RUPEES_TO_SUBTRACT));
        assertEquals(2, machine.read8(ENTITY_STATE));
        machine.run(RomSymbols.FishermanExplainingRulesHandler);
        assertEquals(3, machine.read8(LINK_MOTION)); // LINK_MOTION_MAP_FADE_OUT
        assertEquals(0, machine.read8(0xC167));
    }

    @Test
    void castInputAndUnaffordableRetryAdvanceThePondState() throws IOException {
        var machine = openRom();
        machine.write8(0xFFCC, 0x20); // J_B
        machine.run(RomSymbols.func_004_6154, RomSymbols.label_004_61BA.address(), 0);
        assertEquals(1, machine.read8(ENTITY_STATE));
        assertEquals(0x23, machine.read8(0xC2E0));

        machine.write8(ENTITY_STATE, 3);
        machine.run(RomSymbols.func_004_61E5);
        assertEquals(0x04E, machine.dialog);
        assertEquals(4, machine.read8(ENTITY_STATE));
        assertEquals(0, machine.read8(RUPEES_TO_SUBTRACT));
        machine.write8(LINK_X, 0x8C);
        machine.write8(LINK_Y, 0x22);
        machine.run(RomSymbols.func_004_6247);
        assertEquals(3, machine.read8(LINK_MOTION));
        assertEquals(0x18, machine.read8(0xD416)); // wWarp0PositionTileIndex
    }

    @Test
    void fishRewardsUseThePersistedIndoorBFlagForTheOneTimeHeartPiece(@TempDir Path dir) throws IOException {
        var machine = openRom();
        machine.catchFish(14, 2);
        assertEquals(5, machine.read8(RUPEES_TO_ADD));
        assertEquals(0x04D, machine.dialog);
        machine.catchFish(14, 3);
        assertEquals(20, machine.read8(RUPEES_TO_ADD));
        assertEquals(0x04A, machine.dialog);
        assertEquals(0, machine.read8(HEART_PIECES));

        machine.catchFish(15, 3);
        assertEquals(20, machine.read8(RUPEES_TO_ADD));
        assertEquals(0x1FE, machine.dialog);
        assertEquals(1, machine.read8(HEART_PIECES));
        assertEquals(0x10, machine.read8(POND_SAVED_STATUS));

        var path = dir.resolve("pond.sav");
        var store = SaveRamStore.open(path);
        store.createNewGame(0, new int[] {1, 0, 0, 0, 0});
        var slot = store.readSlot(0);
        var indoorB = slot.indoorBRoomStatus();
        indoorB[POND_ROOM] = (byte) machine.read8(POND_SAVED_STATUS);
        var player = new PlayerState();
        player.progression().setHeartPieces(machine.read8(HEART_PIECES));
        store.writePlayerState(0, player);
        store.writeRoomStatuses(
                0, slot.overworldRoomStatus(), slot.indoorARoomStatus(), indoorB, slot.colorDungeonRoomStatus());
        store.flush();

        var restored = SaveRamStore.open(path).readSlot(0);
        assertEquals(0x10, restored.indoorBRoomStatus()[POND_ROOM]);
        assertEquals(1, restored.heartPieces());
        var reopened = openRom();
        reopened.write8(ROOM_STATUS, restored.indoorBRoomStatus()[POND_ROOM]);
        reopened.write8(HEART_PIECES, restored.heartPieces());
        reopened.catchFish(15, 3);
        assertEquals(0x04A, reopened.dialog);
        assertEquals(20, reopened.read8(RUPEES_TO_ADD));
        assertEquals(1, reopened.read8(HEART_PIECES));
    }

    @Test
    void shopkeeperOfferRequiresOneHundredRupeesAndMakesRaftReady() throws IOException {
        var machine = openRom();
        machine.prepareConversation();
        machine.write8(0xFFEB, 0x6A); // ENTITY_RAFT_RAFT_OWNER
        machine.run(RomSymbols.func_005_538A);
        assertEquals(0x0F0, machine.dialog);
        assertEquals(1, machine.read8(ENTITY_STATE));

        machine.write8(DIALOG_CHOICE, 1);
        machine.run(RomSymbols.func_005_539C);
        assertEquals(-1, machine.dialog);
        assertEquals(0, machine.read8(ENTITY_STATE));
        assertEquals(0, machine.read8(RAFT_READY));
        assertEquals(0, machine.read8(RUPEES_TO_SUBTRACT));

        machine.run(RomSymbols.func_005_538A);
        machine.write8(DIALOG_CHOICE, 0);
        machine.write8(RUPEES_LOW, 0x99);
        machine.run(RomSymbols.func_005_539C);
        assertEquals(0x04E, machine.dialog);
        assertEquals(0, machine.read8(RAFT_READY));
        assertEquals(0, machine.read8(RUPEES_TO_SUBTRACT));

        machine.run(RomSymbols.func_005_538A);
        machine.write8(RUPEES_LOW, 0);
        machine.write8(RUPEES_HIGH, 1);
        machine.run(RomSymbols.func_005_539C);
        assertEquals(0x0F1, machine.dialog);
        assertEquals(100, machine.read8(RUPEES_TO_SUBTRACT));
        assertEquals(0xF1, machine.read8(RAFT_READY));
    }

    @Test
    void raftingMountsFollowsLinkAndResetsOnGroundContact() throws IOException {
        var machine = openRom();
        machine.write8(RAFT_READY, 0xF1);
        machine.write8(ENTITY_STATE, 1);
        machine.write8(0xFFEE, 0x58); // hActiveEntityPosX
        machine.write8(0xFFEC, 0x40); // hActiveEntityVisualPosY
        machine.run(RomSymbols.func_005_546C);
        assertEquals(0x58, machine.read8(LINK_X));
        assertEquals(0x3B, machine.read8(LINK_Y));
        assertEquals(2, machine.read8(ENTITY_STATE));
        assertEquals(0, machine.read8(RAFT_READY));
        assertEquals(1, machine.read8(0xC440)); // wEntitiesPrivateState4Table

        machine.write8(MAP_ROOM, 0x4F);
        machine.write8(0xFFAF, 0xED); // hObjectUnderEntity, southward current
        for (int i = 0; i < 4; i++) {
            machine.run(RomSymbols.label_002_7C50, RomSymbols.BackgroundCollisionHandler.address(), 0);
        }
        assertEquals(0x0C, machine.read8(0xFF9B)); // hLinkSpeedY
        assertEquals(0x3E, machine.read8(LINK_Y));

        machine.write8(LINK_X, 0x62);
        machine.write8(LINK_MOTION, 2); // LINK_MOTION_TYPE_NON_INTERACTIVE
        machine.write8(0xFFA2, 0x10); // hLinkPositionZ
        machine.run(RomSymbols.func_005_5490);
        assertEquals(0x4F, machine.read8(0xC3E0));
        assertEquals(0x62, machine.read8(0xC200));
        assertEquals(0x43, machine.read8(0xC210));
        assertEquals(0x10, machine.read8(0xC310));

        machine.write8(0xC11F, 3); // wLinkGroundStatus, GROUND_STATUS_SLOW
        machine.run(RomSymbols.jr_005_5411);
        assertEquals(0, machine.read8(ENTITY_STATE));
    }

    @Test
    void liveFishingOffersCastAndReturn() throws Exception {
        var h = TradeSequenceHarness.newGame(false);
        h.game.state().opening().clear();
        try (h.game) {
            var player = h.d().playerState();
            enterFishermanRoom(h);
            player.wallet().setRupees(9);
            talk(h, 0x54, 0x045);
            reply(h, 1, 0x046);
            h.finishDialog(0);
            talk(h, 0x54, 0x045);
            reply(h, 0, 0x04E);
            h.finishDialog(0);
            assertEquals(9, player.wallet().rupees());

            player.wallet().setRupees(10);
            startFishing(h);
            h.frames(24);
            assertEquals(0, player.wallet().rupees());
            h.press("b");
            h.frames(100);
            assertEquals(0x04D, reel(h));
            assertEquals(5, player.wallet().addRupeeBuffer());
            assertEquals(0, player.progression().heartPieces());
            reply(h, 0, 0x04E);
            h.finishDialog(0);
            awaitRoom(h, Warp.CATEGORY_OVERWORLD, 0, 0x81);
            assertEquals(5, player.wallet().rupees());
        }
    }

    @Test
    void liveFishingLargeCatchSurvivesSaveAndReload(@TempDir Path dir) throws Exception {
        var h = TradeSequenceHarness.newGame(false);
        h.game.state().opening().clear();
        try (h.game) {
            var player = h.d().playerState();
            enterFishermanRoom(h);
            player.wallet().setRupees(250);
            startFishing(h);
            catchPrizeFish(h, 0x1FE);
            assertEquals(20, player.wallet().addRupeeBuffer());
            assertEquals(1, player.progression().heartPieces());
            leavePond(h);

            var path = dir.resolve("fishing.sav");
            var store = SaveRamStore.open(path);
            store.createNewGame(0, new int[] {1, 0, 0, 0, 0});
            h.game.saveState().saveRamStore = store;
            h.game.state().screens().selectSaveSlot(0);
            h.game.flows().saves().saveCurrentPlayerState();
            var saved = SaveRamStore.open(path).readSlot(0);
            assertEquals(0x10, saved.indoorBRoomStatus()[POND_ROOM] & 0x10);
            assertEquals(1, saved.heartPieces());

            h.game.flows().saves().startSavedGame(saved);
            awaitRoom(h, Warp.CATEGORY_OVERWORLD, 0, 0x81);
            startFishing(h);
            catchPrizeFish(h, 0x04A);
            assertEquals(20, player.wallet().addRupeeBuffer());
            assertEquals(1, player.progression().heartPieces());
            leavePond(h);
        }
    }

    private static void catchPrizeFish(TradeSequenceHarness h, int result) {
        h.press("b");
        hold(h, "right", 100);
        h.frames(530);
        assertEquals(0x04D, reel(h));
        reply(h, 0, 0x047);
        h.finishDialog(0);
        h.frames(28);

        // The second cast reuses the small fish's freed slot. Draw the lure to
        // the right side and let it sink there before reeling the prize fish in.
        int lure = 13;
        h.press("b");
        hold(h, "right", 140);
        assertTrue(bobber(h, lure).loaded());
        for (int frame = 0;
                frame < 500 && bobber(h, lure).loaded() && bobber(h, lure).x() < 111;
                frame++) {
            alternateReelButtons(h, frame);
            h.frames(1);
        }
        h.game.headlessButton("a", false);
        h.game.headlessButton("b", false);
        assertTrue(bobber(h, lure).loaded());
        assertEquals(111, bobber(h, lure).x());
        for (int frame = 0; frame < 530 && bobber(h, lure).loaded(); frame++) h.frames(1);
        assertFalse(bobber(h, lure).loaded(), "A fish should take the lure before reeling");
        assertEquals(result, reel(h));
    }

    private static void leavePond(TradeSequenceHarness h) {
        reply(h, 1, 0x046);
        h.finishDialog(0);
        awaitRoom(h, Warp.CATEGORY_OVERWORLD, 0, 0x81);
    }

    @Test
    void liveRaftShopRidesCurrentsAndCollectsFloatingRupees() throws Exception {
        var h = TradeSequenceHarness.newGame(false);
        h.game.state().opening().clear();
        try (h.game) {
            var rooms = h.d().roomSession();
            var link = h.d().link();
            var player = h.d().playerState();
            rooms.rooms().loadOverworld(0x3F);
            link.position().setRoomEntryRomPosition(0x28, 0x38);
            hold(h, "up", 40);
            awaitRoom(h, Warp.CATEGORY_INDOOR, 0x10, 0xB0);

            player.progression().setHasFlippers(true);
            player.wallet().setRupees(99);
            talk(h, 0x6A, 0x0F0);
            h.finishDialog(1);
            h.frames(28);
            assertFalse(h.d().dialogController().isActive());
            assertEquals(99, player.wallet().rupees());
            talk(h, 0x6A, 0x0F0);
            reply(h, 0, 0x04E);
            h.finishDialog(0);
            assertEquals(99, player.wallet().rupees());
            player.wallet().setRupees(100);
            talk(h, 0x6A, 0x0F0);
            reply(h, 0, 0x0F1);
            h.finishDialog(0);
            h.frames(200);
            assertEquals(0, player.wallet().rupees());

            exitRaftShopAndBoard(h);
            int x = link.position().romEntityX();
            h.frames(12);
            assertTrue(link.position().romEntityX() < x);
            hold(h, "left", 110);
            awaitRoom(h, Warp.CATEGORY_OVERWORLD, 0, 0x3E);
            assertTrue(rooms.entityState().raftMounted());
            assertNotNull(h.entity(0x6A));
            until(h, "left", 220, () -> rooms.rooms().currentRoomId() == 0x3D);
            awaitRoom(h, Warp.CATEGORY_OVERWORLD, 0, 0x3D);
            until(h, "left", 140, () -> link.position().romEntityX() <= 56);
            h.game.headlessButton("right", true);
            try {
                until(h, "down", 110, () -> rooms.rooms().currentRoomId() == 0x4D);
            } finally {
                h.game.headlessButton("right", false);
            }
            awaitRoom(h, Warp.CATEGORY_OVERWORLD, 0, 0x4D);
            assertTrue(rooms.entityState().raftMounted());
            player.inventory().setItemA(InventoryItem.ROCS_FEATHER.romValue());
            until(h, "down", 60, () -> link.position().romEntityY() >= 46);
            until(h, "right", 45, () -> link.position().romEntityX() >= 75);
            assertNotNull(h.entity(0x86));
            h.press("a");
            assertTrue(link.airborne().isAirborne());
            h.game.headlessButton("down", true);
            try {
                until(h, "right", 35, () -> h.entity(0x86) == null);
            } finally {
                h.game.headlessButton("down", false);
            }
            h.frames(28);
            assertEquals(10, player.wallet().rupees());
            assertTrue(rooms.entityState().raftMounted());
            until(h, "down", 110, () -> rooms.rooms().currentRoomId() == 0x4E);
            awaitRoom(h, Warp.CATEGORY_OVERWORLD, 0, 0x4E);
            assertTrue(rooms.entityState().raftMounted());
            assertNotNull(h.entity(0x6A));
        }
    }

    @Test
    void liveRaftDismountsWhenLinkReturnsToTheDock() throws Exception {
        var h = TradeSequenceHarness.newGame(false);
        h.game.state().opening().clear();
        try (h.game) {
            var rooms = h.d().roomSession();
            rooms.rooms().loadIndoorFromSavedPosition(0x10, 0xB0, 0);
            h.d().playerState().wallet().setRupees(100);
            h.frames(32);
            talk(h, 0x6A, 0x0F0);
            reply(h, 0, 0x0F1);
            h.finishDialog(0);
            exitRaftShopAndBoard(h);

            until(h, "up", 24, () -> !rooms.entityState().raftMounted());
            h.frames(2);
            assertEquals(0x3F, rooms.rooms().currentRoomId());
            assertEquals(0, h.d().link().motion().romSlowWalkingSpeed());
            assertFalse(rooms.entityState().nearRaft());
            assertFalse(h.d().link().airborne().isAirborne());
        }
    }

    private static void exitRaftShopAndBoard(TradeSequenceHarness h) {
        var link = h.d().link();
        link.position().setRoomEntryRomPosition(0x50, 0x7C);
        hold(h, "down", 12);
        awaitRoom(h, Warp.CATEGORY_OVERWORLD, 0, 0x3F);
        var raft = h.entity(0x6A);
        assertNotNull(raft);
        link.position().setRoomEntryRomPosition(raft.x(), raft.y() - 14);
        until(h, "down", 16, () -> h.d().roomSession().entityState().raftMounted());
    }

    private static void until(TradeSequenceHarness h, String button, int limit, BooleanSupplier done) {
        h.game.headlessButton(button, true);
        try {
            for (int i = 0; i < limit && !done.getAsBoolean(); i++) h.frames(1);
            assertTrue(
                    done.getAsBoolean(),
                    () -> "Route stalled at "
                            + Integer.toHexString(h.d().roomSession().rooms().currentRoomId()) + " "
                            + h.d().link().position().romEntityX() + ","
                            + h.d().link().position().romEntityY());
        } finally {
            h.game.headlessButton(button, false);
        }
    }

    private static void hold(TradeSequenceHarness h, String button, int frames) {
        h.game.headlessButton(button, true);
        try {
            h.frames(frames);
        } finally {
            h.game.headlessButton(button, false);
        }
    }

    private static void enterFishermanRoom(TradeSequenceHarness h) {
        h.d().roomSession().rooms().loadOverworld(0x81);
        h.frames(3);
    }

    private static void startFishing(TradeSequenceHarness h) {
        talk(h, 0x54, 0x045);
        reply(h, 0, 0x047);
        h.finishDialog(0);
        awaitRoom(h, Warp.CATEGORY_SIDESCROLL, 0x0F, POND_ROOM);
    }

    private static RoomEntity bobber(TradeSequenceHarness h, int slot) {
        return h.d().roomSession().rooms().activeRoomOrNull().entities().slots().get(slot);
    }

    private static void alternateReelButtons(TradeSequenceHarness h, int frame) {
        h.game.headlessButton("a", frame % 2 == 0);
        h.game.headlessButton("b", frame % 2 != 0);
    }

    private static int reel(TradeSequenceHarness h) {
        for (int frame = 0; frame < 600 && !h.d().dialogController().isActive(); frame++) {
            alternateReelButtons(h, frame);
            h.frames(1);
        }
        h.game.headlessButton("a", false);
        h.game.headlessButton("b", false);
        assertTrue(h.d().dialogController().isActive(), "Reeling did not open a result dialog");
        return h.d().dialogController().romDialogId();
    }

    private static void talk(TradeSequenceHarness h, int type, int dialog) {
        var actor = h.entity(type);
        assertNotNull(actor);
        h.d().link().position().setRoomEntryRomPosition(actor.x(), actor.y() + 16);
        h.d().link().animation().setDirection(Direction.UP.javaIndex());
        h.frames(28);
        h.press("a");
        expectDialog(h, dialog, 12);
    }

    private static void reply(TradeSequenceHarness h, int choice, int dialog) {
        h.finishDialog(choice);
        expectDialog(h, dialog, 20);
    }

    private static void expectDialog(TradeSequenceHarness h, int dialog, int limit) {
        assertTrue(h.runUntilDialog(limit), () -> "Dialog $" + Integer.toHexString(dialog) + " did not open");
        assertEquals(dialog, h.d().dialogController().romDialogId());
    }

    private static void awaitRoom(TradeSequenceHarness h, int category, int map, int room) {
        var rooms = h.d().roomSession().rooms();
        for (int i = 0; i < 180 && (rooms.currentRoomId() != room || rooms.mapCategory() != category); i++) h.frames(1);
        assertEquals(room, rooms.currentRoomId());
        assertEquals(category, rooms.mapCategory());
        if (category != Warp.CATEGORY_OVERWORLD) assertEquals(map, rooms.mapId());
        h.frames(40);
    }

    private static Machine openRom() throws IOException {
        try (var input = TestRom.open()) {
            return new Machine(Rom.of(input.readAllBytes()));
        }
    }

    private static final class Machine implements RomRoutineCpu.Bus {
        private final Rom rom;
        private final byte[] memory = new byte[0x10000];
        private final RomRoutineCpu cpu = new RomRoutineCpu(this);
        private int bank;
        private int dialog;

        Machine(Rom rom) {
            this.rom = rom;
        }

        void run(RomAddress entry) {
            run(entry, -1, 0);
        }

        void run(RomAddress entry, int end, int slot) {
            bank = entry.bank();
            dialog = -1;
            cpu.runFrom(entry.address(), end, slot);
        }

        void prepareConversation() {
            write8(0xDB9A, 0x80); // wWindowY
            write8(0xFFCC, 0x10); // J_A
            write8(LINK_X, 0x58);
            write8(LINK_Y, 0x4C);
            write8(0xFF9E, 2); // hLinkDirection, up
            write8(0xFFEE, 0x58);
            write8(0xFFEF, 0x40);
            write8(0xC200, 0x58);
            write8(0xC210, 0x40);
        }

        void catchFish(int slot, int type) {
            write8(MAP_ROOM, POND_ROOM);
            write8(RUPEES_TO_ADD, 0);
            write8(0xC250 + slot, 0x0B); // One step before the landing check in the reward routine.
            write8(0xC2B0 + slot, type);
            run(RomSymbols.func_004_6689, -1, slot);
        }

        @Override
        public int read8(int address) {
            if (address < 0x8000) {
                return rom.u8(new RomAddress(address < 0x4000 ? 0 : bank, address));
            }
            return Byte.toUnsignedInt(memory[address]);
        }

        @Override
        public void write8(int address, int value) {
            memory[address] = (byte) value;
        }

        @Override
        public boolean hostCall(int address, RomRoutineCpu registers) {
            if (address == RomSymbols.OpenDialogInTable0.address()) {
                dialog = registers.accumulator();
                return true;
            }
            if (address == RomSymbols.OpenDialogInTable1.address()) {
                dialog = 0x100 | registers.accumulator();
                return true;
            }
            return address == RomSymbols.RenderActiveEntitySpritesPair.address();
        }
    }
}
