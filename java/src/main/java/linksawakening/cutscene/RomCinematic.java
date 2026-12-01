package linksawakening.cutscene;

import java.util.Arrays;
import linksawakening.gpu.GPU;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomBank;
import linksawakening.rom.RomRoutineCpu;
import linksawakening.rom.RomSlice;
import linksawakening.rom.RomSymbols;

/** Scene-local ROM execution, CGB video memory and frame services. */
public abstract sealed class RomCinematic implements RomRoutineCpu.Bus permits EggEnding, RoomPicture {
    static final int BASE_SCROLL_X = 0xFF96;
    static final int BASE_SCROLL_Y = 0xFF97;
    private static final int LCD_CONTROL = 0xD6FD;
    private static final int TILESET_TO_LOAD = 0xD6FE;
    private static final int MAP_TO_LOAD = 0xD6FF;
    private static final int OAM_DMA = 0xFFC0;
    private static final int wCurrentBank = 0xDBAF;
    private static final int rSVBK = 0xFF70;
    private static final int rVBK = 0xFF4F;
    private static final int DIALOG_STATE = 0xC19F;
    private static final int DIALOG_INDEX = 0xC173;
    private static final int HELD_BUTTONS = 0xFFCB;
    private static final int PRESSED_BUTTONS = 0xFFCC;

    private final RomSlice program;
    private final RomRoutineCpu cpu = new RomRoutineCpu(this, 160_000);
    private final byte[] ram = new byte[65536];
    private final byte[][] workBanks = new byte[8][0x1000];
    private final GPU[] video = {new GPU(), new GPU()};
    private final byte[] colors = new byte[128];
    private int bank, workBank = 1, videoBank;
    static final int SUBTYPE = 0xDB96, FRAME = 0xFFE7;

    RomCinematic(Rom rom, int gameplayType, int frame, int tunic, int[] name) {
        program = rom.view(RomAddress.fromOffset(0), rom.size());
        write8(0xDB95, gameplayType);
        write8(0xFFFE, 1);
        write8(LCD_CONTROL, 0x87);
        write8(0xDC0F, tunic);
        for (int i = 0; i < name.length; i++) write8(0xDB4F + i, name[i]);
        write8(FRAME, frame);
    }

    final void whiteDisplay() {
        Arrays.fill(colors, (byte) 255);
    }

    public int subtype() {
        return read8(SUBTYPE);
    }

    public int dialogId() {
        return read8(DIALOG_STATE) == 0 ? -1 : (read8(0xC112) << 8) | read8(DIALOG_INDEX);
    }

    public boolean tallSprites() {
        return (read8(LCD_CONTROL) & 4) != 0;
    }

    public int mapOffset() {
        return (read8(LCD_CONTROL) & 8) == 0 ? 0x1800 : 0x1C00;
    }

    public GPU tiles(int index) {
        return video[index];
    }

    public int color(int index) {
        return RomBank.decodeRgb555((colors[index * 2] & 255) | ((colors[index * 2 + 1] & 255) << 8));
    }

    public int scrollX(int y) {
        return read8(BASE_SCROLL_X);
    }

    public int scrollY(int y) {
        return read8(BASE_SCROLL_Y);
    }

    void updateScroll() {}

    abstract RomAddress handler();

    public void tick(int held, int pressed) {
        if (read8(TILESET_TO_LOAD) != 0 || read8(MAP_TO_LOAD) != 0) {
            run(RomSymbols.LoadRequestedGfx);
        } else {
            write8(FRAME, read8(FRAME) + 1);
            write8(HELD_BUTTONS, held);
            write8(PRESSED_BUTTONS, pressed);
            updateScroll();
            run(RomSymbols.HideAllSprites);
            run(handler());
            afterHandler();
            run(RomSymbols.LoadPaletteForTilemap);
            run(RomSymbols.HideSprites);
        }
        // VBlank's dialog, animated tiles, draw commands, OAM DMA and palette transfers.
        // Registers are local to this call. Stop before the interrupt stack epilogue.
        bank = 0x2C;
        write8(rSVBK, 0);
        cpu.runFrom(0x0493, 0x0569);
    }

    void afterHandler() {}

    final void run(RomAddress routine) {
        if (routine.bank() != 0) {
            bank = routine.bank();
            write8(wCurrentBank, bank);
        }
        cpu.runFrom(routine.address());
    }

    public int takeMusic() {
        return take(0xD368);
    }

    public int takeJingle() {
        return take(0xFFF2);
    }

    public int takeWave() {
        return take(0xFFF3);
    }

    public int takeNoise() {
        return take(0xFFF4);
    }

    private int take(int address) {
        int value = read8(address);
        write8(address, 0);
        return value;
    }

    @Override
    public int read8(int address) {
        if (address < 0x4000) return program.u8(address);
        if (address < 0x8000) return program.u8(bank * 0x4000 + address - 0x4000);
        if (address < 0xA000) return video[videoBank].readVRAM(address - 0x8000) & 255;
        if (address >= 0xD000 && address < 0xE000) return workBanks[workBank][address - 0xD000] & 255;
        return ram[address] & 255;
    }

    @Override
    public void write8(int address, int value) {
        if (address == 0x2100) {
            bank = value & 255;
            return;
        }
        if (address < 0x8000) return;
        if (address < 0xA000) {
            video[videoBank].writeVRAM(address - 0x8000, (byte) value);
            return;
        }
        if (address >= 0xD000 && address < 0xE000) {
            workBanks[workBank][address - 0xD000] = (byte) value;
            return;
        }
        ram[address] = (byte) value;
        switch (address) {
            case rVBK -> videoBank = value & 1;
            case rSVBK -> workBank = Math.max(1, value & 7);
                // CopyDataToVRAM starts general-purpose CGB DMA while the source bank is mapped.
            case 0xFF55 -> {
                int source = (read8(0xFF51) << 8) | (read8(0xFF52) & 0xF0);
                int dest = 0x8000 | ((read8(0xFF53) & 31) << 8) | (read8(0xFF54) & 0xF0);
                int size = ((value & 127) + 1) * 16;
                for (int i = 0; i < size; i++) write8(dest + i, read8(source + i));
                ram[address] = (byte) 0xFF;
            }
            case 0xFF69, 0xFF6B -> {
                int port = read8(address - 1);
                colors[(address == 0xFF69 ? 0 : 64) + (port & 63)] = (byte) value;
                if ((port & 128) != 0) ram[address - 1] = (byte) (128 | ((port + 1) & 63));
            }
            default -> {}
        }
    }

    @Override
    public boolean hostCall(int address, RomRoutineCpu registers) {
        switch (address) {
            case 0x28CF -> /* LCDOff completes synchronously between frames. */ write8(0xFF40, read8(0xFF40) & 127);
            case OAM_DMA -> System.arraycopy(ram, 0xC000, ram, 0xFE00, 160);
            case 0x27F2 -> write8(0xD368, 0xFF);
            default -> {
                return false;
            }
        }
        return true;
    }
}
