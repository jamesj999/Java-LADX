package linksawakening.cutscene;

import java.util.Arrays;
import linksawakening.gpu.GPU;
import linksawakening.rom.*;

/** Bank $17 owns the scene, actors, dialog and loader requests. The session supplies
 * one frame at a time, buttons and sound output. Scene memory is discarded on a new entry. */
public final class EggEnding implements RomRoutineCpu.Bus {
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

    public EggEnding(Rom rom, int frame, int tunic, int[] name) {
        program = rom.view(RomAddress.fromOffset(0), rom.size());
        wave = rom.s8Table(RomSymbols.Data_017_49B7, 256);
        bob = rom.u8Table(RomSymbols.Data_017_48CD, 16);
        write8(0xDB95, 1);
        write8(0xFFFE, 1);
        write8(0xD6FD, 0x87);
        write8(0xC16B, 4);
        write8(0xDC0F, tunic);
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
        return read8(0xC19F) == 0 ? -1 : read8(0xC173);
    }

    public int roomFadeStep() {
        return (read8(0xD001) + 1) / 2;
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
        if (subtype() >= 3) return;
        if (read8(0xD6FE) != 0 || read8(0xD6FF) != 0) {
            run(RomSymbols.LoadRequestedGfx);
        } else {
            write8(FRAME, read8(FRAME) + 1);
            write8(0xFFCB, held);
            write8(0xFFCC, pressed);
            scroll();
            run(RomSymbols.HideAllSprites);
            run(RomSymbols.EndCreditsHandler);
            run(RomSymbols.LoadPaletteForTilemap);
            run(RomSymbols.HideSprites);
        }
        // VBlank's dialog, animated tiles, draw commands, OAM DMA and palette transfers.
        // Registers are local to this call. Stop before the interrupt stack epilogue.
        bank = 0x2C;
        write8(0xFF70, 0);
        cpu.runFrom(0x0493, 0x0569);
    }

    private void scroll() {
        int x = read8(0xFF96) + read8(0xC155), y = read8(0xFF97) + read8(0xC156);
        Arrays.fill(lineX, x);
        Arrays.fill(lineY, y);
        int fx = read8(0xC17F);
        if (fx != 0xFE && fx != 0xFF) return;
        int base = bob[(read8(FRAME) >> 3) & 15] - 5;
        int phase = read8(0xC180);
        if (fx == 0xff) write8(0xC180, ++phase);
        for (int row = 0; row < 144; row++) {
            if (fx == 0xFE && row >= read8(0xFF45)) break;
            int delta = (fx == 0xff && row < 96) ? wave[read8(0xD005) | ((row + phase) & 31)] : 0;
            lineX[row] = x + delta;
            lineY[row] = base + (delta >> 1);
        }
    }

    private void run(RomAddress routine) {
        if (routine.bank() != 0) {
            bank = routine.bank();
            write8(0xDBAF, bank);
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
            case 0xFF4F -> videoBank = value & 1;
            case 0xFF70 -> workBank = Math.max(1, value & 7);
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
                // With a frame-based display there is no LCD scanline to wait for.
            case 0x28CF -> write8(0xFF40, read8(0xFF40) & 127);
            case 0xFFC0 -> System.arraycopy(ram, 0xC000, ram, 0xFE00, 160);
            case 0x27F2 -> write8(0xD368, 0xFF);
            default -> {
                return false;
            }
        }
        return true;
    }
}
