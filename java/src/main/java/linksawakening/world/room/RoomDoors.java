package linksawakening.world.room;

import linksawakening.state.Direction;

public interface RoomDoors {
    /** Resolves a maze sign from its packed room cell, returning the low byte of the table-one dialog. */
    int readMazeSign(int location);

    ChestOpenResult tryOpenChest(
            int linkPixelX, int linkPixelY, Direction linkDirection, boolean actionPressed, int swordLevel);

    boolean tryUnlockIndoorKeyDoor(int linkPixelX, int linkPixelY, Direction linkDirection, int collisionType);

    boolean tryPushIndoorBlock(int linkPixelX, int linkPixelY, Direction linkDirection, int collisionType);

    void tryPushCemeteryTombstone(int probeX, int probeY, Direction facing, int collisionType, boolean ownsBracelet);

    boolean tryLiftObject(
            int x, int y, Direction direction, boolean held, int buttons, boolean power, int level, boolean anyPowerUp);

    boolean tryLiftObject(int x, int y, Direction direction, boolean held, int buttons, boolean power, int level);

    boolean tryLiftIndoorObject(
            int linkPixelX,
            int linkPixelY,
            Direction linkDirection,
            boolean braceletButtonHeld,
            int pressedButtonsMask);

    boolean tryLiftIndoorObject(
            int linkPixelX,
            int linkPixelY,
            Direction linkDirection,
            boolean braceletButtonHeld,
            int pressedButtonsMask,
            boolean pieceOfPowerActive);

    boolean tryInteractWithIndoorBlock(int linkPixelX, int linkPixelY, Direction linkDirection, int collisionType);

    boolean tryUnlockIndoorKeyholeBlock(int linkPixelX, int linkPixelY, Direction linkDirection, int collisionType);

    boolean tryUnlockTailCaveKeyhole(
            int linkPixelX, int linkPixelY, Direction linkDirection, int collisionType, boolean hasTailKey);

    boolean tryUnlockKeyCavernKeyhole(
            int linkPixelX, int linkPixelY, Direction linkDirection, int collisionType, int goldenLeavesCount);

    boolean tryUnlockAnglersTunnelKeyhole(
            int linkPixelX, int linkPixelY, Direction linkDirection, int collisionType, boolean hasAnglerKey);

    boolean tryUnlockFaceShrineKeyhole(
            int linkPixelX, int linkPixelY, Direction linkDirection, int collisionType, boolean hasFaceKey);

    boolean tryUnlockEaglesTowerKeyhole(
            int linkPixelX, int linkPixelY, Direction linkDirection, int collisionType, boolean hasBirdKey);

    default int tickTailCaveKeyholeSequence() {
        return tickTailCaveKeyholeSequence(0);
    }

    int tickTailCaveKeyholeSequence(int frameCounter);

    boolean tailCaveKeyholeSequenceActive();
}
