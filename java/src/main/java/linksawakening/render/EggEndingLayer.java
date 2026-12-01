package linksawakening.render;

import linksawakening.cutscene.EggEnding;
import linksawakening.gpu.GPU;

/** BG map select, line scroll and 8x16 OAM for the Egg ending. */
public final class EggEndingLayer implements HardwareRenderLayer {
    private final EggEnding scene;
    private final int[][] palettes = new int[16][4];

    public EggEndingLayer(EggEnding scene) {
        this.scene = scene;
    }

    @Override
    public void submit(HardwareFrame frame, GPU ignored) {
        for (int i = 0; i < 64; i++) palettes[i / 4][i % 4] = scene.color(i);
        var tiles = scene.tiles(0);
        var attributes = scene.tiles(1);
        int base = (scene.read8(0xD6FD) & 8) == 0 ? 0x1800 : 0x1C00;
        for (int y = 0; y < 144; y++) {
            int sy = (y + scene.scrollY(y)) & 255;
            int sx = scene.scrollX(y);
            for (int x = 0; x < 160; ) {
                int bx = (x + sx) & 255;
                int cell = base + (sy / 8) * 32 + bx / 8;
                int id = tiles.readVRAM(cell) & 255;
                int attr = attributes.readVRAM(cell) & 255;
                var tile = scene.tiles((attr >> 3) & 1).getTile(IndexedRenderer.resolveSignedBgTileIndex(id));
                int ty = (sy & 7) ^ ((attr & 64) != 0 ? 7 : 0);
                int end = Math.min(160, x + 8 - (bx & 7));
                while (x < end) {
                    int tx = (bx++ & 7) ^ ((attr & 32) != 0 ? 7 : 0);
                    frame.backgroundPixel(x++, y, tile.getPixel(tx, ty), palettes[attr & 7], id, attr);
                }
            }
        }
        for (int p = 0xFE9C; p >= 0xFE00; p -= 4) {
            int y = scene.read8(p) - 16, x = scene.read8(p + 1) - 8;
            if (y < -15 || y >= 144 || x < -7 || x >= 160) continue;
            int tile = scene.read8(p + 2) & 254, attr = scene.read8(p + 3);
            var bank = scene.tiles((attr >> 3) & 1);
            boolean fy = (attr & 64) != 0;
            frame.append8x16(
                    bank.getTile(fy ? tile + 1 : tile),
                    bank.getTile(fy ? tile : tile + 1),
                    x,
                    y,
                    (attr & 32) != 0,
                    fy,
                    palettes[8 + (attr & 7)],
                    (attr & 128) != 0);
        }
    }
}
