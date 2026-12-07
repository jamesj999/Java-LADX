package linksawakening.world.room;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import linksawakening.app.GameSession;
import linksawakening.state.Direction;
import linksawakening.state.InventoryItem;
import linksawakening.state.Tunic;
import linksawakening.testing.RequiresRom;
import linksawakening.testing.RouteReplay;
import linksawakening.world.entity.EntityRomConstants;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.RomRandomByteSource;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
@RouteReplay
final class FaceShrineRouteTest {
    private static final Pattern FIELDS = Pattern.compile("\\s+");

    @Test
    void entranceThroughDodongosToTheC6KeyBlock() throws Exception {
        replayEntrance(false);
    }

    @Test
    void entranceThroughB4AwardsTheCoralTriangle() throws Exception {
        replayEntrance(true);
    }

    private static void replayEntrance(boolean branchToB4) throws Exception {
        var route = new ArrayList<String>();
        for (String line : Files.readAllLines(Path.of("../tools/face-shrine/entrance-java.tsv"))) {
            route.add(line);
            if (branchToB4 && line.endsWith(" crystal-restored")) break;
        }
        if (branchToB4) {
            route.addAll(Files.readAllLines(Path.of("../tools/face-shrine/b4-java.tsv")));
            route.addAll(Files.readAllLines(Path.of("../tools/face-shrine/b4-return-java.tsv")));
            route.addAll(Files.readAllLines(Path.of("../tools/face-shrine/b4-basement-java.tsv")));
            route.addAll(Files.readAllLines(Path.of("../tools/face-shrine/nightmare-ammo-java.tsv")));
            route.addAll(Files.readAllLines(Path.of("../tools/face-shrine/facade-arena-java.tsv")));
            route.addAll(Files.readAllLines(Path.of("../tools/face-shrine/facade-fight-java.tsv")));
        }
        int carriedB4Keys = branchToB4 ? 1 : 0;
        try (var game = new GameSession(new RomRandomByteSource(0xA2))) {
            stageEntrance(game);
            var diagnostics = game.diagnostics();
            var session = diagnostics.roomSession();
            var player = diagnostics.playerState();
            assertEquals(0xD4, session.rooms().currentRoomId());
            assertEquals(1, player.equipmentLevels().powerBraceletLevel());
            int bombsBeforeBraceletChest = -1;
            int bombsAfterCrystalThrow = -1;
            for (String line : route) {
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
                    case "revealed-stairs" -> {
                        assertEquals(0xC2, session.rooms().currentRoomId());
                        assertEquals(0xBE, RoomNavigationFixture.objectAt(session, 0x18));
                    }
                    case "east-basement" -> assertEquals(0xD9, session.rooms().currentRoomId());
                    case "west-basement" -> assertEquals(0xD8, session.rooms().currentRoomId());
                    case "crystal-lowered" -> {
                        assertEquals(0xC8, session.rooms().currentRoomId());
                        assertEquals(2, RoomDebugFixture.of(session).entitySwitchBlocksStateForTest());
                    }
                    case "lower-blocks" -> {
                        assertEquals(0xD2, session.rooms().currentRoomId());
                        assertEquals(2, RoomDebugFixture.of(session).entitySwitchBlocksStateForTest());
                    }
                    case "hidden-room" -> assertEquals(0xC2, session.rooms().currentRoomId());
                    case "shrine-door" -> {
                        assertEquals(0xD2, session.rooms().currentRoomId());
                        assertEquals(0x43, RoomNavigationFixture.objectAt(session, 0x04));
                    }
                    case "bracelet-room" -> {
                        assertEquals(0xCE, session.rooms().currentRoomId());
                        assertEquals(0xA0, RoomNavigationFixture.objectAt(session, 0x11));
                        assertEquals(1, player.equipmentLevels().powerBraceletLevel());
                        bombsBeforeBraceletChest = player.ammunition().bombCount();
                    }
                    case "bracelet" -> {
                        assertEquals(0xCE, session.rooms().currentRoomId());
                        assertEquals(0xA1, RoomNavigationFixture.objectAt(session, 0x11));
                        assertEquals(2, player.equipmentLevels().powerBraceletLevel());
                        assertEquals(
                                bombsBeforeBraceletChest, player.ammunition().bombCount());
                    }
                    case "bb-statue-lifted",
                            "bd-statue-lifted",
                            "d0-lifted",
                            "c9-statue-lifted",
                            "c8-statue-lifted",
                            "statue-lifted" -> assertTrue(
                            session.rooms().requireActiveRoom().entities().loadedEntities().stream()
                                    .anyMatch(
                                            entity -> entity.type() == 0x9D && entity.status() == EntityStatus.LIFTED));
                    case "statue-cleared" -> assertTrue(
                            session.rooms().requireActiveRoom().entities().loadedEntities().stream()
                                    .noneMatch(entity -> entity.type() == 0x9D));
                    case "return-crystal" -> assertEquals(0xC8, session.rooms().currentRoomId());
                    case "crystal-restored" -> {
                        assertEquals(0xC8, session.rooms().currentRoomId());
                        assertEquals(0, RoomDebugFixture.of(session).entitySwitchBlocksStateForTest());
                    }
                    case "northeast-exit", "west-hall" -> assertEquals(
                            0xC1, session.rooms().currentRoomId());
                    case "cf-dash-jump", "return-cf" -> assertEquals(
                            0xCF, session.rooms().currentRoomId());
                    case "return-d4" -> assertEquals(0xD4, session.rooms().currentRoomId());
                    case "conveyors" -> assertEquals(0xD5, session.rooms().currentRoomId());
                    case "tiles-cleared" -> assertEquals(0x43, RoomNavigationFixture.objectAt(session, 0x04));
                    case "cc-entered" -> {
                        assertEquals(0xCC, session.rooms().currentRoomId());
                        assertEquals(
                                carriedB4Keys,
                                session.dungeon().view().currentItemFlag(DungeonItemState.SMALL_KEYS_INDEX));
                    }
                    case "cc-wall-open" -> assertTrue(RoomNavigationFixture.objectAt(session, 0x04) != 0x47);
                    case "smasher-hit-1", "smasher-hit-2", "smasher-hit-3", "smasher-hit-4" -> {
                        int hit = fields[2].charAt(fields[2].length() - 1) - '0';
                        assertEquals(0xC5, session.rooms().currentRoomId());
                        assertEquals(
                                8 - 2 * hit,
                                RoomSessionInspection.loadedRoom(session)
                                        .entities()
                                        .enemies()
                                        .enemyHealth(0));
                    }
                    case "smasher-exit" -> assertEquals(0xBD, session.rooms().currentRoomId());
                    case "east-statue-basement" -> assertEquals(
                            0xDB, session.rooms().currentRoomId());
                    case "west-statue-basement" -> assertEquals(
                            0xDA, session.rooms().currentRoomId());
                    case "c3-arrival" -> {
                        assertEquals(0xC3, session.rooms().currentRoomId());
                        assertEquals(24, diagnostics.link().position().romEntityX());
                        assertEquals(32, diagnostics.link().position().romEntityY());
                    }
                    case "c3-shield-wave" -> {
                        assertEquals(0xC3, session.rooms().currentRoomId());
                        assertEquals(
                                InventoryItem.SHIELD.romValue(),
                                player.inventory().itemB());
                        assertTrue(session.rooms().requireActiveRoom().entities().loadedEntities().stream()
                                .anyMatch(entity -> entity.type() == EntityRomConstants.ENTITY_KEY_DROP_POINT));
                    }
                    case "c3-key-collected" -> {
                        assertEquals(0xC3, session.rooms().currentRoomId());
                        assertEquals(
                                InventoryItem.ROCS_FEATHER.romValue(),
                                player.inventory().itemB());
                        assertEquals(
                                1 + carriedB4Keys,
                                session.dungeon().view().currentItemFlag(DungeonItemState.SMALL_KEYS_INDEX));
                    }
                    case "c3-key-block-open" -> {
                        assertEquals(0xC3, session.rooms().currentRoomId());
                        assertEquals(0x0D, RoomNavigationFixture.objectAt(session, 0x18));
                        assertEquals(
                                carriedB4Keys,
                                session.dungeon().view().currentItemFlag(DungeonItemState.SMALL_KEYS_INDEX));
                    }
                    case "bb-from-c3" -> assertEquals(0xBB, session.rooms().currentRoomId());
                    case "ba-from-bb" -> {
                        assertEquals(
                                List.of(1, 4),
                                horsePieces(session).stream()
                                        .map(RoomEntity::spriteVariant)
                                        .toList());
                    }
                    case "horse-first-lifted", "horse-second-lifted" -> {
                        int piece = fields[2].equals("horse-first-lifted") ? 0 : 1;
                        assertEquals(
                                EntityStatus.LIFTED,
                                horsePieces(session).get(piece).status());
                    }
                    case "horse-first-airborne", "horse-second-airborne" -> {
                        int piece = fields[2].equals("horse-first-airborne") ? 0 : 1;
                        var thrown = horsePieces(session).get(piece);
                        assertEquals(EntityStatus.ACTIVE, thrown.status());
                        assertTrue(thrown.z() > 0);
                    }
                    case "horse-first-upright" -> {
                        assertEquals(0, horsePieces(session).getFirst().spriteVariant());
                        assertEquals(0x39, RoomNavigationFixture.objectAt(session, 0x30));
                    }
                    case "horse-pair-reset" -> {
                        assertEquals(
                                List.of(1, 1),
                                horsePieces(session).stream()
                                        .map(RoomEntity::spriteVariant)
                                        .toList());
                        assertEquals(0x39, RoomNavigationFixture.objectAt(session, 0x30));
                    }
                    case "horse-shutter-open" -> {
                        assertEquals(
                                List.of(0, 0),
                                horsePieces(session).stream()
                                        .map(RoomEntity::spriteVariant)
                                        .toList());
                        assertEquals(0x09, RoomNavigationFixture.objectAt(session, 0x30));
                        assertEquals(0x0A, RoomNavigationFixture.objectAt(session, 0x40));
                        assertEquals(0x0B, RoomNavigationFixture.objectAt(session, 0x39));
                        assertEquals(0x0C, RoomNavigationFixture.objectAt(session, 0x49));
                    }
                    case "bb-upper-corridor" -> assertEquals(
                            0xBB, session.rooms().currentRoomId());
                    case "b4-wizrobes", "b4-key-dropped" -> {
                        assertEquals(0xB4, session.rooms().currentRoomId());
                        var entities =
                                session.rooms().requireActiveRoom().entities().loadedEntities();
                        boolean cleared = fields[2].equals("b4-key-dropped");
                        assertEquals(
                                cleared ? 0 : 2,
                                entities.stream()
                                        .filter(entity -> entity.type() == EntityRomConstants.ENTITY_WIZROBE)
                                        .count());
                        assertEquals(
                                cleared,
                                entities.stream()
                                        .anyMatch(entity -> entity.type() == EntityRomConstants.ENTITY_KEY_DROP_POINT
                                                && entity.x() == 40
                                                && entity.y() == 60));
                        assertEquals(0, session.dungeon().view().currentItemFlag(DungeonItemState.SMALL_KEYS_INDEX));
                    }
                    case "b4-key-collected", "b4-key-retained" -> {
                        assertEquals(
                                fields[2].equals("b4-key-collected") ? 0xB4 : 0xBB,
                                session.rooms().currentRoomId());
                        assertEquals(1, session.dungeon().view().currentItemFlag(DungeonItemState.SMALL_KEYS_INDEX));
                        assertEquals(50, player.wallet().rupees());
                    }
                    case "b3-crystal-lowered", "c0-return" -> {
                        assertEquals(
                                fields[2].equals("b3-crystal-lowered") ? 0xB3 : 0xC0,
                                session.rooms().currentRoomId());
                        assertEquals(2, RoomDebugFixture.of(session).entitySwitchBlocksStateForTest());
                        assertEquals(1, session.dungeon().view().currentItemFlag(DungeonItemState.SMALL_KEYS_INDEX));
                    }
                    case "c0-bomb-thrown" -> {
                        assertEquals(0xC0, session.rooms().currentRoomId());
                        assertEquals(2, RoomDebugFixture.of(session).entitySwitchBlocksStateForTest());
                        var bombs = session.rooms().requireActiveRoom().entities().loadedEntities().stream()
                                .filter(entity -> entity.type() == EntityRomConstants.ENTITY_BOMB)
                                .toList();
                        assertEquals(1, bombs.size());
                        assertEquals(EntityStatus.ACTIVE, bombs.getFirst().status());
                        bombsAfterCrystalThrow = player.ammunition().bombCount();
                    }
                    case "c0-crystal-before-blast", "c0-crystal-after-blast" -> {
                        assertEquals(0xC0, session.rooms().currentRoomId());
                        assertEquals(
                                fields[2].equals("c0-crystal-before-blast") ? 2 : 0,
                                RoomDebugFixture.of(session).entitySwitchBlocksStateForTest());
                        assertEquals(bombsAfterCrystalThrow, player.ammunition().bombCount());
                        assertEquals(1, session.dungeon().view().currentItemFlag(DungeonItemState.SMALL_KEYS_INDEX));
                    }
                    case "c1-key-return" -> {
                        assertEquals(0xC1, session.rooms().currentRoomId());
                        assertEquals(0, RoomDebugFixture.of(session).entitySwitchBlocksStateForTest());
                        assertEquals(1, session.dungeon().view().currentItemFlag(DungeonItemState.SMALL_KEYS_INDEX));
                    }
                    case "c8-key-return" -> {
                        assertEquals(0xC8, session.rooms().currentRoomId());
                        assertEquals(1, session.dungeon().view().currentItemFlag(DungeonItemState.SMALL_KEYS_INDEX));
                    }
                    case "b9-from-ba", "dc-basement", "dd-basement", "bf-from-basement" -> {
                        int expectedRoom =
                                switch (fields[2]) {
                                    case "b9-from-ba" -> 0xB9;
                                    case "dc-basement" -> 0xDC;
                                    case "dd-basement" -> 0xDD;
                                    case "bf-from-basement" -> 0xBF;
                                    default -> throw new IllegalArgumentException(fields[2]);
                                };
                        assertEquals(expectedRoom, session.rooms().currentRoomId());
                        if (expectedRoom == 0xB9) {
                            assertEquals(67, diagnostics.link().position().romEntityY());
                        }
                        assertEquals(
                                carriedB4Keys,
                                session.dungeon().view().currentItemFlag(DungeonItemState.SMALL_KEYS_INDEX));
                    }
                    case "b7-from-bf" -> assertEquals(0xB7, session.rooms().currentRoomId());
                    case "b7-bomb-refill" -> {
                        assertEquals(0xB7, session.rooms().currentRoomId());
                        assertEquals(10, player.ammunition().bombCount());
                    }
                    case "c7-dodongos", "c7-dodongos-cleared" -> {
                        assertEquals(0xC7, session.rooms().currentRoomId());
                        long dodongos = session.rooms().requireActiveRoom().entities().loadedEntities().stream()
                                .filter(entity -> entity.type() == EntityRomConstants.ENTITY_DODONGO_SNAKE)
                                .count();
                        boolean cleared = fields[2].equals("c7-dodongos-cleared");
                        assertEquals(cleared ? 0 : 2, dodongos);
                        if (branchToB4)
                            assertEquals(cleared ? 3 : 10, player.ammunition().bombCount());
                    }
                    case "c6-from-c7" -> assertEquals(0xC6, session.rooms().currentRoomId());
                    case "c6-hookshot-crossed" -> {
                        assertEquals(0xC6, session.rooms().currentRoomId());
                        assertEquals(56, diagnostics.link().position().romEntityX());
                        assertEquals(47, diagnostics.link().position().romEntityY());
                    }
                    case "c6-key-block" -> {
                        assertEquals(0xC6, session.rooms().currentRoomId());
                        assertEquals(36, diagnostics.link().position().romEntityX());
                        assertEquals(
                                branchToB4 ? 32 : 34,
                                diagnostics.link().position().romEntityY());
                        assertEquals(0xDE, RoomNavigationFixture.objectAt(session, 0x11));
                        assertEquals(
                                carriedB4Keys,
                                session.dungeon().view().currentItemFlag(DungeonItemState.SMALL_KEYS_INDEX));
                        assertEquals(0, session.dungeon().view().currentItemFlag(DungeonItemState.NIGHTMARE_KEY_INDEX));
                    }
                    case "b4-key-spent" -> {
                        assertEquals(0xC6, session.rooms().currentRoomId());
                        assertEquals(0x0D, RoomNavigationFixture.objectAt(session, 0x11));
                        assertEquals(0, session.dungeon().view().currentItemFlag(DungeonItemState.SMALL_KEYS_INDEX));
                    }
                    case "key-return-be" -> assertEquals(0xBE, session.rooms().currentRoomId());
                    case "key-chest-room", "earned-nightmare-key" -> {
                        boolean opened = fields[2].equals("earned-nightmare-key");
                        assertEquals(0xB6, session.rooms().currentRoomId());
                        assertEquals(opened ? 0xA1 : 0xA0, RoomNavigationFixture.objectAt(session, 0x23));
                        assertEquals(
                                opened ? 1 : 0,
                                session.dungeon().view().currentItemFlag(DungeonItemState.NIGHTMARE_KEY_INDEX));
                    }
                    case "return-be",
                            "return-c6",
                            "return-cd",
                            "cd-bomb-picked-up",
                            "d1-return",
                            "d1-wizrobes-cleared",
                            "d0-return",
                            "cc-return",
                            "cc-heart",
                            "c5-return",
                            "bd-bomb-refill",
                            "return-da",
                            "return-c3",
                            "ca-arrived",
                            "ca-cleared",
                            "cb-arrived" -> {
                        int room =
                                switch (fields[2]) {
                                    case "return-be" -> 0xBE;
                                    case "return-c6" -> 0xC6;
                                    case "return-cd", "cd-bomb-picked-up" -> 0xCD;
                                    case "d1-return", "d1-wizrobes-cleared" -> 0xD1;
                                    case "d0-return" -> 0xD0;
                                    case "cc-return", "cc-heart" -> 0xCC;
                                    case "c5-return" -> 0xC5;
                                    case "bd-bomb-refill" -> 0xBD;
                                    case "return-da" -> 0xDA;
                                    case "return-c3" -> 0xC3;
                                    case "cb-arrived" -> 0xCB;
                                    default -> 0xCA;
                                };
                        assertEquals(room, session.rooms().currentRoomId(), fields[2]);
                        assertEquals(1, session.dungeon().view().currentItemFlag(DungeonItemState.NIGHTMARE_KEY_INDEX));
                        int bombs =
                                switch (fields[2]) {
                                    case "return-be", "return-c6", "cd-bomb-picked-up", "d1-return" -> 3;
                                    case "return-cd" -> 2;
                                    case "bd-bomb-refill",
                                            "return-da",
                                            "return-c3",
                                            "ca-arrived",
                                            "ca-cleared",
                                            "cb-arrived" -> 10;
                                    default -> 0;
                                };
                        assertEquals(bombs, player.ammunition().bombCount(), fields[2]);
                        var entities =
                                session.rooms().requireActiveRoom().entities().loadedEntities();
                        switch (fields[2]) {
                            case "cd-bomb-picked-up" -> assertTrue(entities.stream()
                                    .noneMatch(entity -> entity.type() == EntityRomConstants.ENTITY_DROPPABLE_BOMBS));
                            case "d1-return", "d1-wizrobes-cleared" -> {
                                boolean arrived = fields[2].equals("d1-return");
                                if (arrived) {
                                    assertEquals(0x39, RoomNavigationFixture.objectAt(session, 0x40));
                                    assertEquals(0x3A, RoomNavigationFixture.objectAt(session, 0x50));
                                }
                                assertEquals(
                                        arrived ? 4 : 0,
                                        entities.stream()
                                                .filter(entity -> entity.type() == EntityRomConstants.ENTITY_WIZROBE)
                                                .count());
                            }
                            case "bd-bomb-refill" -> assertTrue(
                                    entities.stream().noneMatch(entity -> entity.type() == 0x86));
                            case "ca-arrived" -> {
                                assertEquals(10, player.vitals().health());
                                assertEquals(0x3B, RoomNavigationFixture.objectAt(session, 0x59));
                                assertEquals(
                                        4,
                                        entities.stream()
                                                .filter(entity -> entity.type() == EntityRomConstants.ENTITY_HIDING_ZOL)
                                                .count());
                            }
                            case "ca-cleared" -> assertTrue(entities.stream()
                                    .noneMatch(entity -> entity.type() == EntityRomConstants.ENTITY_HIDING_ZOL));
                            case "cb-arrived" -> assertTrue(entities.stream()
                                    .anyMatch(entity -> entity.type() == EntityRomConstants.ENTITY_WIZROBE));
                            default -> {}
                        }
                    }
                    case "cb-bomb-placed", "cb-wizrobe-cleared" -> {
                        assertEquals(0xCB, session.rooms().currentRoomId());
                        assertEquals(9, player.ammunition().bombCount());
                        boolean placed = fields[2].equals("cb-bomb-placed");
                        var entities =
                                session.rooms().requireActiveRoom().entities().loadedEntities();
                        assertEquals(
                                placed,
                                entities.stream()
                                        .anyMatch(entity -> entity.type() == EntityRomConstants.ENTITY_WIZROBE));
                        if (placed) {
                            assertTrue(entities.stream()
                                    .anyMatch(entity -> entity.type() == EntityRomConstants.ENTITY_BOMB
                                            && entity.x() == 70
                                            && entity.y() == 60));
                        }
                    }
                    case "c4-arrived", "c4-nightmare-door-open" -> {
                        assertEquals(0xC4, session.rooms().currentRoomId());
                        boolean opened = fields[2].equals("c4-nightmare-door-open");
                        assertEquals(opened ? 0x43 : 0xA4, RoomNavigationFixture.objectAt(session, 0x04));
                        assertEquals(opened ? 0x44 : 0xA5, RoomNavigationFixture.objectAt(session, 0x05));
                    }
                    case "facade-arena",
                            "facade-hit-1",
                            "facade-hit-2",
                            "facade-hit-3",
                            "facade-hit-4",
                            "facade-hit-5" -> {
                        int hits =
                                switch (fields[2]) {
                                    case "facade-hit-1" -> 1;
                                    case "facade-hit-2" -> 2;
                                    case "facade-hit-3" -> 3;
                                    case "facade-hit-4" -> 4;
                                    case "facade-hit-5" -> 5;
                                    default -> 0;
                                };
                        assertEquals(0xBC, session.rooms().currentRoomId());
                        assertEquals(1, session.dungeon().view().currentItemFlag(DungeonItemState.NIGHTMARE_KEY_INDEX));
                        assertEquals(2, player.vitals().health());
                        assertEquals(9 - hits, player.ammunition().bombCount());
                        var facade = session.rooms().requireActiveRoom().entities().loadedEntities().stream()
                                .filter(entity -> entity.type() == EntityRomConstants.ENTITY_FACADE
                                        && entity.sourceLoadOrder() >= 0)
                                .findFirst()
                                .orElseThrow();
                        assertEquals(hits == 5 ? EntityStatus.DYING : EntityStatus.ACTIVE, facade.status());
                        assertEquals(
                                Math.max(0, 18 - 4 * hits),
                                RoomSessionInspection.loadedRoom(session)
                                        .entities()
                                        .enemies()
                                        .enemyHealth(facade.slot()));
                    }
                    case "facade-heart-drop" -> {
                        assertEquals(0xBC, session.rooms().currentRoomId());
                        assertEquals(8, player.vitals().maxHearts());
                        assertTrue(session.rooms().requireActiveRoom().entities().loadedEntities().stream()
                                .anyMatch(entity -> entity.type() == EntityRomConstants.ENTITY_HEART_CONTAINER
                                        && entity.x() == 80
                                        && entity.y() == 72));
                    }
                    case "facade-heart-collected" -> {
                        assertEquals(0xBC, session.rooms().currentRoomId());
                        assertEquals(9, player.vitals().maxHearts());
                        assertEquals(0xA0, RoomDebugFixture.of(session).indoorRoomStatusForTest(5, 0xBC) & 0xA0);
                    }
                    case "coral-triangle" -> {
                        assertEquals(0xB5, session.rooms().currentRoomId());
                        var room = RoomDebugFixture.of(session);
                        assertEquals(0x90, room.indoorRoomStatusForTest(5, 0xB5) & 0x90);
                        assertTrue(room.hasDungeonInstrumentForTest(5));
                        assertEquals(0x105, diagnostics.dialogController().romDialogId());
                    }
                    case "smasher" -> assertEquals(0xC5, session.rooms().currentRoomId());
                    case "back-d0", "d0-statues" -> assertEquals(
                            0xD0, session.rooms().currentRoomId());
                    case "d0-east-open" -> assertEquals(0x0B, RoomNavigationFixture.objectAt(session, 0x49));
                    case "water-return-step", "back-cd", "water-ledge" -> assertEquals(
                            0xCD, session.rooms().currentRoomId());
                    case "back-c6", "water-corridor" -> assertEquals(
                            0xC6, session.rooms().currentRoomId());
                    case "small-key-room" -> assertEquals(0xBE, session.rooms().currentRoomId());
                    case "small-key" -> {
                        assertEquals(0xBE, session.rooms().currentRoomId());
                        assertEquals(
                                1 + carriedB4Keys,
                                session.dungeon().view().currentItemFlag(DungeonItemState.SMALL_KEYS_INDEX));
                    }
                    case "d1-cleared" -> assertEquals(0x43, RoomNavigationFixture.objectAt(session, 0x07));
                    case "back-d1", "d1-first-bomb", "east-key-route" -> assertEquals(
                            0xD1, session.rooms().currentRoomId());
                    case "flying-tiles" -> assertEquals(0xD6, session.rooms().currentRoomId());
                    case "return-d3" -> assertEquals(0xD3, session.rooms().currentRoomId());
                    case "c9-gap", "east-corridor" -> assertEquals(
                            0xC9, session.rooms().currentRoomId());
                    case "c9-south-open" -> assertEquals(0x8C, RoomNavigationFixture.objectAt(session, 0x77));
                    case "c8-east-open" -> assertEquals(0x0B, RoomNavigationFixture.objectAt(session, 0x19));
                    case "backtrack-c8" -> assertEquals(0xC8, session.rooms().currentRoomId());
                    case "backtrack-c1" -> assertEquals(0xC1, session.rooms().currentRoomId());
                    case "backtrack-b9", "north-hall" -> assertEquals(
                            0xB9, session.rooms().currentRoomId());
                    case "north-passage" -> assertEquals(0xBA, session.rooms().currentRoomId());
                    case "northwest-approach" -> assertEquals(
                            0xBB, session.rooms().currentRoomId());
                    case "northwest-boundary" -> {
                        assertEquals(0xBB, session.rooms().currentRoomId());
                        assertEquals(100, diagnostics.link().position().romEntityX());
                        assertEquals(120, diagnostics.link().position().romEntityY());
                    }
                    default -> throw new IllegalArgumentException("Unknown route checkpoint: " + fields[2]);
                }
            }
            assertEquals(2, player.equipmentLevels().powerBraceletLevel());
            assertTrue(player.vitals().health() > 0);
        }
    }

    @Test
    void stagedPotThrowAwardsTheKeyAndStagedDoorUsesIt() {
        try (var game = new GameSession(new RomRandomByteSource(0xA2))) {
            stageEntrance(game);
            var diagnostics = game.diagnostics();
            var session = diagnostics.roomSession();
            diagnostics.playerState().equipmentLevels().setPowerBraceletLevel(2);
            diagnostics.playerState().inventory().setItemA(InventoryItem.POWER_BRACELET.romValue());
            session.transitions().loadWarpDestination(new Warp(1, 5, 0xB6, 56, 74, -1));
            diagnostics.link().position().setRoomEntryRomPosition(56, 74);
            diagnostics.link().animation().setDirection(Direction.DOWN.javaIndex());
            press(game, "none", 65);
            assertEquals(0xA0, RoomNavigationFixture.objectAt(session, 0x23));
            press(game, "a", 3);
            press(game, "up+a", 24);
            assertTrue(session.rooms().requireActiveRoom().entities().loadedEntities().stream()
                    .anyMatch(entity -> entity.type() == EntityRomConstants.ENTITY_LIFTABLE_ROCK
                            && entity.status() == EntityStatus.LIFTED));
            assertEquals(0xA0, RoomNavigationFixture.objectAt(session, 0x23));
            assertEquals(0, session.dungeon().view().currentItemFlag(DungeonItemState.NIGHTMARE_KEY_INDEX));
            press(game, "up", 1);
            press(game, "a", 30);
            press(game, "none", 150);
            assertEquals(0xA1, RoomNavigationFixture.objectAt(session, 0x23));
            assertEquals(1, session.dungeon().view().currentItemFlag(DungeonItemState.NIGHTMARE_KEY_INDEX));

            openStagedNightmareDoor(game);
        }
    }

    private static void openStagedNightmareDoor(GameSession game) {
        var diagnostics = game.diagnostics();
        var session = diagnostics.roomSession();
        for (int page = 0; page < 12 && diagnostics.dialogController().isActive(); page++) {
            press(game, "a", 1);
            press(game, "none", 60);
        }
        assertFalse(diagnostics.dialogController().isActive());

        // Stage the C4 approach using the B6 award from this session.
        session.transitions().loadWarpDestination(new Warp(1, 5, 0xC4, 80, 112, -1));
        diagnostics.link().position().setRoomEntryRomPosition(80, 112);
        press(game, "none", 65);
        assertEquals(0xA4, RoomNavigationFixture.objectAt(session, 0x04));
        press(game, "up", 90);
        press(game, "none", 90);
        assertEquals(0xC4, session.rooms().currentRoomId());
        assertEquals(
                0x43,
                RoomNavigationFixture.objectAt(session, 0x04),
                () -> "Link at " + diagnostics.link().position().romEntityX() + ","
                        + diagnostics.link().position().romEntityY() + " with key flag "
                        + session.dungeon().view().currentItemFlag(DungeonItemState.NIGHTMARE_KEY_INDEX));
        assertEquals(0x44, RoomNavigationFixture.objectAt(session, 0x05));
        assertEquals(1, session.dungeon().view().currentItemFlag(DungeonItemState.NIGHTMARE_KEY_INDEX));
        press(game, "up", 64);
        press(game, "none", 65);
        assertEquals(0xBC, session.rooms().currentRoomId());
        var facade = session.rooms().requireActiveRoom().entities().loadedEntities().stream()
                .filter(entity -> entity.type() == EntityRomConstants.ENTITY_FACADE)
                .findFirst()
                .orElseThrow();
        assertEquals(
                18,
                RoomSessionInspection.loadedRoom(session).entities().enemies().enemyHealth(facade.slot()));
    }

    private static void press(GameSession game, String chord, int frames) {
        game.headlessButton(chord, true);
        for (int frame = 0; frame < frames; frame++) game.headlessFrame();
        game.headlessButton(chord, false);
    }

    private static List<RoomEntity> horsePieces(RoomSession session) {
        assertEquals(0xBA, session.rooms().currentRoomId());
        return session.rooms().requireActiveRoom().entities().loadedEntities().stream()
                .filter(entity -> entity.type() == EntityRomConstants.ENTITY_HORSE_PIECE)
                .sorted(Comparator.comparingInt(RoomEntity::sourceLoadOrder))
                .toList();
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
