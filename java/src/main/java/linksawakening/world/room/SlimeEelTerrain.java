package linksawakening.world.room;

import java.util.HashMap;
import java.util.Map;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;

/** Retains bank 05's direct BG writes across room tilemap rebuilds. Object and BG writes have different timing. */
final class SlimeEelTerrain {
    private final Map<Integer, Integer> cells = new HashMap<>();
    private int stage;

    void advance(int next, RoomContents contents, Rom rom, RoomTilemapBuilder builder) {
        if (next <= stage) return;
        var room = contents.room();
        var objects = room.roomObjectsArea();
        int stride = RoomConstants.ROOM_TILE_WIDTH;
        // 05:6D42 prepares the draw address at (0x38, 0x30); the object-attribute writes start one BG tile to the
        // right.
        int origin = 6 * stride + 7;
        if (next <= 2) {
            if (next == 2) {
                objects[0x45] = objects[0x46] = 0xAF;
                objects[0x55] = objects[0x56] = 0xB0;
            }
            var attrs = next == 2
                    ? builder.buildIndoor(room.mapId(), room.roomId(), objects).tileAttrs()
                    : room.tileAttrs();
            for (int row = 0; row < 4; row++) {
                for (int col = 0; col < (next == 2 ? 5 : 4); col++) {
                    int i = origin + row * stride + col;
                    // Each immediate tile operand in the four-byte column command is three bytes after the previous
                    // one.
                    int tile = next == 1
                            ? rom.u8(RomSymbols.func_005_6E4A.plus(0x0D + (col & 1) * 0x18 + row * 3))
                            : col < 4 ? rom.u8(RomSymbols.func_005_6E15.plus(0x0D + row * 3)) : room.tileIds()[i];
                    int attr = next == 2 && col > 0 ? attrs[i] : room.tileAttrs()[i];
                    cells.put(i, (attr << 8) | tile);
                }
            }
        } else {
            if (stage == 2) {
                // All four collision holes change on the first explosion. Only the current hole gets a draw command.
                for (int h = 0; h < 4; h++) {
                    int pos = holeTile(rom, h);
                    for (int k = 0; k < 8; k++) {
                        int i = pos + (k / 4) * stride + k % 4;
                        cells.put(i, (room.tileAttrs()[i] << 8) | room.tileIds()[i]);
                    }
                }
                objects[0x13] = objects[0x17] = 0xD5;
                objects[0x14] = objects[0x18] = 0xD6;
                objects[0x83] = objects[0x87] = 0xD7;
                objects[0x84] = objects[0x88] = 0xD8;
            }
            int hole = next - 3;
            for (int k = 0; k < 8; k++) {
                int i = holeTile(rom, hole) + (k / 4) * stride + k % 4;
                cells.put(i, (room.tileAttrs()[i] << 8) | rom.u8(RomSymbols.Data_005_6D22.plus(hole * 8 + k)));
            }
        }
        stage = next;
        draw(contents);
    }

    private static int holeTile(Rom rom, int hole) {
        return (rom.u8(RomSymbols.Data_005_6D1E.plus(hole)) >> 3) * RoomConstants.ROOM_TILE_WIDTH
                + (rom.u8(RomSymbols.Data_005_6D1A.plus(hole)) >> 3);
    }

    void draw(RoomContents contents) {
        for (var entry : cells.entrySet()) {
            contents.room().tileIds()[entry.getKey()] = entry.getValue() & 255;
            contents.room().tileAttrs()[entry.getKey()] = entry.getValue() >>> 8;
        }
    }
}
