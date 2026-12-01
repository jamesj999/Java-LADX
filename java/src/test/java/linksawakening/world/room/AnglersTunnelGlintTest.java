package linksawakening.world.room;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.app.GameSession;
import linksawakening.state.InventoryItem;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.RomRandomByteSource;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class AnglersTunnelGlintTest {
    // Raw Link positions accepted by PyBoy, packed as x:y.
    private static final int[][] ORDERS = {
        {0x5840, 0x7830, 0x7850, 0x2850, 0x2830},
        {0x2830, 0x7850, 0x5840, 0x2850, 0x7830},
        {0x2850, 0x7850, 0x2830, 0x7830, 0x5840},
        {0x5840, 0x2850, 0x7830, 0x2830, 0x7850}
    };

    @Test
    void bothAuthoredRoomsAcceptEachOverworldSelection() {
        for (int sequence = 0; sequence < 4; sequence++) {
            var random = new RomRandomByteSource(sequence * 2);
            try (var game = new GameSession(random)) {
                game.initializeHeadlessNewGame();
                // With seed 2*i, frame/scanline zero, GetRandomByte returns i.
                random.reset();
                random.beginFrame(0, 0);
                var session = game.diagnostics().roomSession();
                session.rooms().loadInitialOverworld(0xA2);
                assertEquals(0, random.getAsInt(), "World load clears wRandomSeed after selecting the puzzle");
                for (int id : new int[] {0x63, 0x67}) {
                    session.rooms().loadIndoor(3, id);
                    sample(session, 0x5060, 40);
                    var room = session.rooms().requireActiveRoom();
                    int[] order = ORDERS[sequence];
                    assertTarget(room, order[0]);
                    if (id == 0x63) {
                        assertNotEquals(0, room.shutterDoorMask());
                        assertTrue(controller(room).spriteDefinition().supported());
                        boolean clueVisible = false;
                        for (int i = 0; i < 16; i++) {
                            RoomSessionTestSupport.tickInteractive(session, i, 80, 96);
                            clueVisible |= controller(room).spriteVariant() > 0;
                        }
                        assertTrue(clueVisible);
                    } else {
                        assertEquals(-1, controller(room).spriteVariant());
                        assertEquals(0x1B, RoomNavigationFixture.objectAt(session, 0x18));
                    }
                    sample(session, order[0], 8);
                    assertTarget(room, order[1]);
                    var sparkle = room.entities().loadedEntities().stream()
                            .filter(e -> e.type() == 0x8A && e.sourceLoadOrder() < 0)
                            .findFirst()
                            .orElseThrow();
                    assertEquals(order[0], packed(sparkle));
                    assertEquals(
                            4,
                            sparkle.spriteDefinition()
                                    .rectangleVariant(sparkle.spriteVariant())
                                    .size());
                    sample(session, order[0], 24);
                    assertFalse(room.entityView().slots().get(sparkle.slot()).loaded());
                    sample(session, 0x5060, 4);
                    sample(session, order[0], 4);
                    assertTarget(room, order[0]);
                    for (int point : order) {
                        sample(session, 0x5060, 4);
                        assertTarget(room, point);
                        sample(session, point, 4);
                    }
                    sample(session, 0x5060, 40);
                    assertTrue(room.entities().loadedEntities().stream()
                            .noneMatch(e -> e.type() == 0x8A || e.type() == 0x8B));
                    if (id == 0x63) assertEquals(0, room.shutterDoorMask());
                    else assertEquals(0xBE, RoomNavigationFixture.objectAt(session, 0x18));
                }
            }
        }
    }

    @Test
    void directionalButtonsSolveHiddenRoomAndTakeItsStairs() {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            game.diagnostics().playerState().inventory().setItemA(InventoryItem.SWORD.romValue());
            game.diagnostics().playerState().equipmentLevels().setSwordLevel(1);
            game.diagnostics().playerState().progression().setHasFlippers(true);
            game.debugTeleport(new Warp(1, 3, 0x67, 80, 96, -1));
            frames(game, 40);
            var session = game.diagnostics().roomSession();
            var room = session.rooms().requireActiveRoom();
            // Start on the lane below the central tile. Walk pattern zero.
            walk(game, "right", 88);
            walk(game, "up", 64);
            assertTargetAfterFrame(game, room, 0x7830);
            walk(game, "up", 48);
            walk(game, "right", 120);
            assertTargetAfterFrame(game, room, 0x7850);
            walk(game, "down", 80);
            assertTargetAfterFrame(game, room, 0x2850);
            walk(game, "down", 99);
            walk(game, "left", 40);
            walk(game, "up", 80);
            assertTargetAfterFrame(game, room, 0x2830);
            game.headlessButton("a", true);
            walk(game, "up", 48);
            game.headlessButton("a", false);
            frames(game, 24);
            assertEquals(0xBE, RoomNavigationFixture.objectAt(session, 0x18));
            walk(game, "right", 136);
            game.headlessButton("up", true);
            for (int i = 0; i < 120 && session.rooms().currentRoomId() == 0x67; i++) game.headlessFrame();
            game.headlessButton("up", false);
            assertEquals(Warp.CATEGORY_SIDESCROLL, session.rooms().mapCategory());
            assertEquals(0x1F, session.rooms().currentRoomId());
            assertEquals(3, session.rooms().mapId());
        }
    }

    private static void walk(GameSession game, String button, int target) {
        var pos = game.diagnostics().link().position();
        boolean horizontal = button.equals("right") || button.equals("left");
        boolean increasing = button.equals("right") || button.equals("down");
        game.headlessButton(button, true);
        for (int i = 0; i < 320; i++) {
            int value = horizontal ? pos.romEntityX() : pos.romEntityY();
            if (increasing ? value >= target : value <= target) break;
            game.headlessFrame();
        }
        game.headlessButton(button, false);
        assertEquals(
                target,
                horizontal ? pos.romEntityX() : pos.romEntityY(),
                2,
                button + " at " + pos.romEntityX() + "," + pos.romEntityY());
    }

    private static void assertTargetAfterFrame(GameSession game, ActiveRoom room, int expected) {
        game.headlessFrame();
        assertTarget(room, expected);
    }

    private static void sample(RoomSession session, int point, int frames) {
        int x = point >>> 8, y = point & 255;
        var ground = new LinkGroundFrame(x - 8, y - 16, false, false, false, false, 0, 0, 0);
        for (int i = 0; i < frames; i++) {
            session.terrain().tickCrackedFloor(ground, false);
            RoomSessionTestSupport.tickInteractive(session, i, x, y);
        }
    }

    private static void frames(GameSession game, int count) {
        for (int i = 0; i < count; i++) game.headlessFrame();
    }

    private static RoomEntity controller(ActiveRoom room) {
        return room.entities().loadedEntities().stream()
                .filter(e -> (e.type() == 0x8A || e.type() == 0x8B) && e.sourceLoadOrder() >= 0)
                .findFirst()
                .orElseThrow();
    }

    private static int packed(RoomEntity entity) {
        return entity.x() << 8 | entity.y();
    }

    private static void assertTarget(ActiveRoom room, int expected) {
        assertEquals(expected, packed(controller(room)));
    }
}
