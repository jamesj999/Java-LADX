package linksawakening.equipment;

import java.util.Objects;
import linksawakening.input.InputConfig;
import linksawakening.input.InputState;
import linksawakening.state.PlayerState;

/** Dispatches held and edge input in CheckItemsToUse order. */
public final class EquipmentController {

    private final InputState inputState;
    private final InputConfig inputConfig;
    private final PlayerState playerState;
    private final ItemRegistry itemRegistry;

    public EquipmentController(
            InputState inputState, InputConfig inputConfig, PlayerState playerState, ItemRegistry itemRegistry) {
        this.inputState = Objects.requireNonNull(inputState, "inputState");
        this.inputConfig = Objects.requireNonNull(inputConfig, "inputConfig");
        this.playerState = Objects.requireNonNull(playerState, "playerState");
        this.itemRegistry = Objects.requireNonNull(itemRegistry, "itemRegistry");
    }

    public void dispatchButtonEdges() {
        dispatchButtonEdges(false);
    }

    public void dispatchButtonEdges(boolean talkTakesA) {
        dispatchButtonEdges(inputConfig.aKey(), playerState.inventory().itemA(), talkTakesA);
        dispatchButtonEdges(inputConfig.bKey(), playerState.inventory().itemB(), false);
    }

    public void tickEquippedItems() {
        tickEquippedItems(false, 0, false);
    }

    public void tickEquippedItems(int frameCounter) {
        tickEquippedItems(frameCounter, false);
    }

    public void tickEquippedItems(int frameCounter, boolean talkTakesA) {
        tickEquippedItems(true, frameCounter, talkTakesA);
    }

    /** Finish existing animations without activating or holding equipment. */
    public void tickEquippedItemsWithoutInput(int frameCounter) {
        itemRegistry.tickWithoutInput(playerState, frameCounter);
    }

    public Sword activeSword() {
        return itemRegistry.activeSword(playerState);
    }

    private void tickEquippedItems(boolean hasFrame, int frameCounter, boolean talkTakesA) {
        boolean aHeld = !talkTakesA && inputState.isDown(inputConfig.aKey());
        boolean bHeld = inputState.isDown(inputConfig.bKey());
        if (!hasFrame) {
            itemRegistry.tickAll(
                    aHeld,
                    bHeld,
                    playerState.inventory().itemA(),
                    playerState.inventory().itemB());
        } else {
            itemRegistry.tickAll(
                    aHeld,
                    bHeld,
                    playerState.inventory().itemA(),
                    playerState.inventory().itemB(),
                    frameCounter);
        }
    }

    private void dispatchButtonEdges(int glfwKey, int inventoryId, boolean suppressPress) {
        // CheckItemsToUse reads sampled A/B edges ($00:124B, $00:125E).
        // A host release/repress between two held samples cannot retrigger an item.
        EquipmentItem item = itemRegistry.item(inventoryId);
        if (!suppressPress && inputState.wasPressed(glfwKey) && !inputState.wasDownLastFrame(glfwKey)) item.onPress();
        if (inputState.wasReleased(glfwKey) && !inputState.isDown(glfwKey)) item.onRelease();
    }
}
