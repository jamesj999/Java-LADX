package linksawakening.world.entity;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_BOMB;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_SLIME_EEL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.testing.RequiresRom;
import org.junit.jupiter.api.Test;

@RequiresRom
final class CatfishMawDecoyTest {
    @Test
    void fourthHookCanReleaseTheWanderingEelAndItsBomb() throws Exception {
        var runtime = DungeonBossRooms.load(4, 0x85);
        var slots = runtime.inspection().slots();
        int shots = 0;
        boolean decoy = false;
        for (int i = 0; i < 5000; i++) {
            for (RoomEntity e : slots.view()) {
                if (!e.loaded()) continue;
                if (e.type() == ENTITY_BOMB) {
                    assertEquals(4, shots);
                    assertTrue(decoy);
                    assertEquals(0x17, runtime.enemies().transitionCountdown(e.slot()));
                    return;
                }
                if (e.type() != ENTITY_SLIME_EEL
                        || e.sourceLoadOrder() >= 0
                        || runtime.enemies().slimeEelArenaStage() != 6) continue;
                if (e.y() == 16
                        && runtime.enemies().transitionCountdown(e.slot()) == 58
                        && !runtime.inspection().hookshotActive()) {
                    if (runtime.spawns().spawnHookshotChain(e.x(), 64, 0, 2) >= 0) shots++;
                }
                if (shots == 4
                        && e.spriteDefinition().shape() == EntitySpriteDefinition.Shape.DYNAMIC
                        && e.spriteDefinition().dynamicVariant(0).size() == 14
                        && e.y() > 20) decoy = true;
            }
            // The source accepts either vertical Link facing direction. Zero RNG chooses the top-left hole and the
            // decoy branch.
            runtime.tick(EntityTestFrames.frame(runtime, i & 255, 48, 64, () -> 0));
        }
        throw new AssertionError("No decoy explosion after " + shots + " shots");
    }
}
