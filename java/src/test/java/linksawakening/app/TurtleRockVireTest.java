package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.EntityRomConstants;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class TurtleRockVireTest {
    @Test
    void walksNorthFromEntranceAndFightsVireUntilTheRoomIsClear() {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            var d = game.diagnostics();
            var player = d.playerState();
            player.inventory().setItemA(1);
            player.equipmentLevels().setSwordLevel(1);
            player.vitals().setMaxHearts(14);
            player.vitals().setHealth(112);
            game.debugTeleport(new Warp(1, 7, 0x5D, 80, 64, -1));
            game.headlessButton("up", true);
            var rooms = d.roomSession().rooms();
            for (int i = 0; i < 240 && rooms.requireActiveRoom().roomId() == 0x5D; i++) game.headlessFrame();
            assertEquals(0x57, rooms.requireActiveRoom().roomId());
            boolean volley = false, split = false;
            int hitPoints = 0;
            int frame = 0;
            for (; frame < 6000; frame++) {
                var family = rooms.requireActiveRoom().entities().loadedEntities().stream()
                        .filter(e -> e.type() == EntityRomConstants.ENTITY_VIRE)
                        .toList();
                if (family.isEmpty()) break;
                int shots = 0, bats = 0;
                for (var e : family) {
                    int hp = d.roomSession().entityState().entityHealth(e.slot());
                    if (hp == 0x4C) shots++;
                    else if (e.slot() == 1 && hp <= 3 && (hp == 3 || hitPoints != 0)) hitPoints |= 1 << hp;
                    else if (hp == 1) bats++;
                }
                volley |= shots == 2;
                split |= bats == 2;
                game.headlessButton("up", d.link().position().romEntityY() > 79);
                game.headlessButton("a", frame > 400 && frame % 32 < 4);
                game.headlessFrame();
            }
            assertTrue(volley);
            assertTrue(split);
            assertEquals(0b1110, hitPoints & 0b1110);
            assertTrue(frame < 6000);
            assertTrue(player.vitals().health() > 0);
            game.headlessButton("a", false);
            game.headlessButton("up", false);
            for (int i = 0; i < 360 && rooms.requireActiveRoom().roomId() == 0x57; i++) {
                int x = d.link().position().romEntityX();
                game.headlessButton("left", x > 82);
                game.headlessButton("right", x < 78);
                game.headlessButton("down", x >= 78 && x <= 82);
                game.headlessFrame();
            }
            assertEquals(0x5D, rooms.requireActiveRoom().roomId());
            game.headlessButton("down", false);
            game.headlessButton("left", false);
            game.headlessButton("right", false);
            game.headlessButton("up", true);
            for (int i = 0; i < 240 && rooms.requireActiveRoom().roomId() == 0x5D; i++) game.headlessFrame();
            assertEquals(0x57, rooms.requireActiveRoom().roomId());
            assertTrue(rooms.requireActiveRoom().entities().loadedEntities().stream()
                    .noneMatch(e -> e.type() == EntityRomConstants.ENTITY_VIRE));
        }
    }
}
