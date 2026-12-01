package linksawakening.world.entity;

/** Room-local state for OwlStatueSouthFaceShrine ($18:5E1B). */
public final class FaceShrineMuralState {
    private int state;
    private int spriteVariant;
    private boolean readable;
    private boolean startRequested;

    public void setLight(int effectAddress, int backgroundPalette) {
        spriteVariant = effectAddress == 0 ? 1 : 0;
        readable = backgroundPalette == 0xE4;
    }

    int spriteVariant() {
        return spriteVariant;
    }

    boolean initializeIfNeeded() {
        if (state != 0) return false;
        state = 1;
        return true;
    }

    boolean beginReading() {
        if (readable) state = 2;
        return readable;
    }

    boolean startIfReady() {
        if (state != 2) return false;
        startRequested = true;
        state = 0;
        return true;
    }

    public boolean consumeStart() {
        boolean result = startRequested;
        startRequested = false;
        return result;
    }
}
