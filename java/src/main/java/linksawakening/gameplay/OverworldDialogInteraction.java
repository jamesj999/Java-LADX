package linksawakening.gameplay;

import static linksawakening.world.room.RoomConstants.OBJECTS_PER_COLUMN;
import static linksawakening.world.room.RoomConstants.OBJECTS_PER_ROW;
import static linksawakening.world.room.RoomConstants.ROOM_OBJECTS_BASE;
import static linksawakening.world.room.RoomConstants.ROOM_OBJECT_ROW_STRIDE;

import java.util.Objects;
import java.util.function.IntUnaryOperator;
import linksawakening.dialog.DialogController;
import linksawakening.entity.Link;
import linksawakening.state.Direction;
import linksawakening.world.transition.Warp;

/** Session-owned signpost interaction service that combines ROM lookup with live dialog gates. */
public final class OverworldDialogInteraction {

    private static final int OBJECT_OWL_STATUE = 0x6F;
    private static final int OBJECT_SIGNPOST = 0xD4;

    private final SignpostDialogTable signpostDialogTable;
    private final DialogTextLoader dialogTextLoader;

    public OverworldDialogInteraction(SignpostDialogTable signpostDialogTable, DialogTextLoader dialogTextLoader) {
        this.signpostDialogTable = Objects.requireNonNull(signpostDialogTable);
        this.dialogTextLoader = Objects.requireNonNull(dialogTextLoader);
    }

    public boolean tryOpenSignpostDialog(
            int roomId,
            int mapCategory,
            int[] roomObjectsArea,
            int linkPixelX,
            int linkPixelY,
            int linkDirection,
            Interaction arguments) {
        boolean actionPressed = arguments.actionPressed();
        OverworldDialogBlockers blockers = arguments.blockers();
        DialogController dialogController = arguments.dialogController();

        if (!actionPressed
                || (blockers != null && blockers.blocksOpening())
                || mapCategory != Warp.CATEGORY_OVERWORLD
                || linkDirection != Direction.UP.javaIndex()
                || roomObjectsArea == null
                || dialogController == null
                || dialogController.isActive()) {
            return false;
        }

        int areaIndex = objectAreaIndexInFrontOfLink(linkPixelX, linkPixelY);
        if (areaIndex < 0 || areaIndex >= roomObjectsArea.length) {
            return false;
        }

        int objectId = roomObjectsArea[areaIndex] & 0xFF;
        if (objectId != OBJECT_SIGNPOST && objectId != OBJECT_OWL_STATUE && objectId != 0x5E) {
            return false;
        }

        SignpostDialogRef dialogRef =
                objectId == 0x5E ? new SignpostDialogRef(1, 0x8E) : signpostDialogTable.resolve(roomId);
        if (dialogRef.globalDialogId() == 0x1A9 && arguments.frogSongLearned()) {
            dialogRef = new SignpostDialogRef(1, 0xAF);
        } else if (dialogRef.globalDialogId() == 0x1AF && !arguments.frogSongLearned()) {
            int location = areaIndex - ROOM_OBJECTS_BASE;
            dialogRef = new SignpostDialogRef(1, arguments.mazeDialog().applyAsInt(location));
        }
        dialogController.openPreformattedForLinkY(
                dialogTextLoader.load(dialogRef), LinkDialogPosition.dialogYFromTopLeft(linkPixelY));
        return true;
    }

    private static int objectAreaIndexInFrontOfLink(int linkPixelX, int linkPixelY) {
        int col = Math.floorDiv(linkPixelX + Link.SPRITE_SIZE / 2, Link.SPRITE_SIZE);
        int row = Math.floorDiv(linkPixelY - 1, Link.SPRITE_SIZE);
        if (col < 0 || col >= OBJECTS_PER_ROW || row < 0 || row >= OBJECTS_PER_COLUMN) {
            return -1;
        }
        return ROOM_OBJECTS_BASE + row * ROOM_OBJECT_ROW_STRIDE + col;
    }

    /** Arguments shared by tryOpenSignpostDialog operations. */
    public record Interaction(
            boolean actionPressed,
            OverworldDialogBlockers blockers,
            DialogController dialogController,
            boolean frogSongLearned,
            IntUnaryOperator mazeDialog) {
        public Interaction(boolean actionPressed, OverworldDialogBlockers blockers, DialogController dialogController) {
            this(actionPressed, blockers, dialogController, false, location -> 0xAF);
        }
    }
}
