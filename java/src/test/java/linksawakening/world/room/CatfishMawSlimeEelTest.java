package linksawakening.world.room;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_SLIME_EEL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import linksawakening.state.Direction;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.EnemyAttackContext;
import linksawakening.world.entity.EntityRomConstants;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.DialogRequest;
import org.junit.jupiter.api.Test;

@RequiresRom
final class CatfishMawSlimeEelTest {
    @Test
    void wallHeadFollowsTheReturningHookAndEightExposedCoreHitsDropTheHeart() {
        var session = RoomSessionTestSupport.newSession();
        session.rooms().loadIndoor(4, 0x85);
        var room = session.rooms().activeRoomOrNull();
        var runtime = RoomSessionInspection.loadedRoom(session).entities();
        int parent = room.entities().loadedEntities().stream()
                .filter(e -> e.type() == ENTITY_SLIME_EEL)
                .findFirst()
                .orElseThrow()
                .slot();
        assertEquals(72, room.entities().slots().get(parent).x());
        assertEquals(64, room.entities().slots().get(parent).y());
        var dialogs = new ArrayList<Integer>();
        var holeTimers = new ArrayList<Integer>();
        Direction facing = Direction.UP;
        int x = 0x50, y = 0x48, hits = 0, hooks = 0, deathFrame = -1, previous = 0;
        boolean extended = false, tail = false;
        RoomEntity heart = null;
        for (int i = 0; i < 9000 && heart == null; i++) {
            int frame = i & 255;
            for (var e : room.entities().loadedEntities()) {
                if (e.type() == EntityRomConstants.ENTITY_HEART_CONTAINER) {
                    heart = e;
                    break;
                }
                if (e.type() != ENTITY_SLIME_EEL) continue;
                if (e.slot() == parent) {
                    if (e.spriteDefinition().supported()
                            && e.spriteDefinition().dynamicVariant(0).size() == 10) tail = true;
                    continue;
                }
                if (runtime.enemies().slimeEelArenaStage() != 6
                        || !room.entities().slots().get(parent).loaded()) continue;
                int timer = runtime.enemies().transitionCountdown(e.slot());
                if (timer == 58 && (e.y() == 16 || e.y() == 128)) {
                    facing = e.y() == 16 ? Direction.UP : Direction.DOWN;
                    x = e.x();
                    y = facing == Direction.UP ? 80 : 64;
                    if (runtime.spawns().spawnHookshotChain(x, y, 0, facing.romIndex()) >= 0) hooks++;
                }
                if (!e.spriteDefinition().supported()
                        || e.spriteDefinition().dynamicVariant(0).size() <= 8) continue;
                extended = true;
                int core = e.y() + (facing == Direction.UP ? -14 : 14);
                if (core < 20 || core >= 124) continue;
                var events = session.entities()
                        .resolveEntityCombat(new EntityCombatInputs(
                                frame,
                                x,
                                y,
                                false,
                                0,
                                true,
                                new SwordBox(true, e.x() + 8, 2, core + 8, 2),
                                EnemyAttackContext.standard()));
                for (var event : events)
                    if (event.slot() == e.slot() && event.enemyDamage() > 0) {
                        assertEquals(1, event.enemyDamage());
                        hits++;
                    }
            }
            session.entities().tickEntitiesWithProjectileEvents(frame, x, y, 0, 0, facing.javaIndex(), false);
            for (DialogRequest d : session.entityState().consumeEntityDialogRequests()) {
                dialogs.add(d.globalDialogId());
                if (d.globalDialogId() == 0xB5) {
                    deathFrame = i;
                    assertEquals(8, hits);
                    assertFalse(room.entities().slots().get(parent).loaded());
                    assertTrue(room.entities().loadedEntities().stream()
                            .anyMatch(e -> e.type() == ENTITY_SLIME_EEL
                                    && runtime.enemies().transitionCountdown(e.slot()) == 255));
                }
            }
            int stage = runtime.enemies().slimeEelArenaStage();
            if (stage != previous && stage >= 3)
                holeTimers.add(runtime.enemies().transitionCountdown(parent));
            if (stage == 2 && previous == 1) {
                assertEquals(88, room.entities().slots().get(parent).x());
                assertEquals(72, room.entities().slots().get(parent).y());
                assertEquals(0xAF, room.roomObjectsArea()[0x45]);
                assertEquals(0xB0, room.roomObjectsArea()[0x56]);
            }
            if (i == 0) assertEquals(0x80, runtime.enemies().transitionCountdown(parent));
            previous = stage;
            if (heart != null) assertEquals(256, i - deathFrame);
        }
        assertEquals(List.of(0x98, 0x68, 0x38, 8), holeTimers);
        assertEquals(0xD5, room.roomObjectsArea()[0x13]);
        assertEquals(0xD8, room.roomObjectsArea()[0x88]);
        assertTrue(tail);
        assertTrue(extended, "hooks=" + hooks);
        assertEquals(8, hits, "hooks=" + hooks);
        assertTrue(dialogs.containsAll(List.of(0xB3, 0xB5)));
        assertNotNull(heart);
        assertEquals(8, heart.z());
        for (int i = 0; i < 180; i++) {
            session.entities().tickEntities(i, heart.x(), heart.y());
            session.entities().collectEntityIfNeeded(i, heart.x(), heart.y(), false, true);
        }
        assertEquals(0x20, RoomDebugFixture.of(session).indoorRoomStatusForTest(4, 0x85) & 0x20);
        assertEquals(0, room.shutterDoorMask());
        session.rooms().loadIndoor(4, 0x85);
        session.entities().tickEntities(0, 0x50, 0x68);
        assertFalse(session.rooms().activeRoomOrNull().entities().loadedEntities().stream()
                .anyMatch(e -> e.type() == ENTITY_SLIME_EEL));
    }
}
