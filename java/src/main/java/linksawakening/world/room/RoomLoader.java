package linksawakening.world.room;

import java.util.Objects;
import java.util.function.Supplier;
import linksawakening.entity.EntitySpriteCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomBank;
import linksawakening.rom.RomSymbols;
import linksawakening.state.Tunic;
import linksawakening.world.entity.EntityRoomLoader;
import linksawakening.world.entity.RoomEntitySnapshot;
import linksawakening.world.transition.Warp;

public final class RoomLoader {
    private static final int MAP_OVERWORLD = 0x00;

    private static final int ROOM_SECTION_OW_SECOND_HALF = 0x80;

    private final Rom romData;
    private final Supplier<Tunic> tunic;
    private final RoomObjectParser parser;
    private final RoomTilemapBuilder tilemapBuilder;
    private final RoomPaletteLoader paletteLoader;
    private final EntityRoomLoader entityLoader;
    private final EntitySpriteCatalog entitySpriteCatalog;

    /** Uses the caller-owned typed ROM; no copy or bank-alignment check is introduced. */
    public RoomLoader(Rom romData) {
        this(romData, () -> Tunic.GREEN);
    }

    public RoomLoader(Rom romData, Supplier<Tunic> tunic) {
        this.tunic = Objects.requireNonNull(tunic);
        this.romData = romData;
        this.parser = new RoomObjectParser(romData);
        this.tilemapBuilder = new RoomTilemapBuilder(romData);
        this.paletteLoader = new RoomPaletteLoader(romData);
        this.entityLoader = new EntityRoomLoader(romData);
        this.entitySpriteCatalog = new EntitySpriteCatalog(romData);
    }

    public LoadedRoom loadOverworld(int roomId) {
        return loadOverworld(roomId, 0);
    }

    LoadedRoom loadOverworld(int roomId, int clearedEntitiesMask) {
        return loadOverworld(roomId, clearedEntitiesMask, null);
    }

    LoadedRoom loadOverworld(int roomId, int clearedEntitiesMask, byte[] overworldRoomStatus) {
        return loadOverworld(roomId, clearedEntitiesMask, overworldRoomStatus, 0);
    }

    LoadedRoom loadOverworld(int roomId, int clearedEntitiesMask, byte[] overworldRoomStatus, int occupiedSlots) {
        int roomPointerOffset =
                RomSymbols.OverworldRoomPointers.plus(roomId * 2).offset();
        int roomLo = romData.u8(RomAddress.fromOffset(roomPointerOffset));
        int roomHi = romData.u8(RomAddress.fromOffset(roomPointerOffset + 1));
        int roomAddr = (roomHi << 8) | roomLo;

        int roomDataBank = roomId >= ROOM_SECTION_OW_SECOND_HALF
                ? RomSymbols.OverworldRoomsSecondHalf.bank()
                : RomSymbols.OverworldRoomPointers.bank();
        int roomDataOffset = RomBank.romOffset(roomDataBank, roomAddr);

        int roomStatusFlags = overworldRoomStatus == null || roomId < 0 || roomId >= overworldRoomStatus.length
                ? 0
                : Byte.toUnsignedInt(overworldRoomStatus[roomId]);
        if (roomId == 0x79 && (roomStatusFlags & RoomSessionRules.OW_ROOM_STATUS_LAYOUT_CHANGED) != 0) {
            roomDataOffset = RomSymbols.Overworld79Alt.offset();
        }
        boolean raisedShrine = roomId == RoomSessionRules.ROOM_OW_FACE_SHRINE_ENTRANCE
                && (roomStatusFlags & RoomSessionRules.OW_ROOM_STATUS_LAYOUT_CHANGED) != 0;
        RomAddress alternateOverlay = null;
        if (roomId == RoomSessionRules.ROOM_OW_EAGLES_TOWER_ENTRANCE
                && (roomStatusFlags & RoomSessionRules.OW_ROOM_STATUS_LAYOUT_CHANGED) != 0) {
            roomDataOffset = RomSymbols.Overworld0EAlt.offset();
            alternateOverlay = RomSymbols.RoomGBCOverlay0EAlt;
        }
        if (roomId == 0x06 && (roomStatusFlags & RoomSessionRules.OW_ROOM_STATUS_LAYOUT_CHANGED) != 0) {
            roomDataOffset = RomSymbols.Overworld06Alt.offset();
            alternateOverlay = RomSymbols.RoomGBCOverlay06Alt;
        }
        if (raisedShrine) {
            roomDataOffset = RomSymbols.Overworld8CAlt.offset();
            alternateOverlay = RomSymbols.RoomGBCOverlay8CAlt;
        }
        // Both halves of the cascade read the lower room's status ($00:3201, $20:6DF6).
        int entrance = RoomSessionRules.ROOM_OW_ANGLERS_TUNNEL_ENTRANCE;
        if ((roomId == 0x1B || roomId == entrance)
                && overworldRoomStatus != null
                && overworldRoomStatus.length > entrance
                && (overworldRoomStatus[entrance] & RoomSessionRules.OW_ROOM_STATUS_LAYOUT_CHANGED) != 0) {
            roomDataOffset = (roomId == entrance ? RomSymbols.Overworld2BAlt : RomSymbols.Overworld1BAlt).offset();
            alternateOverlay = roomId == entrance ? RomSymbols.RoomGBCOverlay2BAlt : RomSymbols.RoomGBCOverlay1BAlt;
        }
        int animatedTilesGroup = romData.u8(RomAddress.fromOffset(roomDataOffset));
        int floorObject = romData.u8(RomAddress.fromOffset(roomDataOffset + 1));
        RoomObjectParseResult parsed = parser.parseOverworld(roomDataOffset + 2, floorObject, roomStatusFlags, roomId);
        int[] objects = parsed.roomObjectsArea();
        if (roomId == 0x92 && (roomStatusFlags & 0x20) != 0) {
            // LoadRoomObject ($00:330F–3330) moves the weathervane up one cell.
            objects[RoomConstants.ROOM_OBJECTS_BASE + 0x25] = 0x91;
            objects[RoomConstants.ROOM_OBJECTS_BASE + 0x35] = 0x5E;
            objects[RoomConstants.ROOM_OBJECTS_BASE + 0x45] = 0xC6;
        }
        RoomTilemap tilemap = tilemapBuilder.buildOverworld(roomId, objects, alternateOverlay);
        RoomEntitySnapshot entities = loadEntities(new RoomEntityLoadInputs(
                EntityRoomLoader.RoomTable.OVERWORLD,
                roomId,
                clearedEntitiesMask,
                MAP_OVERWORLD,
                overworldRoomStatus,
                false,
                false,
                new RoomNpcPaletteInputs(0, 0),
                occupiedSlots));

        return new LoadedRoom(new LoadedRoomSpec(
                new LoadedRoomSpec.Identity(roomId, Warp.CATEGORY_OVERWORLD, MAP_OVERWORLD, animatedTilesGroup),
                new LoadedRoomSpec.Objects(objects, tilemap.gbcOverlay(), tilemap.renderValues()),
                new LoadedRoomSpec.Graphics(
                        tilemap.tileIds(), tilemap.tileAttrs(), paletteLoader.loadOverworld(roomId)),
                new LoadedRoomSpec.Exits(parsed.warps(), false, 0, parsed.staircaseLocation()),
                entities));
    }

    public LoadedRoom loadIndoor(int mapId, int roomId, int[][] fallbackPalettes) {
        return loadIndoor(mapId, roomId, fallbackPalettes, Warp.CATEGORY_INDOOR);
    }

    public LoadedRoom loadIndoor(int mapId, int roomId, int[][] fallbackPalettes, int mapCategory) {
        return loadIndoor(mapId, roomId, fallbackPalettes, mapCategory, 0);
    }

    LoadedRoom loadIndoor(int mapId, int roomId, int[][] fallbackPalettes, int mapCategory, int clearedEntitiesMask) {
        return loadIndoor(mapId, roomId, fallbackPalettes, mapCategory, clearedEntitiesMask, null);
    }

    LoadedRoom loadIndoor(
            int mapId,
            int roomId,
            int[][] fallbackPalettes,
            int mapCategory,
            int clearedEntitiesMask,
            byte[] indoorRoomStatus) {
        return loadIndoor(mapId, roomId, fallbackPalettes, mapCategory, clearedEntitiesMask, indoorRoomStatus, false);
    }

    LoadedRoom loadIndoor(
            int mapId,
            int roomId,
            int[][] fallbackPalettes,
            int mapCategory,
            int clearedEntitiesMask,
            byte[] indoorRoomStatus,
            boolean hasBirdKey) {
        return loadIndoor(
                mapId, roomId, fallbackPalettes, mapCategory, clearedEntitiesMask, indoorRoomStatus, hasBirdKey, 0);
    }

    LoadedRoom loadIndoor(
            int mapId,
            int roomId,
            int[][] fallbackPalettes,
            int mapCategory,
            int clearedEntitiesMask,
            byte[] indoorRoomStatus,
            boolean hasBirdKey,
            int tarinFlag) {
        return loadIndoor(new IndoorRoomLoadInputs(
                mapId,
                roomId,
                fallbackPalettes,
                mapCategory,
                clearedEntitiesMask,
                indoorRoomStatus,
                hasBirdKey,
                false,
                new RoomNpcPaletteInputs(tarinFlag, 0),
                0));
    }

    LoadedRoom loadIndoor(IndoorRoomLoadInputs inputs) {
        int mapId = inputs.mapId();
        int roomId = inputs.roomId();
        int[][] fallbackPalettes = inputs.fallbackPalettes();
        int mapCategory = inputs.mapCategory();
        int clearedEntitiesMask = inputs.clearedEntitiesMask();
        byte[] indoorRoomStatus = inputs.indoorRoomStatus();
        boolean hasBirdKey = inputs.hasBirdKey();
        int tarinFlag = inputs.palettes().tarinFlag();
        int shieldLevel = inputs.palettes().shieldLevel();

        RoomPointerTable pointerTable = IndoorRoomPointerTables.forMap(mapId);
        int roomPointerOffset = RomBank.romOffset(pointerTable.bank(), pointerTable.address() + roomId * 2);
        int roomLo = romData.u8(RomAddress.fromOffset(roomPointerOffset));
        int roomHi = romData.u8(RomAddress.fromOffset(roomPointerOffset + 1));
        int roomAddr = (roomHi << 8) | roomLo;
        int roomDataOffset = mapId == 0x1F && roomId == 0xF5 && inputs.hasMagnifyingLens()
                ? RomSymbols.IndoorsAF5Alt.offset()
                : RomBank.romOffset(pointerTable.bank(), roomAddr);

        int animatedTilesGroup = romData.u8(RomAddress.fromOffset(roomDataOffset));
        int floorAndTemplate = romData.u8(RomAddress.fromOffset(roomDataOffset + 1));
        int roomStatusFlags = indoorRoomStatus == null || roomId < 0 || roomId >= indoorRoomStatus.length
                ? 0
                : Byte.toUnsignedInt(indoorRoomStatus[roomId]);
        RoomObjectParseResult parsed = parser.parseIndoor(roomDataOffset + 2, floorAndTemplate, roomStatusFlags, mapId);
        if (indoorRoomStatus != null && roomId >= 0 && roomId < indoorRoomStatus.length)
            indoorRoomStatus[roomId] = (byte) parser.updatedRoomStatus();
        int[] objects = parsed.roomObjectsArea();
        RoomTilemap tilemap = tilemapBuilder.buildIndoor(mapId, roomId, objects);
        EntityRoomLoader.RoomTable entityTable = entityTableForIndoorMap(mapId);
        RoomEntitySnapshot entities = loadEntities(new RoomEntityLoadInputs(
                entityTable,
                roomId,
                clearedEntitiesMask,
                mapId,
                indoorRoomStatus,
                hasBirdKey,
                mapCategory == Warp.CATEGORY_SIDESCROLL,
                new RoomNpcPaletteInputs(tarinFlag, shieldLevel),
                inputs.occupiedSlots()));

        return new LoadedRoom(new LoadedRoomSpec(
                new LoadedRoomSpec.Identity(roomId, mapCategory, mapId, animatedTilesGroup),
                new LoadedRoomSpec.Objects(objects, null, null),
                new LoadedRoomSpec.Graphics(
                        tilemap.tileIds(),
                        tilemap.tileAttrs(),
                        paletteLoader.loadIndoor(
                                mapId,
                                roomId,
                                fallbackPalettes,
                                tarinFlag,
                                shieldLevel,
                                mapCategory == Warp.CATEGORY_SIDESCROLL)),
                new LoadedRoomSpec.Exits(
                        parsed.warps(),
                        hasSouthEntrance(objects),
                        parsed.shutterDoorMask(),
                        parsed.staircaseLocation(),
                        parsed.shutterLocations()),
                entities));
    }

    private RoomEntitySnapshot loadEntities(RoomEntityLoadInputs inputs) {
        EntityRoomLoader.RoomTable table = inputs.table();
        int roomId = inputs.roomId();
        int clearedEntitiesMask = inputs.clearedEntitiesMask();
        int mapId = inputs.mapId();
        byte[] roomStatus = inputs.roomStatus();
        boolean hasBirdKey = inputs.hasBirdKey();
        boolean sideScrolling = inputs.sideScrolling();
        int tarinFlag = inputs.palettes().tarinFlag();
        int shieldLevel = inputs.palettes().shieldLevel();

        var selection = entitySpriteCatalog.load(
                table,
                roomId,
                mapId,
                table == EntityRoomLoader.RoomTable.OVERWORLD ? roomStatus : null,
                sideScrolling,
                tarinFlag,
                shieldLevel);
        if (table != EntityRoomLoader.RoomTable.OVERWORLD && roomId == 0xAA) {
            Tunic activeTunic = tunic.get();
            if (activeTunic != Tunic.GREEN) {
                int[][] palettes = selection.objectPalettes();
                paletteLoader.applyIndoorTunicColor(palettes, activeTunic);
                selection = selection.withObjectPalettes(palettes);
            }
        }
        return entityLoader
                .load(table, roomId, clearedEntitiesMask, mapId, roomStatus, hasBirdKey, inputs.occupiedSlots())
                .withSpriteSelection(selection);
    }

    private static EntityRoomLoader.RoomTable entityTableForIndoorMap(int mapId) {
        if (mapId == 0xFF) {
            return EntityRoomLoader.RoomTable.COLOR_DUNGEON;
        }
        return mapId >= 0x06 && mapId < 0x1A
                ? EntityRoomLoader.RoomTable.INDOORS_B
                : EntityRoomLoader.RoomTable.INDOORS_A;
    }

    private boolean hasSouthEntrance(int[] roomObjectsArea) {
        for (int col = 0; col < RoomConstants.OBJECTS_PER_ROW; col++) {
            int areaIndex = RoomConstants.ROOM_OBJECTS_BASE + 7 * RoomConstants.ROOM_OBJECT_ROW_STRIDE + col;
            int id = roomObjectsArea[areaIndex];
            if (id == 0xC1 || id == 0xC2) {
                return true;
            }
        }
        return false;
    }
}
