package linksawakening.world.entity.event;

/** A ROM dialog-table entry requested by an entity handler this frame. */
public record DialogRequest(int tableId, int dialogLowId, boolean forceTop, int placementLinkY)
        implements EntityRequest {
    /** {@link #placementLinkY} value meaning Link's live hLinkPositionY chooses the box position. */
    public static final int LINK_Y = -1;

    public DialogRequest(int tableId, int dialogLowId) {
        this(tableId, dialogLowId, false, LINK_Y);
    }

    public DialogRequest(int tableId, int dialogLowId, boolean forceTop) {
        this(tableId, dialogLowId, forceTop, LINK_Y);
    }

    /** A dialog opened while the handler temporarily replaced hLinkPositionY (BearOpenDialog, $07:4C83). */
    public static DialogRequest atLinkY(int tableId, int dialogLowId, int linkY) {
        return new DialogRequest(tableId, dialogLowId, false, linkY);
    }

    public DialogRequest {
        if (tableId < 0 || tableId > 2) {
            throw new IllegalArgumentException("Dialog table id must be 0, 1, or 2");
        }
        if (placementLinkY != LINK_Y && (placementLinkY & ~0xFF) != 0) {
            throw new IllegalArgumentException("Dialog placement Y must be an unsigned byte: " + placementLinkY);
        }
        if ((dialogLowId & ~0xFF) != 0) {
            throw new IllegalArgumentException("Dialog id must be an unsigned byte: " + dialogLowId);
        }
    }

    public int globalDialogId() {
        return (tableId << 8) | dialogLowId;
    }
}
