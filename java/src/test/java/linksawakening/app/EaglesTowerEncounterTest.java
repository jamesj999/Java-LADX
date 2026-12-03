package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import linksawakening.state.Direction;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class EaglesTowerEncounterTest {
    @Test
    void westEdgeFallLandsOnLowerBalconyAndLinkCanUseDoorway() throws Exception {
        var h = TradeSequenceHarness.newGame();
        try (var game = h.game) {
            var d = h.d();
            var rooms = d.roomSession();
            var dungeon = rooms.dungeon();
            var indoorB = dungeon.indoorBRoomStatusSnapshot();
            indoorB[0xE8] |= 0x20;
            indoorB[0x2E] |= 0x20;
            rooms.story()
                    .restoreRoomStatuses(
                            dungeon.overworldRoomStatusSnapshot(),
                            dungeon.indoorARoomStatusSnapshot(),
                            indoorB,
                            dungeon.colorDungeonRoomStatusSnapshot());
            game.debugTeleport(new Warp(Warp.CATEGORY_SIDESCROLL, 6, 0xE8, 72, 80, -1));
            h.frames(150);
            assertEquals(0xE8, rooms.rooms().currentRoomId());
            assertEquals(80, d.link().position().romEntityY());

            game.headlessButton("left", true);
            h.frames(180);
            assertEquals(0xF8, rooms.rooms().currentRoomId());
            assertEquals(80, d.link().position().romEntityY());
            assertEquals(4, d.link().position().romEntityX());
            assertFalse(d.link().airborne().isAirborne());

            game.headlessButton("left", false);
            game.headlessButton("right", true);
            h.frames(63);
            game.headlessButton("right", false);
            assertEquals(67, d.link().position().romEntityX());
            assertEquals(80, d.link().position().romEntityY());

            h.press("up");
            h.frames(89);
            assertEquals(0x2E, rooms.rooms().currentRoomId());
            assertEquals(24, d.link().position().romEntityX());
            assertEquals(16, d.link().position().romEntityY());
            assertEquals(24, d.playerState().vitals().health());
        }
    }

    private static void setup(GameSession game, int category, int room) throws Exception {
        game.initializeHeadlessNewGame();
        game.debugTeleport(new Warp(category, 6, room, 72, 72, -1));
        var d = game.diagnostics();
        d.playerState().equipmentLevels().setSwordLevel(1);
        d.playerState().inventory().setItemB(1);
    }

    private static List<RoomEntity> entities(GameSession game) {
        return game.diagnostics()
                .roomSession()
                .rooms()
                .requireActiveRoom()
                .entities()
                .loadedEntities();
    }

    private static void fightFrame(GameSession game, int frame, int x, int y, boolean swing) {
        var d = game.diagnostics();
        d.playerState().vitals().setHealth(24);
        d.link().position().setRoomEntryRomPosition(Math.clamp(x, 18, 140), Math.clamp(y, 18, 110));
        d.link().animation().setDirection(Direction.RIGHT.javaIndex());
        game.headlessButton(
                "b", swing && frame % 12 < 2 && !d.dialogController().isActive());
        game.headlessButton("a", d.dialogController().isActive() && frame % 12 < 2);
        game.headlessFrame();
    }

    @Test
    void sixDivingBatsMustFallInOneWaveToReleaseTheShutters() throws Exception {
        try (var game = new GameSession((pcm, rate) -> {})) {
            setup(game, 1, 0x28);
            var rooms = game.diagnostics().roomSession();
            var seen = new ArrayList<Integer>();
            var firstWaveSlots = new HashSet<Integer>();
            boolean closed = false, retried = false;
            for (int frame = 0; frame < 4200; frame++) {
                int x = 80, y = 80;
                for (var e : entities(game)) {
                    if (e.type() != 0xbc || e.sourceLoadOrder() >= 0 || e.status() != EntityStatus.ACTIVE) continue;
                    if (firstWaveSlots.add(e.slot()) && !retried) {
                        seen.add(e.x());
                        assertEquals(1, rooms.entityState().entityHealth(e.slot()));
                    }
                    if (frame > 900 && e.z() == 28 && e.y() == 0 && e.x() == 120) retried = true;
                    if (retried && e.z() < 28 && e.spriteVariant() >= 0) {
                        x = e.x() - 10;
                        y = e.y() - e.z();
                        break;
                    }
                }
                closed |= rooms.rooms().requireActiveRoom().shutterDoorMask() != 0;
                fightFrame(game, frame, x, y, retried);
                if ((rooms.dungeon().dungeonProgressFlagsSnapshot()[6] & 1) != 0
                        && rooms.rooms().requireActiveRoom().shutterDoorMask() == 0) {
                    System.out.println("D7 bat clear frame " + frame);
                    break;
                }
            }
            assertEquals(List.of(120, 104, 88, 72, 56, 40), seen);
            assertTrue(closed && retried);
            assertEquals(1, rooms.dungeon().dungeonProgressFlagsSnapshot()[6] & 1);
            assertEquals(0, rooms.rooms().requireActiveRoom().shutterDoorMask());
            game.debugTeleport(new Warp(1, 6, 0x28, 80, 96, -1));
            game.headlessFrame();
            assertTrue(entities(game).stream().noneMatch(e -> e.type() == 0xbc));
        }
    }

    @Test
    void swordDefeatsRooftopBirdAndHeartReleasesInstrumentDoor() throws Exception {
        try (var game = new GameSession((pcm, rate) -> {})) {
            setup(game, 2, 0xE8);
            var rooms = game.diagnostics().roomSession();
            var health = new ArrayList<Integer>();
            boolean feathers = false, heart = false;
            for (int frame = 0; frame < 11000; frame++) {
                int x = 72, y = 76;
                boolean swing = false;
                for (var e : entities(game)) {
                    if (e.type() == 0x63 && e.spriteDefinition().variantCount() == 4 && e.slot() > 3) {
                        int hp = rooms.entityState().entityHealth(e.slot());
                        if (health.isEmpty() || health.getLast() != hp) health.add(hp);
                        if (e.x() >= 20 && e.x() <= 136 && e.y() < 95) {
                            x = e.x() - 12;
                            y = e.y();
                            swing = true;
                        }
                    }
                    if (e.type() == 0x63 && e.sourceLoadOrder() < 0 && e.slot() <= 3) feathers = true;
                    if (e.type() == 0x36) {
                        if (!heart) {
                            assertEquals(72, e.x());
                            assertEquals(16, e.y());
                        }
                        heart = true;
                        x = e.x();
                        y = 80;
                    }
                }
                fightFrame(game, frame, x, y, swing);
                if (game.diagnostics().playerState().vitals().maxHearts() == 4) {
                    System.out.println("D7 heart award frame " + frame);
                    break;
                }
            }
            assertEquals(List.of(12, 11, 10, 9, 8, 7, 6, 5, 4, 3, 2, 1, 0), health);
            assertTrue(feathers && heart);
            assertEquals(4, game.diagnostics().playerState().vitals().maxHearts());
            byte[] flags = rooms.dungeon().indoorBRoomStatusSnapshot();
            assertEquals(32, flags[0xE8] & 32);
            assertEquals(32, flags[0x2E] & 32);
            game.headlessButton("b", false);
            game.diagnostics().link().position().setRoomEntryRomPosition(88, 82);
            game.headlessButton("down", true);
            for (int i = 0; i < 180 && rooms.rooms().currentRoomId() == 0xe8; i++) game.headlessFrame();
            assertEquals(0xf8, rooms.rooms().currentRoomId());
            game.headlessButton("down", false);
            for (int i = 0; i < 60; i++) game.headlessFrame();
            game.diagnostics().link().position().setRoomEntryRomPosition(72, 80);
            game.headlessButton("up", true);
            for (int i = 0; i < 120 && rooms.rooms().currentRoomId() == 0xf8; i++) game.headlessFrame();
            assertEquals(0x2e, rooms.rooms().currentRoomId());
            game.headlessButton("up", false);
            for (int i = 0; i < 60; i++) game.headlessFrame();
            assertEquals(0, rooms.rooms().requireActiveRoom().shutterDoorMask());
            game.diagnostics().link().position().setRoomEntryRomPosition(80, 24);
            game.headlessButton("up", true);
            for (int i = 0; i < 100 && rooms.rooms().currentRoomId() != 0x2C; i++) game.headlessFrame();
            game.headlessButton("up", false);
            assertEquals(0x2C, rooms.rooms().currentRoomId());
            for (int i = 0; i < 240; i++) {
                if (!game.diagnostics().scrollController().isActive())
                    game.diagnostics().link().position().setRoomEntryRomPosition(80, 48);
                game.headlessFrame();
                if ((rooms.dungeon().dungeonProgressFlagsSnapshot()[6] & 2) != 0) break;
            }
            assertEquals(2, rooms.dungeon().dungeonProgressFlagsSnapshot()[6] & 2);
        }
    }
}
