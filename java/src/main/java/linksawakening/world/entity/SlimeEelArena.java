package linksawakening.world.entity;

/** Room-wide terrain progression and the slot whose extended body can meet the sword. */
final class SlimeEelArena {
    private int stage;
    private int exposedSlot = -1;
    private int segmentOffset;

    int stage() {
        return stage;
    }

    void setStage(int value) {
        stage = value;
    }

    void expose(int slot, int offset) {
        exposedSlot = slot;
        segmentOffset = offset;
    }

    void hide(int slot) {
        if (exposedSlot == slot) exposedSlot = -1;
    }

    boolean extended(int slot) {
        return exposedSlot == slot;
    }

    boolean coreOverlaps(RoomEntity head, int x, int width, int y, int height) {
        int coreY = (head.y() + segmentOffset) & 255;
        return extended(head.slot())
                && coreY >= 0x14
                && coreY < 0x7C
                && RoomEntityCombatRules.overlapsSword(head.withPosition(head.x(), coreY), x, width, y, height);
    }
}
