package linksawakening.cutscene;

import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;

/** Gameplay $09. The bank 01 handler also enters the common dialog/palette epilogue. */
public final class MarinBeach extends RomCinematic {
    private static final RomAddress DIALOG_AND_PALETTES = new RomAddress(0, 0x101A);
    private static final RomAddress HANDLER = new RomAddress(1, 0x6203);

    public MarinBeach(Rom rom, int frame, int tunic, int[] name) {
        super(rom, 9, frame, tunic, name);
        // The scene loaders retain the solid sky and dialog tiles from the overworld.
        tiles(0).loadBaseOverworldTiles(rom);
        write8(0xD6FD, 0xE7);
    }

    @Override
    RomAddress handler() {
        return HANDLER;
    }

    @Override
    void afterHandler() {
        run(DIALOG_AND_PALETTES);
    }

    /** func_020_6A68 adds four levels per alternate palette tick during entry. */
    public int entryBrightness() {
        return ((read8(0xC16C) + 1) / 2) * 4;
    }

    public boolean recruiting() {
        return read8(0xDB73) != 0;
    }

    public boolean returnedToWorld() {
        return read8(0xDB95) == 0x0B;
    }
}
