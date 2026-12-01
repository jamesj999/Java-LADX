package linksawakening.world.room;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import linksawakening.app.GameSession;
import linksawakening.state.Direction;
import linksawakening.state.Tunic;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.RomRandomByteSource;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class AnglersTunnelRouteTest {
    private static final Pattern FIELDS = Pattern.compile("\\s+");

    @Test
    void entranceToSurfHarp() throws Exception {
        try (var game = new GameSession(new RomRandomByteSource(0xA2))) {
            stageEntrance(game);
            var diagnostics = game.diagnostics();
            var session = diagnostics.roomSession();
            var player = diagnostics.playerState();
            assertFalse(player.progression().hasFlippers());
            assertEquals(0, session.dungeon().view().progressFlag(3));
            for (String line : Files.readAllLines(Path.of("../tools/anglers-tunnel/entrance-java.tsv"))) {
                if (line.startsWith("#") || line.isBlank()) continue;
                String[] fields = FIELDS.split(line, -1);
                game.headlessButton(fields[0], true);
                int frames = Integer.parseInt(fields[1]);
                for (int i = 0; i < frames; i++) game.headlessFrame();
                game.headlessButton(fields[0], false);
                if (fields.length == 2) continue;
                String checkpoint = fields[4];
                assertEquals(Integer.parseInt(fields[2], 16), session.rooms().currentRoomId(), checkpoint);
                var dungeon = session.dungeon().view();
                assertEquals(
                        Integer.parseInt(fields[3]),
                        dungeon.currentItemFlag(DungeonItemState.SMALL_KEYS_INDEX),
                        checkpoint);
                switch (checkpoint) {
                    case "map" -> assertTrue(dungeon.currentItemFlag(DungeonItemState.MAP_INDEX) != 0);
                    case "basement-key" -> assertTrue(
                            session.rooms().requireActiveRoom().entities().loadedEntities().stream()
                                    .anyMatch(e -> e.type() == 0x30 && e.x() == 56 && e.y() == 117));
                    case "cue-ball" -> assertEquals(1, dungeon.progressFlag(3) & 1);
                    case "flippers" -> assertTrue(player.progression().hasFlippers());
                    case "stairs-revealed" -> assertEquals(0xBE, RoomNavigationFixture.objectAt(session, 0x18));
                    case "thwomp-falling" -> assertEquals(71, thwompY(session));
                    case "thwomp-lowered" -> assertEquals(100, thwompY(session));
                    case "thwomp-boarded" -> assertTrue(
                            diagnostics.link().sideView().standingOnSideViewEntity());
                    case "thwomp-raised" -> {
                        assertEquals(48, thwompY(session));
                        assertEquals(32, diagnostics.link().position().romEntityY());
                        assertTrue(diagnostics.link().sideView().standingOnSideViewEntity());
                    }
                    case "nightmare-key", "first-continue", "second-continue" -> assertEquals(
                            1, dungeon.currentItemFlag(DungeonItemState.NIGHTMARE_KEY_INDEX));
                    case "angler-fish" -> assertTrue(hasActor(session, 0x65));
                    case "angler-fish-defeated" -> {
                        assertFalse(hasActor(session, 0x65));
                        assertTrue(hasActor(session, 0x36));
                    }
                    case "heart-container" -> assertEquals(9, player.vitals().maxHearts());
                    case "surf-harp" -> assertTrue(RoomDebugFixture.of(session).hasDungeonInstrumentForTest(3));
                    default -> {}
                }
            }
            assertEquals(0x62, session.rooms().currentRoomId());
            assertTrue(player.progression().hasFlippers());
            assertTrue(player.vitals().health() > 0);
        }
    }

    private static boolean hasActor(RoomSession session, int entityType) {
        return session.rooms().requireActiveRoom().entities().loadedEntities().stream()
                .anyMatch(entity -> entity.type() == entityType);
    }

    private static int thwompY(RoomSession session) {
        return session.rooms().requireActiveRoom().entities().loadedEntities().stream()
                .filter(entity -> entity.type() == 0xD8)
                .findFirst()
                .orElseThrow()
                .y();
    }

    private static void stageEntrance(GameSession game) {
        game.initializeHeadlessNewGame();
        game.openingState().wakeUp(null);
        game.openingState().shield(null);
        var diagnostics = game.diagnostics();
        var player = diagnostics.playerState();
        player.equipmentLevels().setTunic(Tunic.BLUE);
        player.vitals().setMaxHearts(8);
        player.vitals().setHealth(64);
        player.progression().setMedicineCount(1);
        player.equipmentLevels().setSwordLevel(1);
        player.equipmentLevels().setShieldLevel(1);
        player.equipmentLevels().setPowerBraceletLevel(1);
        player.inventory().setItemA(8);
        player.inventory().setItemB(10);
        player.inventory().setSubscreenItems(new int[] {2, 1, 3, 4, 12, 0, 0, 0, 0, 0});
        player.ammunition().setBombCount(10);
        var session = diagnostics.roomSession();
        session.dungeon().restoreDungeonProgressFlags(new byte[] {3, 3, 3, 0, 0, 0, 0, 0});
        session.transitions().loadWarpDestination(new Warp(1, 3, 0x7A, 80, 124, -1));
        diagnostics.link().position().setRoomEntryRomPosition(80, 124);
        diagnostics.link().animation().setDirection(Direction.UP.javaIndex());
    }
}
