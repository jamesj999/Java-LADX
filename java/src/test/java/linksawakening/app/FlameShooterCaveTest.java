package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import linksawakening.rom.RomSymbols;
import linksawakening.state.InventoryItem;
import linksawakening.testing.RequiresRom;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class FlameShooterCaveTest {
    @Test
    void mirrorShieldCrossesTheStream() {
        approach(2, true);
    }

    @Test
    void loweredMirrorShieldTakesDamage() {
        approach(2, false);
    }

    @Test
    void raisedLevelOneShieldTakesDamage() {
        approach(1, true);
    }

    private static void walk(GameSession game, String button, int frames) {
        game.headlessButton(button, true);
        for (int i = 0; i < frames; i++) game.headlessFrame();
        game.headlessButton(button, false);
        game.headlessFrame();
    }

    private static void walkToTurtleRock(GameSession game) {
        var d = game.diagnostics();
        var rooms = d.roomSession().rooms();
        walk(game, "down", 33);
        walk(game, "left", 120);
        for (int i = 0; i < 50; i++) game.headlessFrame();
        assertEquals(2, rooms.currentRoomId(), d.headlessState().toString());
        walk(game, "left", 48);
        walk(game, "down", 110);
        assertEquals(0x12, rooms.currentRoomId(), d.headlessState().toString());
        // B frees Link when the Like Like catches him on the southbound path.
        walk(game, "b", 60);
        walk(game, "left", 160);
        assertEquals(0x11, rooms.currentRoomId());
        walk(game, "left", 215);
        assertEquals(0x10, rooms.currentRoomId(), d.headlessState().toString());
        assertTrue(d.playerState().vitals().health() > 0);
        for (int i = 0; i < 80 && d.scrollController().isActive(); i++) game.headlessFrame();
        assertFalse(d.scrollController().isActive());
        for (int i = 0; i < 16; i++) game.headlessFrame();
        System.out.printf(
                "Turtle Rock arrival (%d,%d), HP %d%n",
                d.link().position().romEntityX(),
                d.link().position().romEntityY(),
                d.playerState().vitals().health());
        walk(game, "a", 2);
        for (int i = 0; i < 350; i++) game.headlessFrame();
        var head = rooms.requireActiveRoom().entities().loadedEntities().stream()
                .filter(e -> e.type() == 0x7F && e.sourceLoadOrder() >= 0)
                .findFirst()
                .orElseThrow();
        assertEquals(16, d.roomSession().entityState().entityHealth(head.slot()));
    }

    private static void approach(int level, boolean raised) {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            var d = game.diagnostics();
            var p = d.playerState();
            var rooms = d.roomSession().rooms();
            p.inventory().setItemB(InventoryItem.SHIELD.romValue());
            p.equipmentLevels().setShieldLevel(level);
            game.debugTeleport(new Warp(1, 0x1F, 0xFE, 135, 57, -1));
            p.inventory().setItemA(InventoryItem.OCARINA.romValue());
            p.progression().setOcarinaSongFlags(7);
            p.progression().setSelectedSongIndex(2);
            int initialHealth = p.vitals().health();
            game.headlessButton("up", true);
            game.headlessButton("b", raised);
            boolean entered = false, blocked = false, split = false, turned = false, hit = false;
            for (int i = 0; i < 650; i++) {
                game.headlessFrame();
                if (rooms.currentRoomId() != 0xEE) continue;
                int x = d.link().position().romEntityX(),
                        y = d.link().position().romEntityY();
                var actors = rooms.requireActiveRoom().entities().loadedEntities();
                long fragments = actors.stream()
                        .filter(e -> e.type() == 0xE2
                                && e.spriteDefinition().address() == RomSymbols.Unknown046SpriteVariants.address())
                        .count();
                if (!entered && y >= 112) {
                    assertEquals(0x1F, rooms.mapId());
                    assertTrue(actors.stream()
                            .anyMatch(
                                    e -> e.type() == 0xE2 && e.sourceLoadOrder() >= 0 && e.x() == 136 && e.y() == 16));
                    entered = true;
                }
                if (!entered) continue;
                if (fragments >= 2 && !split) {
                    System.out.printf("Split f%d at (%d,%d), %d fragments%n", i, x, y, fragments);
                    split = true;
                }
                if (level == 2 && raised) {
                    assertEquals(initialHealth, p.vitals().health());
                    assertEquals(0, p.vitals().subtractHealthBuffer());
                    if (!blocked && d.link().status().ignoringContactCollisions()) {
                        System.out.printf(
                                "Block f%d at (%d,%d), Y speed %d%n",
                                i, x, y, d.link().position().romSpeedY());
                        blocked = true;
                    }
                    if (!turned && y <= 38 && d.link().status().ignoringContactCollisions()) {
                        game.headlessButton("up", false);
                        game.headlessButton("left", true);
                        turned = true;
                    }
                    if (turned && x <= 96) {
                        assertTrue(blocked && split);
                        System.out.printf(
                                "Cross f%d at (%d,%d), HP %d%n",
                                i, x, y, p.vitals().health());
                        game.headlessButton("left", false);
                        game.headlessButton("b", false);
                        walk(game, "left", 100);
                        walk(game, "down", 32);
                        walk(game, "left", 100);
                        walk(game, "up", 24);
                        for (int frame = 0; frame < 60; frame++) game.headlessFrame();
                        assertEquals(0, rooms.requireActiveRoom().mapCategory());
                        assertEquals(
                                0x03, rooms.currentRoomId(), d.headlessState().toString());
                        assertEquals(72, d.link().position().romEntityX());
                        assertEquals(80, d.link().position().romEntityY());
                        assertEquals(initialHealth, p.vitals().health());
                        walkToTurtleRock(game);
                        return;
                    }
                } else if (!hit && p.vitals().subtractHealthBuffer() != 0) {
                    assertFalse(split);
                    assertEquals(31, p.vitals().invincibilityCounter());
                    assertEquals(
                            20, initialHealth - p.vitals().health() + p.vitals().subtractHealthBuffer());
                    assertTrue(d.link().status().ignoringContactCollisions());
                    System.out.printf(
                            "Hit f%d at (%d,%d), buffer %d%n",
                            i, x, y, p.vitals().subtractHealthBuffer());
                    hit = true;
                } else if (hit && p.vitals().subtractHealthBuffer() == 0) {
                    assertEquals(initialHealth - 20, p.vitals().health());
                    System.out.printf(
                            "Settled f%d at (%d,%d), HP %d%n",
                            i, x, y, p.vitals().health());
                    return;
                }
            }
            fail("Cave checkpoint not reached");
        }
    }
}
