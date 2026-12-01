package linksawakening.world.entity;

import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomTables;
import linksawakening.testing.RequiresRom;
import linksawakening.testing.TestRom;
import linksawakening.world.room.ChestContentsTable;

@RequiresRom
final class DungeonBossRooms {
    private DungeonBossRooms() {}

    static RoomEntityRuntime load(int map, int id) throws Exception {
        Rom rom;
        try (var input = TestRom.open()) {
            rom = Rom.of(input.readAllBytes());
        }
        var snapshot = new EntityRoomLoader(rom)
                .load(
                        map >= 6 && map < 0x1A
                                ? EntityRoomLoader.RoomTable.INDOORS_B
                                : EntityRoomLoader.RoomTable.INDOORS_A,
                        id,
                        0,
                        map);
        var runtime = new RoomEntityRuntimeBuilder(snapshot)
                .indoorRoom(true)
                .spriteHandlers(new EntitySpriteHandlerCatalog(rom))
                .enemyCombatTables(new RomEnemyCombatTables(rom))
                .chestContentsTable(new ChestContentsTable(rom))
                .romTables(RomTables.load(rom))
                .rom(rom)
                .build();
        runtime.configuration().setEntityMapId(map);
        runtime.configuration().setEntityRoomId(id);
        return runtime;
    }
}
