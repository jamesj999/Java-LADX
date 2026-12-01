package linksawakening.world.room;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
final class FaceShrineRouteTest {
    private static final Pattern FIELDS = Pattern.compile("\\s+");

    @Test
    void entranceToFirstRewards() throws Exception {
        try (var game = new GameSession(new RomRandomByteSource(0xA2))) {
            stageEntrance(game);
            var diagnostics = game.diagnostics();
            var session = diagnostics.roomSession();
            var player = diagnostics.playerState();
            assertEquals(0xD4, session.rooms().currentRoomId());
            assertEquals(1, player.equipmentLevels().powerBraceletLevel());
            for (String line : Files.readAllLines(Path.of("../tools/face-shrine/entrance-java.tsv"))) {
                if (line.startsWith("#") || line.isBlank()) continue;
                String[] fields = FIELDS.split(line, -1);
                game.headlessButton(fields[0], true);
                int frames = Integer.parseInt(fields[1]);
                for (int i = 0; i < frames; i++) game.headlessFrame();
                game.headlessButton(fields[0], false);
                if (fields.length == 2) continue;
                switch (fields[2]) {
                    case "wizrobes", "shutter" -> {
                        assertEquals(0xD3, session.rooms().currentRoomId(), fields[2]);
                        long wizrobes = session.rooms().requireActiveRoom().entities().loadedEntities().stream()
                                .filter(entity -> entity.type() == 0x21)
                                .count();
                        assertEquals(fields[2].equals("wizrobes") ? 3 : 0, wizrobes, fields[2]);
                    }
                    case "rupees" -> {
                        assertEquals(0xCF, session.rooms().currentRoomId());
                        assertEquals(0xA1, RoomNavigationFixture.objectAt(session, 0x37));
                        assertEquals(50, player.wallet().rupees());
                    }
                    case "crystal-room" -> assertEquals(0xC8, session.rooms().currentRoomId());
                    case "hidden-room" -> assertEquals(0xC2, session.rooms().currentRoomId());
                    default -> throw new IllegalArgumentException("Unknown route checkpoint: " + fields[2]);
                }
            }
            assertEquals(0xC2, session.rooms().currentRoomId());
            assertEquals(1, player.equipmentLevels().powerBraceletLevel());
            assertTrue(player.vitals().health() > 0);
        }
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
        player.progression().setHasFlippers(true);
        player.progression().setFaceKeyCount(1);
        player.equipmentLevels().setSwordLevel(1);
        player.equipmentLevels().setShieldLevel(1);
        player.equipmentLevels().setPowerBraceletLevel(1);
        player.inventory().setItemA(2);
        player.inventory().setItemB(10);
        player.inventory().setSubscreenItems(new int[] {1, 3, 4, 6, 8, 9, 12, 0, 0, 0});
        player.ammunition().setBombCount(10);
        var session = diagnostics.roomSession();
        session.dungeon().restoreDungeonProgressFlags(new byte[] {3, 3, 3, 3, 3, 0, 0, 0});
        session.transitions().loadWarpDestination(new Warp(1, 5, 0xD4, 80, 124, -1));
        diagnostics.link().position().setRoomEntryRomPosition(80, 124);
        diagnostics.link().animation().setDirection(Direction.UP.javaIndex());
    }
}
