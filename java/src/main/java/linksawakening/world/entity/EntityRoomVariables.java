package linksawakening.world.entity;

/** Owned RoomVariables storage; preserves ROM slot indexing. */
final class EntityRoomVariables {
    private boolean dethlForm;
    private boolean floorSwitchPressed;
    private boolean roomEventResolved;
    private boolean statueEyeTriggerActive;

    boolean statueEyeTriggerActive() {
        return statueEyeTriggerActive;
    }

    void setStatueEyeTriggerActive(boolean active) {
        statueEyeTriggerActive = active;
    }

    boolean floorSwitchPressed() {
        return floorSwitchPressed;
    }

    void setFloorSwitchPressed(boolean pressed) {
        floorSwitchPressed = pressed;
    }

    private final int[] colorDungeonItemHits = new int[RoomEntity.SLOT_COUNT];

    void queueColorDungeonItemHit(int slot, int damageType) {
        if (colorDungeonItemHits[slot] == 0) colorDungeonItemHits[slot] = damageType + 1;
    }

    int takeColorDungeonItemHit(int slot) {
        int damageType = colorDungeonItemHits[slot] - 1;
        colorDungeonItemHits[slot] = 0;
        return damageType;
    }

    private int screenShakeCountdown;

    int screenShakeCountdown() {
        return screenShakeCountdown;
    }

    void setScreenShakeCountdown(int countdown) {
        screenShakeCountdown = countdown & 255;
    }

    private boolean switchBlockAnimationActive;

    boolean roomEventResolved() {
        return roomEventResolved;
    }

    void setRoomEventResolved(boolean value) {
        roomEventResolved = value;
    }

    private boolean pendingSwitchBlockAnimationRequest;
    private int pendingClearedEntityMask;
    private int pendingRoomStatusMask;
    private int transitionSequenceCounter = 0x04;
    private boolean gameplayWorld = true;
    private boolean roomTransitionActive;
    private int entityGoldenLeavesCount;
    private int instrument1Flags;
    private int shopItemInHand = -1;

    int shopItemInHand() {
        return shopItemInHand;
    }

    void setShopItemInHand(int item) {
        shopItemInHand = item;
    }

    private int instrument2Flags;
    private int entityInteractionCountdown;
    private boolean freeMovementMode;
    private int entityMapId = -1;
    private int entityRoomId = -1;
    private boolean dungeonMinibossReady;
    // ROM wRoomEventEffectExecuted, published by the room puzzle controller.
    private boolean roomEventEffectExecuted;
    private int entityRoomStatus;

    boolean readSwitchBlockAnimationActive() {
        return switchBlockAnimationActive;
    }

    boolean writeSwitchBlockAnimationActive(boolean value) {
        switchBlockAnimationActive = value;
        return switchBlockAnimationActive;
    }

    boolean readPendingSwitchBlockAnimationRequest() {
        return pendingSwitchBlockAnimationRequest;
    }

    boolean writePendingSwitchBlockAnimationRequest(boolean value) {
        pendingSwitchBlockAnimationRequest = value;
        return pendingSwitchBlockAnimationRequest;
    }

    int readPendingClearedEntityMask() {
        return pendingClearedEntityMask;
    }

    int writePendingClearedEntityMask(int value) {
        pendingClearedEntityMask = value;
        return pendingClearedEntityMask;
    }

    int readPendingRoomStatusMask() {
        return pendingRoomStatusMask;
    }

    int writePendingRoomStatusMask(int value) {
        pendingRoomStatusMask = value;
        return pendingRoomStatusMask;
    }

    int readTransitionSequenceCounter() {
        return transitionSequenceCounter;
    }

    int writeTransitionSequenceCounter(int value) {
        transitionSequenceCounter = value;
        return transitionSequenceCounter;
    }

    boolean readGameplayWorld() {
        return gameplayWorld;
    }

    boolean writeGameplayWorld(boolean value) {
        gameplayWorld = value;
        return gameplayWorld;
    }

    boolean readRoomTransitionActive() {
        return roomTransitionActive;
    }

    boolean writeRoomTransitionActive(boolean value) {
        roomTransitionActive = value;
        return roomTransitionActive;
    }

    int readEntityGoldenLeavesCount() {
        return entityGoldenLeavesCount;
    }

    int writeEntityGoldenLeavesCount(int value) {
        entityGoldenLeavesCount = value;
        return entityGoldenLeavesCount;
    }

    int readInstrument1Flags() {
        return instrument1Flags;
    }

    int writeInstrument1Flags(int value) {
        instrument1Flags = value;
        return instrument1Flags;
    }

    int readInstrument2Flags() {
        return instrument2Flags;
    }

    int writeInstrument2Flags(int value) {
        instrument2Flags = value;
        return instrument2Flags;
    }

    int readEntityInteractionCountdown() {
        return entityInteractionCountdown;
    }

    int writeEntityInteractionCountdown(int value) {
        entityInteractionCountdown = value;
        return entityInteractionCountdown;
    }

    int postEntityInteractionCountdown(int delta) {
        int previous = entityInteractionCountdown;
        entityInteractionCountdown += delta;
        return previous;
    }

    boolean readFreeMovementMode() {
        return freeMovementMode;
    }

    boolean writeFreeMovementMode(boolean value) {
        freeMovementMode = value;
        return freeMovementMode;
    }

    int readEntityMapId() {
        return entityMapId;
    }

    int writeEntityMapId(int value) {
        entityMapId = value;
        return entityMapId;
    }

    int readEntityRoomId() {
        return entityRoomId;
    }

    int writeEntityRoomId(int value) {
        entityRoomId = value;
        return entityRoomId;
    }

    boolean readDungeonMinibossReady() {
        return dungeonMinibossReady;
    }

    boolean writeDungeonMinibossReady(boolean value) {
        dungeonMinibossReady = value;
        return dungeonMinibossReady;
    }

    boolean readRoomEventEffectExecuted() {
        return roomEventEffectExecuted;
    }

    void writeRoomEventEffectExecuted(boolean value) {
        roomEventEffectExecuted = value;
    }

    int readEntityRoomStatus() {
        return entityRoomStatus;
    }

    int writeEntityRoomStatus(int value) {
        entityRoomStatus = value;
        return entityRoomStatus;
    }

    /** {@code wC111}: frames during which the item-get presentation suppresses entity handlers. */
    int readItemGetLockCountdown() {
        return itemGetLockCountdown;
    }

    void writeItemGetLockCountdown(int value) {
        itemGetLockCountdown = value & 0xFF;
    }

    /** {@code wC1A8}: this frame's copy of {@code wC111}, tested by ReturnIfNonInteractive_*. */
    int readItemGetLockLatch() {
        return itemGetLockLatch;
    }

    void writeItemGetLockLatch(int value) {
        itemGetLockLatch = value & 0xFF;
    }

    private int itemGetLockCountdown;
    private int itemGetLockLatch;

    boolean dethlForm() {
        return dethlForm;
    }

    void setDethlForm(boolean value) {
        dethlForm = value;
    }
}
