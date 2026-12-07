package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import linksawakening.app.screen.EndingScreen;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.state.InventoryItem;
import linksawakening.state.OcarinaSong;
import linksawakening.testing.RequiresRom;
import linksawakening.testing.RouteReplay;
import linksawakening.world.entity.EntityRomConstants;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.motion.FloatingItemMotion;
import linksawakening.world.entity.motion.WarpMotion;
import linksawakening.world.room.DungeonItemState;
import linksawakening.world.room.RoomConstants;
import linksawakening.world.room.RoomSessionInspection;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
@RouteReplay
final class TurtleRockVireTest {
    private enum PostRodRoute {
        NONE,
        WEST_WING,
        THUNDER_DRUM,
        WIND_FISH_EGG
    }

    @Test
    void replaysFromTheEntranceThroughTheKeyholeBlock() throws Exception {
        replay(false, false, "east-java.tsv", "smasher-java.tsv", "rod-approach-java.tsv");
    }

    @Test
    void collectsBothKeysAndOpensTheEastDoor() throws Exception {
        replay(false, false, "west-java.tsv");
    }

    @Test
    void collectsTheFloatingBombRefillWithNoBombInventoryItem() throws Exception {
        replay(true, false, "west-java.tsv");
    }

    @Test
    void spendsTheThirdKeyAndReachesTheSouthwestRoom() throws Exception {
        replay(true, true, "west-java.tsv");
    }

    @Test
    void collectsTheFourthKeyFromTheBlockPuzzleChest() throws Exception {
        replay(true, true, true, "west-java.tsv");
    }

    @Test
    void defeatsBlainoAndActivatesTheMinibossWarp() throws Exception {
        replay(true, true, false, true, "west-java.tsv");
    }

    @Test
    void collectsTheMagicRodAndReturnsThroughTheWestWing() throws Exception {
        replay(true, true, false, true, PostRodRoute.WEST_WING, "west-java.tsv");
    }

    @Test
    void earnsTheNightmareKeyAndThunderDrumWithTheMagicRod() throws Exception {
        replay(true, true, false, true, PostRodRoute.THUNDER_DRUM, "west-java.tsv");
    }

    @Test
    void reachesTheEndAfterTurtleRockAndFinalNightmare() throws Exception {
        replay(true, true, false, true, PostRodRoute.WIND_FISH_EGG, "west-java.tsv");
    }

    @Test
    void upwardArrowAtTheStatueDropsItsKey() {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            var diagnostics = game.diagnostics();
            var player = diagnostics.playerState();
            player.inventory().setItemA(InventoryItem.BOW.romValue());
            player.ammunition().setArrowCount(20);
            game.debugTeleport(new Warp(1, 7, 0x41, 72, 60, -1));

            game.headlessButton("up", true);
            game.headlessFrame();
            game.headlessButton("up", false);
            game.headlessButton("a", true);
            game.headlessFrame();
            game.headlessButton("a", false);
            for (int frame = 0; frame < 32; frame++) game.headlessFrame();

            assertEquals(19, player.ammunition().arrowCount());
            assertTrue(diagnostics.roomSession().rooms().requireActiveRoom().entities().loadedEntities().stream()
                    .anyMatch(entity -> entity.type() == EntityRomConstants.ENTITY_KEY_DROP_POINT));
        }
    }

    private static void replay(boolean bombRefill, boolean hasBombs, String... recordings) throws Exception {
        replay(bombRefill, hasBombs, false, recordings);
    }

    private static void replay(boolean bombRefill, boolean hasBombs, boolean fourthKey, String... recordings)
            throws Exception {
        replay(bombRefill, hasBombs, fourthKey, false, recordings);
    }

    private static void replay(
            boolean bombRefill, boolean hasBombs, boolean fourthKey, boolean blaino, String... recordings)
            throws Exception {
        replay(bombRefill, hasBombs, fourthKey, blaino, PostRodRoute.NONE, recordings);
    }

    private static void replay(
            boolean bombRefill,
            boolean hasBombs,
            boolean fourthKey,
            boolean blaino,
            PostRodRoute postRod,
            String... recordings)
            throws Exception {
        boolean magicRod = postRod != PostRodRoute.NONE;
        try (var game = new GameSession((pcm, rate) -> {})) {
            boolean endgame = postRod == PostRodRoute.WIND_FISH_EGG;
            clearEntranceVire(game, hasBombs, blaino, magicRod ? 2 : 0, endgame);
            var d = game.diagnostics();
            var rooms = d.roomSession().rooms();
            var route = new ArrayList<String>();
            for (String recording : recordings) {
                route.addAll(Files.readAllLines(Path.of("../tools/turtle-rock", recording)));
            }
            if (bombRefill) {
                String checkpoint = route.stream()
                        .filter(row -> row.endsWith("\troom45"))
                        .findFirst()
                        .orElseThrow();
                int end = route.indexOf(checkpoint);
                route.subList(end + 1, route.size()).clear();
                route.addAll(Files.readAllLines(Path.of("../tools/turtle-rock/bomb-refill-java.tsv")));
                if (hasBombs) {
                    route.addAll(Files.readAllLines(Path.of("../tools/turtle-rock/bomb-wall-java.tsv")));
                    route.addAll(Files.readAllLines(Path.of("../tools/turtle-rock/gibdos-java.tsv")));
                    route.addAll(Files.readAllLines(Path.of("../tools/turtle-rock/third-key-java.tsv")));
                }
            }
            if (fourthKey) {
                route.addAll(Files.readAllLines(Path.of("../tools/turtle-rock/fourth-key-java.tsv")));
            }
            if (blaino) route.addAll(Files.readAllLines(Path.of("../tools/turtle-rock/blaino-java.tsv")));
            for (String row : route) {
                if (row.startsWith("#") || row.isBlank()) continue;
                String[] fields = row.split("\t", -1);
                var buttons = fields[0].equals("none") ? new String[0] : fields[0].split("\\+");
                for (String button : buttons) game.headlessButton(button, true);
                int ticks = Integer.parseInt(fields[1]);
                for (int i = 0; i < ticks; i++) game.headlessFrame();
                for (String button : buttons) game.headlessButton(button, false);
                if (fields.length == 2) continue;
                var room = rooms.requireActiveRoom();
                switch (fields[2]) {
                    case "hinox" -> {
                        assertEquals(0x4E, room.roomId());
                        assertTrue(room.entities().loadedEntities().stream()
                                .anyMatch(e -> e.type() == EntityRomConstants.ENTITY_HINOX));
                    }
                    case "bones" -> {
                        assertEquals(0x54, room.roomId());
                        assertTrue(room.entities().loadedEntities().stream()
                                .noneMatch(e -> e.type() == EntityRomConstants.ENTITY_ROLLING_BONES
                                        || e.type() == EntityRomConstants.ENTITY_ROLLING_BONES_BAR));
                    }
                    case "westkey" -> {
                        assertEquals(0x4C, room.roomId());
                        assertEquals(1, d.headlessState().smallKeys());
                    }
                    case "westreturn" -> {
                        assertEquals(0x5D, room.roomId());
                        assertEquals(1, d.headlessState().smallKeys());
                    }
                    case "bothkeys" -> {
                        assertEquals(0x5A, room.roomId());
                        assertEquals(2, d.headlessState().smallKeys());
                        if (magicRod) replayRodDetour(game);
                    }
                    case "firstlock" -> {
                        assertEquals(0x49, room.roomId());
                        assertEquals(0x0D, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x26]);
                        assertEquals(1, d.headlessState().smallKeys());
                    }
                    case "seconddoor" -> {
                        assertEquals(0x4B, room.roomId());
                        assertEquals(0x09, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x30]);
                        assertEquals(0, d.headlessState().smallKeys());
                    }
                    case "room45" -> assertEquals(0x45, room.roomId());
                    case "westwall" -> {
                        assertEquals(0x45, room.roomId());
                        assertEquals(0x49, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x40]);
                        assertEquals(0, d.playerState().ammunition().bombCount());
                    }
                    case "refill", "refillmenu" -> {
                        assertEquals(0x45, room.roomId());
                        assertEquals(10, d.playerState().ammunition().bombCount());
                        assertEquals(hasBombs, d.playerState().inventory().owns(InventoryItem.BOMBS.romValue()));
                        assertTrue(room.entities().loadedEntities().stream()
                                .noneMatch(e -> e.type() == FloatingItemMotion.ENTITY_FLOATING_ITEM));
                        assertEquals(0x49, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x40]);
                    }
                    case "armed" -> assertEquals(
                            InventoryItem.BOMBS.romValue(),
                            d.playerState().inventory().itemA());
                    case "openedwall" -> {
                        assertEquals(0x45, room.roomId());
                        assertEquals(0x3E, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x40]);
                        assertEquals(9, d.playerState().ammunition().bombCount());
                    }
                    case "room44" -> {
                        assertEquals(0x44, room.roomId());
                        assertEquals(0x3E, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x49]);
                    }
                    case "lock44" -> {
                        assertEquals(0x44, room.roomId());
                        assertEquals(0xDE, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x61]);
                        assertEquals(0, d.headlessState().smallKeys());
                        assertTrue(d.link().position().romEntityX() < 32);
                        assertTrue(d.link().position().romEntityY() >= 90);
                    }
                    case "back45" -> {
                        assertEquals(0x45, room.roomId());
                        assertEquals(0x3E, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x40]);
                        assertEquals(0, d.headlessState().smallKeys());
                    }
                    case "westblast" -> assertEquals(
                            0x0D, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x32]);
                    case "northblast" -> assertEquals(
                            0x0D, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x34]);
                    case "zolclear" -> {
                        assertEquals(0x45, room.roomId());
                        assertEquals(0x43, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 4]);
                    }
                    case "gibdos", "ledge" -> {
                        assertEquals(0x3E, room.roomId());
                        assertEquals(
                                2,
                                room.entities().loadedEntities().stream()
                                        .filter(e -> e.type() == EntityRomConstants.ENTITY_GIBDO)
                                        .count());
                        assertEquals(0, d.headlessState().smallKeys());
                        if (fields[2].equals("ledge")) {
                            assertEquals(106, d.link().position().romEntityY());
                        }
                    }
                    case "upper3e" -> {
                        assertEquals(0x3E, room.roomId());
                        assertTrue(d.link().position().romEntityX() > 112);
                        assertTrue(d.link().position().romEntityY() < 80);
                    }
                    case "sword" -> {
                        assertEquals(
                                InventoryItem.SWORD.romValue(),
                                d.playerState().inventory().itemA());
                        assertEquals(
                                InventoryItem.ROCS_FEATHER.romValue(),
                                d.playerState().inventory().itemB());
                    }
                    case "keydrop3e", "thirdkey" -> {
                        assertEquals(0x3E, room.roomId());
                        assertTrue(room.entities().loadedEntities().stream()
                                .noneMatch(e -> e.type() == EntityRomConstants.ENTITY_GIBDO));
                        boolean collected = fields[2].equals("thirdkey");
                        assertEquals(collected ? 1 : 0, d.headlessState().smallKeys());
                        assertEquals(
                                !collected,
                                room.entities().loadedEntities().stream()
                                        .anyMatch(e -> e.type() == EntityRomConstants.ENTITY_KEY_DROP_POINT));
                    }
                    case "reentry45" -> {
                        assertEquals(0x45, room.roomId());
                        assertEquals(0x3E, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x40]);
                        assertEquals(1, d.headlessState().smallKeys());
                    }
                    case "returnblast1", "returnblast2" -> {
                        assertEquals(0x45, room.roomId());
                        assertEquals(0x0D, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x34]);
                        assertEquals(
                                fields[2].equals("returnblast1") ? 2 : 1,
                                d.playerState().ammunition().bombCount());
                    }
                    case "keyed44", "spent44" -> {
                        assertEquals(0x44, room.roomId());
                        boolean spent = fields[2].equals("spent44");
                        assertEquals(spent ? 0 : 1, d.headlessState().smallKeys());
                        assertEquals(
                                spent ? 0x0D : 0xDE, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x61]);
                    }
                    case "room43" -> {
                        assertEquals(0x43, room.roomId());
                        assertEquals(0, d.headlessState().smallKeys());
                        assertEquals(0xDE, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x54]);
                        assertTrue(d.playerState().vitals().health() > 0);
                    }
                    case "statuekey" -> {
                        assertEquals(0x41, room.roomId());
                        assertEquals(1, d.headlessState().smallKeys());
                    }
                    case "gearchest" -> {
                        assertEquals(0x40, room.roomId());
                        assertEquals(2, d.headlessState().smallKeys());
                        assertEquals(0xA1, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x36]);
                    }
                    case "spent42", "unlock43" -> {
                        boolean first = fields[2].equals("spent42");
                        assertEquals(first ? 0x42 : 0x43, room.roomId());
                        assertEquals(first ? 1 : 0, d.headlessState().smallKeys());
                        assertEquals(
                                0x0D, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + (first ? 0x18 : 0x54)]);
                    }
                    case "upper43key", "hooked43" -> {
                        assertEquals(0x43, room.roomId());
                        assertEquals(1, d.headlessState().smallKeys());
                        assertEquals(0xDE, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x54]);
                        int y = d.link().position().romEntityY();
                        assertTrue(fields[2].equals("hooked43") ? y >= 89 && y <= 96 : y < 40);
                    }
                    case "stairs64" -> assertEquals(0x64, room.roomId());
                    case "side65" -> assertEquals(0x65, room.roomId());
                    case "upper37" -> {
                        assertEquals(0x37, room.roomId());
                        replayBlainoFight(game);
                        if (magicRod) replayRodCollection(game, postRod);
                        return;
                    }
                    case "fourthchest" -> {
                        assertEquals(0x40, room.roomId());
                        assertEquals(1, d.headlessState().smallKeys());
                        assertEquals(0xA1, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x36]);
                        assertTrue(d.playerState().vitals().health() > 0);
                    }
                    case "room58" -> assertEquals(0x58, room.roomId());
                    case "switch" -> {
                        assertEquals(0xAA, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x12]);
                        assertEquals(0x0B, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x39]);
                    }
                    case "room59" -> assertEquals(0x59, room.roomId());
                    case "chest" -> {
                        assertEquals(0xA1, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x44]);
                        assertTrue(room.entities().loadedEntities().stream()
                                .anyMatch(e -> e.type() == EntityRomConstants.ENTITY_ZOL));
                    }
                    case "room5a" -> assertEquals(0x5A, room.roomId());
                    case "filled" -> assertTrue(room.entities().loadedEntities().stream()
                            .anyMatch(e -> e.type() == EntityRomConstants.ENTITY_KEY_DROP_POINT));
                    case "key" -> assertEquals(1, d.headlessState().smallKeys());
                    case "smasher" -> {
                        assertEquals(0x5B, room.roomId());
                        assertEquals(8, d.roomSession().entityState().entityHealth(0));
                    }
                    case "hp6", "hp4", "hp2", "hp0" -> assertEquals(
                            Integer.parseInt(fields[2].substring(2)),
                            d.roomSession().entityState().entityHealth(0));
                    case "clear" -> assertTrue(room.entities().loadedEntities().stream()
                            .noneMatch(e -> e.type() == EntityRomConstants.ENTITY_SMASHER));
                    case "beak" -> {
                        assertEquals(0x5F, room.roomId());
                        assertEquals(0xA1, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x28]);
                        assertEquals(
                                1,
                                d.roomSession()
                                        .dungeon()
                                        .currentDungeonItemFlagsSnapshot()[DungeonItemState.STONE_BEAK_INDEX]);
                    }
                    case "back5b" -> {
                        assertEquals(0x5B, room.roomId());
                        assertEquals(1, d.headlessState().smallKeys());
                    }
                    case "room50" -> assertEquals(0x50, room.roomId());
                    case "beforelava" -> {
                        assertEquals(0x50, room.roomId());
                        assertEquals(0xA7, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x16]);
                    }
                    case "lava" -> {
                        assertEquals(0x50, room.roomId());
                        assertEquals(0x0D, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x16]);
                        assertEquals(0x06, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x17]);
                    }
                    case "keyblock" -> {
                        assertEquals(0x49, room.roomId());
                        assertEquals(0xDE, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x26]);
                        assertEquals(1, d.headlessState().smallKeys());
                    }
                    case "spent" -> {
                        assertEquals(0x49, room.roomId());
                        assertEquals(0x0D, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x26]);
                        assertEquals(0, d.headlessState().smallKeys());
                    }
                    case "locked4a" -> {
                        assertEquals(0x4A, room.roomId());
                        assertEquals(0x33, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x39]);
                        assertEquals(0, d.headlessState().smallKeys());
                    }
                    default -> throw new AssertionError(fields[2]);
                }
            }
        }
    }

    private static void replayBlainoFight(GameSession game) throws Exception {
        var diagnostics = game.diagnostics();
        var previous = List.<String>of();
        int expectedBossHealth = 8;
        for (String row : Files.readAllLines(Path.of("../tools/turtle-rock/blaino-defeat-java.tsv"))) {
            if (row.startsWith("#") || row.isBlank()) continue;
            String[] fields = row.split("\t", -1);
            previous = playHeldRow(game, fields, previous);
            if (fields.length == 2) continue;

            var room = diagnostics.roomSession().rooms().requireActiveRoom();
            String checkpoint = fields[2];
            if (checkpoint.equals("sword")) {
                assertEquals(0x37, room.roomId());
                assertEquals(
                        InventoryItem.SWORD.romValue(),
                        diagnostics.playerState().inventory().itemA());
                assertEquals(
                        InventoryItem.ROCS_FEATHER.romValue(),
                        diagnostics.playerState().inventory().itemB());
                continue;
            }
            assertEquals(0x3F, room.roomId(), checkpoint);
            assertEquals(4, diagnostics.playerState().vitals().health(), checkpoint);
            if (checkpoint.equals("arena")) {
                assertEquals(
                        EntityRomConstants.ENTITY_BLAINO,
                        room.entities().slots().get(0).type());
                assertEquals(
                        expectedBossHealth,
                        diagnostics.roomSession().entityState().entityHealth(0));
                assertTrue(room.shutterDoorMask() != 0);
                assertFalse(diagnostics.dialogController().isActive());
                for (String button : previous) game.headlessButton(button, false);
                previous = List.of();
            } else if (checkpoint.equals("warp")) {
                assertEquals(0, expectedBossHealth);
                assertFalse(room.entities().slots().get(0).loaded());
                assertEquals(0, room.shutterDoorMask());
                assertEquals(1, diagnostics.roomSession().dungeon().dungeonProgressFlagsSnapshot()[7] & 1);
                assertTrue(room.entities().loadedEntities().stream()
                        .anyMatch(e -> e.type() == WarpMotion.ENTITY_TYPE && e.spriteVariant() >= 0));
                return;
            } else {
                assertEquals("hp" + --expectedBossHealth, checkpoint);
                assertEquals(
                        expectedBossHealth,
                        diagnostics.roomSession().entityState().entityHealth(0),
                        checkpoint);
            }
        }
        throw new AssertionError("Missing Blaino warp checkpoint");
    }

    private static void replayRodDetour(GameSession game) throws Exception {
        var diagnostics = game.diagnostics();
        var player = diagnostics.playerState();
        assertEquals(2, player.ammunition().bombCount());
        assertFalse(player.inventory().owns(InventoryItem.MAGIC_ROD.romValue()));

        var previous = List.<String>of();
        for (String row : Files.readAllLines(Path.of("../tools/turtle-rock/rod-switch-java.tsv"))) {
            if (row.startsWith("#") || row.isBlank()) continue;
            String[] fields = row.split("\t", -1);
            previous = playHeldRow(game, fields, previous);
            if (fields.length == 2) continue;
            var room = diagnostics.roomSession().rooms().requireActiveRoom();
            switch (fields[2]) {
                case "crystal52" -> {
                    assertEquals(0x52, room.roomId());
                    assertEquals(0, player.ammunition().bombCount());
                    assertTrue(room.entities().loadedEntities().stream()
                            .anyMatch(entity -> entity.type() == EntityRomConstants.ENTITY_CRYSTAL_SWITCH));
                }
                case "switch-return" -> {
                    assertEquals(0x5A, room.roomId());
                    assertEquals(2, diagnostics.headlessState().smallKeys());
                }
                default -> throw new AssertionError(fields[2]);
            }
        }
    }

    private static void replayRodCollection(GameSession game, PostRodRoute postRod) throws Exception {
        var diagnostics = game.diagnostics();
        var inventory = diagnostics.playerState().inventory();
        var previous = List.<String>of();
        for (String row : Files.readAllLines(Path.of("../tools/turtle-rock/rod-collection-java.tsv"))) {
            if (row.startsWith("#") || row.isBlank()) continue;
            String[] fields = row.split("\t", -1);
            previous = playHeldRow(game, fields, previous);
            if (fields.length == 2) continue;
            var room = diagnostics.roomSession().rooms().requireActiveRoom();
            assertEquals(0x37, room.roomId());
            switch (fields[2]) {
                case "rod-shutter" -> {
                    assertEquals(0xA0, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x13]);
                    assertEquals(0, room.shutterDoorMask());
                    assertFalse(inventory.owns(InventoryItem.MAGIC_ROD.romValue()));
                }
                case "rod-barrier" -> assertEquals(
                        59, diagnostics.link().position().romEntityY());
                case "magic-rod" -> {
                    assertEquals(0xA1, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x13]);
                    var dungeon = diagnostics.roomSession().dungeon();
                    assertEquals(0x10, dungeon.indoorBRoomStatusSnapshot()[0x37] & 0x10);
                    assertEquals(1, dungeon.dungeonProgressFlagsSnapshot()[7] & 1);
                    assertTrue(inventory.owns(InventoryItem.MAGIC_ROD.romValue()));
                    assertTrue(diagnostics.playerState().vitals().health() > 0);
                    if (postRod == PostRodRoute.WEST_WING) {
                        replayRodReturn(game, previous);
                    } else {
                        previous = replayRodTorchRoom(game, previous);
                        previous = replayNightmareKey(game, previous);
                        previous = replayThunderDrum(game, previous);
                        previous = replayInstrumentExit(game, previous, postRod == PostRodRoute.WIND_FISH_EGG);
                        if (postRod == PostRodRoute.WIND_FISH_EGG) replayEggEntry(game, previous);
                    }
                    return;
                }
                default -> throw new AssertionError(fields[2]);
            }
        }
        throw new AssertionError("Missing Magic Rod award checkpoint");
    }

    private static List<String> replayRodTorchRoom(GameSession game, List<String> held) throws Exception {
        var diagnostics = game.diagnostics();
        var player = diagnostics.playerState();
        for (String row : Files.readAllLines(Path.of("../tools/turtle-rock/rod-torch-room-java.tsv"))) {
            if (row.startsWith("#") || row.isBlank()) continue;
            String[] fields = row.split("\t", -1);
            held = playHeldRow(game, fields, held);
            if (fields.length == 2) continue;
            var room = diagnostics.roomSession().rooms().requireActiveRoom();
            assertTrue(player.vitals().health() > 0, fields[2]);
            switch (fields[2]) {
                case "rod-warp" -> {
                    assertEquals(0x5D, room.roomId());
                    assertEquals(
                            InventoryItem.MAGIC_ROD.romValue(),
                            player.inventory().itemA());
                }
                case "vire-hit", "vire-cooldown-ended" -> {
                    assertEquals(0x57, room.roomId());
                    var vire = room.entities().slots().get(1);
                    assertEquals(EntityRomConstants.ENTITY_VIRE, vire.type());
                    assertEquals(EntityStatus.BURNING, vire.status());
                    var enemies = RoomSessionInspection.enemies(diagnostics.roomSession());
                    assertEquals(3, enemies.enemyHealth(vire.slot()));
                    int cooldown = enemies.enemyIgnoreHitsCountdown(vire.slot());
                    if (fields[2].equals("vire-hit")) assertTrue(cooldown > 0 && cooldown <= 10);
                    else assertEquals(0, cooldown);
                }
                case "vire-cleared" -> {
                    assertEquals(0x57, room.roomId());
                    assertEquals(0, room.shutterDoorMask());
                    assertTrue(room.entities().loadedEntities().stream()
                            .noneMatch(entity -> entity.type() == EntityRomConstants.ENTITY_VIRE));
                }
                case "hinox-cleared" -> {
                    assertEquals(0x4E, room.roomId());
                    assertEquals(0, room.shutterDoorMask());
                }
                case "torch-room" -> {
                    assertEquals(0x46, room.roomId());
                    assertEquals(0, diagnostics.headlessState().smallKeys());
                    return held;
                }
                default -> throw new AssertionError(fields[2]);
            }
        }
        throw new AssertionError("Missing torch room checkpoint");
    }

    private static List<String> replayNightmareKey(GameSession game, List<String> held) throws Exception {
        var diagnostics = game.diagnostics();
        for (String row : Files.readAllLines(Path.of("../tools/turtle-rock/nightmare-key-java.tsv"))) {
            if (row.startsWith("#") || row.isBlank()) continue;
            String[] fields = row.split("\t", -1);
            held = playHeldRow(game, fields, held);
            if (fields.length == 2) continue;
            String checkpoint = fields[2];
            var state = diagnostics.headlessState();
            var room = diagnostics.roomSession().rooms().requireActiveRoom();
            var objects = room.roomObjectsArea();
            int base = RoomConstants.ROOM_OBJECTS_BASE;
            int expectedRoom =
                    switch (checkpoint) {
                        case "rod-left-torch", "rod-both-torches", "rod-torch-key" -> 0x46;
                        case "rod-ice-approach50" -> 0x50;
                        case "rod-ice61" -> 0x61;
                        case "rod-ice60", "rod-ice-melted" -> 0x60;
                        case "rod-ice-exit39" -> 0x39;
                        case "rod-cue-entry", "rod-cue-clear" -> 0x38;
                        case "rod-room32", "rod-nightmare-chest", "rod-nightmare-key" -> 0x32;
                        default -> throw new AssertionError(checkpoint);
                    };
            assertEquals(expectedRoom, room.roomId(), checkpoint);
            assertTrue(diagnostics.playerState().vitals().health() > 0, checkpoint);
            switch (checkpoint) {
                case "rod-left-torch" -> {
                    assertEquals(0xAC, objects[base + 0x61]);
                    assertEquals(0xAB, objects[base + 0x68]);
                    assertEquals(0x0D, objects[base + 0x28]);
                }
                case "rod-both-torches" -> {
                    assertEquals(0xAC, objects[base + 0x61]);
                    assertEquals(0xAC, objects[base + 0x68]);
                    assertEquals(0xA0, objects[base + 0x28]);
                    assertEquals(0, state.smallKeys());
                }
                case "rod-torch-key" -> {
                    assertEquals(0xA1, objects[base + 0x28]);
                    assertEquals(1, state.smallKeys());
                }
                case "rod-ice-approach50", "rod-ice61", "rod-ice60", "rod-ice-exit39" -> assertEquals(
                        1, state.smallKeys());
                case "rod-ice-melted" -> {
                    for (int column = 3; column <= 6; column++) {
                        assertEquals(0x04, objects[base + 0x40 + column]);
                        assertEquals(0x8A, objects[base + 0x50 + column]);
                    }
                }
                case "rod-cue-entry" -> {
                    assertEquals(0, state.smallKeys());
                    assertTrue(room.entities().loadedEntities().stream()
                            .anyMatch(e -> e.type() == EntityRomConstants.ENTITY_CUE_BALL && e.sourceLoadOrder() >= 0));
                }
                case "rod-cue-clear" -> {
                    assertEquals(0, room.shutterDoorMask());
                    assertTrue(room.entities().loadedEntities().stream()
                            .noneMatch(e -> e.type() == EntityRomConstants.ENTITY_CUE_BALL));
                }
                case "rod-nightmare-chest" -> {
                    assertEquals(0xA0, objects[base + 0x28]);
                    assertEquals(0, state.nightmareKey());
                }
                case "rod-nightmare-key" -> {
                    assertEquals(0xA1, objects[base + 0x28]);
                    assertEquals(1, state.nightmareKey());
                    return held;
                }
                default -> {}
            }
        }
        throw new AssertionError("Missing Nightmare Key checkpoint");
    }

    private static List<String> replayThunderDrum(GameSession game, List<String> held) throws Exception {
        var diagnostics = game.diagnostics();
        var dungeon = diagnostics.roomSession().dungeon();
        for (String row : Files.readAllLines(Path.of("../tools/turtle-rock/thunder-drum-java.tsv"))) {
            if (row.startsWith("#") || row.isBlank()) continue;
            String[] fields = row.split("\t", -1);
            held = playHeldRow(game, fields, held);
            if (fields.length == 2) continue;
            String checkpoint = fields[2];
            var room = diagnostics.roomSession().rooms().requireActiveRoom();
            var state = diagnostics.headlessState();
            int expectedRoom =
                    switch (checkpoint) {
                        case "rod-ice-return50" -> 0x50;
                        case "rod-boss-ice-approach" -> 0x51;
                        case "rod-boss-ice63", "rod-boss-ice63-shelf" -> 0x63;
                        case "rod-boss-ice62", "rod-boss-ice62-steps" -> 0x62;
                        case "rod-nightmare-door" -> 0x3B;
                        case "rod-hot-head-entry",
                                "hot-head-shell-hit",
                                "hot-head-core8",
                                "hot-head-core4",
                                "hot-head-defeated",
                                "hot-head-heart-drop",
                                "hot-head-heart" -> 0x34;
                        case "thunder-drum-room", "thunder-drum" -> 0x30;
                        default -> throw new AssertionError(checkpoint);
                    };
            assertEquals(expectedRoom, room.roomId(), checkpoint);
            assertEquals(7, room.mapId(), checkpoint);
            assertEquals(1, state.nightmareKey(), checkpoint);
            assertTrue(state.health() > 0, checkpoint);
            int[] objects = room.roomObjectsArea();
            int base = RoomConstants.ROOM_OBJECTS_BASE;
            int drumFlag = dungeon.view().progressFlag(7) & 2;
            var entities = room.entities().loadedEntities();
            switch (checkpoint) {
                case "rod-ice-return50" -> {
                    assertEquals(120, state.x());
                    assertEquals(112, state.y());
                }
                case "rod-boss-ice-approach" -> assertEquals(
                        InventoryItem.HOOKSHOT.romValue(),
                        diagnostics.playerState().inventory().itemA());
                case "rod-boss-ice63-shelf" -> {
                    for (int cell = 0x12; cell <= 0x16; cell++) assertEquals(0x04, objects[base + cell]);
                    assertEquals(0x04, objects[base + 0x23]);
                    assertEquals(0x04, objects[base + 0x32]);
                    assertEquals(64, state.y());
                }
                case "rod-boss-ice62-steps" -> {
                    for (int cell = 0x63; cell <= 0x67; cell++) assertEquals(0x04, objects[base + cell]);
                    assertEquals(0x8A, objects[base + 0x33]);
                    assertEquals(0x8A, objects[base + 0x44]);
                }
                case "rod-nightmare-door" -> {
                    assertEquals(0xA4, objects[base + 4]);
                    assertEquals(0xA5, objects[base + 5]);
                    assertEquals(0, dungeon.indoorBRoomStatusSnapshot()[0x3B] & 4);
                }
                case "rod-hot-head-entry",
                        "hot-head-shell-hit",
                        "hot-head-core8",
                        "hot-head-core4",
                        "hot-head-defeated" -> {
                    assertEquals(4, dungeon.indoorBRoomStatusSnapshot()[0x3B] & 4);
                    var boss = entities.stream()
                            .filter(e -> e.type() == EntityRomConstants.ENTITY_HOT_HEAD && e.sourceLoadOrder() >= 0)
                            .findFirst()
                            .orElseThrow();
                    int hp =
                            switch (checkpoint) {
                                case "rod-hot-head-entry" -> 255;
                                case "hot-head-shell-hit" -> 251;
                                case "hot-head-core8" -> 8;
                                case "hot-head-core4" -> 4;
                                default -> 0;
                            };
                    assertEquals(hp, diagnostics.roomSession().entityState().entityHealth(boss.slot()), checkpoint);
                    assertEquals(hp == 0 ? EntityStatus.DYING : EntityStatus.ACTIVE, boss.status(), checkpoint);
                }
                case "hot-head-heart-drop" -> {
                    assertTrue(entities.stream()
                            .noneMatch(
                                    e -> e.type() == EntityRomConstants.ENTITY_HOT_HEAD && e.sourceLoadOrder() >= 0));
                    assertTrue(entities.stream().anyMatch(e -> e.type() == EntityRomConstants.ENTITY_HEART_CONTAINER));
                    assertEquals(0, dungeon.indoorBRoomStatusSnapshot()[0x34] & 0x20);
                }
                case "hot-head-heart" -> {
                    assertTrue(entities.stream().noneMatch(e -> e.type() == EntityRomConstants.ENTITY_HEART_CONTAINER));
                    assertEquals(0x20, dungeon.indoorBRoomStatusSnapshot()[0x34] & 0x20);
                    assertEquals(0, room.shutterDoorMask());
                    assertEquals(0x43, objects[base + 4]);
                    assertEquals(0x44, objects[base + 5]);
                    assertEquals(112, state.health());
                }
                case "thunder-drum-room" -> {
                    assertTrue(entities.stream()
                            .anyMatch(e -> e.type() == EntitySpriteHandlerCatalog.ENTITY_INSTRUMENT_OF_THE_SIRENS));
                    assertEquals(0, drumFlag);
                }
                case "thunder-drum" -> {
                    assertEquals(2, drumFlag);
                    assertEquals(80, state.x());
                    assertEquals(58, state.y());
                    var inventory = diagnostics.playerState().inventory();
                    assertEquals(InventoryItem.MAGIC_ROD.romValue(), inventory.itemA());
                    assertEquals(InventoryItem.ROCS_FEATHER.romValue(), inventory.itemB());
                    return held;
                }
                default -> {}
            }
        }
        throw new AssertionError("Missing Thunder Drum award checkpoint");
    }

    private static void stageEggPrerequisites(GameSession game) {
        var d = game.diagnostics();
        // The prior instruments and D7 collapse are already earned in this scenario.
        var session = d.roomSession();
        var dungeon = session.dungeon();
        dungeon.restoreDungeonProgressFlags(new byte[] {3, 3, 3, 3, 3, 3, 7, 0});
        var overworld = dungeon.overworldRoomStatusSnapshot();
        overworld[0x10] |= 0x20; // Turtle Rock head defeated.
        session.story()
                .restoreRoomStatuses(
                        overworld,
                        dungeon.indoorARoomStatusSnapshot(),
                        dungeon.indoorBRoomStatusSnapshot(),
                        dungeon.colorDungeonRoomStatusSnapshot());
        d.playerState().progression().setOcarinaSongFlags(7);
    }

    private static void assertRoutePrerequisites(GameSession game, boolean endgame, boolean drumEarned) {
        var d = game.diagnostics();
        var player = d.playerState();
        var dungeon = d.roomSession().dungeon();
        assertEquals(endgame, player.inventory().owns(InventoryItem.OCARINA.romValue()));
        assertEquals(endgame ? 7 : 0, player.progression().ocarinaSongFlags());
        byte[] expected = endgame ? new byte[] {3, 3, 3, 3, 3, 3, 7, 0} : new byte[8];
        if (drumEarned) expected[7] = 3;
        assertArrayEquals(expected, dungeon.dungeonProgressFlagsSnapshot());
        assertEquals(endgame ? 0x20 : 0, dungeon.overworldRoomStatusSnapshot()[0x10] & 0x20);
    }

    private static List<String> replayInstrumentExit(GameSession game, List<String> held, boolean endgame)
            throws Exception {
        var d = game.diagnostics();
        assertRoutePrerequisites(game, endgame, true);
        for (String row : Files.readAllLines(Path.of("../tools/turtle-rock/thunder-drum-exit-java.tsv"))) {
            if (row.startsWith("#") || row.isBlank()) continue;
            String[] fields = row.split("	", -1);
            held = playHeldRow(game, fields, held);
            if (fields.length == 2) continue;
            var state = d.headlessState();
            switch (fields[2]) {
                case "drum-dialog" -> {
                    assertEquals(0x30, state.room());
                    assertTrue(state.dialog());
                    assertTrue(state.text().contains("Thunder Drum!"));
                }
                case "egg-hint" -> {
                    assertEquals(0x30, state.room());
                    assertTrue(state.dialog());
                    assertTrue(state.pageWait());
                    assertTrue(state.text().contains("The Egg"));
                }
                case "egg-hint-last-page" -> {
                    assertEquals(0x30, state.room());
                    assertTrue(state.dialog());
                    assertTrue(state.text().contains("mountain calls!"));
                }
                case "turtle-rock-exit" -> {
                    assertOverworldRoom(game, 0x10);
                    assertEquals(88, state.x());
                    assertEquals(16, state.y());
                    assertEquals(112, state.health());
                    assertFalse(state.dialog());
                    assertFalse(d.roomSession().rooms().scriptedInteractionLocked());
                    assertRoutePrerequisites(game, endgame, true);
                    return held;
                }
                default -> throw new AssertionError(fields[2]);
            }
        }
        throw new AssertionError("Missing Turtle Rock exit checkpoint");
    }

    private static void assertOverworldRoom(GameSession game, int roomId) {
        var room = game.diagnostics().roomSession().rooms().requireActiveRoom();
        assertEquals(Warp.CATEGORY_OVERWORLD, room.mapCategory());
        assertEquals(roomId, room.roomId());
    }

    private static void replayEggEntry(GameSession game, List<String> held) throws Exception {
        var d = game.diagnostics();
        var player = d.playerState();
        for (String row : Files.readAllLines(Path.of("../tools/turtle-rock/wind-fish-egg-java.tsv"))) {
            if (row.startsWith("#") || row.isBlank()) continue;
            String[] fields = row.split("	", -1);
            held = playHeldRow(game, fields, held);
            if (fields.length == 2) continue;
            String checkpoint = fields[2];
            assertTrue(player.vitals().health() > 0, checkpoint);
            var room = d.roomSession().rooms().requireActiveRoom();
            var state = d.headlessState();
            switch (checkpoint) {
                case "mambo-equipped" -> {
                    assertOverworldRoom(game, 0x10);
                    assertEquals(
                            InventoryItem.OCARINA.romValue(), player.inventory().itemB());
                    assertEquals(
                            OcarinaSong.MANBO_MAMBO.selectionIndex(),
                            player.progression().selectedSongIndex());
                }
                case "mambo-playing" -> assertTrue(d.roomSession().transitions().ocarinaPlaying());
                case "manbo-pond" -> {
                    assertOverworldRoom(game, 0x45);
                    assertEquals(56, state.x());
                    assertEquals(96, state.y());
                }
                case "room46" -> assertOverworldRoom(game, 0x46);
                case "room36" -> assertOverworldRoom(game, 0x36);
                case "room35" -> assertOverworldRoom(game, 0x35);
                case "room25" -> assertOverworldRoom(game, 0x25);
                case "room26" -> assertOverworldRoom(game, 0x26);
                case "room16" -> assertOverworldRoom(game, 0x16);
                case "egg-closed" -> {
                    assertOverworldRoom(game, 0x06);
                    assertEquals(0xAA, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x35]);
                    assertEquals(0, d.roomSession().dungeon().overworldRoomStatusSnapshot()[6] & 0x10);
                    assertRoutePrerequisites(game, true, true);
                }
                case "ballad-selected" -> {
                    assertEquals(
                            InventoryItem.OCARINA.romValue(), player.inventory().itemB());
                    assertEquals(
                            OcarinaSong.BALLAD_OF_THE_WIND_FISH.selectionIndex(),
                            player.progression().selectedSongIndex());
                }
                case "ballad-playing" -> assertTrue(
                        d.roomSession().transitions().ocarinaPlaying());
                case "eight-instruments" -> assertEquals(
                        0x47, game.services().audio().gameplayMusicController().currentTrackId());
                case "egg-open" -> {
                    assertOverworldRoom(game, 0x06);
                    assertEquals(0xC1, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x25]);
                    assertEquals(0xCB, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x35]);
                    assertEquals(0x10, d.roomSession().dungeon().overworldRoomStatusSnapshot()[6] & 0x10);
                }
                case "egg-entry" -> {
                    assertEquals(Warp.CATEGORY_INDOOR, room.mapCategory());
                    assertEquals(8, room.mapId());
                    assertEquals(0x70, room.roomId());
                    assertEquals(80, state.x());
                    assertEquals(124, state.y());
                    assertEquals(0x10, d.roomSession().dungeon().overworldRoomStatusSnapshot()[6] & 0x10);
                    assertRoutePrerequisites(game, true, true);
                    replayFinalNightmare(game, held);
                    return;
                }
                default -> throw new AssertionError(checkpoint);
            }
        }
        throw new AssertionError("Missing Wind Fish's Egg entry checkpoint");
    }

    private static void replayFinalNightmare(GameSession game, List<String> held) throws Exception {
        var diagnostics = game.diagnostics();
        var session = diagnostics.roomSession();
        var player = diagnostics.playerState();
        int deathsAtEggEntry = player.progression().deathCount();
        assertEquals(0, session.dungeon().eggMazeSequenceOffset());
        assertEquals(0, session.dungeon().indoorARoomStatusSnapshot()[0xFA] & 0x20);
        assertEquals(10, player.ammunition().magicPowderCount());
        assertEquals(16, player.ammunition().arrowCount());
        for (String row : Files.readAllLines(Path.of("../tools/turtle-rock/final-nightmare-java.tsv"))) {
            if (row.startsWith("#") || row.isBlank()) continue;
            String[] fields = row.split("\t", -1);
            held = playHeldRow(game, fields, held);
            if (fields.length == 2) continue;
            String checkpoint = fields[2];
            assertTrue(player.vitals().health() > 0, checkpoint);
            var room = session.rooms().requireActiveRoom();
            switch (checkpoint) {
                case "maze-enter",
                        "maze-turn-1",
                        "maze-turn-2",
                        "maze-turn-3",
                        "maze-turn-4",
                        "maze-turn-5",
                        "maze-turn-6",
                        "maze-turn-7" -> assertEquals(0x71, room.roomId(), checkpoint);
                case "maze-turn-8" -> assertEquals(0x73, room.roomId());
                case "arena" -> {
                    assertEquals(8, room.mapId());
                    assertEquals(0x74, room.roomId());
                    assertEquals(0xF5, diagnostics.dialogController().romDialogId());
                    assertEquals(0xC0, session.dungeon().indoorBRoomStatusSnapshot()[0x74] & 0xC0);
                }
                case "agahnim" -> assertEquals(7, player.ammunition().magicPowderCount());
                case "dethl" -> {
                    assertEquals(
                            InventoryItem.MAGIC_ROD.romValue(),
                            player.inventory().itemB());
                    assertEquals(16, player.ammunition().arrowCount());
                }
                case "moldorm", "ganon", "ganon-cleared" -> {
                    assertEquals(0x74, room.roomId(), checkpoint);
                    assertEquals(
                            InventoryItem.SWORD.romValue(), player.inventory().itemA());
                }
                case "dethl-first-hit" -> {
                    assertEquals(15, player.ammunition().arrowCount());
                    assertEquals(254, session.entityState().entityHealth(0));
                }
                case "dethl-sixth-hit" -> {
                    assertEquals(10, player.ammunition().arrowCount());
                    assertEquals(249, session.entityState().entityHealth(0));
                    assertEquals(12, player.vitals().health());
                    assertEquals(deathsAtEggEntry, player.progression().deathCount());
                    replayDethlEnding(game, held, deathsAtEggEntry);
                    return;
                }
                default -> throw new AssertionError(checkpoint);
            }
        }
        throw new AssertionError("Missing Dethl checkpoint");
    }

    private static void replayDethlEnding(GameSession game, List<String> held, int deathsAtEggEntry) throws Exception {
        var diagnostics = game.diagnostics();
        var session = diagnostics.roomSession();
        var player = diagnostics.playerState();
        for (String row : Files.readAllLines(Path.of("../tools/turtle-rock/dethl-ending-java.tsv"))) {
            if (row.startsWith("#") || row.isBlank()) continue;
            String[] fields = row.split("\t", -1);
            held = playHeldRow(game, fields, held);
            if (fields.length == 2) continue;
            String checkpoint = fields[2];
            assertTrue(player.vitals().health() > 0, checkpoint);
            assertEquals(deathsAtEggEntry, player.progression().deathCount(), checkpoint);
            switch (checkpoint) {
                case "dethl-ninth-hit" -> assertDethlHits(game, 9);
                case "dethl-twelfth-hit" -> assertDethlHits(game, 12);
                case "dethl-fifteenth-hit" -> assertDethlHits(game, 15);
                case "dethl-sixteenth-hit" -> {
                    assertDethlHits(game, 16);
                    assertEquals(4, player.vitals().health());
                }
                case "defeat-dialog" -> assertEquals(
                        0xF6, diagnostics.dialogController().romDialogId());
                case "stairs-dialog" -> assertEquals(
                        0xD7, diagnostics.dialogController().romDialogId());
                case "stairs-lined-up" -> assertEquals(
                        80, diagnostics.headlessState().x());
                default -> {
                    var ending = assertInstanceOf(
                            EndingScreen.class, game.state().screens().currentScreen());
                    switch (checkpoint) {
                        case "credits-handoff" -> {
                            assertTrue(session.entities().endingReached());
                            assertEquals(0, ending.subtype());
                            assertEquals(0, ending.subscene());
                            assertEquals(80, diagnostics.headlessState().x());
                            assertEquals(18, diagnostics.headlessState().y());
                        }
                        case "ending-dialog-cf" -> assertEquals(0xCF, ending.dialogId());
                        case "ending-dialog-d0" -> assertEquals(0xD0, ending.dialogId());
                        case "ending-dialog-d2" -> assertEquals(0xD2, ending.dialogId());
                        case "credits-white" -> {
                            assertEquals(3, ending.subtype());
                            assertEquals(0, ending.subscene());
                        }
                        case "staff-roll" -> assertEquals(8, ending.subtype());
                        case "the-end" -> {
                            assertEquals(1, deathsAtEggEntry);
                            assertEquals(9, ending.subtype());
                            assertEquals(1, ending.subscene());
                            assertEquals(
                                    1921524723,
                                    Arrays.hashCode(game.services().visual().indexedDisplayBuffer()));
                            return;
                        }
                        default -> throw new AssertionError(checkpoint);
                    }
                }
            }
        }
        throw new AssertionError("Missing THE END checkpoint");
    }

    private static void assertDethlHits(GameSession game, int hits) {
        var diagnostics = game.diagnostics();
        assertEquals(16 - hits, diagnostics.playerState().ammunition().arrowCount());
        assertEquals(255 - hits, diagnostics.roomSession().entityState().entityHealth(0));
    }

    private static void replayRodReturn(GameSession game, List<String> held) throws Exception {
        var diagnostics = game.diagnostics();
        var player = diagnostics.playerState();
        for (String row : Files.readAllLines(Path.of("../tools/turtle-rock/rod-return-java.tsv"))) {
            if (row.startsWith("#") || row.isBlank()) continue;
            String[] fields = row.split("\t", -1);
            held = playHeldRow(game, fields, held);
            if (fields.length == 2) continue;
            var room = diagnostics.roomSession().rooms().requireActiveRoom();
            int expectedRoom =
                    switch (fields[2]) {
                        case "side65-return" -> 0x65;
                        case "side64-return" -> 0x64;
                        case "room43-return", "rod-equipped", "west-shutter" -> 0x43;
                        case "room41-return" -> 0x41;
                        case "room47-refill", "bomb-refill" -> 0x47;
                        case "room42-return", "south-passage" -> 0x42;
                        case "room48" -> 0x48;
                        case "room49" -> 0x49;
                        case "room50" -> 0x50;
                        case "room51-pocket" -> 0x51;
                        default -> throw new AssertionError(fields[2]);
                    };
            assertEquals(expectedRoom, room.roomId(), fields[2]);
            assertTrue(player.vitals().health() > 0, fields[2]);
            switch (fields[2]) {
                case "rod-equipped" -> assertEquals(
                        InventoryItem.MAGIC_ROD.romValue(), player.inventory().itemA());
                case "west-shutter" -> assertEquals(0, room.shutterDoorMask() & 4);
                case "bomb-refill" -> assertEquals(10, player.ammunition().bombCount());
                case "south-passage" -> assertEquals(
                        0x3D, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x74]);
                case "room51-pocket" -> {
                    assertEquals(10, diagnostics.link().position().romEntityX());
                    assertEquals(46, diagnostics.link().position().romEntityY());
                    assertEquals(0, diagnostics.headlessState().nightmareKey());
                    assertEquals(
                            InventoryItem.MAGIC_ROD.romValue(),
                            player.inventory().itemA());
                    return;
                }
                default -> {}
            }
        }
        throw new AssertionError("Missing west pocket checkpoint");
    }

    @Test
    void meltsThreeIceBlocksWithTheMagicRodButtonInStagedRoom60() {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            var diagnostics = game.diagnostics();
            diagnostics.playerState().inventory().setItemA(InventoryItem.MAGIC_ROD.romValue());
            diagnostics.playerState().inventory().setItemB(InventoryItem.ROCS_FEATHER.romValue());
            game.debugTeleport(new Warp(Warp.CATEGORY_SIDESCROLL, 7, 0x60, 134, 44, -1));
            var room = diagnostics.roomSession().rooms().requireActiveRoom();
            for (int location = 0x54; location <= 0x56; location++) {
                assertEquals(0x8A, room.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + location]);
            }
            var held = List.<String>of();
            for (String input : List.of(
                    "left+a 1",
                    "none 12",
                    "left 1",
                    "a 1",
                    "none 16",
                    "left 16",
                    "none 30",
                    "b 1",
                    "none 10",
                    "a 1",
                    "none 19")) {
                held = playHeldRow(game, input.split(" "), held);
            }
            var meltedRoom = diagnostics.roomSession().rooms().requireActiveRoom();
            assertEquals(0x60, meltedRoom.roomId());
            assertEquals(0x8A, meltedRoom.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x53]);
            for (int location = 0x54; location <= 0x56; location++) {
                assertEquals(0x04, meltedRoom.roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + location]);
            }
        }
    }

    private static List<String> playHeldRow(GameSession game, String[] fields, List<String> previous) {
        var held = fields[0].equals("none") ? List.<String>of() : List.of(fields[0].split("\\+", -1));
        for (String button : previous) {
            if (!held.contains(button)) game.headlessButton(button, false);
        }
        for (String button : held) {
            if (!previous.contains(button)) game.headlessButton(button, true);
        }
        int ticks = Integer.parseInt(fields[1]);
        for (int i = 0; i < ticks; i++) game.headlessFrame();
        return held;
    }

    private static void clearEntranceVire(
            GameSession game, boolean hasBombs, boolean blaino, int initialBombs, boolean endgame) {
        game.initializeHeadlessNewGame();
        var d = game.diagnostics();
        var player = d.playerState();
        player.inventory().setItemA(1);
        player.inventory().setItemB(10);
        player.equipmentLevels().setPowerBraceletLevel(2);
        player.inventory().setSubscreenItems(new int[] {
            3,
            8,
            hasBombs ? InventoryItem.BOMBS.romValue() : 0,
            blaino ? InventoryItem.HOOKSHOT.romValue() : 0,
            blaino ? InventoryItem.BOW.romValue() : 0,
            0,
            0,
            0,
            0,
            endgame ? InventoryItem.OCARINA.romValue() : 0
        });
        if (blaino) player.ammunition().setArrowCount(20);
        player.equipmentLevels().setSwordLevel(1);
        player.vitals().setMaxHearts(14);
        player.vitals().setHealth(112);
        assertEquals(0, player.ammunition().bombCount());
        player.ammunition().setBombCount(initialBombs);
        if (endgame) stageEggPrerequisites(game);
        game.debugTeleport(new Warp(1, 7, 0x5D, 80, 64, -1));
        assertRoutePrerequisites(game, endgame, false);
        game.headlessButton("up", true);
        var rooms = d.roomSession().rooms();
        for (int i = 0; i < 240 && rooms.requireActiveRoom().roomId() == 0x5D; i++) game.headlessFrame();
        assertEquals(0x57, rooms.requireActiveRoom().roomId());
        boolean volley = false, split = false;
        int hitPoints = 0;
        int frame = 0;
        for (; frame < 6000; frame++) {
            var family = rooms.requireActiveRoom().entities().loadedEntities().stream()
                    .filter(e -> e.type() == EntityRomConstants.ENTITY_VIRE)
                    .toList();
            if (family.isEmpty()) break;
            int shots = 0, bats = 0;
            for (var e : family) {
                int hp = d.roomSession().entityState().entityHealth(e.slot());
                if (hp == 0x4C) shots++;
                else if (e.slot() == 1 && hp <= 3 && (hp == 3 || hitPoints != 0)) hitPoints |= 1 << hp;
                else if (hp == 1) bats++;
            }
            volley |= shots == 2;
            split |= bats == 2;
            game.headlessButton("up", d.link().position().romEntityY() > 79);
            game.headlessButton("a", frame > 400 && frame % 32 < 4);
            game.headlessFrame();
        }
        assertTrue(volley);
        assertTrue(split);
        assertEquals(0b1110, hitPoints & 0b1110);
        assertTrue(frame < 6000);
        assertTrue(player.vitals().health() > 0);
        game.headlessButton("a", false);
        game.headlessButton("up", false);
        for (int i = 0; i < 360 && rooms.requireActiveRoom().roomId() == 0x57; i++) {
            int x = d.link().position().romEntityX();
            game.headlessButton("left", x > 82);
            game.headlessButton("right", x < 78);
            game.headlessButton("down", x >= 78 && x <= 82);
            game.headlessFrame();
        }
        assertEquals(0x5D, rooms.requireActiveRoom().roomId());
        game.headlessButton("down", false);
        game.headlessButton("left", false);
        game.headlessButton("right", false);
        game.headlessButton("up", true);
        for (int i = 0; i < 240 && rooms.requireActiveRoom().roomId() == 0x5D; i++) game.headlessFrame();
        assertEquals(0x57, rooms.requireActiveRoom().roomId());
        assertTrue(rooms.requireActiveRoom().entities().loadedEntities().stream()
                .noneMatch(e -> e.type() == EntityRomConstants.ENTITY_VIRE));
        game.headlessButton("up", false);
    }
}
