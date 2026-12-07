package linksawakening.ui;

import linksawakening.gpu.GPU;
import linksawakening.render.HardwareFrame;
import linksawakening.render.IndexedRenderer;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;
import linksawakening.state.PlayerState;

/** RenderInventoryStatus in bank $20. */
final class InventoryStatusRenderer {
    private static final int LEFT = 0x53 - 8;
    private final Rom rom;
    private final GPU tiles = new GPU();

    InventoryStatusRenderer(Rom rom) {
        this.rom = rom;
        for (int i = 0; i < 0x400; i++) {
            tiles.writeVRAM(0x400 + i, (byte) rom.u8(RomSymbols.ColorDungeonNpcTiles.plus(i)));
        }
    }

    void render(byte[] buffer, int y, PlayerState player, int[][] palettes) {
        draw(
                y,
                player,
                (x, row, tile, attr) -> IndexedRenderer.drawSpriteTile8x16(
                        buffer,
                        tiles,
                        tile & 0xFE,
                        x,
                        row,
                        (attr & 0x20) != 0,
                        (attr & 0x40) != 0,
                        palettes[attr & 7]));
    }

    void submit(HardwareFrame frame, int y, PlayerState player, int[][] palettes) {
        draw(
                y,
                player,
                (x, row, tile, attr) -> frame.sprite8x16(
                        tiles, tile & 0xFE, x, row, (attr & 0x20) != 0, (attr & 0x40) != 0, palettes[attr & 7]));
    }

    private void draw(int y, PlayerState player, SpriteSink sink) {
        drawRow(
                sink,
                LEFT,
                y,
                pointer(RomSymbols.TunicStatusOAMTable.plus(
                        player.equipmentLevels().tunicType() * 2)),
                4);
        sink.draw(LEFT + 32, y, 0x7C, 3);
        // Eleven sprites are emitted on the first line. The LCD selects the first ten.
        int hearts = Math.min(3, player.progression().heartPieces());
        drawRow(sink, LEFT + 40, y, pointer(RomSymbols.Data_020_64A2.plus(hearts * 2)), 5);
        drawRow(sink, LEFT, y + 16, RomSymbols.Data_020_64AA, 3);
        drawRow(
                sink,
                LEFT + 24,
                y + 16,
                RomSymbols.Data_020_64B0.plus(player.progression().photoCount() * 4),
                2);
        drawRow(sink, LEFT + 40, y + 16, RomSymbols.Data_020_64E4, 5);
    }

    private RomAddress pointer(RomAddress entry) {
        int address = rom.u8(entry) | rom.u8(entry.plus(1)) << 8;
        return entry.plus(address - entry.address());
    }

    private void drawRow(SpriteSink sink, int x, int y, RomAddress row, int count) {
        for (int i = 0; i < count; i++) {
            RomAddress entry = row.plus(i * 2);
            sink.draw(x + i * 8, y, rom.u8(entry), rom.u8(entry.plus(1)));
        }
    }

    private interface SpriteSink {
        void draw(int x, int y, int tile, int attributes);
    }
}
