package linksawakening.render;

import linksawakening.cutscene.RomCinematic;
import linksawakening.gpu.GPU;

/** BG map select, line scroll and LCDC-selected OAM sizes for ROM cinematics. */
public final class RomCinematicLayer implements HardwareRenderLayer {
    private final RomCinematic scene;
    private final int[][] palettes = new int[16][4];

    public RomCinematicLayer(RomCinematic scene) {
        this.scene = scene;
    }

    @Override
    public void submit(HardwareFrame frame, GPU ignored) {
        for (int i = 0; i < 64; i++) palettes[i / 4][i % 4] = scene.color(i);
        var tiles = scene.tiles(0);
        var attributes = scene.tiles(1);
        int base = scene.mapOffset();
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
        boolean tall = scene.tallSprites();
        for (int p = 0xFE9C; p >= 0xFE00; p -= 4) {
            int y = scene.read8(p) - 16, x = scene.read8(p + 1) - 8;
            if (y < (tall ? -15 : -7) || y >= 144 || x < -7 || x >= 160) continue;
            int tile = scene.read8(p + 2), attr = scene.read8(p + 3);
            var bank = scene.tiles((attr >> 3) & 1);
            boolean fy = (attr & 64) != 0;
            boolean fx = (attr & 32) != 0, behind = (attr & 128) != 0;
            int[] palette = palettes[8 + (attr & 7)];
            if (!tall) {
                frame.append(bank.getTile(tile), x, y, fx, fy, palette, behind);
                continue;
            }
            tile &= 254;
            frame.append8x16(
                    bank.getTile(fy ? tile + 1 : tile),
                    bank.getTile(fy ? tile : tile + 1),
                    x,
                    y,
                    fx,
                    fy,
                    palette,
                    behind);
        }
    }
}
