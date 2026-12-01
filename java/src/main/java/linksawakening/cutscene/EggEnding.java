package linksawakening.cutscene;

import java.util.Arrays;
import linksawakening.gpu.GPU;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomBank;
import linksawakening.rom.RomRoutineCpu;
import linksawakening.rom.RomSlice;
import linksawakening.rom.RomSymbols;

/** Bank $17 owns the scene, actors, dialog and loader requests. The session supplies
 * one frame at a time, buttons and sound output. Scene memory is discarded on a new entry. */
public final class EggEnding implements RomRoutineCpu.Bus {
    private static final int BASE_SCROLL_X = 0xFF96;
    private static final int BASE_SCROLL_Y = 0xFF97;
    private static final int SHAKE_X = 0xC155;
    private static final int SHAKE_Y = 0xC156;
    private static final int TRANSITION_GFX = 0xC17F;
    private static final int GFX_FRAME = 0xC180;
    private static final int WAVE_PAGE = 0xD005;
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
    private final int[] wave, bob;
    private final int[] lineX = new int[144], lineY = new int[144];
    private int bank, workBank = 1, videoBank;
    private static final int SUBTYPE = 0xDB96, SUBSCENE = 0xD00E, FRAME = 0xFFE7;

    public EggEnding(Rom rom, int frame, int tunic, int deathsBcd, int[] name) {
        program = rom.view(RomAddress.fromOffset(0), rom.size());
        wave = rom.s8Table(RomSymbols.Data_017_49B7, 256);
        bob = rom.u8Table(RomSymbols.Data_017_48CD, 16);
        write8(0xDB95, 1);
        write8(0xFFFE, 1);
        write8(LCD_CONTROL, 0x87);
        write8(0xC16B, 4);
        write8(0xDC0F, tunic);
        write8(0xDB57, deathsBcd);
        write8(0xDB58, deathsBcd >>> 8);
        for (int i = 0; i < name.length; i++) write8(0xDB4F + i, name[i]);
        write8(FRAME, frame);
        // The outgoing room reaches saturated white before the first credits tileset.
        Arrays.fill(colors, (byte) 0xff);
    }

    public int subtype() {
        return read8(SUBTYPE);
    }

    public int subscene() {
        return read8(SUBSCENE);
    }

    public int dialogId() {
        return read8(DIALOG_STATE) == 0 ? -1 : read8(DIALOG_INDEX);
    }

    public int roomFadeStep() {
        return (read8(0xD001) + 1) / 2;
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
        return lineX[y];
    }

    public int scrollY(int y) {
        return lineY[y];
    }

    public void tick(int held, int pressed) {
        if (read8(TILESET_TO_LOAD) != 0 || read8(MAP_TO_LOAD) != 0) {
            run(RomSymbols.LoadRequestedGfx);
        } else {
            write8(FRAME, read8(FRAME) + 1);
            write8(HELD_BUTTONS, held);
            write8(PRESSED_BUTTONS, pressed);
            scroll();
            run(RomSymbols.HideAllSprites);
            run(RomSymbols.EndCreditsHandler);
            run(RomSymbols.LoadPaletteForTilemap);
            run(RomSymbols.HideSprites);
        }
        // VBlank's dialog, animated tiles, draw commands, OAM DMA and palette transfers.
        // Registers are local to this call. Stop before the interrupt stack epilogue.
        bank = 0x2C;
        write8(rSVBK, 0);
        cpu.runFrom(0x0493, 0x0569);
    }

    /** ApplyWindFishVfx writes SCX/SCY on lines 1..95. After the last write it
     * clears SCX and leaves SCY latched. Floating uses LYC to restore base SCY. */
    private void scroll() {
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

    private void run(RomAddress routine) {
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
