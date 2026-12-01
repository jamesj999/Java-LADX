package linksawakening.world.room;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import linksawakening.entity.Link;
import linksawakening.equipment.ItemRegistry;
import linksawakening.input.InputConfig;
import linksawakening.input.InputState;
import linksawakening.physics.OverworldCollision;
import linksawakening.rom.RomTables;
import linksawakening.state.PlayerState;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.EnemyAttackContext;
import linksawakening.world.entity.EntityRomConstants;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.transition.RoomBoundaryController;
import linksawakening.world.transition.ScrollController;
import linksawakening.world.transition.TransitionController;
import org.junit.jupiter.api.Test;

@RequiresRom
final class FaceShrineEncounterTest {
    private final RoomSession session = RoomSessionTestSupport.newSession();
    private final List<Integer> dialogs = new ArrayList<>();
    private int frame;

    private void tick(int x, int y) {
        session.entities().tickEntities(frame++ & 255, x, y);
        session.entityState().consumeEntityDialogRequests().forEach(d -> dialogs.add(d.globalDialogId()));
    }

    private Link playerLink() {
        return new Link(
                new InputState(),
                new InputConfig(1, 2, 3, 4, 5, 6, 7),
                RoomSessionInspection.component(session, RomTables.class),
                RoomSessionInspection.component(session, OverworldCollision.class),
                null,
                new PlayerState(),
                new ItemRegistry());
    }

    private boolean contactHurts(RoomEntity hazard) {
        var events = session.entities()
                .resolveEntityCombat(new EntityCombatInputs(
                        (hazard.slot() ^ 1) & 1,
                        hazard.x(),
                        hazard.y() - hazard.z(),
                        false,
                        0,
                        true,
                        new SwordBox(false, 0, 0, 0, 0),
                        EnemyAttackContext.standard()));
        return events.stream().anyMatch(hit -> hit.slot() == hazard.slot() && hit.linkDamage() > 0);
    }

    @Test
    void facadeLiftsTheRoomFloorOpensPitsAndDropsTheHeartAfterFiveBombs() {
        session.rooms().loadIndoor(5, 0xBC);
        var loaded = RoomSessionInspection.loadedRoom(session);
        var runtime = loaded.entities();
        var slots = runtime.inspection().view().slots();
        tick(80, 96);
        assertEquals(80, slots.get(0).x());
        assertEquals(72, slots.get(0).y());
        assertEquals(18, runtime.enemies().enemyHealth(0));
        assertEquals(255, runtime.enemies().transitionCountdown(0));
        assertEquals(-1, slots.get(0).spriteVariant());
        boolean tile = false, pot = false, pit = false, traveling = false;
        for (int i = 0; i < 3200; i++) {
            tick(80, 88);
            for (var e : slots) {
                if (!e.loaded() || e.type() != EntityRomConstants.ENTITY_FACADE || e.sourceLoadOrder() >= 0) continue;
                int flags = runtime.enemies().physicsFlags(e.slot());
                if (flags == 0x92 && e.x() == 40 && e.y() == 32) tile = true;
                if (flags == 0x92 && e.x() == 24 && e.y() == 32) pot = true;
                if (!traveling && flags == 0x12 && e.z() == 12) traveling = contactHurts(e);
                if (flags == 0xC2 && e.spriteVariant() == 3) {
                    int index = 0x11 + ((e.y() - 15) & 0xF0) + ((e.x() - 7) >> 4);
                    assertEquals(1, loaded.room().roomObjectsArea()[index]);
                    var link = playerLink();
                    link.position().setRoomEntryPixelPosition(e.x() - 8, e.y() - 16);
                    for (int step = 0; step < 8 && !link.airborne().isFallingIntoPit(); step++) {
                        link.motion().update();
                        tick(e.x(), e.y());
                    }
                    assertTrue(link.airborne().isFallingIntoPit(), "standing on the open hole starts a pit fall");
                    pit = true;
                }
            }
            if (pit) break;
        }
        assertTrue(
                tile && pot && pit && traveling,
                "tile=" + tile + " pot=" + pot + " pit=" + pit + " flying=" + traveling);
        assertEquals(0x0D, loaded.room().roomObjectsArea()[0x11 + 0x12]);
        assertEquals(0x0D, loaded.room().roomObjectsArea()[0x11 + 0x11]);
        assertTrue(dialogs.contains(0xB6));
        for (int hp : List.of(14, 10, 6, 2, 0)) {
            assertTrue(runtime.spawns().spawnBomb(80, 72, 0, 0) >= 0);
            for (int i = 0; i < 300 && runtime.enemies().enemyHealth(0) > hp; i++) tick(80, 88);
            assertEquals(hp, runtime.enemies().enemyHealth(0));
            if (hp > 0) for (int i = 0; i < 285; i++) tick(80, 88);
        }
        for (int i = 0; i < 400 && slots.get(0).loaded(); i++) tick(80, 88);
        assertTrue(dialogs.contains(0xB7));
        var heart = slots.stream()
                .filter(e -> e.loaded() && e.type() == EntityRomConstants.ENTITY_HEART_CONTAINER)
                .findFirst()
                .orElseThrow();
        assertEquals(80, heart.x());
        assertEquals(72, heart.y());
        assertNotNull(
                session.entities().collectEntityIfNeeded((heart.slot() ^ 1) & 1, heart.x(), heart.y(), false, true));
        for (int i = 0; i < 180; i++) tick(80, 72);
        assertEquals(0, loaded.room().shutterDoorMask());
        session.transitions().startAdjacentIndoorScroll(new ScrollController(), ScrollController.UP, 80, 0);
        assertEquals(0xB5, session.rooms().currentRoomId());
        checkCleared(0xBC, EntityRomConstants.ENTITY_FACADE);
    }

    @Test
    void smasherThrowsAndFourBraceletReturnsOpenTheWarp() {
        session.rooms().loadIndoor(5, 0xC5);
        var runtime = RoomSessionInspection.loadedRoom(session).entities();
        var slots = runtime.inspection().view().slots();
        tick(80, 96);
        assertEquals(8, runtime.enemies().enemyHealth(0));
        tick(80, 96);
        var ball = slots.stream()
                .filter(e -> e.loaded() && e.type() == EntityRomConstants.ENTITY_SMASHER && e.sourceLoadOrder() < 0)
                .findFirst()
                .orElseThrow();
        assertEquals(136, ball.x());
        assertEquals(80, ball.y());
        int s = ball.slot();
        for (int i = 0; i < 220 && runtime.enemies().physicsFlags(s) != 0x12; i++) tick(80, 96);
        assertEquals(0x12, runtime.enemies().physicsFlags(s));
        assertTrue(contactHurts(slots.get(s)));
        int throwsMade = 0;
        session.entityState().setEntityPowerBraceletButtonHeld(true);
        for (int i = 0; i < 200; i++) {
            ball = slots.get(s);
            tick(ball.x(), ball.y() - ball.z());
            assertFalse(slots.get(s).status() == EntityStatus.LIFTED, "Holding before contact must not lift the ball");
        }
        var input = RoomSessionInspection.component(session, RoomEntityInputs.class);
        List<Integer> health = new ArrayList<>();
        int hp = 8;
        for (int i = 0; i < 1800 && slots.get(0).loaded(); i++) {
            var boss = slots.get(0);
            ball = slots.get(s);
            if (ball.status() == EntityStatus.LIFTED) {
                tick(boss.x() - 20, boss.y() + 16);
                if (runtime.commands().throwLiftedEntity(0)) throwsMade++;
            } else {
                input.updateBraceletPressed((i & 1) == 0);
                tick(ball.x(), ball.y() - ball.z());
                input.updateBraceletPressed(false);
            }
            if (hp != runtime.enemies().enemyHealth(0)) {
                hp = runtime.enemies().enemyHealth(0);
                health.add(hp);
            }
        }
        assertEquals(List.of(6, 4, 2, 0), health);
        assertTrue(throwsMade >= 4);
        for (int i = 0; i < 128; i++) tick(80, 96);
        assertEquals(1, session.dungeon().dungeonProgressFlagsSnapshot()[5] & 1);
        assertEquals(0, session.rooms().activeRoomOrNull().shutterDoorMask());
        for (int i = 0; i < 90; i++) tick(80, 72);
        var transition = new TransitionController();
        var coordinator =
                session.transitions().coordinator(new RoomBoundaryController(), transition, new ScrollController());
        var link = playerLink();
        link.position().setRoomEntryPixelPosition(72, 56);
        coordinator.handleWarpAndIndoorBoundaries(link);
        assertTrue(transition.isActive());
        while (transition.isActive()) transition.tick();
        assertEquals(0xD4, session.rooms().currentRoomId());
        checkCleared(0xC5, EntityRomConstants.ENTITY_SMASHER);
    }

    private void checkCleared(int room, int type) {
        assertEquals(0x20, RoomDebugFixture.of(session).indoorRoomStatusForTest(5, room) & 0x20);
        session.rooms().loadIndoor(5, room);
        tick(80, 96);
        assertFalse(session.rooms().activeRoomOrNull().entities().loadedEntities().stream()
                .anyMatch(e -> e.type() == type));
    }
}
