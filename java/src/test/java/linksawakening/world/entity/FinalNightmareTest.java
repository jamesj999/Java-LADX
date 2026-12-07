package linksawakening.world.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import linksawakening.testing.RequiresRom;
import org.junit.jupiter.api.Test;

@RequiresRom
class FinalNightmareTest {
    @Test
    void realArenaThroughEndingStairs() throws Exception {
        var r = DungeonBossRooms.load(8, 0x74);
        try (var input = linksawakening.testing.TestRom.open()) {
            var loader = new linksawakening.world.room.RoomLoader(linksawakening.rom.Rom.of(input.readAllBytes()));
            var warp = loader.loadIndoor(8, 0x73, new int[8][4]).warps().getFirst();
            assertEquals(0x74, warp.destRoom());
            var objects = loader.loadIndoor(8, 0x74, new int[8][4]).roomObjectsArea();
            r.configuration()
                    .setObjectQuery(
                            e -> new RoomEntityObjectSample(objects[0x11 + (e.x() >> 4) + (e.y() & 0xF0)], 0, 0, 0));
        }
        var slots = r.inspection().slots();
        assertEquals(0xE6, slots.get(0).type());
        var rng = new java.util.Random(74);
        int lastForm = -1;
        var dialogs = new java.util.ArrayList<Integer>();
        boolean chased = false;
        var visibleForms = new java.util.BitSet(6);
        for (int n = 0; n < 22000; n++) {
            var boss = slots.get(0);
            var machine = n == 0
                    ? null
                    : r.execution().motion(FinalNightmare.class, () -> {
                        throw new AssertionError();
                    });
            int form = machine == null ? 0 : machine.read8(0xD219);
            int state = machine == null ? 0 : machine.read8(0xC290);
            if (form >= 1
                    && boss.loaded()
                    && boss.spriteVariant() >= 0
                    && boss.spriteDefinition().supported()) visibleForms.set(form);
            if (form != lastForm) {
                assertEquals(lastForm + 1, form);
                if (form >= 2) {
                    // Post-transition values sampled independently by tools/final-nightmare/checkpoints.py.
                    assertEquals(form == 3 ? 0x31 : 0x40, machine.read8(0xC2E0));
                    assertEquals(0xE8 + form * 2, machine.read8(0xC195));
                }
                lastForm = form;
            }
            int x = 80, y = 100, sx = 0, sy = 0;
            boolean sword = false;
            if (form == 1 && n % 16 == 0) r.spawns().spawnMagicPowderSprinkle(boss.x() - 14, boss.y() - boss.z(), 0, 0);
            if (form == 2) {
                x = boss.x();
                y = Math.min(120, boss.y() + 48);
                sx = x + 8;
                sy = y - 10;
                sword = true;
            }
            if (form == 3) {
                int index = (machine.read8(0xC3D0) - 0x2E) & 127;
                sx = machine.read8(0xD000 + index) + 8;
                sy = machine.read8(0xD100 + index) + 8;
                sword = n % 12 < 4;
            }
            if (form == 4) {
                sx = boss.x() + 8;
                sy = boss.y() + 8;
                sword = state < 11 && n % 12 < 4;
                chased |= state == 11;
                if (state == 11 && n % 12 == 0) r.spawns().spawnMagicRodFireball(boss.x() - 8, boss.y(), 0, 0);
            }
            if (form == 5 && boss.loaded() && n % 8 == 0) r.spawns().spawnArrow(boss.x(), boss.y() + 8, 0, 2);
            if (form == 5 && !boss.loaded() && n % 256 >= 64) y = 48;
            var input = EntityTestFrames.frame(r, n & 255, x, y, () -> rng.nextInt(256)).toBuilder()
                    .swordCollisionActive(sword)
                    .swordX(sx & 255)
                    .swordY(sy & 255)
                    .swordWidth(8)
                    .swordHeight(8)
                    .build();
            r.combat()
                    .resolveCombat(new EnemyCombatFrame(
                            n & 255,
                            x,
                            y,
                            false,
                            0,
                            true,
                            sword,
                            sx & 255,
                            8,
                            sy & 255,
                            8,
                            new EnemyAttackContext(2, false, false, form == 4, false)));
            r.tick(input);
            r.outbox().consumePendingDialogRequests().forEach(d -> dialogs.add(d.globalDialogId()));
            if (r.inspection().endingReached()) {
                assertTrue(chased);
                assertEquals(5, visibleForms.cardinality(), "Expected visible sprites for every combat form");
                assertEquals(5, lastForm);
                assertEquals(java.util.List.of(0xF5, 0xF6, 0xD7), dialogs);
                return;
            }
        }
        fail("Ending stairs never completed, form " + lastForm);
    }
}
