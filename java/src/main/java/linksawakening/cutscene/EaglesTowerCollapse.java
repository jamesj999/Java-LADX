package linksawakening.cutscene;

import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;

/** The bank 1 picture handler runs its automatic collapse branch for map $06. */
public final class EaglesTowerCollapse extends RoomPicture {
    private static final int SCREEN_SHAKE_VERTICAL = 0xC156;
    private int scrollY;
    private int loadFramesRemaining;

    public EaglesTowerCollapse(Rom rom, int frame) {
        super(rom, 8, frame, 0, new int[0]);
        write8(0xDBA5, 1); // wIsIndoor controls FileSaveFadeOut's return path.
        write8(0xFFF7, 6); // hMapId selects the tower picture, tilemap and sprites.
        write8(0xDB9A, 0x80); // wWindowY before the scene hides the HUD.
        whiteDisplay();
    }

    @Override
    RomAddress handler() {
        return RomSymbols.PeachPictureEntryPoint;
    }

    @Override
    public void tick(int held, int pressed) {
        if (loadFramesRemaining > 0) {
            loadFramesRemaining--;
            return;
        }

        int previous = subtype();
        super.tick(held, pressed);
        if (subtype() == previous) return;
        // The original LCD-off loads span extra frames beyond the shared player's
        // synchronous tileset $0F, tileset $21 and tilemap $24 loads.
        loadFramesRemaining = switch (subtype()) {
            case 2, 4 -> 2;
            case 3 -> 1;
            default -> 0;
        };
    }

    @Override
    void updateScroll() {
        // The render loop sets SCY before the handler writes the next shake offset.
        scrollY = (super.scrollY(0) + read8(SCREEN_SHAKE_VERTICAL)) & 0xFF;
    }

    @Override
    public int scrollY(int y) {
        return scrollY;
    }
}
