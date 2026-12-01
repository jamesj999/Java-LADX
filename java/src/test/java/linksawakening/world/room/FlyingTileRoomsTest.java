package linksawakening.world.room;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.EnemyAttackContext;
import linksawakening.world.entity.EntityRomConstants;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@RequiresRom
final class FlyingTileRoomsTest {
    @ParameterizedTest
    @CsvSource({"true,0", "false,4"})
    void flyingContactShattersTheTileWithShieldBumpOrBodyDamage(boolean shield, int damage) {
        var session = RoomSessionTestSupport.newSession();
        session.rooms().loadIndoor(5, 0xD6);
        for (int frame = 0; frame <= 225; frame++) session.entities().tickEntities(frame & 255, 80, 112);
        var slots = RoomSessionInspection.loadedRoom(session)
                .entities()
                .inspection()
                .view()
                .slots();
        var tile = slots.stream()
                .filter(e -> e.loaded()
                        && e.type() == EntityRomConstants.ENTITY_FACADE
                        && e.z() == 12
                        && e.x() == 56
                        && e.y() == 48)
                .findFirst()
                .orElseThrow();
        var attack = new EnemyAttackContext(0, false, false, false, false, shield, 0, 0);
        int linkX = tile.x() - (shield ? 12 : 0);
        var outcomes = session.entities()
                .resolveEntityCombat(new EntityCombatInputs(
                        (tile.slot() ^ 1) & 1,
                        linkX,
                        tile.y() - tile.z(),
                        false,
                        0,
                        true,
                        new SwordBox(false, 0, 0, 0, 0),
                        attack));
        var hit = outcomes.stream()
                .filter(e -> e.slot() == tile.slot())
                .findFirst()
                .orElseThrow();
        assertEquals(damage, hit.linkDamage());
        if (shield) assertEquals(9, hit.soundId());
        session.entities().tickEntities(226, linkX, tile.y() - tile.z());
        assertFalse(slots.get(tile.slot()).loaded());
        assertTrue(slots.stream().anyMatch(e -> e.loaded() && e.type() == EntityRomConstants.ENTITY_LIFTABLE_ROCK));
    }

    @ParameterizedTest
    @CsvSource({
        "5,0xC3,0xAE,0x76,0x76,31453844135616532742472265336436",
        "5,0xD6,0x0D,0x10,0x11,23562653324742373346433624552554",
        "6,0x13,0x1D,0x76,0x76,21285356344535443148384114661563"
    })
    void liftsTheMeasuredPatternBeforeResolvingTheRoom(
            int map, int roomId, int floor, int topLeft, int topRight, String pattern) {
        var session = RoomSessionTestSupport.newSession();
        session.rooms().loadIndoor(map, roomId);
        var runtime = RoomSessionInspection.loadedRoom(session);
        var room = runtime.room();
        var slots = runtime.entities().inspection().view().slots();
        int count = 0;
        for (int frame = 0; frame < 1200; frame++) {
            session.entities().tickEntities(frame & 255, 80, 112);
            if (frame >= 128 && (frame - 128) % 48 == 0 && count < 16) {
                int cell = Integer.parseInt(pattern, 2 * count, 2 * count + 2, 16);
                int x = ((cell & 15) << 4) + 8;
                int y = (cell & 0xF0) + 16;
                assertTrue(
                        slots.stream()
                                .anyMatch(e -> e.loaded()
                                        && e.type() == EntityRomConstants.ENTITY_FACADE
                                        && e.x() == x
                                        && e.y() == y
                                        && e.z() == 0),
                        "spawn at frame " + frame);
                assertEquals(0xDA, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + cell]);
                count++;
            }
            if (slots.stream()
                    .anyMatch(e -> e.loaded()
                            && (e.type() == EntityRomConstants.ENTITY_FLYING_TILES
                                    || e.type() == EntityRomConstants.ENTITY_FACADE))) {
                assertFalse(runtime.contents().puzzles().roomEventEffectExecuted(), "premature event at " + frame);
            }
        }
        assertEquals(16, count);
        assertTrue(runtime.contents().puzzles().roomEventEffectExecuted());
        for (int i = 0; i < count; i++) {
            int cell = Integer.parseInt(pattern, 2 * i, 2 * i + 2, 16);
            assertEquals(floor, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + cell]);
            int index = (cell >> 4) * 2 * RoomConstants.ROOM_TILE_WIDTH + 2 * (cell & 15);
            assertEquals(topLeft, room.tileIds()[index]);
            assertEquals(topRight, room.tileIds()[index + 1]);
            assertEquals(
                    switch (floor) {
                        case 0xAE -> 0x77;
                        case 0x1D -> 0x49;
                        default -> 0x12;
                    },
                    room.tileIds()[index + RoomConstants.ROOM_TILE_WIDTH]);
        }
        if (roomId == 0xC3) {
            var key = slots.stream()
                    .filter(e -> e.loaded() && e.type() == EntityRomConstants.ENTITY_KEY_DROP_POINT)
                    .findFirst()
                    .orElseThrow();
            assertNotNull(
                    session.entities().collectEntityIfNeeded((key.slot() ^ 1) & 1, key.x(), key.y(), false, true));
            assertEquals(0x10, RoomDebugFixture.of(session).indoorRoomStatusForTest(map, roomId) & 0x10);
        } else assertEquals(0, room.shutterDoorMask());
    }
}
