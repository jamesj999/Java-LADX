package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.BooleanSupplier;
import linksawakening.state.InventoryItem;
import linksawakening.testing.RequiresRom;
import linksawakening.world.transition.TransitionController;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class DreamShrineTest {
    @Test
    void liftTheRockSleepRunTheCircuitAndBringTheOcarinaHome() throws Exception {
        var h = TradeSequenceHarness.start();
        try (var game = h.game) {
            var p = h.d().playerState();
            p.playerInitialization().initializeNewGame(30, 30, 20);
            p.vitals().setMaxHearts(6);
            p.vitals().setHealth(48);
            p.inventory().setItemA(InventoryItem.SWORD.romValue());
            p.inventory().setItemB(InventoryItem.POWER_BRACELET.romValue());
            p.inventory().giveInventoryItem(InventoryItem.PEGASUS_BOOTS.romValue());
            p.equipmentLevels().setPowerBraceletLevel(1);
            p.equipmentLevels().setSwordLevel(1);
            h.d().roomSession().story().setTarinFlag(2);
            game.debugTeleport(new Warp(0, 0, 0x83, 40, 110, -1));

            hold(h, 40, "up");
            assertEquals(106, y(h));
            assertEquals(0x20, object(h, 0x52));
            // Keep B held when reversing away from the rock.
            game.headlessButton("b", true);
            hold(h, 4, "up");
            hold(h, 30, "down");
            game.headlessButton("b", false);
            assertTrue(h.d().link().actions().isCarryingLiftedObject());
            assertNotEquals(0x20, object(h, 0x52));
            h.frames(2);
            hold(h, 2, "b");
            h.frames(30);
            hold(h, 80, "up");
            h.frames(80);
            assertEquals(0xAA, room(h));
            hold(h, 8, "left");
            hold(h, 69, "up");
            assertFalse(h.d().roomSession().rooms().scriptedInteractionLocked());
            hold(h, 22, "right");
            assertEquals(88, x(h));
            assertEquals(68, y(h));
            assertTrue(h.d().roomSession().rooms().scriptedInteractionLocked());
            h.frames(160);
            assertEquals(
                    TransitionController.State.DREAM_IN,
                    h.d().transitionController().state());
            h.frames(280);
            assertEquals(0xCE, room(h));
            assertEquals(-1, h.d().link().animation().dreamBedPalette());

            hold(h, 2, "start");
            h.frames(80);
            hold(h, 2, "b");
            h.frames(4);
            hold(h, 2, "start");
            h.frames(80);
            assertEquals(InventoryItem.PEGASUS_BOOTS.romValue(), p.inventory().itemB());
            hold(h, 18, "up");
            // Charge and run with the sword equipped, then turn at each wall.
            dash(h, "left", () -> x(h) <= 22);
            dash(h, "up", () -> room(h) == 0xBE && y(h) <= 29);
            dash(h, "right", () -> room(h) == 0xBF && x(h) >= 138);
            dash(h, "down", () -> room(h) == 0xCF && y(h) >= 110);
            assertEquals(0x4E, object(h, 0x61));
            dash(h, "left", () -> room(h) == 0xCF && object(h, 0x61) == 0x0D);
            hold(h, 120, "left");
            assertEquals(0xCE, room(h));
            hold(h, 65, "up");
            until(h, () -> x(h) == 136, 50, "right");
            hold(h, 180, "up");
            assertEquals(0xBE, room(h));
            assertFalse(p.inventory().owns(InventoryItem.OCARINA.romValue()));
            h.press("a");
            assertTrue(h.runUntilDialog(100));
            assertTrue(h.showsDialog(0x96), () -> h.lastComparison);
            h.finishDialog(0);
            h.frames(30);
            assertTrue(p.inventory().owns(InventoryItem.OCARINA.romValue()));

            until(h, () -> room(h) == 0xCE && y(h) == 72, 200, "down");
            until(h, () -> x(h) == 76, 100, "left");
            until(h, () -> room(h) == 0xAA, 200, "down");
            h.frames(90);
            assertEquals(72, x(h));
            assertEquals(72, y(h));
            until(h, () -> room(h) == 0x83, 180, "down");
            h.frames(80);
            assertEquals(40, x(h));
            assertEquals(66, y(h));
            assertEquals(0x10, h.d().roomSession().dungeon().indoorBRoomStatusSnapshot()[0xBE] & 0x10);
            assertEquals(0, p.progression().ocarinaSongFlags());
            assertTrue(p.inventory().owns(InventoryItem.OCARINA.romValue()));
            hold(h, 2, "start");
            h.frames(80);
            hold(h, 2, "b");
            h.frames(4);
            hold(h, 2, "start");
            h.frames(80);
            assertEquals(InventoryItem.POWER_BRACELET.romValue(), p.inventory().itemB());
            hold(h, 30, "down");
            game.headlessButton("b", true);
            hold(h, 4, "down");
            hold(h, 30, "up");
            game.headlessButton("b", false);
            assertTrue(h.d().link().actions().isCarryingLiftedObject());
            h.frames(2);
            hold(h, 2, "b");
            h.frames(30);
            until(h, () -> y(h) == 110, 60, "down");
            until(h, () -> x(h) == 24, 40, "left");
            until(h, () -> room(h) == 0x93, 120, "down");
            h.frames(80);
            until(h, () -> y(h) == 80, 120, "down");
            until(h, () -> room(h) == 0x92, 160, "left");
            h.frames(80);
            until(h, () -> x(h) == 100, 100, "left");
            until(h, () -> y(h) == 98, 50, "down");
            until(h, () -> x(h) == 40, 180, "left");
            hold(h, 6, "up");
            h.press("a");
            assertTrue(h.showsDialog(4), () -> h.lastComparison);
            h.finishDialog(0);
            assertTrue(h.runUntilDialog(2030));
            assertTrue(h.showsDialog(0x16));
            h.finishDialog(0);
            assertTrue(h.runUntilDialog(130));
            assertTrue(h.showsDialog(0x13));
            h.finishDialog(0);
            assertTrue(h.runUntilDialog(10));
            assertTrue(h.showsDialog(0x14));
            assertEquals(4, p.progression().ocarinaSongFlags());
            assertEquals(0, p.progression().selectedSongIndex());
        }
    }

    private static void dash(TradeSequenceHarness h, String direction, BooleanSupplier reached) {
        until(h, reached, 440, direction, "b");
        h.frames(24);
    }

    private static void until(TradeSequenceHarness h, BooleanSupplier reached, int limit, String... buttons) {
        for (String button : buttons) h.game.headlessButton(button, true);
        for (int frame = 0; frame < limit && !reached.getAsBoolean(); frame++) h.frames(1);
        for (String button : buttons) h.game.headlessButton(button, false);
        assertTrue(reached.getAsBoolean(), () -> String.format("room %02X at (%d,%d)", room(h), x(h), y(h)));
    }

    private static void hold(TradeSequenceHarness h, int frames, String button) {
        h.game.headlessButton(button, true);
        h.frames(frames);
        h.game.headlessButton(button, false);
    }

    private static int room(TradeSequenceHarness h) {
        return h.d().roomSession().rooms().currentRoomId();
    }

    private static int x(TradeSequenceHarness h) {
        return h.d().link().position().romEntityX();
    }

    private static int y(TradeSequenceHarness h) {
        return h.d().link().position().romEntityY();
    }

    private static int object(TradeSequenceHarness h, int cell) {
        return h.d().roomSession().rooms().requireActiveRoom().roomObjectsArea()[0x11 + cell];
    }
}
