package linksawakening.world.entity.event;

import linksawakening.world.entity.RoomEntity;

/** A ROM handler request to start the shared shake timer or set this frame's horizontal offset. */
public record ScreenShakeRequest(int sourceSlot, int countdown, int phase, int frameHorizontal)
        implements EntityRequest {
    public ScreenShakeRequest(int sourceSlot, int countdown, int phase) {
        this(sourceSlot, countdown, phase, 0);
    }

    public static ScreenShakeRequest horizontalFrame(int sourceSlot, int horizontal) {
        return new ScreenShakeRequest(sourceSlot, 0, 0, horizontal);
    }

    public ScreenShakeRequest {
        if (sourceSlot < 0 || sourceSlot >= RoomEntity.SLOT_COUNT) {
            throw new IllegalArgumentException("Screen-shake source slot out of range: " + sourceSlot);
        }
        if (frameHorizontal < -1 || frameHorizontal > 1 || (frameHorizontal != 0 && (countdown != 0 || phase != 0))) {
            throw new IllegalArgumentException("Invalid direct screen-shake offset");
        }
        if (countdown < 0 || countdown > 0xFF) {
            throw new IllegalArgumentException("Screen-shake countdown must be an unsigned byte");
        }
        if (phase < 0 || phase > 0x04 || (phase & 0x01) != 0) {
            throw new IllegalArgumentException("Screen-shake phase must be 0, 2, or 4");
        }
    }
}
