package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.FollowingNpcState;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@RequiresRom
final class HenhouseEntryTest {
    @ParameterizedTest
    @CsvSource({"0,false,395", "0,true,396", "7,false,397"})
    void placedKeeperRespondsAfterEnteringThroughTheMountainDoor(int towerFlags, boolean following, int dialog) {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            var diagnostics = game.diagnostics();
            var rooms = diagnostics.roomSession();
            rooms.dungeon().restoreDungeonProgressFlags(new byte[] {0, 0, 0, 0, 0, 0, (byte) towerFlags, 0});
            rooms.story()
                    .setFollowingNpcState(
                            new FollowingNpcState(following, 0, false, false, 0, 0, false), 72, 46, 0, 0, 0);
            game.debugTeleport(new Warp(0, 0, 0x0A, 72, 46, -1));
            game.headlessButton("up", true);
            for (int frame = 0; frame < 40 && rooms.rooms().currentRoomId() == 0x0A; frame++) game.headlessFrame();
            game.headlessButton("up", false);
            frames(game, 90);
            assertEquals(0x9F, rooms.rooms().currentRoomId());
            assertEquals(0x10, rooms.rooms().mapId());
            assertEquals(80, diagnostics.headlessState().x());
            assertEquals(124, diagnostics.headlessState().y());
            RoomEntity keeper = keeper(game);
            assertTrue(keeper.sourceLoadOrder() >= 0);
            assertEquals(following, rooms.story().followerFlags().roosterFollowing());
            boolean reunion = dialog == 0x18D;
            if (reunion) {
                assertEquals(0x50, keeper.y());
                assertTrue(keeper.z() >= 13 && keeper.z() <= 16);
                var sprites = keeper.spriteDefinition().dynamicVariant(keeper.spriteVariant());
                assertEquals(4, sprites.size());
                assertTrue(Set.of(0x68, 0x6A, 0x6C, 0x6E)
                        .contains(sprites.get(0).oam().tile()));
                assertTrue(Set.of(0x70, 0x72, 0x74, 0x76)
                        .contains(sprites.get(2).oam().tile()));
                assertEquals(0, sprites.get(0).oam().attributes() & 7);
                assertEquals(3, sprites.get(2).oam().attributes() & 7);
                assertEquals(-16, sprites.get(2).yOffset() - sprites.get(0).yOffset());
            } else {
                assertEquals(0x68, keeper.x());
            }
            assertFalse(diagnostics.dialogController().isActive());
            walk(game, "up", 31);
            walk(game, "right", 24);
            if (!reunion) walk(game, "up", 30);
            if (!reunion) walk(game, "a", 5);
            assertTrue(
                    diagnostics.dialogController().isActive(),
                    () -> diagnostics.headlessState() + " keeper=" + keeper(game));
            assertEquals(dialog, diagnostics.dialogController().romDialogId());
            frames(game, 25);
            assertFalse(diagnostics.headlessState().text().isBlank());
        }
    }

    private static RoomEntity keeper(GameSession game) {
        return game.diagnostics().roomSession().rooms().requireActiveRoom().entities().loadedEntities().stream()
                .filter(entity -> entity.type() == 0xDC)
                .findFirst()
                .orElseThrow();
    }

    private static void walk(GameSession game, String direction, int count) {
        game.headlessButton(direction, true);
        frames(game, count);
        game.headlessButton(direction, false);
    }

    private static void frames(GameSession game, int count) {
        for (int frame = 0; frame < count; frame++) game.headlessFrame();
    }
}
