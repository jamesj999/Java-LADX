package linksawakening.world.room;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import linksawakening.app.GameSession;
import linksawakening.entity.EntitySpriteDefinition.Shape;
import linksawakening.testing.RequiresRom;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class KanaletKnightFightTest {
    @Test
    void walkThroughTheSwingDefeatTheKnightAndCollectLeafFive() throws Exception {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            var d = game.diagnostics();
            var player = d.playerState();
            player.inventory().setItemA(1);
            player.equipmentLevels().setSwordLevel(1);
            player.vitals().setMaxHearts(16);
            player.vitals().setHealth(128);
            player.progression().setGoldenLeavesCount(4);
            var entrance = new Warp(1, 0x14, 0xC6, 104, 80, -1);
            game.debugTeleport(entrance);
            var room = d.roomSession();
            var timers = RoomSessionInspection.loadedRoom(room).entities().enemies();
            int maxReach = 0, drop = -1, contact = -1, reward = -1;
            int leafSlot = -1, contactTimer = 0;
            boolean apex = false, walked = false;
            var health = new ArrayList<Integer>();
            for (int f = 0; f < 1500; f++) {
                int dx = 0, dy = 0;
                boolean fighting = false;
                for (var e : room.rooms().requireActiveRoom().entities().loadedEntities()) {
                    if (e.type() != 0x51 && e.type() != 0x3C) continue;
                    fighting = e.type() == 0x51;
                    if (fighting) {
                        if (f < 155 && e.y() > 48) walked = true;
                        int hp = room.entityState().entityHealth(e.slot());
                        if (health.isEmpty() || hp != health.getLast()) health.add(hp);
                        if (e.spriteDefinition().shape() == Shape.DYNAMIC) {
                            var sprites = e.spriteDefinition().dynamicVariant(0);
                            if (sprites.size() == 7) {
                                int reach = sprites.get(2).yOffset()
                                        - sprites.getFirst().yOffset();
                                maxReach = Math.max(maxReach, reach);
                                if (e.x() == 104
                                        && e.y() == 48
                                        && reach == 50
                                        && sprites.get(2).xOffset() == 0) {
                                    // Shadow OAM at the first downward apex, emulator checkpoint 92.
                                    assertEquals(
                                            List.of(0, 8, 0, 8, 1, 2, 3),
                                            sprites.stream()
                                                    .map(s -> s.xOffset())
                                                    .toList());
                                    assertEquals(
                                            List.of(0, 0, 50, 50, 12, 24, 36),
                                            sprites.stream()
                                                    .map(s -> s.yOffset())
                                                    .toList());
                                    assertEquals(
                                            List.of(0x74, 0x76, 0x78, 0x78, 0x24, 0x24, 0x24),
                                            sprites.stream()
                                                    .map(s -> s.oam().tile())
                                                    .toList());
                                    assertEquals(
                                            List.of(2, 2, 2, 0x22, 0, 0, 0),
                                            sprites.stream()
                                                    .map(s -> s.oam().attributes())
                                                    .toList());
                                    apex = true;
                                }
                            }
                        }
                    } else if (drop < 0) {
                        drop = f;
                        leafSlot = e.slot();
                    }
                    dx = e.x() - d.link().position().romEntityX();
                    dy = e.y() - d.link().position().romEntityY();
                }
                boolean pursue = f >= 155 && Math.abs(dx) + Math.abs(dy) > 1;
                boolean horizontal = Math.abs(dx) > Math.abs(dy);
                game.headlessButton("right", pursue && horizontal && dx > 0);
                game.headlessButton("left", pursue && horizontal && dx < 0);
                game.headlessButton("down", pursue && !horizontal && dy > 0);
                game.headlessButton("up", pursue && !horizontal && dy < 0);
                game.headlessButton(
                        "a", fighting && f >= 155 && f % 22 < 2 && Math.max(Math.abs(dx), Math.abs(dy)) < 23);
                game.headlessFrame();
                if (leafSlot >= 0 && contact < 0 && timers.transitionCountdown(leafSlot) > 0) {
                    contact = f;
                    // The game loop collects before the entity clock on this frame.
                    contactTimer = timers.transitionCountdown(leafSlot);
                    assertTrue(contactTimer == 0x68 || contactTimer == 0x67);
                }
                if (player.progression().goldenLeavesCount() == 5) {
                    reward = f;
                    break;
                }
            }
            System.out.println("C6 hp=" + health + " reach=" + maxReach + " drop=" + drop + " contact=" + contact
                    + " reward=" + reward + " Link HP=" + player.vitals().health());
            assertEquals(List.of(8, 7, 6, 5, 4, 3, 2, 1, 0), health);
            assertTrue(apex);
            assertTrue(walked);
            assertTrue(player.vitals().health() < 128);
            assertTrue(drop >= 0 && contact >= drop);
            assertEquals(contactTimer - 0x10, reward - contact);
            assertTrue(d.dialogController().isActive());
            assertEquals(0x10, room.dungeon().indoorBRoomStatusSnapshot()[0xC6] & 0x10);
            game.debugTeleport(entrance);
            game.headlessFrame();
            assertTrue(room.rooms().requireActiveRoom().entities().loadedEntities().stream()
                    .noneMatch(e -> e.type() == 0x51));
        }
    }

    @Test
    void raisedShieldTurnsTheFirstDownwardSwingBackBeforeItReachesLink() throws Exception {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            game.debugTeleport(new Warp(1, 0x14, 0xC6, 104, 80, -1));
            var d = game.diagnostics();
            var player = d.playerState();
            player.inventory().setItemB(4);
            player.equipmentLevels().setShieldLevel(1);
            int initialHealth = player.vitals().health();
            int maxReach = 0;
            for (int f = 0; f < 80; f++) {
                game.headlessButton("up", f == 10);
                game.headlessButton("b", f >= 12);
                game.headlessFrame();
                var body = d.roomSession()
                        .rooms()
                        .requireActiveRoom()
                        .entities()
                        .loadedEntities()
                        .getFirst();
                if (body.spriteDefinition().shape() == Shape.DYNAMIC) {
                    var sprites = body.spriteDefinition().dynamicVariant(0);
                    if (sprites.size() == 7)
                        maxReach = Math.max(maxReach, sprites.get(2).yOffset());
                }
            }
            System.out.println("C6 shield reach=" + maxReach + " Link Y="
                    + d.link().position().romEntityY());
            assertEquals(16, maxReach);
            assertEquals(initialHealth, player.vitals().health());
            assertEquals(8, d.roomSession().entityState().entityHealth(0));
            assertTrue(d.link().position().romEntityY() > 80);
        }
    }
}
