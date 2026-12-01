package linksawakening.world.room;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.EnemyAttackContext;
import linksawakening.world.entity.EntityRomConstants;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.HeartContainerRewardEvent;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@RequiresRom
final class DungeonFourFiveRewardsTest {
    private static RoomEntity entity(RoomSession session, int type) {
        return session.rooms().activeRoomOrNull().entities().loadedEntities().stream()
                .filter(e -> e.type() == type)
                .findFirst()
                .orElseThrow();
    }

    @Test
    void anglerHeartPickupPersistsTheSideViewRoomAndEntranceStaircase() {
        RoomSession session = RoomSessionTestSupport.newSession();
        session.rooms().loadIndoor(3, 0xff, Warp.CATEGORY_SIDESCROLL);
        int frame = 0;
        session.entities().tickEntities(frame++, 0x30, 0x40);
        int slot = entity(session, EntityRomConstants.ENTITY_ANGLER_FISH).slot();
        for (; frame < 1000; frame++) {
            var boss = session.rooms().activeRoomOrNull().entities().slots().get(slot);
            if (!boss.loaded()) break;
            if (boss.status() == EntityStatus.ACTIVE) {
                session.entities()
                        .resolveEntityCombat(new EntityCombatInputs(
                                frame & 255,
                                boss.x() - 16,
                                boss.y() - 16,
                                false,
                                0,
                                true,
                                new SwordBox(true, boss.x() - 8, 4, boss.y() - 8, 4),
                                new EnemyAttackContext(1, false, false, false, false)));
            }
            session.entities().tickEntities(frame & 255, 0x30, 0x40);
        }
        RoomEntity heart = entity(session, EntityRomConstants.ENTITY_HEART_CONTAINER);
        assertNotNull(
                session.entities().collectEntityIfNeeded((heart.slot() ^ 1) & 1, heart.x(), heart.y(), false, true));
        for (int i = 0; i < 128; i++) session.entities().tickEntities(frame++ & 255, heart.x(), heart.y());
        var status = RoomDebugFixture.of(session);
        assertEquals(0x20, status.indoorRoomStatusForTest(3, 0xff) & 0x20);
        assertEquals(0x20, status.indoorRoomStatusForTest(3, 0x66) & 0x20);
        assertEquals(
                List.of(new HeartContainerRewardEvent(heart.slot())),
                RoomSessionInspection.component(session, RoomEntityBridge.class)
                        .outbox()
                        .consumeHeartContainerRewards());
        session.rooms().loadIndoor(3, 0xff, Warp.CATEGORY_SIDESCROLL);
        session.entities().tickEntities(0, 0x30, 0x40);
        assertFalse(session.rooms().activeRoomOrNull().entities().loadedEntities().stream()
                .anyMatch(e -> e.type() == EntityRomConstants.ENTITY_ANGLER_FISH));
    }

    @Test
    void cueBallDefeatReopensTheArenaShuttersAndActivatesTheWarp() {
        RoomSession session = RoomSessionTestSupport.newSession();
        session.rooms().loadIndoor(3, 0x64);
        int slot = entity(session, EntityRomConstants.ENTITY_CUE_BALL).slot();
        int frame = 0;
        for (; frame < 100; frame++) session.entities().tickEntities(frame, 0x50, 0x60);
        assertTrue(session.rooms().activeRoomOrNull().shutterDoorMask() != 0);
        assertTrue(
                RoomSessionInspection.loadedRoom(session).contents().puzzles().closedShutterMask() != 0);
        for (; frame < 2000; frame++) {
            var boss = session.rooms().activeRoomOrNull().entities().slots().get(slot);
            if (boss.status() == EntityStatus.ACTIVE) {
                session.entities()
                        .resolveEntityCombat(new EntityCombatInputs(
                                frame & 255,
                                boss.x() - 16,
                                boss.y(),
                                false,
                                0,
                                true,
                                new SwordBox(true, boss.x() + 8, 4, boss.y() + 8, 4),
                                new EnemyAttackContext(1, false, false, false, false)));
            }
            session.entities().tickEntities(frame & 255, 0x50, 0x60);
            if (!boss.loaded() && session.rooms().activeRoomOrNull().shutterDoorMask() == 0) break;
        }
        assertTrue(frame < 2000);
        assertEquals(0x20, RoomDebugFixture.of(session).indoorRoomStatusForTest(3, 0x64) & 0x20);
        assertEquals(1, session.dungeon().dungeonProgressFlagsSnapshot()[3] & 1);
        session.rooms().loadIndoor(3, 0x64);
        session.entities().tickEntities(0, 0x50, 0x60);
        assertEquals(0, session.rooms().activeRoomOrNull().shutterDoorMask());
        assertFalse(session.rooms().activeRoomOrNull().entities().loadedEntities().stream()
                .anyMatch(e -> e.type() == EntityRomConstants.ENTITY_CUE_BALL));
    }

    @ParameterizedTest
    @CsvSource({"3,98", "4,130", "5,181"})
    void instrumentRoomAwardsItsDungeonInstrumentAfterThePickupTimer(int map, int room) {
        RoomSession session = RoomSessionTestSupport.newSession();
        session.rooms().loadIndoor(map, room);
        var instrument = entity(session, EntitySpriteHandlerCatalog.ENTITY_INSTRUMENT_OF_THE_SIRENS);
        session.entities().tickEntities(0, instrument.x(), instrument.y());
        assertNotNull(session.entities()
                .collectEntityIfNeeded((instrument.slot() ^ 1) & 1, instrument.x(), instrument.y(), false, true));
        for (int frame = 1; frame < 88; frame++) session.entities().tickEntities(frame, instrument.x(), instrument.y());
        var status = RoomDebugFixture.of(session);
        assertFalse(status.hasDungeonInstrumentForTest(map));
        session.entities().tickEntities(88, instrument.x(), instrument.y());
        assertTrue(status.hasDungeonInstrumentForTest(map));
        assertEquals(0x10, status.indoorRoomStatusForTest(map, room) & 0x10);
        assertEquals(
                0x100 + map,
                session.entityState().consumeEntityDialogRequests().getFirst().globalDialogId());
    }
}
