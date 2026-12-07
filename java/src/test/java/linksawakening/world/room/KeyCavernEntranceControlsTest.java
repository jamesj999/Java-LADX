package linksawakening.world.room;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import linksawakening.app.GameSession;
import linksawakening.state.Direction;
import linksawakening.state.InventoryItem;
import linksawakening.testing.RequiresRom;
import linksawakening.testing.RouteReplay;
import linksawakening.world.entity.RomRandomByteSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Controlled D3 entrance setup followed by the shared Key Cavern buttons. */
@RequiresRom
@RouteReplay
final class KeyCavernEntranceControlsTest {
    private static final Pattern ROUTE_FIELDS = Pattern.compile("\\s+");

    @ParameterizedTest
    @ValueSource(strings = {"boots-approach", "nightmare-key-approach", "nightmare-key"})
    void normalButtonsReachTheUpperFloorFromTheStagedEntrance(String approach) throws Exception {
        var random = new RomRandomByteSource(0xA2);
        try (var game = new GameSession(random)) {
            stage(game, random, 0x52, 72, 108, Direction.UP);
            var diagnostics = game.diagnostics();
            var player = diagnostics.playerState();
            var session = diagnostics.roomSession();
            List<String> checkpoints = new ArrayList<>();
            replay(game, session, "entrance.tsv", checkpoints);
            replay(game, session, "room-54-java.tsv", checkpoints);
            replay(game, session, "upper-floor.tsv", checkpoints);
            assertEquals(1, player.ammunition().bombCount());
            assertEquals(
                    List.of(
                            "pot-held",
                            "shutter-open",
                            "entrance-crossed",
                            "chest-revealed",
                            "first-key",
                            "four-zols",
                            "zol-shutter-open",
                            "north-room",
                            "stairs-room",
                            "basement-warp",
                            "key-door-crossed",
                            "stalfos-defeated",
                            "second-key-dropped",
                            "second-key",
                            "returned-to-basement",
                            "second-door-crossed",
                            "upper-stairs",
                            "upper-junction",
                            "first-bomb"),
                    checkpoints);
            assertTrue(player.inventory().owns(InventoryItem.BOMBS.romValue()));
            checkpoints.clear();
            replay(game, session, approach + "-java.tsv", checkpoints);
            if (approach.equals("boots-approach")) {
                assertEquals(List.of("boots-approach"), checkpoints);
                assertEquals(132, diagnostics.link().position().romEntityX());
                assertEquals(106, diagnostics.link().position().romEntityY());
            } else if (approach.equals("nightmare-key")) {
                assertEquals(
                        List.of("bomb-refill", "dodongo-room", "dodongo-clear", "boots-collected", "nightmare-key"),
                        checkpoints);
                assertTrue(player.inventory().owns(InventoryItem.PEGASUS_BOOTS.romValue()));
                checkpoints.clear();
                replay(game, session, "small-keys-java.tsv", checkpoints);
                assertEquals(List.of("zol-key", "pairodd-key"), checkpoints);
                checkpoints.clear();
                replay(game, session, "boss-passage-java.tsv", checkpoints);
                assertEquals(
                        List.of(
                                "tractor-key",
                                "timer-bombite-clear",
                                "north-edge-heart",
                                "bombite-key",
                                "bombite-fairy",
                                "timer-bombite-return",
                                "junction-heart",
                                "raised-passage",
                                "side-stairs",
                                "thwomp-platform",
                                "pairodd-shutter",
                                "pairodd-refill",
                                "pairodd-clear",
                                "pairodd-heart",
                                "keese-room",
                                "boss-door"),
                        checkpoints);
                checkpoints.clear();
                replay(game, session, "bell-java.tsv", checkpoints);
                assertEquals(List.of("slime-eye-split", "slime-eye-heart", "sea-lilys-bell"), checkpoints);
            } else {
                assertEquals(List.of("wall-open", "pit-bank", "pit-fall"), checkpoints);
                assertEquals(0, player.ammunition().bombCount());
                assertTrue(diagnostics.link().airborne().isFallingIntoPit());
            }
            assertTrue(player.vitals().health() > 0);
        }
    }

    @Test
    void westDoorwayRoomStageObtainsBootsFromTheChest() throws Exception {
        var random = new RomRandomByteSource(0xA2);
        try (var game = new GameSession(random)) {
            stage(game, random, 0x46, 24, 48, Direction.RIGHT);
            var session = game.diagnostics().roomSession();
            var inventory = game.diagnostics().playerState().inventory();
            assertEquals(0xA0, RoomNavigationFixture.objectAt(session, 0x24));
            assertFalse(inventory.owns(InventoryItem.PEGASUS_BOOTS.romValue()));
            List<String> checkpoints = new ArrayList<>();
            replay(game, session, "boots-west-staged.tsv", checkpoints);
            assertEquals(List.of("blocks-moved", "boots-collected"), checkpoints);
            assertTrue(inventory.owns(InventoryItem.PEGASUS_BOOTS.romValue()));
        }
    }

    private static void stage(
            GameSession game, RomRandomByteSource random, int room, int x, int y, Direction direction) {
        game.initializeHeadlessNewGame();
        game.openingState().wakeUp(null);
        game.openingState().shield(null);
        var diagnostics = game.diagnostics();
        var player = diagnostics.playerState();
        player.equipmentLevels().setSwordLevel(1);
        player.equipmentLevels().setPowerBraceletLevel(1);
        player.inventory().setItemA(InventoryItem.SWORD.romValue());
        player.inventory().setItemB(InventoryItem.POWER_BRACELET.romValue());
        player.equipmentLevels().setShieldLevel(1);
        // Leave the first backpack slot free for the bomb under the pot in $4A.
        player.inventory().setSubscreenItems(new int[] {
            0,
            InventoryItem.SHIELD.romValue(),
            InventoryItem.ROCS_FEATHER.romValue(),
            InventoryItem.MAGIC_POWDER.romValue(),
            0,
            0,
            0,
            0,
            0,
            0
        });
        player.ammunition().setMagicPowderCount(19);

        var session = diagnostics.roomSession();
        session.rooms().loadIndoor(0x02, room);
        // Reproduce the original controlled Java encounter seed along with its entry pose.
        random.reset();
        diagnostics.link().position().setRoomEntryRomPosition(x, y);
        diagnostics.link().animation().setDirection(direction.javaIndex());
    }

    // Route fields are variable-width ASCII whitespace with no empty tokens.
    @SuppressWarnings("StringSplitter")
    private static void replay(GameSession game, RoomSession session, String filename, List<String> checkpoints)
            throws Exception {
        for (String row : Files.readAllLines(Path.of("../tools/key-cavern", filename))) {
            if (row.isBlank() || row.startsWith("#")) continue;
            String[] fields = ROUTE_FIELDS.split(row);
            String buttons = fields[0];
            int frames = Integer.parseInt(fields[1]);
            if (!buttons.equals("none")) game.headlessButton(buttons, true);
            for (int frame = 0; frame < frames; frame++) game.headlessFrame();
            if (!buttons.equals("none")) game.headlessButton(buttons, false);
            if (fields.length == 3) {
                verifyCheckpoint(session, fields[2]);
                if (fields[2].equals("bomb-refill")) {
                    assertEquals(
                            11, game.diagnostics().playerState().ammunition().bombCount());
                }
                if (fields[2].equals("north-edge-heart")) {
                    assertEquals(12, game.diagnostics().playerState().vitals().health());
                }
                if (fields[2].equals("bombite-fairy") || fields[2].equals("pairodd-refill")) {
                    assertEquals(24, game.diagnostics().playerState().vitals().health());
                }
                if (fields[2].equals("pairodd-heart")) {
                    assertEquals(20, game.diagnostics().playerState().vitals().health());
                }
                if (fields[2].equals("slime-eye-heart") || fields[2].equals("sea-lilys-bell")) {
                    assertEquals(4, game.diagnostics().playerState().vitals().maxHearts());
                }
                if (fields[2].equals("sea-lilys-bell")) {
                    assertEquals(32, game.diagnostics().playerState().vitals().health());
                }
                checkpoints.add(fields[2]);
            }
        }
    }

    private static void verifyCheckpoint(RoomSession session, String checkpoint) {
        var rooms = session.rooms();
        var room = rooms.requireActiveRoom();
        int keys = session.dungeon().currentDungeonItemFlagsSnapshot()[DungeonItemState.SMALL_KEYS_INDEX];
        switch (checkpoint) {
            case "pot-held" -> {
                assertEquals(0x52, room.roomId());
                assertEquals(1, rooms.liftedEntityState().carryState());
                assertEquals(0x05, rooms.liftedEntityState().type());
            }
            case "shutter-open" -> {
                assertEquals(0x52, room.roomId());
                assertEquals(0, rooms.liftedEntityState().carryState());
                assertEquals(0, room.shutterDoorMask() & 1);
            }
            case "entrance-crossed" -> assertEquals(0x51, room.roomId());
            case "chest-revealed" -> {
                assertEquals(0x51, room.roomId());
                assertEquals(0xA0, RoomNavigationFixture.objectAt(session, 0x28));
                assertEquals(0, keys);
            }
            case "first-key" -> {
                assertEquals(0x51, room.roomId());
                assertEquals(0xA1, RoomNavigationFixture.objectAt(session, 0x28));
                assertEquals(1, keys);
            }
            case "four-zols" -> {
                assertEquals(0x4F, room.roomId());
                assertEquals(
                        4,
                        room.entities().loadedEntities().stream()
                                .filter(entity -> entity.type() == 0x9B)
                                .count());
                assertEquals(1, keys);
            }
            case "zol-shutter-open" -> {
                assertEquals(0x4F, room.roomId());
                assertEquals(0, room.shutterDoorMask() & 1);
                assertEquals(1, keys);
            }
            case "north-room" -> assertEquals(0x4E, room.roomId());
            case "stairs-room" -> assertEquals(0x4C, room.roomId());
            case "basement-warp" -> {
                assertEquals(0x56, room.roomId());
                assertEquals(1, keys);
            }
            case "key-door-crossed" -> {
                assertEquals(0x54, room.roomId());
                assertEquals(0, keys);
                assertEquals(0x04, RoomDebugFixture.of(session).indoorRoomStatusForTest(0x02, 0x56) & 0x04);
                assertEquals(0x08, RoomDebugFixture.of(session).indoorRoomStatusForTest(0x02, 0x54) & 0x08);
            }
            case "stalfos-defeated" -> {
                assertEquals(0x54, room.roomId());
                assertTrue(room.entities().loadedEntities().stream().noneMatch(entity -> entity.type() == 0x1A));
            }
            case "second-key-dropped" -> {
                assertEquals(0x54, room.roomId());
                assertEquals(0, keys);
                assertTrue(room.entities().loadedEntities().stream()
                        .anyMatch(entity -> entity.type() == 0x30 && entity.x() == 40 && entity.y() == 60));
            }
            case "second-key" -> {
                assertEquals(0x54, room.roomId());
                assertEquals(1, keys);
            }
            case "returned-to-basement" -> {
                assertEquals(0x56, room.roomId());
                assertEquals(1, keys);
            }
            case "second-door-crossed" -> {
                assertEquals(0x57, room.roomId());
                assertEquals(0, keys);
                assertEquals(0x01, RoomDebugFixture.of(session).indoorRoomStatusForTest(0x02, 0x56) & 0x01);
                assertEquals(0x02, RoomDebugFixture.of(session).indoorRoomStatusForTest(0x02, 0x57) & 0x02);
            }
            case "upper-stairs" -> {
                assertEquals(0x4D, room.roomId());
                assertEquals(0, keys);
            }
            case "upper-junction", "first-bomb" -> assertEquals(0x4A, room.roomId());
            case "boots-approach" -> {
                assertEquals(0x46, room.roomId());
                assertEquals(0xA7, RoomNavigationFixture.objectAt(session, 0x67));
                assertEquals(0x4F, RoomNavigationFixture.objectAt(session, 0x66));
                assertEquals(0xA0, RoomNavigationFixture.objectAt(session, 0x24));
            }
            case "bomb-refill" -> assertEquals(0x40, room.roomId());
            case "dodongo-room", "dodongo-clear" -> {
                assertEquals(0x45, room.roomId());
                assertEquals(
                        checkpoint.equals("dodongo-room") ? 2 : 0,
                        room.entities().loadedEntities().stream()
                                .filter(e -> e.type() == 0x60)
                                .count());
            }
            case "nightmare-key" -> {
                assertEquals(0x47, room.roomId());
                assertEquals(
                        1, session.dungeon().currentDungeonItemFlagsSnapshot()[DungeonItemState.NIGHTMARE_KEY_INDEX]);
            }
            case "zol-key", "pairodd-key" -> {
                boolean zol = checkpoint.equals("zol-key");
                assertEquals(zol ? 0x4D : 0x48, room.roomId());
                assertEquals(zol ? 1 : 2, keys);
            }
            case "tractor-key", "bombite-key" -> {
                boolean tractor = checkpoint.equals("tractor-key");
                assertEquals(tractor ? 0x53 : 0x41, room.roomId());
                assertEquals(tractor ? 3 : 4, keys);
            }
            case "timer-bombite-clear", "timer-bombite-return" -> {
                assertEquals(0x43, room.roomId());
                assertEquals(0, room.shutterDoorMask());
                assertEquals(checkpoint.equals("timer-bombite-clear") ? 3 : 4, keys);
            }
            case "junction-heart" -> assertEquals(0x4A, room.roomId());
            case "north-edge-heart" -> assertEquals(0x42, room.roomId());
            case "bombite-fairy" -> assertEquals(0x41, room.roomId());
            case "raised-passage" -> {
                assertEquals(0x45, room.roomId());
                assertEquals(3, keys);
            }
            case "side-stairs", "thwomp-platform" -> {
                assertEquals(0xAA, room.roomId());
                assertEquals(0, keys);
                if (checkpoint.equals("thwomp-platform")) {
                    assertTrue(
                            room.entities().loadedEntities().stream().anyMatch(e -> e.type() == 0xD9 && e.y() == 97));
                }
            }
            case "pairodd-shutter" -> {
                assertEquals(0x5C, room.roomId());
                assertEquals(4, room.shutterDoorMask() & 4);
            }
            case "pairodd-refill", "pairodd-heart" -> assertEquals(0x5C, room.roomId());
            case "pairodd-clear" -> {
                assertEquals(0x5C, room.roomId());
                assertEquals(0, room.shutterDoorMask());
            }
            case "keese-room" -> assertEquals(0x5B, room.roomId());
            case "boss-door" -> {
                assertEquals(0x5A, room.roomId());
                assertTrue(room.entities().loadedEntities().stream().anyMatch(e -> e.type() == 0x5B));
            }
            case "slime-eye-split" -> {
                assertEquals(0x5A, room.roomId());
                assertEquals(
                        2L,
                        room.entities().loadedEntities().stream()
                                .filter(e -> e.type() == 0x5B)
                                .count());
            }
            case "slime-eye-heart" -> {
                assertEquals(0x5A, room.roomId());
                assertFalse(room.entities().loadedEntities().stream().anyMatch(e -> e.type() == 0x5B));
            }
            case "sea-lilys-bell" -> {
                assertEquals(0x59, room.roomId());
                assertEquals(0x03, session.dungeon().view().progressFlag(2));
            }
            case "wall-open" -> {
                assertEquals(0x4A, room.roomId());
                assertEquals(0x3E, RoomNavigationFixture.objectAt(session, 0x39));
            }
            case "pit-bank", "pit-fall" -> assertEquals(0x4B, room.roomId());
            case "blocks-moved" -> {
                assertEquals(0x46, room.roomId());
                assertEquals(0xA6, RoomNavigationFixture.objectAt(session, 0x45));
                assertEquals(0xA6, RoomNavigationFixture.objectAt(session, 0x26));
            }
            case "boots-collected" -> {
                assertEquals(0x46, room.roomId());
                assertEquals(0xA1, RoomNavigationFixture.objectAt(session, 0x24));
            }
            default -> throw new AssertionError(checkpoint);
        }
    }
}
