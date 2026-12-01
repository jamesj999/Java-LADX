package linksawakening.world.room;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_HOOKSHOT_CHAIN;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_IRON_MASK;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_IRON_MASKS_MASK;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_LASER;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_LASER_BEAM;
import static linksawakening.world.room.RoomSessionTestSupport.newSession;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.state.Direction;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.EntityProjectileEvent;
import org.junit.jupiter.api.Test;

@RequiresRom
final class DungeonTrapRoomTest {
    @Test
    void eagleTowerLaserScansThenFiresAMovingBeamThatDamagesLink() {
        RoomSession session = newSession();
        session.rooms().loadIndoor(0x06, 0x03);
        RoomEntity parent = findEntity(session, ENTITY_LASER);
        int linkX = parent.x() - 20;
        int linkY = parent.y();

        boolean sensorMoved = false;
        RoomEntity firstBeam = null;
        boolean beamMoved = false;
        EntityProjectileEvent hit = null;
        for (int frame = 0; frame < 64 && hit == null; frame++) {
            var events = session.entities()
                    .tickEntitiesWithProjectileEvents(frame, linkX, linkY, 0, 0, Direction.UP.javaIndex(), false);
            for (RoomEntity entity :
                    session.rooms().activeRoomOrNull().entities().loadedEntities()) {
                if (entity.type() == ENTITY_LASER
                        && entity.sourceLoadOrder() == -1
                        && (entity.x() != parent.x() || entity.y() != parent.y())) {
                    sensorMoved = true;
                }
                if (entity.type() == ENTITY_LASER_BEAM) {
                    if (firstBeam == null) {
                        firstBeam = entity;
                        assertEquals(parent.x(), firstBeam.x());
                        assertEquals(parent.y(), firstBeam.y());
                    }
                    beamMoved |= entity.x() < firstBeam.x();
                }
            }
            hit = events.stream()
                    .filter(event ->
                            event.type() == ENTITY_LASER_BEAM && event.kind() == EntityProjectileEvent.Kind.LINK_DAMAGE)
                    .findFirst()
                    .orElse(null);
        }

        assertTrue(sensorMoved, "A sensor should scan toward Link");
        assertTrue(beamMoved, "The fired beam should travel toward Link");
        assertNotNull(hit, "The beam should reach Link");
        assertEquals(8, hit.linkDamage());
        assertTrue(hit.remove());
    }

    @Test
    void anglerTunnelHookshotSpawnsADetachedMaskAtTheChain() {
        RoomSession session = newSession();
        session.rooms().loadIndoor(0x03, 0x63);
        RoomEntity ironMask = findEntity(session, ENTITY_IRON_MASK);
        int linkX = ironMask.x() + 3;
        int linkY = ironMask.y();

        assertTrue(session.playerItems().fireHookshot(linkX, linkY, 0, Direction.LEFT.romIndex(), false, false));
        // The chain checks one slot parity per frame.
        for (int frame = 0; frame < 2; frame++) {
            session.entities()
                    .tickEntitiesWithProjectileEvents(frame, linkX, linkY, 0, 0, Direction.LEFT.javaIndex(), false);
        }

        RoomEntity mask = findEntity(session, ENTITY_IRON_MASKS_MASK);
        RoomEntity chain = findEntity(session, ENTITY_HOOKSHOT_CHAIN);
        assertEquals(-1, mask.sourceLoadOrder());
        assertEquals(chain.x(), mask.x());
        assertEquals(chain.y(), mask.y());
        assertTrue(mask.spriteDefinition().supported());
    }

    private static RoomEntity findEntity(RoomSession session, int type) {
        return session.rooms().activeRoomOrNull().entities().loadedEntities().stream()
                .filter(entity -> entity.type() == type)
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing entity type $" + Integer.toHexString(type)));
    }
}
