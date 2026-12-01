package linksawakening.world.room;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_FIREBALL_SHOOTER;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_GOPONGA_FLOWER_PROJECTILE;
import static linksawakening.world.room.RoomSessionTestSupport.newSession;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import linksawakening.state.Direction;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.RoomEntity;
import org.junit.jupiter.api.Test;

/** Real-room coverage for the dungeon trap and enemy handlers ported from the disassembly. */
@RequiresRom
final class DungeonEnemyHandlersRoomTest {
    @Test
    void anglersTunnelFireballShooterFiresTowardsDistantLink() {
        RoomSession session = newSession();
        session.rooms().loadIndoor(0x03, 0x60);
        findEntity(session, ENTITY_FIREBALL_SHOOTER);
        int linkX = 0x50;
        int linkY = 0x70;

        RoomEntity projectile = null;
        int spawnFrame = -1;
        for (int frame = 0; frame < 0x100 && projectile == null; frame++) {
            tick(session, frame, linkX, linkY);
            projectile = firstOfType(session, ENTITY_GOPONGA_FLOWER_PROJECTILE);
            spawnFrame = frame;
        }
        assertNotNull(projectile, "A shooter fires within one 128-frame counter period");
        assertEquals(EntityStatus.ACTIVE, projectile.status());
        assertEquals(-1, projectile.sourceLoadOrder());
        RoomEntity source = entities(session).stream()
                .filter(entity -> entity.type() == ENTITY_FIREBALL_SHOOTER)
                .filter(entity -> entity.x()
                        == firstOfType(session, ENTITY_GOPONGA_FLOWER_PROJECTILE)
                                .x())
                .findFirst()
                .orElseThrow();
        assertEquals(source.y(), projectile.y(), "SpawnNewEntity places the projectile on its shooter");

        int slot = projectile.slot();
        int startDistance = distance(projectile, linkX, linkY);
        for (int frame = spawnFrame + 1; frame < spawnFrame + 16; frame++) tick(session, frame, linkX, linkY);
        RoomEntity moved = inSlot(session, slot);
        assertEquals(ENTITY_GOPONGA_FLOWER_PROJECTILE, moved.type());
        assertTrue(distance(moved, linkX, linkY) < startDistance, "The projectile travels toward Link");
    }

    @Test
    void fireballShooterStopsAfterTheRoomEventEffect() {
        RoomSession session = newSession();
        session.rooms().loadIndoor(0x03, 0x60);
        RoomSessionInspection.loadedRoom(session).entities().configuration().setRoomEventEffectExecuted(true);
        for (int frame = 0; frame < 0x100; frame++) {
            tick(session, frame, 0x50, 0x70);
            assertEquals(null, firstOfType(session, ENTITY_GOPONGA_FLOWER_PROJECTILE));
        }
    }

    private static RoomEntity inSlot(RoomSession session, int slot) {
        return entities(session).stream()
                .filter(entity -> entity.slot() == slot)
                .findFirst()
                .orElseThrow(() -> new AssertionError("Slot " + slot + " is empty"));
    }

    private static RoomEntity firstOfType(RoomSession session, int type) {
        return entities(session).stream()
                .filter(entity -> entity.type() == type)
                .findFirst()
                .orElse(null);
    }

    private static int distance(RoomEntity entity, int x, int y) {
        return Math.abs(entity.x() - x) + Math.abs(entity.y() - y);
    }

    private static void tick(RoomSession session, int frame, int linkX, int linkY) {
        session.entities().tickEntitiesWithProjectileEvents(frame, linkX, linkY, 0, 0, Direction.UP.javaIndex(), false);
    }

    private static List<RoomEntity> entities(RoomSession session) {
        return session.rooms().activeRoomOrNull().entities().loadedEntities();
    }

    private static RoomEntity findEntity(RoomSession session, int type) {
        return entities(session).stream()
                .filter(entity -> entity.type() == type)
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing entity type $" + Integer.toHexString(type)));
    }
}
