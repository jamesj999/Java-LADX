package linksawakening.world.room;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_MASTER_STALFOS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import linksawakening.state.Direction;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.EnemyAttackContext;
import linksawakening.world.entity.EntityRomConstants;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.KeyRewardEvent;
import org.junit.jupiter.api.Test;

@RequiresRom
final class CatfishMawStalfosTest {
    private final RoomSession session = RoomSessionTestSupport.newSession();
    private int frame;
    private final List<Integer> dialogs = new ArrayList<>();

    @Test
    void encountersUseSavedRoomFlagsAndTheFinalBombDefeatYieldsTheHookshot() {
        session.rooms().loadIndoor(4, 0x80);
        assertFalse(hasStalfos());
        assertTrue(
                RoomSessionInspection.loadedRoom(session).contents().puzzles().roomEventEffectExecuted());
        session.rooms().loadIndoor(4, 0x84);
        assertFalse(hasStalfos());
        session.rooms().loadIndoor(4, 0x92);
        assertTrue(hasStalfos());
        fight(0x95, 3);
        session.rooms().loadIndoor(4, 0x96);
        var chest = session.doors().tryOpenChest(32, 42, Direction.UP, true, 1);
        assertTrue(chest.opened());
        assertEquals(ChestContentsTable.CHEST_MESSAGE, chest.itemType());
        for (int i = 0; i < 120; i++) tick(40, 58);
        assertTrue(dialogs.contains(0x111));
        fight(0x92, 2);
        fight(0x84, 2);
        fight(0x80, 3);
        var drop = session.rooms().activeRoomOrNull().entities().loadedEntities().stream()
                .filter(e -> e.type() == EntityRomConstants.ENTITY_KEY_DROP_POINT)
                .findFirst()
                .orElseThrow();
        for (int i = 0; i < 180; i++) {
            tick(drop.x(), drop.y());
            session.entities().collectEntityIfNeeded(frame & 255, drop.x(), drop.y(), false, true);
        }
        assertEquals(
                List.of(new KeyRewardEvent(drop.slot(), ChestContentsTable.CHEST_HOOKSHOT)),
                RoomSessionInspection.component(session, RoomEntityBridge.class)
                        .outbox()
                        .consumeKeyRewardEvents());
        assertTrue(dialogs.contains(0x93));
        assertEquals(0x10, RoomDebugFixture.of(session).indoorRoomStatusForTest(4, 0x80) & 0x10);
    }

    private void fight(int room, int expectedBombs) {
        session.rooms().loadIndoor(4, room);
        var runtime = RoomSessionInspection.loadedRoom(session).entities();
        int slot = session.rooms().activeRoomOrNull().entities().loadedEntities().stream()
                .filter(e -> e.type() == ENTITY_MASTER_STALFOS)
                .findFirst()
                .orElseThrow()
                .slot();
        dialogs.clear();
        tick(0x50, 0x60);
        int health = room == 0x80 ? 0xC0 : 0xFF;
        assertEquals(health, runtime.enemies().enemyHealth(slot));
        assertEquals(0x80, runtime.enemies().transitionCountdown(slot));
        int bombs = 0, swords = 0, lastBomb = -500;
        for (int i = 0; i < 6000; i++) {
            RoomEntity e = runtime.inspection().view().slots().get(slot);
            if (!e.loaded()) break;
            if (e.status() == EntityStatus.ACTIVE && e.z() == 0 && i > 300 && bombs < expectedBombs) {
                session.entities()
                        .resolveEntityCombat(new EntityCombatInputs(
                                frame & 255,
                                e.x() - 16,
                                e.y(),
                                false,
                                0,
                                true,
                                new SwordBox(true, e.x() + 12, 4, e.y() - 4, 4),
                                EnemyAttackContext.standard()));
                if (i - lastBomb > 115 && runtime.spawns().spawnBomb(e.x(), e.y(), 0, 0) >= 0) lastBomb = i;
            }
            tick(0x50, 0x60);
            int now = runtime.enemies().enemyHealth(slot);
            if (now < health
                    && e.status() == EntityStatus.ACTIVE
                    && runtime.inspection().view().slots().get(slot).loaded()) {
                if (health - now == 1) swords++;
                else {
                    assertEquals(Math.min(health, 0x40), health - now);
                    bombs++;
                }
                health = now;
            }
        }
        assertFalse(hasStalfos(), "encounter " + room + " hp=" + health + " bombs=" + bombs + " swords=" + swords);
        assertTrue(swords > 0);
        assertEquals(expectedBombs, bombs);
        if (room != 0x80) {
            assertTrue(dialogs.contains(0x113));
            assertEquals(0x20, RoomDebugFixture.of(session).indoorRoomStatusForTest(4, room) & 0x20);
        } else assertTrue(dialogs.contains(0x114));
        if (room == 0x92 || room == 0x84) assertTrue(dialogs.contains(0x112));
    }

    private boolean hasStalfos() {
        return session.rooms().activeRoomOrNull().entities().loadedEntities().stream()
                .anyMatch(e -> e.type() == ENTITY_MASTER_STALFOS);
    }

    private void tick(int x, int y) {
        session.entities().tickEntities(frame++ & 255, x, y);
        for (DialogRequest dialog : session.entityState().consumeEntityDialogRequests())
            dialogs.add(dialog.globalDialogId());
    }
}
