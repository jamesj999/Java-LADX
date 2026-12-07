package linksawakening.cutscene;

import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;

public final class FaceShrineMural extends RoomPicture {
    private static final RomAddress HANDLER = RomSymbols.FaceShrineMuralEntryPoint;

    public FaceShrineMural(Rom rom, int frame, int tunic, int[] name) {
        super(rom, 10, frame, tunic, name);
        write8(0xDBA5, 1);
    }

    @Override
    RomAddress handler() {
        return HANDLER;
    }
}
