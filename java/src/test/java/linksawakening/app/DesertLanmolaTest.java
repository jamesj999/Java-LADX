package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class DesertLanmolaTest {
    @Test
    void levelOneSwordDefeatsTheDesertBossAndAwardsTheAnglerKey() {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            var d = game.diagnostics();
            var player = d.playerState();
            var rooms = d.roomSession();
            player.equipmentLevels().setSwordLevel(1);
            player.inventory().setItemB(1);
            player.vitals().setMaxHearts(14);
            player.vitals().setHealth(112);
            game.debugTeleport(new Warp(0, 0, 0xCE, 120, 80, -1));
            var health = new ArrayList<Integer>();
            boolean debris = false, key = false, tail = false;
            for (int frame = 0; frame < 4200 && player.progression().anglerKeyCount() == 0; frame++) {
                int x = 120, y = 80;
                boolean swing = false;
                for (var e : rooms.rooms().requireActiveRoom().entities().loadedEntities()) {
                    if (e.type() == 0x87 && e.sourceLoadOrder() < 0) debris = true;
                    if (e.type() == 0x87 && e.sourceLoadOrder() >= 0 && e.status() != EntityStatus.INIT) {
                        int hp = rooms.entityState().entityHealth(e.slot());
                        if (health.isEmpty() || health.getLast() != hp) health.add(hp);
                        if (e.spriteDefinition().supported()
                                && e.spriteDefinition().shape() == EntitySpriteDefinition.Shape.RECTANGLE)
                            tail |= e.spriteDefinition().rectangleVariant(0).size() >= 10;
                        if (e.z() > 0 && e.status() == EntityStatus.ACTIVE) {
                            x = e.x() + 13;
                            y = e.y() - e.z();
                            swing = true;
                        }
                    }
                    if (e.type() == 0x30 && e.status() == EntityStatus.ACTIVE) {
                        key = true;
                        x = e.x();
                        y = e.y();
                    }
                }
                if (rooms.rooms().currentRoomId() == 0xCE || !key) {
                    d.link().position().setRoomEntryRomPosition(Math.clamp(x, 16, 144), Math.clamp(y, 24, 120));
                }
                d.link().animation().setRomDirection(1);
                game.headlessButton(
                        "b", swing && frame % 12 < 2 && !d.dialogController().isActive());
                game.headlessButton("a", d.dialogController().isActive() && frame % 13 < 5);
                game.headlessFrame();
            }
            assertEquals(List.of(8, 7, 6, 5, 4, 3, 2, 1, 0), health);
            assertTrue(debris && tail && key);
            assertEquals(1, player.progression().anglerKeyCount());
            assertEquals(0x10, rooms.dungeon().overworldRoomStatusSnapshot()[0xCE] & 0x10);
            game.headlessButton("b", false);
            for (int i = 0; i < 600; i++) {
                game.headlessButton("a", d.dialogController().isActive() && i % 13 < 5);
                game.headlessFrame();
            }
            game.headlessButton("a", false);
            game.debugTeleport(new Warp(0, 0, 0x2B, 0x48, 0x68, -1));
            game.headlessButton("up", true);
            for (int i = 0; i < 30; i++) game.headlessFrame();
            assertTrue(rooms.doors().tailCaveKeyholeSequenceActive());
            assertEquals(1, player.progression().anglerKeyCount());
        }
    }
}
