package linksawakening.world.room;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_BOMB;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_COLOR_GHOUL_BLUE;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_COLOR_GHOUL_GREEN;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_COLOR_GHOUL_RED;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_CRYSTAL_SWITCH;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_FLYING_HOPPER_BOMBS;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_HOPPER;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_KEY_DROP_POINT;
import static linksawakening.world.entity.EntityRomConstants.isRotoswitch;
import static linksawakening.world.room.RoomSessionTestSupport.newSession;
import static linksawakening.world.room.RoomSessionTestSupport.tickInteractive;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import linksawakening.state.Direction;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.EnemyAttackContext;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.DialogRequest;
import org.junit.jupiter.api.Test;

@RequiresRom
final class ColorDungeonFoundationTest {
    private static final int MAP = 0xFF;

    @Test
    void guardiansRequireBothCorrectAnswersAndRestoreTheOpenPassage() {
        RoomSession session = newSession();
        session.rooms().loadIndoor(MAP, 0x12);
        tickInteractive(session, 0, 0x50, 0x60);
        var runtime = RoomSessionInspection.loadedRoom(session).entities();
        var configuration = runtime.configuration();
        configuration.setActionButtonAPressed(true);
        tickInteractive(session, 1, 0x48, 0x27);
        assertDialog(session, 0x260);

        configuration.setActionButtonAPressed(false);
        RoomSessionInspection.component(session, RoomEntityInputs.class).updateEntityDialogAskSelectionIndex(0);
        tickInteractive(session, 2, 0x48, 0x27);
        assertDialog(session, 0x264);
        tickInteractive(session, 3, 0x48, 0x27);

        configuration.setActionButtonAPressed(true);
        tickInteractive(session, 4, 0x48, 0x27);
        assertDialog(session, 0x260);
        configuration.setActionButtonAPressed(false);
        RoomSessionInspection.component(session, RoomEntityInputs.class).updateEntityDialogAskSelectionIndex(1);
        tickInteractive(session, 5, 0x48, 0x27);
        assertDialog(session, 0x265);
        assertEquals(List.of(0x25F), advanceGuardian(session, 6, 45, 0x48));
        assertEquals(
                List.of(0x3C, 0x50),
                entities(session).stream().map(RoomEntity::x).toList());
        assertEquals(0, RoomDebugFixture.of(session).indoorRoomStatusForTest(MAP, 0x12) & 0x10);

        configuration.setActionButtonAPressed(true);
        tickInteractive(session, 45, 0x50, 0x27);
        assertDialog(session, 0x260);
        configuration.setActionButtonAPressed(false);
        RoomSessionInspection.component(session, RoomEntityInputs.class).updateEntityDialogAskSelectionIndex(0);
        tickInteractive(session, 46, 0x50, 0x27);
        assertDialog(session, 0x265);
        assertEquals(List.of(0x25E), advanceGuardian(session, 47, 109, 0x50));
        assertEquals(0x10, RoomDebugFixture.of(session).indoorRoomStatusForTest(MAP, 0x12) & 0x10);

        session.rooms().loadIndoor(MAP, 0x12);
        tickInteractive(session, 109, 0x50, 0x60);
        assertEquals(
                List.of(0x3C, 0x63),
                entities(session).stream().map(RoomEntity::x).toList());
        assertTrue(entities(session).stream()
                .allMatch(entity -> entity.spriteDefinition().supported()));
    }

    @Test
    void ghoulsSurfaceBeforeTakingSwordDamageAndStayClearedOnReturn() {
        RoomSession session = newSession();
        session.rooms().loadIndoor(MAP, 0x09);
        tickInteractive(session, 0, 0x50, 0x50);
        List<RoomEntity> original = entities(session);
        assertEquals(
                List.of(ENTITY_COLOR_GHOUL_RED, ENTITY_COLOR_GHOUL_GREEN, ENTITY_COLOR_GHOUL_BLUE),
                original.stream().map(RoomEntity::type).toList());
        assertTrue(
                original.stream().allMatch(entity -> entity.spriteDefinition().supported()));
        assertTrue(swing(session, original.getFirst(), 1, EnemyAttackContext.standard())
                .isEmpty());

        int frame = 2;
        for (RoomEntity ghoul : original) {
            for (int attempt = 0;
                    attempt < 180 && entities(session).stream().anyMatch(entity -> entity.type() == ghoul.type());
                    attempt++, frame++) {
                RoomEntity target = entities(session).stream()
                        .filter(entity -> entity.type() == ghoul.type())
                        .findFirst()
                        .orElseThrow();
                if ((target.spriteVariant() & 3) != 0) {
                    swing(session, target, frame & 255, new EnemyAttackContext(3, false, false, false, false));
                }
                tickInteractive(session, frame & 255, ghoul.x(), ghoul.y());
            }
            assertTrue(
                    entities(session).stream().noneMatch(entity -> entity.type() == ghoul.type()),
                    () -> "Ghoul $" + Integer.toHexString(ghoul.type()) + " " + entities(session));
        }
        for (int n = 0; n < 20; n++) tickInteractive(session, (frame + n) & 255, 0x50, 0x60);
        assertEquals(
                0,
                RoomSessionInspection.loadedRoom(session).contents().puzzles().closedShutterMask());
        session.rooms().loadIndoor(MAP, 0x13);
        session.rooms().loadIndoor(MAP, 0x09);
        assertTrue(entities(session).stream()
                .noneMatch(
                        entity -> entity.type() >= ENTITY_COLOR_GHOUL_RED && entity.type() <= ENTITY_COLOR_GHOUL_BLUE));
    }

    @Test
    void rotoswitchPuzzlesTriggerTheKeyShutterAndCompassChest() {
        RoomSession session = newSession();
        solveSwitches(session, 0x08, 4, 0, 0, 3);
        assertTrue(entities(session).stream().anyMatch(e -> e.type() == ENTITY_KEY_DROP_POINT));

        solveSwitches(session, 0x0A, 9, 1, 3, 5, 7);
        assertEquals(0x10, RoomDebugFixture.of(session).indoorRoomStatusForTest(MAP, 0x0A) & 0x10);
        assertEquals(
                0,
                RoomSessionInspection.loadedRoom(session).contents().puzzles().closedShutterMask());

        solveSwitches(session, 0x0F, 4, 0, 3);
        assertChestReward(session, DungeonItemState.CHEST_COMPASS);
    }

    @Test
    void colorDungeonSmallKeyOpensTheNorthDoorInRoomNine() {
        RoomSession session = newSession();
        session.rooms().loadIndoor(MAP, 0x09);
        assertFalse(session.doors().tryUnlockIndoorKeyDoor(0x48, 4, Direction.UP, 1));
        session.dungeon().setDungeonItemForDebug(MAP, DungeonItemState.SMALL_KEYS_INDEX, 1);
        assertTrue(session.doors().tryUnlockIndoorKeyDoor(0x48, 4, Direction.UP, 1));
        assertEquals(0, session.dungeon().view().currentItemFlag(DungeonItemState.SMALL_KEYS_INDEX));
        for (int frame = 0; frame < 32; frame++) tickInteractive(session, frame, 0x50, 0x14);
        int openDoor = objectAt(session, 0x04);
        session.rooms().loadIndoor(MAP, 0x09);
        assertEquals(openDoor, objectAt(session, 0x04));
        assertFalse(session.doors().tryUnlockIndoorKeyDoor(0x48, 4, Direction.UP, 1));
    }

    @Test
    void crystalSwitchTogglesTheColorDungeonBlocks() {
        RoomSession session = newSession();
        session.rooms().loadIndoor(MAP, 0x04);
        tickInteractive(session, 0, 0x50, 0x60);
        RoomEntity crystal = entityOfType(session, ENTITY_CRYSTAL_SWITCH);
        swing(session, crystal, 1, EnemyAttackContext.standard());
        tickInteractive(session, 1, 0x50, 0x60);
        assertEquals(1, RoomDebugFixture.of(session).switchableObjectAnimationStageForTest());
    }

    @Test
    void shellSocketCompletionDropsAKeyAndRevealsTheStoneBeakChest() {
        solveShells(0x07, new int[] {0x22, 0x57, 0x27, 0x52});
        solveShells(0x11, new int[] {0x57, 0x22});
    }

    @Test
    void hoppersJumpAndFlyingHoppersMoveAndDropBombs() {
        RoomSession session = newSession();
        session.rooms().loadIndoor(MAP, 0x0B);
        tickInteractive(session, 0, 0x78, 0x68);
        RoomEntity ground = entityOfType(session, ENTITY_HOPPER);
        RoomEntity flying = entityOfType(session, ENTITY_FLYING_HOPPER_BOMBS);
        assertEquals(0x10, ground.z());
        assertEquals(0x10, flying.z());
        assertTrue(ground.spriteDefinition().supported());
        assertTrue(flying.spriteDefinition().supported());

        boolean groundJumped = false;
        boolean flyingMoved = false;
        boolean flyingDroppedBomb = false;
        for (int frame = 1; frame <= 200; frame++) {
            tickInteractive(session, frame, 0x78, 0x68);
            var currentGround = entityOfType(session, ENTITY_HOPPER);
            var currentFlying = entityOfType(session, ENTITY_FLYING_HOPPER_BOMBS);
            groundJumped |= currentGround.z() > 0 && currentGround.z() < 0x10;
            flyingMoved |= currentFlying.x() != flying.x() || currentFlying.y() != flying.y();
            flyingDroppedBomb |= entities(session).stream().anyMatch(e -> e.type() == ENTITY_BOMB);
            if (groundJumped && flyingMoved && flyingDroppedBomb) break;
        }
        assertTrue(groundJumped);
        assertTrue(
                flyingMoved,
                () -> "Probe " + RoomDebugFixture.of(session).entityBackgroundCollisionResult(flying, 0, 57, 64)
                        + " and " + RoomDebugFixture.of(session).entityBackgroundCollisionResult(flying, 3, 56, 65)
                        + ", final " + entityOfType(session, ENTITY_FLYING_HOPPER_BOMBS));
        assertTrue(flyingDroppedBomb);
    }

    private static void solveSwitches(RoomSession session, int room, int expectedCount, int... hits) {
        session.rooms().loadIndoor(MAP, room);
        tickInteractive(session, 0, 0x50, 0x60);
        List<RoomEntity> switches =
                entities(session).stream().filter(e -> isRotoswitch(e.type())).toList();
        assertEquals(expectedCount, switches.size());
        int frame = 1;
        for (int index : hits) {
            swing(session, switches.get(index), frame, EnemyAttackContext.standard());
            for (int n = 0; n < 20; n++) tickInteractive(session, frame++, 0x50, 0x60);
        }
        for (int n = 0; n < 38; n++) tickInteractive(session, frame++, 0x50, 0x60);
        assertTrue(
                entities(session).stream().filter(e -> isRotoswitch(e.type())).allMatch(e -> e.spriteVariant() == 8),
                "room $%02X".formatted(room));
    }

    private static void solveShells(int room, int[] socketLocations) {
        RoomSession session = newSession();
        session.rooms().loadIndoor(MAP, room);
        tickInteractive(session, 0, 0x50, 0x60);
        var runtime = RoomSessionInspection.loadedRoom(session).entities();
        List<RoomEntity> shells = entities(session);
        assertEquals(socketLocations.length, shells.size());
        for (int i = 0; i < socketLocations.length; i++) {
            // Stage the throw's impact at a ROM-authored socket and let the handler check its color.
            RoomEntity shell = shells.get(i);
            int socket = socketLocations[i];
            runtime.lifecycle().disableEntityWithoutPersistence(shell.slot());
            int slot = runtime.enemySpawns()
                    .spawnPuzzleActor(shell.type(), (socket & 0x0F) * 16 + 8, (socket & 0xF0) + 16, 0);
            runtime.debug().setColorShellState(slot, 8, 0, 0, 0, 0);
        }
        for (int frame = 1; frame <= 70; frame++) tickInteractive(session, frame, 0x50, 0x60);
        if (room == 0x07) {
            assertEquals(
                    List.of(ENTITY_KEY_DROP_POINT),
                    entities(session).stream().map(RoomEntity::type).toList());
        } else {
            assertTrue(entities(session).isEmpty());
            assertChestReward(session, DungeonItemState.CHEST_STONE_BEAK);
        }
    }

    private static void assertChestReward(RoomSession session, int item) {
        assertEquals(0xA0, objectAt(session, 0x28));
        var chest = session.doors().tryOpenChest(0x80, 0x29, Direction.UP, true, 1);
        assertTrue(chest.opened());
        assertEquals(item, chest.itemType());
        assertEquals(0xA1, objectAt(session, 0x28));
    }

    private static int objectAt(RoomSession session, int cell) {
        return session.rooms().requireActiveRoom().roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + cell];
    }

    private static RoomEntity entityOfType(RoomSession session, int type) {
        return entities(session).stream()
                .filter(e -> e.type() == type)
                .findFirst()
                .orElseThrow();
    }

    private static List<RoomEntity> entities(RoomSession session) {
        return session.rooms().requireActiveRoom().entities().loadedEntities();
    }

    private static List<linksawakening.world.entity.event.EntityCombatEvent> swing(
            RoomSession session, RoomEntity target, int frame, EnemyAttackContext attack) {
        return session.entities()
                .resolveEntityCombat(new EntityCombatInputs(
                        frame,
                        0x50,
                        0x60,
                        false,
                        0,
                        true,
                        new SwordBox(true, target.x() + 4, 8, target.y() - target.z() + 4, 8),
                        attack));
    }

    private static List<Integer> advanceGuardian(RoomSession session, int start, int end, int x) {
        List<Integer> dialogs = new ArrayList<>();
        for (int frame = start; frame < end; frame++) {
            tickInteractive(session, frame, x, 0x27);
            session.entityState().consumeEntityDialogRequests().forEach(dialog -> dialogs.add(dialog.globalDialogId()));
        }
        return dialogs;
    }

    private static void assertDialog(RoomSession session, int dialog) {
        assertEquals(
                List.of(dialog),
                session.entityState().consumeEntityDialogRequests().stream()
                        .map(DialogRequest::globalDialogId)
                        .toList());
    }
}
