package linksawakening.render;

import linksawakening.dialog.DialogController;
import linksawakening.gpu.GPU;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;
import linksawakening.scene.BackgroundScene;
import linksawakening.scene.BackgroundSceneCatalog;
import linksawakening.scene.BackgroundSceneLoader;

/** Select map from bank $01, including the visited-room overlay and location inspector. */
public final class WorldMapLayer implements HardwareRenderLayer {
    private final Rom rom;
    private final GPU tiles = new GPU();
    private final BackgroundScene scene;
    private final DialogRenderLayer dialog = new DialogRenderLayer(null);
    private byte[] statuses;
    private int playerRoom;
    private int cursor;
    private int frame;
    private int icon;
    private int iconRoom;
    private int iconIn;
    private int iconOut;
    private boolean showObjects;

    public WorldMapLayer(Rom rom) {
        this.rom = rom;
        scene = new BackgroundSceneLoader(rom).load(BackgroundSceneCatalog.WORLD_MAP);
        tiles.loadWorldMapTiles(rom);
    }

    public void open(int roomId, byte[] overworldStatuses) {
        open(roomId, overworldStatuses, false);
    }

    private boolean libraryMap;

    public void open(int roomId, byte[] overworldStatuses, boolean libraryMap) {
        this.libraryMap = libraryMap;
        statuses = overworldStatuses.clone();
        playerRoom = cursor = iconRoom = roomId;
        icon = iconFor(cursor);
        frame = iconIn = iconOut = 0;
        var tileTable = RomSymbols.InnerWorldMapTilemap;
        var attrTable = RomSymbols.InnerWorldMapAttrmap;
        for (int room = 0; room < 256; room++) {
            int cell = 34 + (room >> 4) * 32 + (room & 15);
            boolean visited = libraryMap || (statuses[room] & 0x80) != 0;
            scene.tilemap()[cell] = visited ? rom.u8(tileTable.plus(room)) : 0x2C;
            scene.attrmap()[cell] = visited ? rom.u8(attrTable.plus(room)) : 1;
        }
    }

    public void tick() {
        frame++;
        if (iconIn > 0) iconIn--;
        if (iconOut > 0) iconOut--;
    }

    public boolean moveCursor(int dx, int dy) {
        if (!isCursorMovementReady()) return false;
        int next = (((cursor >> 4) + dy) & 15) * 16 + ((cursor + dx) & 15);
        if ((!libraryMap && statuses[next] == 0) || next == cursor) return false;
        cursor = next;
        int nextIcon = iconFor(cursor);
        if (nextIcon != 0) {
            if (icon == 0) iconIn = 16;
            iconRoom = cursor;
        } else if (icon != 0) {
            iconOut = 16;
        }
        icon = nextIcon;
        return true;
    }

    public int cursorRoom() {
        return cursor;
    }

    public boolean isCursorMovementReady() {
        return iconIn == 0 && iconOut == 0;
    }

    private int specialLocation(int room) {
        int value = rom.u8(RomSymbols.MapSpecialLocationNamesTable.plus(room));
        return value < 16 && (libraryMap || (statuses[room] & 0x20) == 0) ? 0 : value;
    }

    private int iconFor(int room) {
        int special = specialLocation(room);
        return special == 0 ? 0 : ((special >> 4) & 7) + 1;
    }

    public int locationDialogIndex() {
        int special = specialLocation(cursor);
        if (special != 0) return rom.u8(RomSymbols.MapSpecialLocationNamesLookupTable.plus(special));
        if (cursor == 0x24 || cursor == 0x34) return 0x76;
        return rom.u8(RomSymbols.MapLocationNamesTable.plus(((cursor >> 2) & 0x38) + ((cursor >> 1) & 7)));
    }

    public int locationDialogTable() {
        return locationDialogIndex() == 0xA7 || cursor == 0x37 ? 1 : 0;
    }

    public void configurePresentation(DialogController controller, boolean showObjects) {
        this.showObjects = showObjects;
        dialog.configure(controller, scene.palettes()[1], scene.objectPalettes(), frame);
    }

    @Override
    public void submit(HardwareFrame hardware, GPU ignored) {
        HardwareBackgroundRenderer.renderBackground(
                hardware, tiles, scene.tilemap(), scene.attrmap(), scene.palettes(), 32, 32, 20, 18, 0, 0);
        if (!showObjects) return;
        var context = RenderContext.indexed(tiles, hardware);
        int x = (cursor & 15) * 8 + 12;
        int y = (cursor >> 4) * 8 + 4;
        sprite(context, (playerRoom & 15) * 8 + 16, (playerRoom >> 4) * 8 + 8, 0x3E, 0);
        if ((frame & 16) == 0) {
            sprite(context, x - 10, y + 4, 0xF6, 0);
            sprite(context, x + 19, y + 4, 0xF6, 0x20);
            sprite(context, x + 4, y - 10, 0xF8, 0);
            sprite(context, x + 4, y + 11, 0xF8, 0x40);
        }
        sprite(context, x, y, 0xF0, 0);
        sprite(context, x + 8, y, 0xF0, 0x20);
        if (icon != 0 || iconOut > 0) renderIcon(context);
        dialog.submit(hardware, tiles);
    }

    private void renderIcon(RenderContext context) {
        int quadrant = (iconRoom >= 0x70 ? 2 : 0) + ((iconRoom & 15) < 8 ? 1 : 0);
        int x = rom.u8(RomSymbols.Data_001_5C41.plus(quadrant)) - 8;
        int y = rom.u8(RomSymbols.Data_001_5C45.plus(quadrant)) - 16;
        int phase = iconOut > 0 ? (16 - iconOut) / 4 : Math.max(0, iconIn - 1) / 4;
        RomAddress rect = RomSymbols.Data_001_5BAD.plus(phase * 32);
        for (int i = 7; i >= 0; i--) {
            RomAddress at = rect.plus(i * 4);
            sprite(context, x + rom.s8(at.plus(1)), y + rom.s8(at), rom.u8(at.plus(2)), rom.u8(at.plus(3)));
        }
        if (phase == 0 && icon != 0) {
            RomAddress at = RomSymbols.Data_001_5C2D.plus((icon - 1) * 4);
            sprite(context, x, y, rom.u8(at), rom.u8(at.plus(1)));
            sprite(context, x + 8, y, rom.u8(at.plus(2)), rom.u8(at.plus(3)));
        }
    }

    private void sprite(RenderContext context, int x, int y, int tile, int attr) {
        OamDrawing.draw8x16(
                context, tiles, tile, x, y, (attr & 32) != 0, (attr & 64) != 0, scene.objectPalettes()[attr & 7]);
    }
}
