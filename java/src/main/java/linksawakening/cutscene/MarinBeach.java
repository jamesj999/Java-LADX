package linksawakening.cutscene;

import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;

public final class MarinBeach extends RoomPicture {
    private static final RomAddress HANDLER = RomSymbols.MarinBeachEntryPoint;

    public MarinBeach(Rom rom, int frame, int tunic, int[] name) {
        super(rom, 9, frame, tunic, name);
    }

    @Override
    RomAddress handler() {
        return HANDLER;
    }

    public boolean recruiting() {
        return read8(0xDB73) != 0;
    }
}
