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

    private static void approach(int level, boolean raised) {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            var d = game.diagnostics();
            var p = d.playerState();
            var rooms = d.roomSession().rooms();
            p.inventory().setItemB(InventoryItem.SHIELD.romValue());
            p.equipmentLevels().setShieldLevel(level);
            game.debugTeleport(new Warp(1, 0x1F, 0xFE, 135, 57, -1));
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
