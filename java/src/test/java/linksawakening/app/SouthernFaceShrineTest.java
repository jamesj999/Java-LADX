package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import linksawakening.state.InventoryItem;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class SouthernFaceShrineTest {
    @Test
    void defeatKnightReadMuralHearOwlAndUseFaceKey() throws Exception {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            var d = game.diagnostics();
            var p = d.playerState();
            var rooms = d.roomSession();
            p.equipmentLevels().setSwordLevel(1);
            p.inventory().setItemA(InventoryItem.BOW.romValue());
            p.inventory().setItemB(InventoryItem.MAGIC_POWDER.romValue());
            p.ammunition().setMagicPowderCount(10);
            p.ammunition().setArrowCount(30);
            game.debugTeleport(new Warp(0, 0, 0xAC, 88, 80, -1));
            hold(game, "up", 150);
            assertEquals(0x8F, rooms.rooms().currentRoomId());
            hold(game, "up", 109);
            assertEquals(0x7F, rooms.rooms().currentRoomId());
            hold(game, "left", 8);
            hold(game, "up", 30);
            for (int i = 0; i < 160; i++) game.headlessFrame();
            var health = new ArrayList<Integer>();
            for (int f = 0; f < 1800; f++) {
                var boss = rooms.rooms().requireActiveRoom().entities().loadedEntities().stream()
                        .filter(e -> e.type() == 0x88)
                        .findFirst();
                if (boss.isEmpty()) break;
                var actor = boss.get();
                int hp = rooms.entityState().entityHealth(actor.slot());
                if (health.isEmpty() || health.getLast() != hp) health.add(hp);
                game.headlessButton("a", actor.status() == EntityStatus.ACTIVE && f % 15 < 2);
                game.headlessFrame();
            }
            game.headlessButton("a", false);
            assertEquals(List.of(12, 11, 10, 9, 8, 7, 6, 5, 4, 3, 2, 1, 0), health);
            assertTrue(rooms.rooms().requireActiveRoom().entities().loadedEntities().stream()
                    .anyMatch(e -> e.type() == 0x30 && e.spriteVariant() == 3));
            for (int i = 0; i < 70; i++) game.headlessFrame();
            game.headlessButton("up", true);
            for (int i = 0; i < 180 && !d.dialogController().isActive(); i++) game.headlessFrame();
            game.headlessButton("up", false);
            assertEquals(1, p.progression().faceKeyCount());
            assertTrue(d.dialogController().isActive());
            assertEquals(72, d.link().position().romEntityX());
            for (int i = 0; i < 450; i++) {
                game.headlessButton("a", d.dialogController().isActive() && i % 13 < 5);
                game.headlessFrame();
            }
            game.headlessButton("a", false);
            hold(game, "right", 8);
            AncientMuralTest.readLitMuralAndHearOwl(game);
            game.debugTeleport(new Warp(0, 0, 0x8C, 0x78, 0x48, -1));
            hold(game, "up", 35);
            assertEquals(0x10, rooms.dungeon().overworldRoomStatusSnapshot()[0x8C] & 0x10);
            assertEquals(1, p.progression().faceKeyCount());
            for (int i = 0; i < 340; i++) game.headlessFrame();
            d.link().position().setRoomEntryPixelPosition(0x30, 0x40);
            hold(game, "up", 80);
            assertEquals(5, rooms.rooms().mapId());
            assertEquals(0xD4, rooms.rooms().currentRoomId());
        }
    }

    private static void hold(GameSession game, String button, int frames) {
        game.headlessButton(button, true);
        for (int i = 0; i < frames; i++) game.headlessFrame();
        game.headlessButton(button, false);
        game.headlessFrame();
    }
}
