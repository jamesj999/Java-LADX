package linksawakening.world.entity;

/** Room-local state for OwlStatueSouthFaceShrine ($18:5E1B). */
public final class FaceShrineMuralState {
    int state;
    int spriteVariant;
    boolean readable;
    boolean startRequested;

    public void setLight(int effectAddress, int backgroundPalette) {
        spriteVariant = effectAddress == 0 ? 1 : 0;
        readable = backgroundPalette == 0xE4;
    }

    public boolean consumeStart() {
        boolean result = startRequested;
        startRequested = false;
        return result;
    }
}
