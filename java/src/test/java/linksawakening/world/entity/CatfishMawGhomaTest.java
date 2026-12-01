package linksawakening.world.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.testing.RequiresRom;
import org.junit.jupiter.api.Test;

@RequiresRom
final class CatfishMawGhomaTest {
    @Test
    void pairedGhomasOpenTheirEyesAndTakeThreeOrdinaryArrowsEach() throws Exception {
        var r = DungeonBossRooms.load(4, 0x93);
        var slots = r.inspection().slots();
        assertEquals(EntityRomConstants.ENTITY_GHOMA, slots.get(0).type());
        assertEquals(EntityRomConstants.ENTITY_GHOMA, slots.get(1).type());
        assertEquals(40, slots.get(0).x());
        assertEquals(32, slots.get(0).y());
        assertEquals(40, slots.get(1).x());
        assertEquals(80, slots.get(1).y());
        int[] hits = new int[2];
        int[] health = {12, 12};
        boolean sawShot = false;
        boolean sawFirstDeathFlag = false;
        for (int frame = 0;
                frame < 1400 && (slots.get(0).loaded() || slots.get(1).loaded());
                frame++) {
            // Ocarina playback input is supplied at its last frame. The handler sets
            // private countdown 2, then opens the eye for private countdown 1.
            r.configuration().setOcarinaPlayback(frame % 160 == 2 ? 1 : 0, 0, 0);
            for (int s = 0; s < 2; s++) {
                var e = slots.get(s);
                if (e.status() != EntityStatus.ACTIVE || e.spriteVariant() != 4) continue;
                if ((frame & 1) == s && r.enemies().enemyIgnoreHitsCountdown(s) == 0) {
                    r.spawns().spawnArrow(e.x() - 8, e.y(), 0, 0);
                }
            }
            r.tick(EntityTestFrames.frame(r, frame & 255, 0x50, 0x60, () -> 1));
            for (int s = 0; s < 2; s++) {
                int now = r.enemies().enemyHealth(s);
                if (now < health[s]) {
                    assertEquals(4, health[s] - now);
                    hits[s]++;
                }
                health[s] = now;
            }
            if (slots.view().stream().anyMatch(e -> e.type() == EntityRomConstants.ENTITY_GOPONGA_FLOWER_PROJECTILE))
                sawShot = true;
            sawFirstDeathFlag |= (r.outbox().consumePendingRoomStatusMask() & 0x20) != 0;
        }
        assertTrue(sawShot);
        assertEquals(3, hits[0]);
        assertEquals(3, hits[1]);
        assertTrue(sawFirstDeathFlag);
        assertEquals(EntityStatus.DISABLED, slots.get(0).status());
        assertEquals(EntityStatus.DISABLED, slots.get(1).status());
    }
}
