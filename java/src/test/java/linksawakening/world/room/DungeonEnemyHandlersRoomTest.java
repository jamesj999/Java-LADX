package linksawakening.world.room;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_BEETLE_SPAWNER;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_FIREBALL_SHOOTER;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_GOPONGA_FLOWER_PROJECTILE;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_THWIMP;
import static linksawakening.world.room.RoomSessionTestSupport.newSession;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import linksawakening.state.Direction;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntitySwordContactFrame;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.EntityCombatEvent;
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

    @Test
    void faceShrineThwimpDropsOntoTheFloorAndClimbsBack() {
        RoomSession session = newSession();
        session.rooms().loadIndoor(0x05, 0xDC);
        RoomEntity thwimp = findEntity(session, ENTITY_THWIMP);
        int slot = thwimp.slot();
        int homeY = thwimp.y();
        int linkX = thwimp.x();
        int linkY = 0x60;
        assertTrue(thwimp.spriteDefinition().supported(), "ThwimpSpriteVariants decode from the ROM");

        int landedY = -1;
        int stableFrames = 0;
        boolean sawFallingPose = false;
        int frame = 0;
        for (; frame < 0x80 && stableFrames < 4; frame++) {
            tick(session, frame, linkX, linkY);
            int y = inSlot(session, slot).y();
            sawFallingPose |= inSlot(session, slot).spriteVariant() == 1;
            stableFrames = y > homeY + 0x10 && y == landedY ? stableFrames + 1 : 0;
            landedY = y;
        }
        assertTrue(landedY > homeY + 0x20, "The Thwimp falls until floor collision stops it");
        assertTrue(sawFallingPose, "The falling pose is drawn");

        // State 3 waits $30 frames on the floor before rising at $F8.
        for (int wait = 0; wait < 0x28; wait++) tick(session, ++frame, linkX - 0x40, linkY);
        assertEquals(landedY, inSlot(session, slot).y());
        for (int rise = 0; rise < 0x10; rise++) tick(session, ++frame, linkX - 0x40, linkY);
        assertTrue(inSlot(session, slot).y() < landedY, "The Thwimp climbs back towards its saved Y");
    }

    @Test
    void thwimpClinksSwordsAndDamagesLinkOnContact() {
        RoomSession session = newSession();
        session.rooms().loadIndoor(0x05, 0xDC);
        RoomEntity found = findEntity(session, ENTITY_THWIMP);
        for (int frame = 0; frame < 2; frame++) tick(session, frame, 0x10, 0x10);
        RoomEntity thwimp = inSlot(session, found.slot());
        var combat = RoomSessionInspection.loadedRoom(session).entities().combat();

        List<EntityCombatEvent> contact = combat.resolveCombat(
                new EntitySwordContactFrame(thwimp.slot() ^ 1, thwimp.x(), thwimp.y(), false, true, false, 0, 0, 0, 0));
        List<EntityCombatEvent> sword = combat.resolveCombat(new EntitySwordContactFrame(
                (thwimp.slot() ^ 1) + 2, 0x10, 0x10, false, true, true, thwimp.x(), 0x08, thwimp.y(), 0x08));
        EntityCombatEvent clink = sword.stream()
                .filter(event -> event.slot() == thwimp.slot())
                .findFirst()
                .orElseThrow(() -> new AssertionError("The sword reaches the Thwimp"));
        assertEquals(0, clink.enemyDamage(), "Options1 SWORD_CLINK_OFF makes the sword clink");
        assertTrue(inSlot(session, thwimp.slot()).loaded());

        assertTrue(
                contact.stream().anyMatch(event -> event.slot() == thwimp.slot() && event.linkDamage() == 4),
                "EntityDamagesForGroup[0] applies on contact");
    }

    @Test
    void overworldBeetleSpawnerReleasesBeetlesWhileLinkIsNear() {
        RoomSession session = newSession();
        session.rooms().loadOverworld(0x89);
        RoomEntity spawner = findEntity(session, ENTITY_BEETLE_SPAWNER);
        int linkX = spawner.x() - 4;
        int linkY = spawner.y() - 6;

        RoomEntity beetle = null;
        int frame = 0;
        for (; frame < 0x48 && beetle == null; frame++) {
            tick(session, frame, linkX, linkY);
            assertEquals(-1, inSlot(session, spawner.slot()).spriteVariant(), "The spawner never renders");
            beetle = entities(session).stream()
                    .filter(entity -> entity.type() == ENTITY_BEETLE_SPAWNER && entity.slot() != spawner.slot())
                    .findFirst()
                    .orElse(null);
        }
        assertNotNull(beetle, "The 64-step inertia counter releases a beetle");
        assertEquals(4, beetle.slot(), "Highest available slot in the ROM room");
        assertEquals(spawner.x(), beetle.x());
        assertEquals(spawner.y(), beetle.y());
        assertTrue(beetle.spriteDefinition().supported(), "BeetleSpriteVariants decode from the ROM");

        int beetleSlot = beetle.slot();
        for (int step = 0; step < 0x10; step++) tick(session, frame++, linkX, linkY);
        RoomEntity moved = inSlot(session, beetleSlot);
        assertEquals(99, moved.x(), "PyBoy X sixteen ticks after spawn");
        assertEquals(88, moved.y(), "PyBoy Y sixteen ticks after spawn");

        var combat = RoomSessionInspection.loadedRoom(session).entities().combat();
        // A sword box spanning the spawner and the nearby beetle.
        List<EntityCombatEvent> hits = combat.resolveCombat(new EntitySwordContactFrame(
                beetleSlot ^ 1, 0x10, 0x10, false, true, true, spawner.x() - 2, 0x08, spawner.y() - 4, 0x08));
        assertTrue(
                hits.stream().noneMatch(event -> event.slot() == spawner.slot()),
                "Only the beetle branch calls DefaultEnemyDamageCollisionHandler");
        assertTrue(
                hits.stream()
                        .anyMatch(event -> event.slot() == beetleSlot && event.swordHit() && event.enemyDamage() > 0),
                "The sword damages the beetle");
    }

    @Test
    void beetleSpawnerWaitsWhileLinkIsFarAway() {
        RoomSession session = newSession();
        session.rooms().loadOverworld(0x89);
        RoomEntity spawner = findEntity(session, ENTITY_BEETLE_SPAWNER);
        for (int frame = 0; frame < 0x90; frame++) {
            tick(session, frame, (spawner.x() + 0x40) & 0xFF, spawner.y());
            assertEquals(
                    1,
                    entities(session).stream()
                            .filter(entity -> entity.type() == ENTITY_BEETLE_SPAWNER)
                            .count());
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
