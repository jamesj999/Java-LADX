package linksawakening.equipment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_A;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_B;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_UP;
import static org.lwjgl.glfw.GLFW.GLFW_PRESS;
import static org.lwjgl.glfw.GLFW.GLFW_RELEASE;

import linksawakening.input.InputConfig;
import linksawakening.input.InputState;
import linksawakening.state.Direction;
import linksawakening.state.InventoryItem;
import linksawakening.state.PlayerState;
import org.junit.jupiter.api.Test;

final class EquipmentControllerTest {

    @Test
    void dispatchesPressReleaseAndHeldStateForEquippedButtons() {
        InputState input = new InputState();
        InputConfig inputConfig = new InputConfig(
                GLFW_KEY_ENTER, GLFW_KEY_UP, GLFW_KEY_DOWN, GLFW_KEY_LEFT, GLFW_KEY_RIGHT, GLFW_KEY_A, GLFW_KEY_B);
        PlayerState player = new PlayerState();
        player.inventory().setItemA(InventoryItem.SWORD.romValue());
        player.inventory().setItemB(InventoryItem.BOMBS.romValue());
        ItemRegistry registry = new ItemRegistry();
        RecordingItem sword = new RecordingItem();
        RecordingItem bombs = new RecordingItem();
        registry.register(InventoryItem.SWORD.romValue(), sword);
        registry.register(InventoryItem.BOMBS.romValue(), bombs);
        EquipmentController controller = new EquipmentController(input, inputConfig, player, registry);

        input.onKeyEvent(GLFW_KEY_A, GLFW_PRESS);
        controller.dispatchButtonEdges();
        controller.tickEquippedItems();

        assertEquals(1, sword.presses);
        assertEquals(1, sword.heldTicks);
        assertEquals(0, bombs.presses);

        input.tickEdges();
        input.onKeyEvent(GLFW_KEY_A, GLFW_RELEASE);
        input.onKeyEvent(GLFW_KEY_B, GLFW_PRESS);
        controller.dispatchButtonEdges();
        controller.tickEquippedItems();

        assertEquals(1, sword.releases);
        assertEquals(1, bombs.presses);
        assertEquals(1, bombs.heldTicks);
    }

    @Test
    void puttingAwayAHeldSwordClearsItsChargeAndFacingLock() {
        InputState input = new InputState();
        InputConfig keys = new InputConfig(1, 2, 3, 4, 5, GLFW_KEY_A, GLFW_KEY_B);
        PlayerState player = new PlayerState();
        player.inventory().setItemA(InventoryItem.HOOKSHOT.romValue());
        player.inventory().setItemB(InventoryItem.SWORD.romValue());
        ItemRegistry registry = new ItemRegistry();
        Sword sword = new Sword(Sword.Assets.animationOnly());
        registry.register(InventoryItem.SWORD.romValue(), sword);
        EquipmentController controller = new EquipmentController(input, keys, player, registry);

        input.onKeyEvent(GLFW_KEY_B, GLFW_PRESS);
        controller.dispatchButtonEdges();
        for (int frame = 0; frame < 60; frame++) controller.tickEquippedItems(frame);
        assertEquals(Sword.STATE_HOLDING, sword.state());
        assertEquals(Sword.MAX_CHARGE, sword.charge());
        assertTrue(sword.locksTopDownFacing());

        player.inventory().setItemB(InventoryItem.SHIELD.romValue());
        input.onKeyEvent(GLFW_KEY_B, GLFW_RELEASE);
        input.tickEdges();
        for (int frame = 60; frame < 68; frame++) controller.tickEquippedItems(frame);
        player.inventory().setItemB(InventoryItem.SWORD.romValue());
        controller.tickEquippedItems(68);
        assertEquals(Sword.STATE_NONE, sword.state());
        assertEquals(0, sword.charge());
        assertFalse(sword.spinAttackActive());
        assertFalse(sword.locksTopDownFacing());
    }

    @Test
    void directionChangeWithBHeldDoesNotRetriggerFeather() {
        InputState input = new InputState();
        InputConfig keys = new InputConfig(
                GLFW_KEY_ENTER, GLFW_KEY_UP, GLFW_KEY_DOWN, GLFW_KEY_LEFT, GLFW_KEY_RIGHT, GLFW_KEY_A, GLFW_KEY_B);
        PlayerState player = new PlayerState();
        player.inventory().setItemB(InventoryItem.ROCS_FEATHER.romValue());
        ItemRegistry registry = new ItemRegistry();
        RecordingItem feather = new RecordingItem();
        registry.register(InventoryItem.ROCS_FEATHER.romValue(), feather);
        EquipmentController controller = new EquipmentController(input, keys, player, registry);

        input.onKeyEvent(GLFW_KEY_LEFT, GLFW_PRESS);
        input.onKeyEvent(GLFW_KEY_B, GLFW_PRESS);
        controller.dispatchButtonEdges();
        input.tickEdges();
        input.onKeyEvent(GLFW_KEY_LEFT, GLFW_RELEASE);
        input.onKeyEvent(GLFW_KEY_B, GLFW_RELEASE);
        input.onKeyEvent(GLFW_KEY_DOWN, GLFW_PRESS);
        input.onKeyEvent(GLFW_KEY_B, GLFW_PRESS);
        controller.dispatchButtonEdges();
        assertEquals(1, feather.presses);
        assertEquals(0, feather.releases);

        input.tickEdges();
        input.onKeyEvent(GLFW_KEY_B, GLFW_RELEASE);
        controller.dispatchButtonEdges();
        input.tickEdges();
        input.onKeyEvent(GLFW_KEY_B, GLFW_PRESS);
        controller.dispatchButtonEdges();
        assertEquals(2, feather.presses);
        assertEquals(1, feather.releases);
    }

    @Test
    void forwardsTheGlobalFrameCounterToEquippedItems() {
        InputState input = new InputState();
        InputConfig inputConfig = new InputConfig(
                GLFW_KEY_ENTER, GLFW_KEY_UP, GLFW_KEY_DOWN, GLFW_KEY_LEFT, GLFW_KEY_RIGHT, GLFW_KEY_A, GLFW_KEY_B);
        PlayerState player = new PlayerState();
        player.inventory().setItemA(InventoryItem.SWORD.romValue());
        ItemRegistry registry = new ItemRegistry();
        RecordingItem sword = new RecordingItem();
        registry.register(InventoryItem.SWORD.romValue(), sword);
        EquipmentController controller = new EquipmentController(input, inputConfig, player, registry);

        controller.tickEquippedItems(0xA5);

        assertEquals(0xA5, sword.frameCounter);
    }

    @Test
    void forcedAcquisitionSpinIsAvailableBeforeTheSwordIsEquipped() {
        PlayerState player = new PlayerState();
        player.inventory().setItemA(InventoryItem.EMPTY.romValue());
        player.inventory().setItemB(InventoryItem.SHIELD.romValue());
        player.equipmentLevels().setSwordLevel(0);
        ItemRegistry registry = new ItemRegistry();
        Sword sword = new Sword(Sword.Assets.animationOnly());
        registry.register(InventoryItem.SWORD.romValue(), sword);
        EquipmentController controller =
                new EquipmentController(new InputState(), new InputConfig(1, 2, 3, 4, 5, 6, 7), player, registry);
        assertNull(controller.activeSword());
        sword.startSwordAcquisitionSpin(Direction.DOWN.javaIndex());
        assertSame(sword, controller.activeSword());
        sword.resetSpinAttack();
        assertNull(controller.activeSword());
    }

    @Test
    void bSwordSwingsNearAnNpcAndChargesOnlyOutsideTalkRange() {
        InputState input = new InputState();
        InputConfig keys = new InputConfig(1, 2, 3, 4, 5, GLFW_KEY_A, GLFW_KEY_B);
        PlayerState player = new PlayerState();
        player.inventory().setItemB(InventoryItem.SWORD.romValue());
        ItemRegistry registry = new ItemRegistry();
        Sword sword = new Sword(Sword.Assets.animationOnly());
        registry.register(InventoryItem.SWORD.romValue(), sword);
        EquipmentController controller = new EquipmentController(input, keys, player, registry);

        input.onKeyEvent(GLFW_KEY_B, GLFW_PRESS);
        controller.dispatchButtonEdges(true);
        assertEquals(Sword.STATE_DRAW, sword.state());
        input.tickEdges();
        for (int i = 0; i < 60; i++) controller.tickEquippedItems(i, true);
        assertEquals(Sword.STATE_NONE, sword.state());
        assertEquals(0, sword.charge());

        for (int i = 60; i < 100; i++) controller.tickEquippedItems(i, false);
        assertEquals(Sword.MAX_CHARGE, sword.charge());
        input.onKeyEvent(GLFW_KEY_B, GLFW_RELEASE);
        controller.dispatchButtonEdges(true);
        controller.tickEquippedItems(100, true);
        assertEquals(Sword.STATE_NONE, sword.state());
        assertEquals(0, sword.charge());
        assertFalse(sword.spinAttackActive());
    }

    @Test
    void blockedItemInputLetsASwingFinishWithoutHoldingOrStartingASpin() {
        PlayerState player = new PlayerState();
        player.inventory().setItemA(InventoryItem.SWORD.romValue());
        ItemRegistry registry = new ItemRegistry();
        Sword sword = new Sword(Sword.Assets.animationOnly());
        registry.register(InventoryItem.SWORD.romValue(), sword);
        EquipmentController controller =
                new EquipmentController(new InputState(), new InputConfig(1, 2, 3, 4, 5, 6, 7), player, registry);
        sword.onPress();
        for (int frame = 0; frame < 32; frame++) controller.tickEquippedItemsWithoutInput(frame);
        assertEquals(Sword.STATE_NONE, sword.state());
        sword.onPress();
        for (int frame = 0; frame < 80; frame++) sword.tick(true, frame);
        assertEquals(Sword.STATE_HOLDING, sword.state());
        controller.tickEquippedItemsWithoutInput(80);
        assertEquals(Sword.STATE_NONE, sword.state());
        assertEquals(0, sword.charge());
        assertFalse(sword.spinAttackActive());
    }

    private static final class RecordingItem implements EquipmentItem {
        private int presses;
        private int releases;
        private int heldTicks;
        private int frameCounter = -1;

        @Override
        public void onPress() {
            presses++;
        }

        @Override
        public void onRelease() {
            releases++;
        }

        @Override
        public void tick(boolean buttonHeld) {
            if (buttonHeld) {
                heldTicks++;
            }
        }

        @Override
        public void tick(boolean buttonHeld, int frameCounter) {
            this.frameCounter = frameCounter;
            tick(buttonHeld);
        }
    }
}
