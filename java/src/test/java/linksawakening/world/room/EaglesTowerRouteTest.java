package linksawakening.world.room;

import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_INSTRUMENT_OF_THE_SIRENS;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_CRYSTAL_SWITCH;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_EVIL_EAGLE;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_GRIM_CREEPER;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_HINOX;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_MOVING_BLOCK_LEFT_BOTTOM;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_MOVING_BLOCK_LEFT_TOP;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_PUSHED_BLOCK;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_ROOSTER;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_TURTLE_ROCK_HEAD;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_WRECKING_BALL;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.regex.Pattern;
import linksawakening.app.GameSession;
import linksawakening.app.SessionTestAccess;
import linksawakening.app.screen.GameplayScreen;
import linksawakening.app.screen.RoomPictureScreen;
import linksawakening.rom.RomSymbols;
import linksawakening.save.SaveRamStore;
import linksawakening.state.Direction;
import linksawakening.state.EaglesTowerState;
import linksawakening.state.FollowerFlags;
import linksawakening.state.InventoryItem;
import linksawakening.state.Tunic;
import linksawakening.testing.RequiresRom;
import linksawakening.testing.RouteReplay;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.RomRandomByteSource;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@RequiresRom
@RouteReplay
final class EaglesTowerRouteTest {
    private static final Pattern FIELDS = Pattern.compile("\\s+");
    private static final Pattern CHORD = Pattern.compile("\\+");

    @Test
    void entranceThroughFourthPillarDetour() throws Exception {
        replay("detour");
    }

    @Test
    void cardChestDetourPreservesCollapseThroughOrganOfEveningCalm() throws Exception {
        replay("cards");
    }

    @Test
    void connectedRouteCollectsMirrorShield() throws Exception {
        replay("mirror-shield");
    }

    @Test
    void collapsedTowerRouteKeepsMirrorShieldThroughInstrumentExit() throws Exception {
        replay("shield-after-collapse");
    }

    @Test
    void exteriorUnlockThroughEarnedRewardsAndLadderDescent() throws Exception {
        replay("shield-after-collapse", true);
    }

    @Test
    void organCompletionEndsRoosterEscortBeforeWarpAndPersists(@TempDir Path directory) throws Exception {
        replay("shield-after-collapse", true, directory.resolve("d7.sav"));
    }

    private static boolean roomPillar(RoomEntity entity) {
        return entity.type() == 0xA7 && entity.sourceLoadOrder() >= 0;
    }

    private static void replay(String branch) throws Exception {
        replay(branch, false);
    }

    private static void replay(String branch, boolean outsideStart) throws Exception {
        replay(branch, outsideStart, null);
    }

    private static void replay(String branch, boolean outsideStart, Path followerSave) throws Exception {
        var directory = Path.of("../tools/eagles-tower");
        var inputs = new ArrayList<>(Files.readAllLines(directory.resolve("entrance-java.tsv")));
        if (branch.equals("mirror-shield")) {
            int checkpoint = 0;
            while (!inputs.get(checkpoint).endsWith(" return-upstairs")) {
                checkpoint++;
            }
            inputs.subList(checkpoint + 1, inputs.size()).clear();
        }
        boolean shieldAfterCollapse = branch.equals("shield-after-collapse");
        String pillarBranch = shieldAfterCollapse ? "cards" : branch;
        inputs.addAll(Files.readAllLines(directory.resolve(pillarBranch + "-java.tsv")));
        if (shieldAfterCollapse) {
            var recovery = Files.readAllLines(directory.resolve("post-collapse-java.tsv"));
            // Branch from the west end of $15 before the recovery route heads to $17.
            int westStairSection = recovery.indexOf("# Reach the west stair through $12 and the $06 pit landing.");
            int split = westStairSection
                    + recovery.subList(westStairSection, recovery.size()).indexOf("down 170");
            inputs.addAll(recovery.subList(0, split));
            inputs.addAll(Files.readAllLines(directory.resolve("shield-after-collapse-java.tsv")));
            inputs.addAll(Files.readAllLines(directory.resolve("shield-to-recovery-java.tsv")));
            int continued = recovery.indexOf("none 280 recovery-entrance");
            inputs.addAll(recovery.subList(continued + 1, recovery.size()));
        } else if (branch.equals("cards")) {
            inputs.addAll(Files.readAllLines(directory.resolve("post-collapse-java.tsv")));
        }
        if (shieldAfterCollapse || branch.equals("cards")) {
            inputs.addAll(Files.readAllLines(directory.resolve("rooftop-java.tsv")));
        }
        if (shieldAfterCollapse) {
            inputs.addAll(Files.readAllLines(directory.resolve("instrument-exit.tsv")));
        }
        try (var game = new GameSession(new RomRandomByteSource(0xA2))) {
            if (outsideStart) {
                playExteriorEntrance(game, followerSave != null);
            } else {
                stage(game, new Warp(1, 6, 0x0E, 80, 124, -1), false);
            }
            var diagnostics = game.diagnostics();
            var rooms = diagnostics.roomSession();
            assertEquals(0x0E, rooms.rooms().currentRoomId());
            if (followerSave != null) assertRoosterState(rooms, true);
            int organSlot = -1;
            int replayFrame = 0;
            boolean mirrorShieldCollected = false;
            for (String line : inputs) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] fields = FIELDS.split(line, -1);
                String[] buttons = fields[0].equals("none") ? new String[0] : CHORD.split(fields[0], -1);
                for (String button : buttons) game.headlessButton(button, true);
                int frames = Integer.parseInt(fields[1]);
                boolean inspectImpact =
                        branch.equals("detour") && fields.length == 3 && fields[2].equals("first-pillar");
                boolean fineDust = false;
                boolean coarseDust = false;
                boolean flyingRubble = false;
                if (branch.equals("cards") && fields.length == 3 && fields[2].equals("tower-collapse")) {
                    verifyTowerCollapse(game, frames);
                } else {
                    for (int i = 0; i < frames; i++) {
                        game.headlessFrame();
                        if (organSlot >= 0) {
                            int slot = organSlot;
                            boolean organPresent =
                                    rooms.rooms().requireActiveRoom().entities().loadedEntities().stream()
                                            .anyMatch(entity -> entity.slot() == slot
                                                    && entity.type() == ENTITY_INSTRUMENT_OF_THE_SIRENS);
                            assertRoosterState(rooms, organPresent);
                            if (!organPresent) {
                                assertEquals(Warp.CATEGORY_INDOOR, rooms.rooms().mapCategory());
                                assertEquals(0x2C, rooms.rooms().currentRoomId());
                                assertFalse(diagnostics.dialogController().isActive());
                                System.out.printf("D7 Organ completion at replay frame %d%n", replayFrame + i + 1);
                                organSlot = -1;
                            }
                        }
                        if (!inspectImpact) continue;
                        for (var entity :
                                rooms.rooms().requireActiveRoom().entities().loadedEntities()) {
                            int address = entity.spriteDefinition().address();
                            if (address == RomSymbols.SmashablePillarDustSpriteVariants.address()) {
                                int dx = entity.x() - 72;
                                int dy = entity.y() - 64;
                                assertTrue(dx >= -16 && dx <= 15 && dy >= -4 && dy <= 3);
                                int tile = entity.spriteDefinition()
                                        .variant(entity.spriteVariant())
                                        .first()
                                        .tile();
                                fineDust |= tile == 0x30;
                                coarseDust |= tile == 0x32;
                            }
                            if (address == RomSymbols.SmashablePillarDebrisSpriteVariants.address()) {
                                assertEquals(
                                        0x16,
                                        entity.spriteDefinition()
                                                .variant(entity.spriteVariant())
                                                .first()
                                                .tile());
                                flyingRubble |= entity.z() == 0x70;
                            }
                        }
                    }
                }
                if (inspectImpact) {
                    assertTrue(fineDust && coarseDust, "both pillar dust variants");
                    assertTrue(flyingRubble, "pillar rubble starts above the floor");
                }
                for (String button : buttons) game.headlessButton(button, false);
                replayFrame += frames;
                if (fields.length == 2) continue;

                int expectedRoom =
                        switch (fields[2]) {
                            case "recovery-entrance" -> 0x0E;
                            case "east-hall", "recovery-east-hall" -> 0x0F;
                            case "like-like-room", "small-key" -> 0x10;
                            case "unlocked-door", "joined-return-stair" -> 0x0C;
                            case "joined-game-over" -> 0x10;
                            case "stairs",
                                    "carry",
                                    "mirror-shield-closed",
                                    "mirror-shield-crossed",
                                    "mirror-shield-pickup",
                                    "recovery-shield-chest" -> 0x1A;
                            case "mirror-shield-fall" -> 0x0B;
                            case "west-gate", "first-pillar", "west-exit-blocked", "ball-across" -> 0x15;
                            case "pit-landing" -> 0x07;
                            case "switch-room", "crystal-hit", "recovery-switch-room", "recovery-crystal" -> 0x08;
                            case "north-passage" -> 0x04;
                            case "return-stairs-room" -> 0x03;
                            case "return-upstairs" -> 0x12;
                            case "parked-ball", "recovered-ball", "third-route-return-to-15" -> 0x15;
                            case "third-route-carry-19", "third-route-south-ball", "third-pillar" -> 0x19;
                            case "carry-second-room",
                                    "ball-over-fence",
                                    "west-second-room",
                                    "ball-on-pillar-side",
                                    "second-pillar",
                                    "third-route-lift",
                                    "third-route-block-moved",
                                    "third-route-east-ball" -> 0x14;
                            case "fourth-carry-1d",
                                    "fourth-ball-below",
                                    "fourth-recovered",
                                    "card-room-exit",
                                    "recovery-crystal-lowered" -> 0x1D;
                            case "recovery-upper-stair" -> 0x2A;
                            case "recovery-upper-passage" -> 0x2E;
                            case "recovery-grim-creeper", "recovery-grim-creeper-defeated" -> 0x28;
                            case "recovery-key-room", "recovery-key-chest", "recovery-nightmare-key" -> 0x24;
                            case "roof-key-room-exit", "roof-warp-rejoin" -> 0x28;
                            case "roof-nightmare-door" -> 0x2D;
                            case "roof-nightmare-passage", "roof-hookshot-crossed" -> 0x2B;
                            case "roof-ladder", "roof-return-ladder" -> 0xF8;
                            case "roof-eagle-intro",
                                    "roof-eagle-ready",
                                    "roof-game-over",
                                    "roof-sword-ready",
                                    "roof-first-sword-hit",
                                    "roof-eagle-half",
                                    "roof-eagle-defeated",
                                    "roof-heart" -> 0xE8;
                            case "roof-continue" -> 0x0E;
                            case "roof-return-passage" -> 0x2E;
                            case "roof-instrument-room", "roof-organ", "roof-instrument-hint" -> 0x2C;
                            case "roof-instrument-exit" -> 0x0E;
                            case "card-chest",
                                    "card-chest-return",
                                    "north-ball-approach",
                                    "card-hookshot-fired",
                                    "card-hookshot-crossed",
                                    "card-ball-lifted",
                                    "recovery-east-of-hinox" -> 0x1C;
                            case "detour-room-14", "upper-bomb-passage" -> 0x14;
                            case "pillar-corridor",
                                    "lower-bomb-passage",
                                    "card-ball-in-pillar-room",
                                    "tower-collapse",
                                    "recovery-game-over" -> 0x18;
                            case "fourth-carry-1c",
                                    "fourth-card-contact",
                                    "fourth-throw-position",
                                    "fourth-ball-north" -> 0x1C;
                            case "ball-detour" -> 0x11;
                            case "second-pit-landing" -> 0x06;
                            case "west-first-floor" -> 0x05;
                            case "west-stairs", "detour-west-stairs", "recovery-west-stairs" -> 0x17;
                            case "detour-hinox", "recovery-hinox", "recovery-hinox-key" -> 0x1B;
                            case "tiles-cleared",
                                    "detour-tile-room",
                                    "return-tiles-approach",
                                    "return-tiles-cleared" -> 0x13;
                            case "ball-room", "lift", "return", "gate-intact" -> 0x16;
                            default -> throw new IllegalArgumentException(line);
                        };
                assertEquals(expectedRoom, rooms.rooms().currentRoomId(), line);
                if (shieldAfterCollapse && fields[2].equals("mirror-shield-pickup")) {
                    mirrorShieldCollected = true;
                }
                if (mirrorShieldCollected) {
                    assertEquals(2, diagnostics.playerState().equipmentLevels().shieldLevel(), line);
                    assertEquals(0x10, rooms.dungeon().indoorBRoomStatusSnapshot()[0x1A] & 0x10, line);
                    assertEquals(4, rooms.dungeon().eaglesTower().pillars(), line);
                    assertEquals(4, rooms.dungeon().dungeonProgressFlagsSnapshot()[6] & 4, line);
                }
                var entities = rooms.rooms().requireActiveRoom().entities().loadedEntities();
                switch (fields[2]) {
                    case "roof-key-room-exit", "roof-continue", "roof-warp-rejoin" -> {
                        assertEquals(1, diagnostics.headlessState().smallKeys());
                        assertEquals(1, diagnostics.headlessState().nightmareKey());
                        if (!fields[2].equals("roof-key-room-exit")) {
                            assertTrue(diagnostics.headlessState().health() > 2);
                            assertEquals(4, rooms.dungeon().indoorBRoomStatusSnapshot()[0x2D] & 4);
                        }
                    }
                    case "roof-nightmare-door" -> {
                        assertEquals(0xA4, RoomNavigationFixture.objectAt(rooms, 0x02));
                        assertEquals(0, rooms.dungeon().indoorBRoomStatusSnapshot()[0x2D] & 4);
                    }
                    case "roof-nightmare-passage" -> assertEquals(
                            4, rooms.dungeon().indoorBRoomStatusSnapshot()[0x2D] & 4);
                    case "roof-hookshot-crossed" -> assertTrue(
                            diagnostics.headlessState().x() >= 110);
                    case "roof-ladder" -> assertEquals(
                            72, diagnostics.headlessState().x());
                    case "roof-eagle-intro" -> assertTrue(
                            diagnostics.headlessState().dialog());
                    case "roof-game-over", "joined-game-over" -> assertEquals(
                            0, diagnostics.headlessState().health());
                    case "roof-sword-ready" -> {
                        assertEquals(
                                InventoryItem.SHIELD.romValue(),
                                diagnostics.playerState().inventory().itemA());
                        assertEquals(
                                InventoryItem.SWORD.romValue(),
                                diagnostics.playerState().inventory().itemB());
                    }
                    case "roof-eagle-ready", "roof-first-sword-hit", "roof-eagle-half", "roof-eagle-defeated" -> {
                        var bird = entities.stream()
                                .filter(entity -> entity.type() == ENTITY_EVIL_EAGLE
                                        && entity.slot() > 3
                                        && entity.spriteDefinition().variantCount() == 4)
                                .findFirst()
                                .orElseThrow();
                        int expectedHealth =
                                switch (fields[2]) {
                                    case "roof-eagle-ready" -> 12;
                                    case "roof-first-sword-hit" -> 11;
                                    case "roof-eagle-half" -> 6;
                                    default -> 0;
                                };
                        assertEquals(expectedHealth, rooms.entityState().entityHealth(bird.slot()));
                        assertEquals(80, diagnostics.headlessState().y());
                        assertTrue(diagnostics.headlessState().health() > 0);
                    }
                    case "roof-heart" -> {
                        assertEquals(9, diagnostics.playerState().vitals().maxHearts());
                        var status = rooms.dungeon().indoorBRoomStatusSnapshot();
                        assertEquals(0x20, status[0xE8] & 0x20);
                        assertEquals(0x20, status[0x2E] & 0x20);
                    }
                    case "roof-return-passage" -> assertEquals(
                            0, rooms.rooms().requireActiveRoom().shutterDoorMask());
                    case "roof-instrument-room" -> {
                        assertEquals(0, rooms.dungeon().dungeonProgressFlagsSnapshot()[6] & 2);
                        if (followerSave != null) assertRoosterState(rooms, true);
                    }
                    case "roof-organ" -> {
                        assertEquals(2, rooms.dungeon().dungeonProgressFlagsSnapshot()[6] & 2);
                        assertTrue(diagnostics.dialogController().isActive());
                        assertEquals(0x106, diagnostics.dialogController().romDialogId());
                        if (followerSave != null) {
                            assertRoosterState(rooms, true);
                            organSlot = entities.stream()
                                    .filter(entity -> entity.type() == ENTITY_INSTRUMENT_OF_THE_SIRENS)
                                    .findFirst()
                                    .orElseThrow()
                                    .slot();
                        }
                    }
                    case "roof-instrument-hint" -> {
                        assertTrue(diagnostics.dialogController().isActive());
                        assertEquals(0x156, diagnostics.dialogController().romDialogId());
                        if (followerSave != null) assertRoosterState(rooms, true);
                    }
                    case "roof-instrument-exit" -> {
                        assertEquals(Warp.CATEGORY_OVERWORLD, rooms.rooms().mapCategory());
                        assertEquals(88, diagnostics.headlessState().x());
                        assertEquals(50, diagnostics.headlessState().y());
                        assertEquals(2, rooms.dungeon().dungeonProgressFlagsSnapshot()[6] & 2);
                        assertEquals(9, diagnostics.playerState().vitals().maxHearts());
                        assertTrue(diagnostics.headlessState().health() > 0);
                        if (followerSave != null) {
                            assertEquals(-1, organSlot);
                            assertRoosterState(rooms, false);
                        }
                    }
                    case "mirror-shield-fall" -> assertEquals(
                            2, RoomDebugFixture.of(rooms).entitySwitchBlocksStateForTest());
                    case "mirror-shield-closed", "mirror-shield-crossed", "mirror-shield-pickup" -> {
                        boolean pickedUp = fields[2].equals("mirror-shield-pickup");
                        assertEquals(
                                pickedUp ? 2 : 1,
                                diagnostics.playerState().equipmentLevels().shieldLevel());
                        assertEquals(pickedUp ? 0xA1 : 0xA0, RoomNavigationFixture.objectAt(rooms, 0x23));
                        assertEquals(pickedUp ? 0x10 : 0, rooms.dungeon().indoorBRoomStatusSnapshot()[0x1A] & 0x10);
                        assertEquals(2, RoomDebugFixture.of(rooms).entitySwitchBlocksStateForTest());
                        assertTrue(diagnostics.playerState().vitals().health() > 0);
                        if (fields[2].equals("mirror-shield-crossed")) {
                            assertEquals(72, diagnostics.link().position().romEntityX());
                        }
                    }
                    case "small-key" -> assertEquals(
                            1, diagnostics.headlessState().smallKeys());
                    case "unlocked-door" -> assertEquals(
                            0, diagnostics.headlessState().smallKeys());
                    case "first-pillar" -> {
                        assertEquals(1, rooms.dungeon().eaglesTower().pillars());
                        assertEquals(0x20, rooms.dungeon().indoorBRoomStatusSnapshot()[0x15] & 0x20);
                        assertTrue(entities.stream().noneMatch(EaglesTowerRouteTest::roomPillar));
                    }
                    case "lift", "carry", "return", "west-gate", "west-exit-blocked" -> assertTrue(
                            entities.stream()
                                    .anyMatch(entity -> entity.type() == ENTITY_WRECKING_BALL
                                            && entity.status() == EntityStatus.LIFTED),
                            line);
                    case "gate-intact" -> {
                        assertTrue(entities.stream()
                                .anyMatch(entity -> entity.type() == ENTITY_WRECKING_BALL
                                        && entity.status() == EntityStatus.ACTIVE));
                        assertTrue(entities.stream().anyMatch(entity -> entity.type() == ENTITY_MOVING_BLOCK_LEFT_TOP));
                        assertTrue(
                                entities.stream().anyMatch(entity -> entity.type() == ENTITY_MOVING_BLOCK_LEFT_BOTTOM));
                    }
                    case "ball-across", "parked-ball" -> {
                        assertParkedBall(rooms);
                        if (fields[2].equals("parked-ball")) {
                            assertEquals(2, RoomDebugFixture.of(rooms).entitySwitchBlocksStateForTest());
                        }
                        assertTrue(entities.stream()
                                .anyMatch(entity -> entity.type() == ENTITY_WRECKING_BALL
                                        && entity.status() == EntityStatus.ACTIVE
                                        && entity.x() == 38
                                        && entity.y() == 104));
                    }
                    case "pit-landing" -> {
                        assertParkedBall(rooms);
                        assertEquals(104, diagnostics.link().position().romEntityX());
                        assertEquals(112, diagnostics.link().position().romEntityY());
                    }
                    case "switch-room", "crystal-hit" -> {
                        assertParkedBall(rooms);
                        assertTrue(entities.stream()
                                .anyMatch(entity -> entity.type() == ENTITY_CRYSTAL_SWITCH
                                        && entity.status() == EntityStatus.ACTIVE
                                        && entity.x() == 72
                                        && entity.y() == 96));
                        assertEquals(
                                fields[2].equals("crystal-hit") ? 2 : 0,
                                RoomDebugFixture.of(rooms).entitySwitchBlocksStateForTest());
                    }
                    case "north-passage", "return-stairs-room", "return-upstairs" -> {
                        assertParkedBall(rooms);
                        assertEquals(2, RoomDebugFixture.of(rooms).entitySwitchBlocksStateForTest());
                    }
                    case "recovered-ball", "carry-second-room", "ball-detour", "ball-on-pillar-side" -> {
                        assertEquals(expectedRoom, rooms.dungeon().eaglesTower().room(), line);
                        assertEquals(1, rooms.dungeon().eaglesTower().pillars(), line);
                        assertTrue(
                                entities.stream()
                                        .anyMatch(entity -> entity.type() == ENTITY_WRECKING_BALL
                                                && entity.status() == EntityStatus.LIFTED),
                                line);
                    }
                    case "ball-over-fence",
                            "second-pit-landing",
                            "west-first-floor",
                            "west-stairs",
                            "tiles-cleared",
                            "west-second-room" -> {
                        assertEquals(
                                new EaglesTowerState(0x14, 55, 111, 1),
                                rooms.dungeon().eaglesTower(),
                                line);
                        if (fields[2].equals("second-pit-landing")) {
                            assertEquals(120, diagnostics.link().position().romEntityX());
                            assertEquals(112, diagnostics.link().position().romEntityY());
                        }
                        if (fields[2].equals("tiles-cleared")) {
                            assertEquals(0x0B, RoomNavigationFixture.objectAt(rooms, 0x49));
                        }
                    }
                    case "second-pillar" -> {
                        assertEquals(
                                new EaglesTowerState(0x14, 87, 111, 2),
                                rooms.dungeon().eaglesTower());
                        var status = rooms.dungeon().indoorBRoomStatusSnapshot();
                        assertEquals(0x20, status[0x14] & 0x20);
                        assertEquals(0x20, status[0x15] & 0x20);
                        assertTrue(entities.stream().noneMatch(EaglesTowerRouteTest::roomPillar));
                    }
                    case "third-route-lift",
                            "third-route-block-moved",
                            "third-route-return-to-15",
                            "third-route-carry-19" -> {
                        assertEquals(expectedRoom, rooms.dungeon().eaglesTower().room(), line);
                        assertEquals(2, rooms.dungeon().eaglesTower().pillars());
                        assertTrue(entities.stream()
                                .anyMatch(entity -> entity.type() == ENTITY_WRECKING_BALL
                                        && entity.status() == EntityStatus.LIFTED));
                        if (fields[2].equals("third-route-block-moved")) {
                            assertEquals(0x1D, RoomNavigationFixture.objectAt(rooms, 0x67));
                            assertEquals(0x0D, RoomNavigationFixture.objectAt(rooms, 0x66));
                            assertTrue(entities.stream()
                                    .anyMatch(entity -> entity.type() == ENTITY_PUSHED_BLOCK
                                            && entity.status() == EntityStatus.FALLING
                                            && entity.x() == 120
                                            && entity.y() == 112));
                        }
                    }
                    case "third-route-east-ball" -> {
                        assertEquals(
                                new EaglesTowerState(0x14, 154, 112, 2),
                                rooms.dungeon().eaglesTower());
                        assertEquals(0x1D, RoomNavigationFixture.objectAt(rooms, 0x67));
                        assertTrue(entities.stream().noneMatch(entity -> entity.type() == ENTITY_PUSHED_BLOCK));
                    }
                    case "third-route-south-ball" -> assertEquals(
                            new EaglesTowerState(0x19, 38, 111, 2),
                            rooms.dungeon().eaglesTower());
                    case "third-pillar" -> {
                        assertEquals(
                                new EaglesTowerState(0x19, 68, 127, 3),
                                rooms.dungeon().eaglesTower());
                        assertTrue(diagnostics.playerState().vitals().health() > 0);
                        var status = rooms.dungeon().indoorBRoomStatusSnapshot();
                        for (int room : new int[] {0x14, 0x15, 0x19}) {
                            assertEquals(0x20, status[room] & 0x20);
                        }
                        assertTrue(entities.stream()
                                .noneMatch(entity -> roomPillar(entity) && entity.x() == 72 && entity.y() == 80));
                    }
                    case "fourth-carry-1d",
                            "fourth-recovered",
                            "fourth-carry-1c",
                            "fourth-card-contact",
                            "fourth-throw-position" -> {
                        assertEquals(expectedRoom, rooms.dungeon().eaglesTower().room());
                        assertEquals(3, rooms.dungeon().eaglesTower().pillars());
                        assertTrue(diagnostics.playerState().vitals().health() > 0);
                        assertTrue(entities.stream()
                                .anyMatch(entity -> entity.type() == ENTITY_WRECKING_BALL
                                        && entity.status() == EntityStatus.LIFTED));
                    }
                    case "fourth-ball-north" -> {
                        assertEquals(
                                new EaglesTowerState(0x1C, 89, 11, 3),
                                rooms.dungeon().eaglesTower());
                        assertTrue(diagnostics.playerState().vitals().health() > 0);
                        assertTrue(entities.stream()
                                .anyMatch(entity -> entity.type() == ENTITY_WRECKING_BALL
                                        && entity.status() == EntityStatus.ACTIVE
                                        && entity.x() == 89
                                        && entity.y() == 11));
                    }
                    case "detour-hinox", "detour-west-stairs", "detour-tile-room", "return-tiles-approach" -> {
                        assertEquals(
                                new EaglesTowerState(0x1C, 89, 11, 3),
                                rooms.dungeon().eaglesTower());
                        assertTrue(diagnostics.playerState().vitals().health() > 0);
                    }
                    case "card-chest", "card-room-exit", "card-chest-return" -> {
                        assertEquals(
                                new EaglesTowerState(0x1C, 89, 11, 3),
                                rooms.dungeon().eaglesTower());
                        assertTrue(diagnostics.playerState().vitals().health() > 0);
                        assertEquals(0, rooms.dungeon().indoorBRoomStatusSnapshot()[0x1C] & 0x10);
                        if (expectedRoom == 0x1C) {
                            assertEquals(0xA0, RoomNavigationFixture.objectAt(rooms, 0x28));
                            assertTrue(entities.stream().noneMatch(entity -> entity.type() == 0x90));
                        }
                    }
                    case "return-tiles-cleared",
                            "detour-room-14",
                            "upper-bomb-passage",
                            "pillar-corridor",
                            "lower-bomb-passage" -> {
                        assertEquals(
                                new EaglesTowerState(0x1C, 89, 11, 3),
                                rooms.dungeon().eaglesTower());
                        assertTrue(diagnostics.playerState().vitals().health() > 0);
                        if (fields[2].equals("return-tiles-cleared")) {
                            assertEquals(0x0B, RoomNavigationFixture.objectAt(rooms, 0x49));
                        }
                        if (fields[2].endsWith("bomb-passage")) {
                            assertEquals(0x3D, RoomNavigationFixture.objectAt(rooms, 0x72));
                        }
                        if (expectedRoom == 0x18) {
                            assertTrue(entities.stream()
                                    .anyMatch(entity -> roomPillar(entity) && entity.x() == 88 && entity.y() == 80));
                        }
                    }
                    case "north-ball-approach", "card-hookshot-fired", "card-hookshot-crossed" -> {
                        assertEquals(
                                new EaglesTowerState(0x1C, 89, 11, 3),
                                rooms.dungeon().eaglesTower());
                        assertEquals(0xA0, RoomNavigationFixture.objectAt(rooms, 0x28));
                        if (fields[2].equals("north-ball-approach")) {
                            assertEquals(0x3D, RoomNavigationFixture.objectAt(rooms, 0x02));
                        }
                        if (fields[2].equals("card-hookshot-fired")) {
                            assertTrue(entities.stream().anyMatch(entity -> entity.type() == 3));
                        }
                        if (fields[2].equals("card-hookshot-crossed")) {
                            assertTrue(diagnostics.link().position().romEntityX() > 110);
                            assertTrue(entities.stream().noneMatch(entity -> entity.type() == 3));
                        }
                    }
                    case "card-ball-lifted", "card-ball-in-pillar-room" -> {
                        assertEquals(expectedRoom, rooms.dungeon().eaglesTower().room());
                        assertEquals(3, rooms.dungeon().eaglesTower().pillars());
                        assertTrue(entities.stream()
                                .anyMatch(entity -> entity.type() == ENTITY_WRECKING_BALL
                                        && entity.status() == EntityStatus.LIFTED));
                    }
                    case "tower-collapse",
                            "recovery-game-over",
                            "recovery-entrance",
                            "recovery-east-hall",
                            "recovery-shield-chest",
                            "recovery-switch-room",
                            "recovery-crystal",
                            "recovery-west-stairs",
                            "recovery-hinox",
                            "recovery-hinox-key" -> {
                        assertEquals(4, rooms.dungeon().eaglesTower().pillars());
                        assertEquals(4, rooms.dungeon().dungeonProgressFlagsSnapshot()[6] & 4);
                        int health = diagnostics.playerState().vitals().health();
                        if (fields[2].equals("recovery-game-over")) {
                            assertEquals(0, health);
                        } else {
                            assertTrue(health > 0);
                        }
                        switch (fields[2]) {
                            case "recovery-entrance", "recovery-shield-chest", "recovery-switch-room" -> assertEquals(
                                    0, RoomDebugFixture.of(rooms).entitySwitchBlocksStateForTest());
                            case "recovery-crystal",
                                    "recovery-west-stairs",
                                    "recovery-hinox",
                                    "recovery-hinox-key" -> assertEquals(
                                    2, RoomDebugFixture.of(rooms).entitySwitchBlocksStateForTest());
                            default -> {}
                        }
                        if (!mirrorShieldCollected && fields[2].startsWith("recovery-")) {
                            assertEquals(
                                    1,
                                    diagnostics.playerState().equipmentLevels().shieldLevel());
                        }
                        if (fields[2].equals("recovery-shield-chest")) {
                            assertEquals(
                                    mirrorShieldCollected ? 0xA1 : 0xA0, RoomNavigationFixture.objectAt(rooms, 0x23));
                        }
                        if (fields[2].equals("recovery-hinox")) {
                            assertEquals(0, diagnostics.headlessState().smallKeys());
                            assertTrue(entities.stream()
                                    .anyMatch(entity ->
                                            entity.type() == ENTITY_HINOX && entity.status() == EntityStatus.ACTIVE));
                        }
                        var status = rooms.dungeon().indoorBRoomStatusSnapshot();
                        if (fields[2].equals("recovery-hinox-key")) {
                            assertEquals(1, diagnostics.headlessState().smallKeys());
                            assertEquals(0x10, status[0x1B] & 0x10);
                            assertTrue(entities.stream().noneMatch(entity -> entity.type() == ENTITY_HINOX));
                        }
                        for (int room : new int[] {0x14, 0x15, 0x18, 0x19}) {
                            assertEquals(0x20, status[room] & 0x20);
                        }
                    }
                    case "recovery-east-of-hinox",
                            "recovery-crystal-lowered",
                            "recovery-upper-stair",
                            "recovery-upper-passage",
                            "recovery-grim-creeper",
                            "recovery-grim-creeper-defeated",
                            "recovery-key-room",
                            "recovery-key-chest",
                            "recovery-nightmare-key" -> {
                        assertTrue(diagnostics.playerState().vitals().health() > 0);
                        assertEquals(1, diagnostics.headlessState().smallKeys());
                        assertEquals(4, rooms.dungeon().eaglesTower().pillars());
                        assertEquals(0x10, rooms.dungeon().indoorBRoomStatusSnapshot()[0x1B] & 0x10);
                        if (!fields[2].equals("recovery-east-of-hinox")) {
                            assertEquals(0, RoomDebugFixture.of(rooms).entitySwitchBlocksStateForTest());
                        }
                        switch (fields[2]) {
                            case "recovery-upper-stair" -> {
                                assertEquals(0xDB, RoomNavigationFixture.objectAt(rooms, 0x16));
                                assertEquals(136, diagnostics.link().position().romEntityX());
                                assertEquals(32, diagnostics.link().position().romEntityY());
                            }
                            case "recovery-grim-creeper", "recovery-grim-creeper-defeated" -> {
                                boolean defeated = fields[2].equals("recovery-grim-creeper-defeated");
                                assertEquals(
                                        !defeated,
                                        entities.stream()
                                                .anyMatch(entity -> entity.type() == ENTITY_GRIM_CREEPER
                                                        && entity.status() == EntityStatus.ACTIVE));
                                assertEquals(
                                        defeated,
                                        rooms.rooms().requireActiveRoom().shutterDoorMask() == 0);
                                assertEquals(
                                        defeated ? 0x20 : 0, rooms.dungeon().indoorBRoomStatusSnapshot()[0x28] & 0x20);
                            }
                            case "recovery-key-room", "recovery-key-chest", "recovery-nightmare-key" -> {
                                boolean pickedUp = fields[2].equals("recovery-nightmare-key");
                                int chestObject =
                                        switch (fields[2]) {
                                            case "recovery-key-chest" -> 0xA0;
                                            case "recovery-nightmare-key" -> 0xA1;
                                            default -> 0x0D;
                                        };
                                assertEquals(chestObject, RoomNavigationFixture.objectAt(rooms, 0x28));
                                assertEquals(
                                        pickedUp ? 1 : 0,
                                        diagnostics.headlessState().nightmareKey());
                                assertEquals(
                                        pickedUp ? 0x10 : 0, rooms.dungeon().indoorBRoomStatusSnapshot()[0x24] & 0x10);
                                if (fields[2].equals("recovery-key-chest")) {
                                    assertEquals(0xA6, RoomNavigationFixture.objectAt(rooms, 0x34));
                                    assertEquals(0xA6, RoomNavigationFixture.objectAt(rooms, 0x35));
                                }
                            }
                            default -> {}
                        }
                    }
                    case "fourth-ball-below" -> assertEquals(
                            new EaglesTowerState(0x1D, 51, 92, 3),
                            rooms.dungeon().eaglesTower());
                    default -> {}
                }
                if (fields[2].equals("fourth-throw-position")) {
                    assertEquals(89, diagnostics.link().position().romEntityX());
                    assertEquals(79, diagnostics.link().position().romEntityY());
                }
                if (fields[2].equals("return-tiles-approach")) {
                    assertEquals(140, diagnostics.link().position().romEntityX());
                    assertEquals(109, diagnostics.link().position().romEntityY());
                    assertEquals(
                            InventoryItem.SHIELD.romValue(),
                            diagnostics.playerState().inventory().itemA());
                }
                if (fields[2].equals("west-exit-blocked")) {
                    assertEquals(20, diagnostics.link().position().romEntityX());
                    assertEquals(80, diagnostics.link().position().romEntityY());
                    assertEquals(0xDC, RoomNavigationFixture.objectAt(rooms, 0x51));
                }
            }
            if (followerSave != null) {
                verifySavedFollowerProgress(game, followerSave);
                hold(game, "down", 38);
                hold(game, "none", 250);
                assertRoosterState(rooms, false);
                hold(game, "up", 75);
                hold(game, "none", 250);
                assertEquals(Warp.CATEGORY_INDOOR, rooms.rooms().mapCategory());
                assertEquals(6, rooms.rooms().mapId());
                assertEquals(0x0E, rooms.rooms().currentRoomId());
                assertRoosterState(rooms, false);
                assertEquals(2, rooms.dungeon().dungeonProgressFlagsSnapshot()[6] & 2);
            } else if (outsideStart) {
                verifyOpenMountainExit(game);
                verifyTalTalCrossing(game, directory);
                verifyTurtleRockApproach(game, directory);
            } else if (shieldAfterCollapse) {
                verifyMountainExitBlocker(game);
            }
        }
    }

    private static void assertRoosterState(RoomSession rooms, boolean following) {
        assertEquals(following, rooms.story().followerFlags().roosterFollowing(), "rooster follower flag");
        assertTrue(rooms.rooms().requireActiveRoom().entities().loadedEntities().stream()
                .noneMatch(entity -> entity.type() == ENTITY_ROOSTER));
    }

    private static void verifySavedFollowerProgress(GameSession game, Path path) throws Exception {
        var context = SessionTestAccess.context(game);
        var store = SaveRamStore.open(path);
        store.createNewGame(0, new int[] {1, 0, 0, 0, 0});
        context.runtime().saves().saveRamStore = store;
        context.state().screens().selectSaveSlot(0);
        game.flows().saves().saveCurrentPlayerState();

        var saved = SaveRamStore.open(path).readSlot(0);
        assertFalse(saved.followerFlags().roosterFollowing());
        assertArrayEquals(new byte[] {3, 3, 3, 3, 3, 3, 7, 0}, saved.dungeonProgressFlags());
        try (var reloaded = new GameSession()) {
            reloaded.initializeHeadlessIntro();
            reloaded.flows().saves().startSavedGame(saved);
            var rooms = reloaded.diagnostics().roomSession();
            assertRoosterState(rooms, false);
            assertArrayEquals(saved.dungeonProgressFlags(), rooms.dungeon().dungeonProgressFlagsSnapshot());
        }
    }

    private static void verifyTurtleRockApproach(GameSession game, Path directory) throws Exception {
        var d = game.diagnostics();
        var session = d.roomSession();
        var rooms = session.rooms();
        var player = d.playerState();
        var progress = player.progression();
        assertEquals(96, d.headlessState().x());
        assertEquals(39, d.headlessState().y());
        assertTrue(player.inventory().owns(InventoryItem.OCARINA.romValue()));
        assertEquals(0, progress.ocarinaSongFlags());
        int selectedSong = progress.selectedSongIndex();

        for (String line : Files.readAllLines(directory.resolve("turtle-rock-java.tsv"))) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] fields = FIELDS.split(line, -1);
            hold(game, fields[0], Integer.parseInt(fields[1]));
            if (fields.length == 2) continue;
            switch (fields[2]) {
                case "mountain-exit" -> {
                    assertEquals(Warp.CATEGORY_OVERWORLD, rooms.mapCategory());
                    assertEquals(0x03, rooms.currentRoomId());
                    assertEquals(72, d.headlessState().x());
                    assertEquals(80, d.headlessState().y());
                }
                case "west-ridge" -> assertEquals(0x02, rooms.currentRoomId());
                case "south-ridge" -> assertEquals(0x12, rooms.currentRoomId());
                case "west-seam" -> assertEquals(0x11, rooms.currentRoomId());
                case "head-room" -> {
                    assertEquals(0x10, rooms.currentRoomId());
                    assertFalse(d.scrollController().isActive());
                }
                case "sleeping-gate" -> {
                    assertEquals(0x10, rooms.currentRoomId());
                    assertEquals(68, d.headlessState().x());
                    assertEquals(50, d.headlessState().y());
                }
                case "ocarina-equipped" -> assertEquals(
                        InventoryItem.OCARINA.romValue(), player.inventory().itemA());
                case "ocarina-playing" -> assertTrue(session.transitions().ocarinaPlaying());
                default -> throw new AssertionError("Unknown route checkpoint: " + line);
            }
        }

        assertEquals(Warp.CATEGORY_OVERWORLD, rooms.mapCategory());
        assertEquals(0x10, rooms.currentRoomId());
        var head = rooms.requireActiveRoom().entities().loadedEntities().stream()
                .filter(entity -> entity.type() == ENTITY_TURTLE_ROCK_HEAD && entity.sourceLoadOrder() >= 0)
                .findFirst()
                .orElseThrow();
        assertEquals(1, session.entityState().entityHealth(head.slot()));
        assertEquals(0, session.dungeon().overworldRoomStatusSnapshot()[0x10] & 0x20);
        assertFalse(session.transitions().ocarinaPlaying());
        assertTrue(d.dialogController().isActive());
        assertEquals(0x8E, d.dialogController().romDialogId());
        assertEquals(0, progress.ocarinaSongFlags());
        assertEquals(selectedSong, progress.selectedSongIndex());
        assertEquals(InventoryItem.SHIELD.romValue(), player.inventory().itemB());
        assertEquals(2, player.equipmentLevels().shieldLevel());
        assertEquals(2, session.dungeon().dungeonProgressFlagsSnapshot()[6] & 2);
        assertTrue(player.vitals().health() > 0);
    }

    private static void verifyTalTalCrossing(GameSession game, Path directory) throws Exception {
        var diagnostics = game.diagnostics();
        var rooms = diagnostics.roomSession().rooms();
        var player = diagnostics.playerState();
        var inputs = Files.readAllLines(directory.resolve("tal-tal-overland-java.tsv"));
        for (String line : inputs) {
            String[] fields = FIELDS.split(line, -1);
            hold(game, fields[0], Integer.parseInt(fields[1]));
            if (fields.length == 2) continue;
            switch (fields[2]) {
                case "cave-approach" -> {
                    assertEquals(Warp.CATEGORY_OVERWORLD, rooms.mapCategory());
                    assertEquals(0x13, rooms.currentRoomId());
                    assertEquals(88, diagnostics.headlessState().x());
                    assertEquals(25, diagnostics.headlessState().y());
                }
                case "cave-entrance" -> {
                    assertEquals(0x1F, rooms.mapId());
                    assertEquals(0xFE, rooms.currentRoomId());
                    assertEquals(112, diagnostics.headlessState().x());
                    assertEquals(124, diagnostics.headlessState().y());
                }
                default -> throw new AssertionError("Unknown route checkpoint: " + line);
            }
        }
        assertEquals(0x1F, rooms.mapId());
        assertEquals(0xFE, rooms.currentRoomId());
        assertEquals(135, diagnostics.headlessState().x());
        assertEquals(90, diagnostics.headlessState().y());
        assertEquals(InventoryItem.SHIELD.romValue(), player.inventory().itemB());
        assertEquals(2, player.equipmentLevels().shieldLevel());
        assertEquals(2, diagnostics.roomSession().dungeon().dungeonProgressFlagsSnapshot()[6] & 2);

        int health = player.vitals().health();
        boolean blocked = false;
        boolean split = false;
        boolean turned = false;
        game.headlessButton("up", true);
        game.headlessButton("b", true);
        try {
            for (int frame = 1; frame <= 650; frame++) {
                game.headlessFrame();
                assertEquals(health, player.vitals().health());
                assertEquals(0, player.vitals().subtractHealthBuffer());
                if (rooms.currentRoomId() != 0xEE) continue;
                assertEquals(0x1F, rooms.mapId());
                int x = diagnostics.headlessState().x();
                int y = diagnostics.headlessState().y();
                boolean recoil = diagnostics.link().status().ignoringContactCollisions();
                if (recoil && !blocked) {
                    System.out.printf(
                            "Tal Tal block f%d (%d,%d) speedY %d%n",
                            frame, x, y, diagnostics.link().position().romSpeedY());
                    blocked = true;
                }
                if (!split
                        && rooms.requireActiveRoom().entities().loadedEntities().stream()
                                        .filter(e -> e.type() == 0xE2
                                                && e.spriteDefinition().address()
                                                        == RomSymbols.Unknown046SpriteVariants.address())
                                        .count()
                                >= 2) {
                    System.out.printf("Tal Tal split f%d (%d,%d)%n", frame, x, y);
                    split = true;
                }
                if (!turned && y <= 38 && recoil) {
                    // Keep facing into the stream until the final block opens the turn.
                    game.headlessButton("up", false);
                    game.headlessButton("left", true);
                    turned = true;
                }
                if (turned && x <= 96) {
                    assertTrue(blocked && split);
                    System.out.printf("Tal Tal cross f%d (%d,%d) HP %d%n", frame, x, y, health);
                    return;
                }
            }
            throw new AssertionError("Tal Tal crossing did not finish: " + diagnostics.headlessState());
        } finally {
            game.headlessButton("up", false);
            game.headlessButton("left", false);
            game.headlessButton("b", false);
        }
    }

    private static void playExteriorEntrance(GameSession game, boolean roosterFollowing) {
        stage(game, new Warp(0, 0, 0x0E, 33, 90, -1), roosterFollowing);
        var diagnostics = game.diagnostics();
        var rooms = diagnostics.roomSession();
        assertEquals(0, towerLayoutStatus(rooms));
        assertEquals(0x74, RoomNavigationFixture.objectAt(rooms, 0x35));
        hold(game, "up", 10);
        hold(game, "none", 650);
        assertEquals(RoomSessionRules.OW_ROOM_STATUS_LAYOUT_CHANGED, towerLayoutStatus(rooms));
        assertOpenTowerLadder(rooms);
        if (roosterFollowing) {
            assertTrue(rooms.story().followerFlags().roosterFollowing());
            assertTrue(rooms.rooms().requireActiveRoom().entities().loadedEntities().stream()
                    .anyMatch(entity -> entity.type() == ENTITY_ROOSTER));
        }

        hold(game, "down+right", 22);
        hold(game, "right", 38);
        hold(game, "up", 75);
        hold(game, "none", 300);
        assertTrue(diagnostics.headlessState().dialog());
        hold(game, "a", 5);
        // Finish at frame 1280 to match the phase of the byte-sized frame clock.
        hold(game, "none", 180);
        assertEquals(0, diagnostics.frameCounter());
        assertFalse(diagnostics.headlessState().dialog());
        assertEquals(Warp.CATEGORY_INDOOR, rooms.rooms().mapCategory());
        assertEquals(6, rooms.rooms().mapId());
        assertEquals(0x0E, rooms.rooms().currentRoomId());
        assertEquals(80, diagnostics.headlessState().x());
        assertEquals(124, diagnostics.headlessState().y());
        assertEquals(RoomSessionRules.OW_ROOM_STATUS_LAYOUT_CHANGED, towerLayoutStatus(rooms));
    }

    private static void verifyTowerCollapse(GameSession game, int frames) throws Exception {
        var screens = SessionTestAccess.context(game).state().screens();
        var diagnostics = game.diagnostics();
        var rooms = diagnostics.roomSession();
        var link = diagnostics.link().position();
        int entry = -1;
        for (int i = 0; i < frames; i++) {
            byte[] rgba = game.headlessFrame();
            if (entry < 0 && screens.currentScreen() instanceof RoomPictureScreen<?> picture) {
                assertEquals(0, picture.subtype());
                entry = i;
            }
            if (entry < 0) continue;
            int age = i - entry;
            String original =
                    switch (age) {
                        case 43 -> "5eba96927f61165cd2c9bb98a80c902be13d4ef60a7fa0bb9ce16f631bdfd742";
                        case 46 -> "46e8d99f74b459399fffdec08202a664dbf2dda9020ad984ac2cdcd97e0f958c";
                        case 205 -> "165ec01c77551773567a59f7d2c0c38c72548c87c85ef5dec50c3d988c885db3";
                        case 253 -> "c88864b78b06f4b2fe8cbd5c0d0efda336a6a2270ba2035b6f8178c7a2df486a";
                        case 400 -> "16b9232122bdb2b42c983bbbee6cbe8e14d9dffd4f6815c7f6221bbadb1df146";
                            // PyBoy presents the first outgoing fade frame one frame after the ROM handler.
                        case 476 -> "950f9343d64aff42c82437c2d2400659ace1aaed44e1bf2feb74c48821d59248";
                        default -> null;
                    };
            if (original != null) {
                assertInstanceOf(RoomPictureScreen.class, screens.currentScreen());
                var digest = MessageDigest.getInstance("SHA-256");
                for (int pixel = 0; pixel < rgba.length; pixel += 4) {
                    for (int channel = 0; channel < 3; channel++) {
                        digest.update((byte) (Byte.toUnsignedInt(rgba[pixel + channel]) >> 3));
                    }
                }
                assertEquals(original, HexFormat.of().formatHex(digest.digest()), "collapse frame " + age);
            }
            if (age == 0 || age == 523 || age == 555) {
                boolean finished = age == 555;
                assertEquals(0x18, rooms.rooms().currentRoomId());
                assertEquals(84, link.romEntityX());
                assertEquals(112, link.romEntityY());
                assertEquals(2, RoomDebugFixture.of(rooms).entitySwitchBlocksStateForTest());
                assertEquals(4, rooms.dungeon().eaglesTower().pillars());
                assertEquals(finished ? 4 : 0, rooms.dungeon().dungeonProgressFlagsSnapshot()[6] & 4);
                assertEquals(finished ? 0x20 : 0, rooms.dungeon().indoorBRoomStatusSnapshot()[0x18] & 0x20);
                assertEquals(!finished, rooms.rooms().scriptedInteractionLocked());
                if (age != 0) assertInstanceOf(GameplayScreen.class, screens.currentScreen());
            }
        }
        assertTrue(entry >= 0 && frames > entry + 555);
    }

    private static int towerLayoutStatus(RoomSession rooms) {
        return rooms.dungeon().overworldRoomStatusSnapshot()[0x0E] & RoomSessionRules.OW_ROOM_STATUS_LAYOUT_CHANGED;
    }

    private static void assertOpenTowerLadder(RoomSession rooms) {
        assertEquals(0xE1, RoomNavigationFixture.objectAt(rooms, 0x25));
        assertEquals(0x77, RoomNavigationFixture.objectAt(rooms, 0x35));
        assertEquals(0x77, RoomNavigationFixture.objectAt(rooms, 0x45));
    }

    private static void verifyOpenMountainExit(GameSession game) {
        var diagnostics = game.diagnostics();
        var rooms = diagnostics.roomSession();
        assertAtInstrumentLanding(game);
        assertEquals(RoomSessionRules.OW_ROOM_STATUS_LAYOUT_CHANGED, towerLayoutStatus(rooms));
        assertOpenTowerLadder(rooms);
        hold(game, "down", 38);
        assertEquals(Warp.CATEGORY_OVERWORLD, rooms.rooms().mapCategory());
        assertEquals(0x0E, rooms.rooms().currentRoomId());
        assertEquals(88, diagnostics.headlessState().x());
        assertEquals(88, diagnostics.headlessState().y());
        assertEquals(2, diagnostics.playerState().equipmentLevels().shieldLevel());
        assertEquals(2, rooms.dungeon().dungeonProgressFlagsSnapshot()[6] & 2);
        assertTrue(diagnostics.headlessState().health() > 0);
    }

    private static void verifyMountainExitBlocker(GameSession game) {
        var diagnostics = game.diagnostics();
        var rooms = diagnostics.roomSession();
        var player = diagnostics.playerState();
        assertTrue(player.inventory().owns(InventoryItem.OCARINA.romValue()));
        assertEquals(0, player.progression().ocarinaSongFlags());
        assertEquals(
                0,
                rooms.dungeon().overworldRoomStatusSnapshot()[0x0E] & RoomSessionRules.OW_ROOM_STATUS_LAYOUT_CHANGED);
        assertEquals(0x74, RoomNavigationFixture.objectAt(rooms, 0x35));

        for (String direction : new String[] {"down", "right", "left", "up", "down+right", "down+left"}) {
            hold(game, direction, 150);
            assertAtInstrumentLanding(game);
        }

        // Equip the already owned Feather through the inventory and retry the southward exit.
        hold(game, "start", 30);
        for (String button : new String[] {"down", "down", "right", "b"}) {
            hold(game, button, 4);
            hold(game, "none", 12);
        }
        hold(game, "start", 4);
        hold(game, "none", 65);
        assertEquals(InventoryItem.ROCS_FEATHER.romValue(), player.inventory().itemB());
        hold(game, "down+b", 8);
        assertTrue(diagnostics.headlessState().z() > 0);
        hold(game, "down", 142);
        assertAtInstrumentLanding(game);
    }

    private static void assertAtInstrumentLanding(GameSession game) {
        var diagnostics = game.diagnostics();
        var rooms = diagnostics.roomSession();
        assertEquals(Warp.CATEGORY_OVERWORLD, rooms.rooms().mapCategory());
        assertEquals(0x0E, rooms.rooms().currentRoomId());
        assertEquals(88, diagnostics.link().position().romEntityX());
        assertEquals(50, diagnostics.link().position().romEntityY());
        assertEquals(2, diagnostics.playerState().equipmentLevels().shieldLevel());
        assertEquals(2, rooms.dungeon().dungeonProgressFlagsSnapshot()[6] & 2);
    }

    private static void hold(GameSession game, String chord, int frames) {
        String[] buttons = chord.equals("none") ? new String[0] : CHORD.split(chord, -1);
        for (String button : buttons) game.headlessButton(button, true);
        for (int i = 0; i < frames; i++) game.headlessFrame();
        for (String button : buttons) game.headlessButton(button, false);
    }

    private static void assertParkedBall(RoomSession rooms) {
        assertEquals(new EaglesTowerState(0x15, 38, 104, 1), rooms.dungeon().eaglesTower());
        assertEquals(0x20, rooms.dungeon().indoorBRoomStatusSnapshot()[0x15] & 0x20);
    }

    private static void stage(GameSession game, Warp destination, boolean roosterFollowing) {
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
        player.progression().setBirdKeyCount(1);
        player.equipmentLevels().setSwordLevel(1);
        player.equipmentLevels().setShieldLevel(1);
        player.equipmentLevels().setPowerBraceletLevel(2);
        player.inventory().setItemA(1);
        player.inventory().setItemB(3);
        player.inventory().setSubscreenItems(new int[] {2, 4, 6, 8, 9, 10, 12, 0, 0, 0});
        player.ammunition().setBombCount(10);
        var session = diagnostics.roomSession();
        session.dungeon().restoreDungeonProgressFlags(new byte[] {3, 3, 3, 3, 3, 3, 0, 0});
        if (roosterFollowing) {
            // Represent the follower state brought to the tower by the Bird Key route.
            session.story()
                    .restoreFollowers(
                            new FollowerFlags(true, 0, false, false),
                            player.equipmentLevels().powerBraceletLevel(),
                            destination.destX(),
                            destination.destY());
        }
        session.transitions().loadWarpDestination(destination);
        diagnostics.link().position().setRoomEntryRomPosition(destination.destX(), destination.destY());
        diagnostics.link().animation().setDirection(Direction.UP.javaIndex());
    }
}
