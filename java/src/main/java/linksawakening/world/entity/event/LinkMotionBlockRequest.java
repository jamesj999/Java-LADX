package linksawakening.world.entity.event;

import java.util.Objects;
import linksawakening.world.entity.RoomEntity;

/** A ROM handler request to block Link's next interactive motion frame. */
public record LinkMotionBlockRequest(int sourceSlot, int positionDeltaX, int positionDeltaY, int value, Effect effect)
        implements EntityRequest {
    public enum Effect {
        MOTION_BLOCK,
        MOVING_BLOCK_PUSH,
        MOVER_GRAB,
        BLAINO_DAZE,
        BLAINO_UPPERCUT,
        MOVER_PULL,
        BED_JUMP,
        DREAM_SLEEP,
        MERMAID_SUBMERGED,
        MERMAID_SURFACED,
        MAD_BATTER,
        RAFT_POSITION
    }

    public static LinkMotionBlockRequest raftPosition(int slot, int deltaX, int deltaY) {
        return new LinkMotionBlockRequest(slot, deltaX, deltaY, 0, Effect.RAFT_POSITION);
    }

    public static LinkMotionBlockRequest madBatter(int slot) {
        return new LinkMotionBlockRequest(slot, 0, 0, 2, Effect.MAD_BATTER);
    }

    public static LinkMotionBlockRequest mermaidDive(int slot, boolean submerged) {
        return new LinkMotionBlockRequest(
                slot, 0, 0, 2, submerged ? Effect.MERMAID_SUBMERGED : Effect.MERMAID_SURFACED);
    }

    public static LinkMotionBlockRequest movingBlockPush(int slot, int deltaX, int deltaY) {
        return new LinkMotionBlockRequest(slot, deltaX, deltaY, 0, Effect.MOVING_BLOCK_PUSH);
    }

    public static LinkMotionBlockRequest moverGrab(int slot, int deltaX, int deltaY, boolean pulling) {
        return new LinkMotionBlockRequest(slot, deltaX, deltaY, 1, pulling ? Effect.MOVER_PULL : Effect.MOVER_GRAB);
    }

    public LinkMotionBlockRequest(int sourceSlot, int deltaX, int deltaY, int value) {
        this(sourceSlot, deltaX, deltaY, value, Effect.MOTION_BLOCK);
    }

    public LinkMotionBlockRequest(int sourceSlot) {
        this(sourceSlot, 0, 0, 2);
    }

    public LinkMotionBlockRequest(int sourceSlot, int deltaX, int deltaY) {
        this(sourceSlot, deltaX, deltaY, 2);
    }

    public LinkMotionBlockRequest {
        Objects.requireNonNull(effect, "effect");
        if ((value & ~255) != 0) throw new IllegalArgumentException("Interaction block must be an unsigned byte");
        if (sourceSlot < 0 || sourceSlot >= RoomEntity.SLOT_COUNT) {
            throw new IllegalArgumentException("Link motion-block source slot out of range: " + sourceSlot);
        }
    }
}
