package linksawakening.world.entity;

import java.util.function.IntSupplier;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;

/** Bank 15 book tables and modal requests for one loaded Mabe library. */
public final class LibraryBooks {
    private final Rom rom;
    private final IntSupplier eggClue;
    private boolean mapRequested;

    public LibraryBooks(Rom rom, IntSupplier eggClue) {
        this.rom = rom;
        this.eggClue = eggClue;
    }

    public int prompt(int x, int y) {
        int column = x < 0x20 ? 0 : x < 0x40 ? 1 : x < 0x70 ? 2 : 3;
        return 0x200 | rom.u8(RomSymbols.Data_015_7EB0.plus(column + (y < 0x40 ? 0 : 4)));
    }

    public int closedSpriteAddress(int slot) {
        return rom.u16le(RomSymbols.Data_015_7E5F.plus(slot * 2));
    }

    public int readEggClue() {
        return eggClue.getAsInt();
    }

    public void requestMap() {
        mapRequested = true;
    }

    public boolean consumeMapRequest() {
        boolean requested = mapRequested;
        mapRequested = false;
        return requested;
    }
}
