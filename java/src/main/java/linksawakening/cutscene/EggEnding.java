package linksawakening.cutscene;

import java.util.Arrays;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;

public final class EggEnding extends RomCinematic {
    private static final int SHAKE_X = 0xC155;
    private static final int SHAKE_Y = 0xC156;
    private static final int TRANSITION_GFX = 0xC17F;
    private static final int GFX_FRAME = 0xC180;
    private static final int WAVE_PAGE = 0xD005;
    private final int[] wave, bob;
    private final int[] lineX = new int[144], lineY = new int[144];

    public EggEnding(Rom rom, int frame, int tunic, int deathsBcd, int[] name) {
        super(rom, 1, frame, tunic, name);
        write8(0xC16B, 4);
        write8(0xDB57, deathsBcd);
        write8(0xDB58, deathsBcd >>> 8);
        whiteDisplay();
        wave = rom.s8Table(RomSymbols.Data_017_49B7, 256);
        bob = rom.u8Table(RomSymbols.Data_017_48CD, 16);
    }

    @Override
    RomAddress handler() {
        return RomSymbols.EndCreditsHandler;
    }

    public int subscene() {
        return read8(0xD00E);
    }

    public int roomFadeStep() {
        return (read8(0xD001) + 1) / 2;
    }

    @Override
    public int scrollX(int y) {
        return lineX[y];
    }

    @Override
    public int scrollY(int y) {
        return lineY[y];
    }

    /** ApplyWindFishVfx writes SCX/SCY on lines 1..95. After the last write it
     * clears SCX and leaves SCY latched. Floating uses LYC to restore base SCY. */
    @Override
    void updateScroll() {
        int x = read8(BASE_SCROLL_X) + read8(SHAKE_X);
        int y = read8(BASE_SCROLL_Y) + read8(SHAKE_Y);
        Arrays.fill(lineX, x);
        Arrays.fill(lineY, y);
        // InterruptLCDStatus switches SCY at LYC during Link's close-up on the sea.
        if (subtype() == 5 && (read8(0xFFFF) & 2) != 0) {
            Arrays.fill(lineY, Math.min(read8(0xFF45), lineY.length), lineY.length, read8(0xD000));
        }
        int effect = read8(TRANSITION_GFX);
        if (effect != 0xFE && effect != 0xFF) return;
        int base = bob[(read8(FRAME) >> 3) & 15] - 5;
        if (effect == 0xFE) {
            Arrays.fill(lineY, 0, read8(0xFF45), base);
            return;
        }
        int phase = read8(GFX_FRAME) + 1;
        write8(GFX_FRAME, phase);
        lineY[0] = base;
        int wavePage = read8(WAVE_PAGE);
        for (int row = 1; row < 96; row++) {
            int delta = wave[wavePage | ((row + phase) & 31)];
            lineX[row] = x + delta;
            lineY[row] = base + (delta >> 1);
        }
        Arrays.fill(lineY, 96, lineY.length, lineY[95]);
    }
}
