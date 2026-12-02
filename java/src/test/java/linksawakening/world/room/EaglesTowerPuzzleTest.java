package linksawakening.world.room;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.state.Direction;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.transition.ScrollController;
import org.junit.jupiter.api.Test;

@RequiresRom
final class EaglesTowerPuzzleTest {
    private final RoomSession session = RoomSessionTestSupport.newSession();
    private int frame;

    @Test
    void carriesTheUniqueBallThroughFourRomRoomsAndNavigatesTheCollapsedLayout() {
        session.rooms().loadIndoor(6, 0x16);
        assertEquals(0x50, entity(0xA8).x());
        assertEquals(0x27, entity(0xA8).y());
        int[] collapseStarts = {0};
        session.story().onTowerCollapse(() -> collapseStarts[0]++);
        int[] rooms = {0x15, 0x14, 0x18, 0x19};
        int[] directions = {ScrollController.LEFT, ScrollController.LEFT, ScrollController.DOWN, ScrollController.RIGHT
        };
        int[] xs = {0x48, 0x58, 0x58, 0x48};
        int[] ys = {0x40, 0x40, 0x50, 0x50};
        for (int i = 0; i < 4; i++) {
            var ball = entity(0xA8);
            var input = RoomSessionInspection.component(session, RoomEntityInputs.class);
            input.updateBraceletPressed(true);
            tick(ball.x(), ball.y(), 1);
            input.updateBraceletPressed(false);
            tick(ball.x(), ball.y(), 34);
            assertEquals(1, session.rooms().liftedEntityState().carryState(), "lift before room " + rooms[i]);
            session.transitions().startAdjacentIndoorScroll(new ScrollController(), directions[i], 0, 64);
            assertEquals(rooms[i], session.rooms().currentRoomId());
            assertEquals(1, session.rooms().liftedEntityState().carryState());
            var pillar = entity(0xA7);
            assertEquals(xs[i], pillar.x());
            assertEquals(ys[i], pillar.y());
            assertTrue(pillar.spriteDefinition().supported());
            int throwX = rooms[i] != 0x18 ? xs[i] + 24 : xs[i] - 24;
            tick(throwX, ys[i], 2);
            assertTrue(session.playerItems().throwLiftedEntity(rooms[i] != 0x18 ? Direction.LEFT : Direction.RIGHT));
            tick(throwX, ys[i], 251);
            if (i == 3) {
                assertEquals(4, session.dungeon().eaglesTower().pillars());
                assertEquals(0, session.dungeon().dungeonProgressFlagsSnapshot()[6] & 4);
                assertEquals(0, session.dungeon().indoorBRoomStatusSnapshot()[rooms[i]] & 0x20);
                // This room-only fixture skips the screen and ticks the resumed pillar handler.
                tick(throwX, ys[i], 64);
                assertEquals(1, collapseStarts[0]);
            }
            assertTrue(session.rooms().requireActiveRoom().entities().loadedEntities().stream()
                    .noneMatch(e -> e.type() == 0xA7 && e.sourceLoadOrder() >= 0));
            assertEquals(i + 1, session.dungeon().eaglesTower().pillars());
            assertEquals(0x20, session.dungeon().indoorBRoomStatusSnapshot()[rooms[i]] & 0x20);
            assertEquals(i == 3 ? 4 : 0, session.dungeon().dungeonProgressFlagsSnapshot()[6] & 4);
        }
        var dungeon = session.dungeon();
        session.rooms().loadIndoor(6, 0x16);
        assertNull(entity(0xA8));
        session.rooms().loadIndoor(6, 0x19);
        assertNull(entity(0xA7));
        assertEquals(dungeon.eaglesTower().x(), entity(0xA8).x());
        assertEquals(dungeon.eaglesTower().y(), entity(0xA8).y());
        session.rooms().loadIndoor(6, 0x21);
        session.transitions().startAdjacentIndoorScroll(new ScrollController(), ScrollController.RIGHT, 144, 64);
        assertEquals(0x2B, session.rooms().currentRoomId());
    }

    private RoomEntity entity(int type) {
        return RoomSessionInspection.loadedRoom(session).entities().inspection().firstLoadedEntityOfType(type);
    }

    private void tick(int x, int y, int count) {
        for (int i = 0; i < count; i++)
            session.entities().tickEntitiesWithProjectileEvents(frame++ & 255, x, y, 0, 0, 0, false);
    }
}
