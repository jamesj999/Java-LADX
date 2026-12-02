package linksawakening.world.room;

import static linksawakening.world.room.RoomSessionTestSupport.newSession;
import static linksawakening.world.room.RoomSessionTestSupport.tickInteractive;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.List;
import linksawakening.state.Direction;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.EnemyAttackContext;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.SlimeKeyRewardEvent;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@RequiresRom
final class KanaletLeafRoomTest {
    @ParameterizedTest
    @CsvSource({"0x58,0", "0x5A,1", "0xD2,2", "0xC5,3", "0xC6,4"})
    void castleSourceAwardsOneLeafThroughContact(int room, int previousLeaves) {
        RoomSession session = newSession();
        if (room < 0x80) session.rooms().loadInitialOverworld(room);
        else session.rooms().loadIndoor(0x14, room);
        RoomSessionInspection.component(session, RoomEntityInputs.class).updateEntityGoldenLeavesCount(previousLeaves);
        var bridge = RoomSessionInspection.component(session, RoomEntityBridge.class);
        if (room == 0x58) {
            for (int pull = 0; pull < 8; pull++) {
                assertTrue(session.doors().tryLiftObject(0x70, 0x4B, Direction.UP, true, 8, false, 1));
            }
            // Stage the carry position south of the crow's tree.
            for (int f = 0; f < 24; f++) tickInteractive(session, f, 0x48, 0x50);
            assertTrue(session.playerItems().throwLiftedEntity(Direction.UP));
        } else if (room == 0xC5) {
            RoomEntity source = entities(session).stream()
                    .filter(e -> e.type() == 0x94 && e.sourceLoadOrder() == 0)
                    .findFirst()
                    .orElseThrow();
            assertTrue(session.playerItems().placeBomb(source.x(), source.y() + 4, 0, 3));
        }
        int x = 0x50;
        int y = 0x50;
        int contactFrame = -1;
        int pickupSlot = -1;
        for (int frame = room == 0x58 ? 24 : 0; frame < 1100; frame++) {
            tickInteractive(session, frame, x, y);
            for (RoomEntity e : entities(session)) {
                if (contactFrame < 0 && e.type() == 0x3C && e.z() == 0) {
                    x = e.x();
                    y = e.y();
                }
                if (e.status() != EntityStatus.ACTIVE || !target(room, e)) continue;
                session.entities()
                        .resolveEntityCombat(new EntityCombatInputs(
                                frame,
                                e.x(),
                                e.y() + 12,
                                false,
                                0,
                                true,
                                new SwordBox(true, e.x() + 8, 12, e.y() - e.z() + 8, 12),
                                EnemyAttackContext.standard()));
            }
            var pickup = session.entities().collectEntityIfNeeded(frame, x, y, false, true);
            if (pickup != null && pickup.type() == 0x3C) {
                assertEquals(-1, contactFrame, "pickup restarted");
                contactFrame = frame;
                pickupSlot = pickup.slot();
            }
            var rewards = bridge.outbox().consumeSlimeKeyRewardEvents();
            if (rewards.isEmpty()) continue;
            assertEquals(88, frame - contactFrame);
            int dialog = previousLeaves == 4 ? 0xE9 : 0xE8;
            assertEquals(List.of(new SlimeKeyRewardEvent(pickupSlot, previousLeaves + 1, dialog)), rewards);
            assertEquals(
                    List.of(new DialogRequest(0, dialog)), session.entityState().consumeEntityDialogRequests());
            byte[] status = room < 0x80
                    ? session.dungeon().overworldRoomStatusSnapshot()
                    : session.dungeon().indoorBRoomStatusSnapshot();
            assertEquals(0x10, status[room] & 0x10);
            if (room == 0xC5) {
                var active = session.rooms().activeRoomOrNull();
                var views = RoomSessionInspection.component(session, RoomSessionViews.class);
                assertEquals(0x91, views.objectAtRoomLocation(active, 0x32));
                assertEquals(0x90, views.objectAtRoomLocation(active, 0x37));
                int topLeft = 6 * RoomConstants.ROOM_TILE_WIDTH + 4;
                assertEquals(8, active.tileIds()[topLeft]);
                assertEquals(9, active.tileIds()[topLeft + 1]);
                assertEquals(10, active.tileIds()[topLeft + RoomConstants.ROOM_TILE_WIDTH]);
                assertEquals(11, active.tileIds()[topLeft + RoomConstants.ROOM_TILE_WIDTH + 1]);
            }
            return;
        }
        fail("Room " + Integer.toHexString(room) + " contact frame=" + contactFrame + " entities=" + entities(session));
    }

    private static List<RoomEntity> entities(RoomSession session) {
        return session.rooms().activeRoomOrNull().entities().loadedEntities();
    }

    private static boolean target(int room, RoomEntity entity) {
        return switch (room) {
            case 0x58 -> entity.type() == 0x7A;
            case 0x5A -> entity.type() == 0x93 && entity.spriteVariant() >= 3;
            case 0xD2 -> entity.type() == 0x0B || entity.type() == 0x1B || entity.type() == 0x1C;
            case 0xC5 -> entity.type() == 0x14;
            case 0xC6 -> entity.type() == 0x51;
            default -> false;
        };
    }
}
