package linksawakening.cutscene;

import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;

/** ROM picture scenes that return to the current room via FileSaveFadeOut. */
public abstract sealed class RoomPicture extends RomCinematic permits EaglesTowerCollapse, FaceShrineMural, MarinBeach {
    private static final RomAddress DIALOG_AND_PALETTES = RomSymbols.returnFromGameplayHandler;

    RoomPicture(Rom rom, int gameplay, int frame, int tunic, int[] name) {
        super(rom, gameplay, frame, tunic, name);
        // The scene loaders retain the solid sky and dialog tiles from the overworld.
        tiles(0).loadBaseOverworldTiles(rom);
        write8(0xD6FD, 0xE7);
    }

    @Override
    void afterHandler() {
        run(DIALOG_AND_PALETTES);
    }

    /** func_020_6A68 adds four levels per alternate palette tick during entry. */
    public int entryBrightness() {
        return ((read8(0xC16C) + 1) / 2) * 4;
    }

    public boolean returnedToWorld() {
        return read8(0xDB95) == 0x0B;
    }
}
