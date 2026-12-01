package linksawakening.world.room;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_BOULDERS;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_KANALET_CASTLE_GATE_SWITCH;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_MOVING_BLOCK_BOTTOM_LEFT;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_MOVING_BLOCK_BOTTOM_RIGHT;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_MOVING_BLOCK_LEFT_BOTTOM;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_MOVING_BLOCK_LEFT_TOP;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_MOVING_BLOCK_MOVER;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_PUSHED_BLOCK;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_ROTOSWITCH_RED;
import static linksawakening.world.entity.EntityRomConstants.isRotoswitch;
import static linksawakening.world.room.RoomSessionTestSupport.newSession;
import static linksawakening.world.room.RoomSessionTestSupport.tickInteractive;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import linksawakening.gameplay.GameplaySoundEvent;
import linksawakening.state.Direction;
import linksawakening.state.InventoryItem;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.EnemyAttackContext;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.entity.event.LinkMotionBlockRequest;
import org.junit.jupiter.api.Test;

@RequiresRom
final class DungeonPuzzleEntityTest {
    @Test
    void colorDungeonRotoswitchesTurnTheirRowAndColumnAndRevealTheChest() {
        RoomSession session = newSession();
        List<GameplaySoundEvent> sounds = new ArrayList<>();
        session.entityState().setColorShellSoundSink(sounds::add);
        session.rooms().loadIndoor(0xFF, 0x0F);
        tickInteractive(session, 0, 0, 0);
        List<RoomEntity> switches = rotoswitches(session);
        List<RoomEntity> reds =
                switches.stream().filter(e -> e.type() == ENTITY_ROTOSWITCH_RED).toList();
        assertEquals(4, switches.size());
        assertEquals(2, reds.size());
        int frame = 1;
        for (RoomEntity red : reds) {
            int hitFrame = (frame & ~1) | ((red.slot() ^ 1) & 1);
            assertTrue(session
                    .entities()
                    .resolveEntityCombat(new EntityCombatInputs(
                            hitFrame,
                            0,
                            0,
                            false,
                            0,
                            true,
                            new SwordBox(true, red.x() + 8, 1, red.y() + 8, 1),
                            EnemyAttackContext.standard()))
                    .stream()
                    .anyMatch(e -> e.slot() == red.slot() && e.swordHit()));
            tickInteractive(session, frame++, 0, 0);
            assertEquals(
                    1,
                    session.rooms()
                            .activeRoomOrNull()
                            .entities()
                            .slots()
                            .get(red.slot())
                            .spriteVariant());
            for (int elapsed = 0; elapsed < 13; elapsed++) tickInteractive(session, frame++, 0, 0);
        }
        assertTrue(rotoswitches(session).stream().allMatch(e -> e.spriteVariant() == 8));
        assertTrue(sounds.contains(GameplaySoundEvent.PUZZLE_SOLVED));
        for (int elapsed = 0; elapsed < 32; elapsed++) tickInteractive(session, frame++, 0, 0);
        assertEquals(
                0xA0, session.rooms().activeRoomOrNull().roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + 0x28]);
    }

    @Test
    void talTalBoulderSpawnsInHighestFreeSlotBouncesAndReleasesIt() {
        RoomSession session = newSession();
        session.rooms().loadInitialOverworld(0x14);
        RoomEntity spawner = session.rooms().activeRoomOrNull().entities().loadedEntities().stream()
                .filter(e -> e.type() == ENTITY_BOULDERS)
                .findFirst()
                .orElseThrow();
        int childSlot = session.rooms().activeRoomOrNull().entities().slots().reversed().stream()
                .filter(e -> !e.loaded())
                .findFirst()
                .orElseThrow()
                .slot();
        RoomEntityBridge bridge = RoomSessionInspection.component(session, RoomEntityBridge.class);
        tickInteractive(session, 0, 0x50, 0x50);
        RoomEntity child = session.rooms().activeRoomOrNull().entities().slots().get(childSlot);
        assertEquals(ENTITY_BOULDERS, child.type());
        assertEquals(0x10, child.y());
        assertEquals(0x08, child.x() & 0x0F);
        assertEquals(0, child.spriteVariant());
        assertEquals(
                -1,
                session.rooms()
                        .activeRoomOrNull()
                        .entities()
                        .slots()
                        .get(spawner.slot())
                        .spriteVariant());
        boolean bounce = false;
        boolean airborne = false;
        boolean released = false;
        for (int frame = 1; frame < 1000 && !released; frame++) {
            tickInteractive(session, frame, 0x50, 0);
            bounce |= bridge.consumeEntityEvents().stream()
                    .anyMatch(e -> e.slot() == childSlot
                            && e.soundChannel() == EntityCombatEvent.SoundChannel.JINGLE
                            && e.soundId() == 0x20);
            child = session.rooms().activeRoomOrNull().entities().slots().get(childSlot);
            airborne |= child.z() != 0;
            released = !child.loaded();
        }
        assertTrue(bounce);
        assertTrue(airborne);
        assertTrue(released);
    }

    @Test
    void kanaletSwitchPersistsTheExteriorGateAndRunsItsIndoorSequence() {
        RoomSession session = newSession();
        List<GameplaySoundEvent> sounds = new ArrayList<>();
        session.entityState().setColorShellSoundSink(sounds::add);
        RoomEntityBridge bridge = RoomSessionInspection.component(session, RoomEntityBridge.class);
        int gateObject = RoomConstants.ROOM_OBJECTS_BASE + 0x14;
        session.rooms().loadInitialOverworld(0x79);
        assertEquals(0xAB, session.rooms().activeRoomOrNull().roomObjectsArea()[gateObject]);

        session.rooms().loadIndoor(0x14, 0xC3);
        int switchSlot = session.rooms().activeRoomOrNull().entities().loadedEntities().stream()
                .filter(e -> e.type() == ENTITY_KANALET_CASTLE_GATE_SWITCH)
                .findFirst()
                .orElseThrow()
                .slot();
        for (int frame = 0; frame < 23; frame++) tickInteractive(session, frame, 0x88, 0x70);
        assertEquals(0, session.dungeon().overworldRoomStatusSnapshot()[0x79] & 0x10);
        tickInteractive(session, 23, 0x88, 0x70);
        assertEquals(0x10, session.dungeon().overworldRoomStatusSnapshot()[0x79] & 0x10);
        assertTrue(sounds.contains(GameplaySoundEvent.FLOOR_SWITCH));
        assertTrue(bridge.consumeLinkMotionBlockRequests().isEmpty());

        for (int frame = 24; frame <= 55; frame++) {
            tickInteractive(session, frame, 0x88, 0x70);
            assertEquals(2, bridge.consumeLinkMotionBlockRequests().getFirst().value());
        }
        assertTrue(bridge.consumeEntityEvents().stream()
                .anyMatch(e -> e.slot() == switchSlot
                        && e.soundChannel() == EntityCombatEvent.SoundChannel.NOISE
                        && e.soundId() == 0x11));
        tickInteractive(session, 56, 0x88, 0x70);
        assertEquals(-1, bridge.consumeScreenShakeRequests().getFirst().frameHorizontal());
        for (int frame = 57; frame <= 103; frame++) tickInteractive(session, frame, 0x88, 0x70);
        assertEquals(List.of(new DialogRequest(0, 0x39)), bridge.consumeEntityDialogRequests());
        assertEquals(0x20, session.dungeon().indoorBRoomStatusSnapshot()[0xC3] & 0x20);
        assertFalse(session.rooms()
                .activeRoomOrNull()
                .entities()
                .slots()
                .get(switchSlot)
                .loaded());

        session.rooms().loadInitialOverworld(0x79);
        assertEquals(0x0D, session.rooms().activeRoomOrNull().roomObjectsArea()[gateObject]);
        session.rooms().loadIndoor(0x14, 0xC3);
        tickInteractive(session, 104, 0x88, 0x70);
        assertFalse(session.rooms().activeRoomOrNull().entities().loadedEntities().stream()
                .anyMatch(e -> e.type() == ENTITY_KANALET_CASTLE_GATE_SWITCH));
    }

    @Test
    void movingTheC7BlockRevealsTheSourceStairsAndBlocksMotionUntilSettlement() {
        RoomSession session = newSession();
        List<GameplaySoundEvent> sounds = new ArrayList<>();
        session.entityState().setColorShellSoundSink(sounds::add);
        RoomSessionInspection.component(session, RoomEntityInputs.class).setEntityGoldenLeavesCount(6);
        session.rooms().loadIndoor(0x10, 0xC7);
        int source = RoomConstants.ROOM_OBJECTS_BASE + 0x17;
        int destination = RoomConstants.ROOM_OBJECTS_BASE + 0x16;
        assertEquals(0xA7, session.rooms().activeRoomOrNull().roomObjectsArea()[source]);
        for (int frame = 0; frame < 32; frame++) {
            assertTrue(session.doors().tryPushIndoorBlock(0x7B, 0x08, Direction.LEFT, 4));
        }
        assertEquals(0xBE, session.rooms().activeRoomOrNull().roomObjectsArea()[source]);
        int slot = session.rooms().activeRoomOrNull().entities().loadedEntities().stream()
                .filter(e -> e.type() == ENTITY_PUSHED_BLOCK)
                .findFirst()
                .orElseThrow()
                .slot();
        RoomEntityBridge bridge = RoomSessionInspection.component(session, RoomEntityBridge.class);
        tickInteractive(session, 0, 0x90, 0x38);
        assertFalse(bridge.consumeWorldLinkMotionBlockRequest());
        assertEquals(
                0x78,
                session.rooms().activeRoomOrNull().entities().slots().get(slot).x());
        for (int frame = 1; frame <= 33; frame++) {
            tickInteractive(session, frame, 0x90, 0x38);
            assertTrue(bridge.consumeWorldLinkMotionBlockRequest());
            if (frame == 1) {
                assertEquals(
                        0x77,
                        session.rooms()
                                .activeRoomOrNull()
                                .entities()
                                .slots()
                                .get(slot)
                                .x());
            }
        }
        assertEquals(0xA6, session.rooms().activeRoomOrNull().roomObjectsArea()[destination]);
        assertFalse(
                session.rooms().activeRoomOrNull().entities().slots().get(slot).loaded());
        assertTrue(sounds.contains(GameplaySoundEvent.BLOCK_PUSH));
        tickInteractive(session, 34, 0x90, 0x38);
        assertFalse(bridge.consumeWorldLinkMotionBlockRequest());
        tickInteractive(session, 35, 0x78, 0x20);
        var passage = RoomSessionInspection.component(session, RoomTransitionController.class)
                .consumeClearedDungeonWarp();
        assertNotNull(passage);
        assertEquals(0x11, passage.destMap());
        assertEquals(0xD8, passage.destRoom());
    }

    @Test
    void anglersTunnelBraceletMoverOpensAndReclosesBothBlockPairs() {
        RoomSession session = newSession();
        session.rooms().loadIndoor(0x03, 0x61);
        RoomEntityBridge bridge = RoomSessionInspection.component(session, RoomEntityBridge.class);
        RoomEntityInputs input = RoomSessionInspection.component(session, RoomEntityInputs.class);
        input.updateEntityInventorySlots(0, InventoryItem.POWER_BRACELET.romValue());
        RoomEntity mover = find(session, ENTITY_MOVING_BLOCK_MOVER);
        RoomEntity top = find(session, ENTITY_MOVING_BLOCK_LEFT_TOP);
        RoomEntity bottom = find(session, ENTITY_MOVING_BLOCK_LEFT_BOTTOM);
        RoomEntity left = find(session, ENTITY_MOVING_BLOCK_BOTTOM_LEFT);
        RoomEntity right = find(session, ENTITY_MOVING_BLOCK_BOTTOM_RIGHT);
        int frame = 0;
        for (; frame <= 224; frame++) tickInteractive(session, frame, 0x50, 0x45);
        int closedTop = top.y() + 16;
        int closedBottom = bottom.y() - 16;
        int closedLeft = left.x() + 16;
        int closedRight = right.x() - 16;
        assertEquals(closedTop, find(session, top.type()).y());
        assertEquals(closedBottom, find(session, bottom.type()).y());
        assertEquals(closedLeft, find(session, left.type()).x());
        assertEquals(closedRight, find(session, right.type()).x());

        int moverY = find(session, mover.type()).y();
        assertEquals(mover.y() + 10, moverY);
        input.setEntityPressedButtonsMask(0x20);
        tickInteractive(session, frame++, mover.x(), moverY + 8);
        assertEquals(
                LinkMotionBlockRequest.Effect.MOVER_GRAB,
                bridge.consumeLinkMotionBlockRequests().getFirst().effect());
        input.setEntityPressedButtonsMask(0x28);
        for (int i = 0; i < 10; i++) {
            tickInteractive(
                    session, frame++, mover.x(), find(session, mover.type()).y() + 8);
        }
        // The lower-numbered mover runs after the block slots, so frame one still sees GRABBED.
        assertEquals(closedTop, find(session, top.type()).y());
        tickInteractive(session, frame++, mover.x(), find(session, mover.type()).y() + 8);
        assertEquals(closedTop - 1, find(session, top.type()).y());
        assertEquals(closedBottom + 1, find(session, bottom.type()).y());
        assertEquals(closedLeft - 1, find(session, left.type()).x());
        assertEquals(closedRight + 1, find(session, right.type()).x());
        assertTrue(bridge.consumeLinkMotionBlockRequests().stream()
                .anyMatch(r -> r.effect() == LinkMotionBlockRequest.Effect.MOVER_PULL));
        assertTrue(bridge.consumeEntityEvents().stream()
                .anyMatch(e -> e.slot() == top.slot()
                        && e.soundChannel() == EntityCombatEvent.SoundChannel.NOISE
                        && e.soundId() == 0x11));
        assertTrue(find(session, mover.type()).y() > moverY);

        input.setEntityPressedButtonsMask(0);
        for (int i = 0; i < 20; i++) tickInteractive(session, frame++, 0x50, 0x45);
        assertEquals(moverY, find(session, mover.type()).y());
        assertEquals(closedTop, find(session, top.type()).y());
        assertEquals(closedBottom, find(session, bottom.type()).y());
        assertEquals(closedLeft, find(session, left.type()).x());
        assertEquals(closedRight, find(session, right.type()).x());
    }

    private static RoomEntity find(RoomSession session, int type) {
        return session.rooms().activeRoomOrNull().entities().loadedEntities().stream()
                .filter(e -> e.type() == type)
                .findFirst()
                .orElseThrow();
    }

    private static List<RoomEntity> rotoswitches(RoomSession session) {
        return session.rooms().activeRoomOrNull().entities().loadedEntities().stream()
                .filter(e -> isRotoswitch(e.type()))
                .toList();
    }
}
