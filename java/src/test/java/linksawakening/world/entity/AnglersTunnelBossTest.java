package linksawakening.world.entity;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_CUE_BALL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomTables;
import linksawakening.testing.RequiresRom;
import linksawakening.testing.TestRom;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.room.ChestContentsTable;
import org.junit.jupiter.api.Test;

@RequiresRom
final class AnglersTunnelBossTest {
    private int frame;

    private RoomEntityRuntime room(int id) throws Exception {
        Rom rom;
        try (var input = TestRom.open()) {
            rom = Rom.of(input.readAllBytes());
        }
        var snapshot = new EntityRoomLoader(rom).load(EntityRoomLoader.RoomTable.INDOORS_A, id, 0, 3);
        var runtime = new RoomEntityRuntimeBuilder(snapshot)
                .indoorRoom(true)
                .spriteHandlers(new EntitySpriteHandlerCatalog(rom))
                .enemyCombatTables(new RomEnemyCombatTables(rom))
                .chestContentsTable(new ChestContentsTable(rom))
                .romTables(RomTables.load(rom))
                .rom(rom)
                .build();
        runtime.configuration().setEntityMapId(3);
        runtime.configuration().setEntityRoomId(id);
        return runtime;
    }

    private void tick(RoomEntityRuntime runtime) {
        runtime.tick(EntityTestFrames.frame(runtime, frame++ & 255, 0x50, 0x68, () -> 0));
    }

    private void strike(RoomEntityRuntime runtime, RoomEntity boss, int linkX, int bladeX, int bladeY) {
        runtime.combat()
                .resolveCombat(new EntityVerticalContactFrame(
                        frame & 255,
                        linkX,
                        boss.y(),
                        false,
                        true,
                        true,
                        bladeX,
                        4,
                        bladeY,
                        4,
                        new EnemyAttackContext(1, false, false, false, false)));
    }

    @Test
    void cueBallTurnsAtTheArenaWallAndTakesEightSwordDamageBeforeClearingTheRoom() throws Exception {
        var r = room(0x64);
        var slots = r.inspection().slots();
        assertEquals(ENTITY_CUE_BALL, slots.get(0).type());
        assertEquals(0x20, slots.get(0).x());
        assertEquals(0x28, slots.get(0).y());
        tick(r);
        for (int i = 0; i < 80 && r.enemies().transitionCountdown(0) == 0; i++) tick(r);
        assertEquals(0x15, r.enemies().transitionCountdown(0));
        assertEquals(0x7F, slots.get(0).x());
        RoomEntity e = slots.get(0);
        strike(r, e, e.x() + 16, e.x() + 8, e.y() + 8);
        assertEquals(8, r.enemies().enemyHealth(0));
        for (int i = 0; i < 17; i++) tick(r);
        int hits = 0;
        for (int i = 0; i < 2000 && slots.get(0).status() == EntityStatus.ACTIVE; i++) {
            e = slots.get(0);
            int before = r.enemies().enemyHealth(0);
            strike(r, e, e.x() - 16, e.x() + 8, e.y() + 8);
            boolean hit = r.enemies().enemyHealth(0) < before;
            if (hit) hits++;
            tick(r);
            if (hit && hits == 1) {
                assertEquals(0x58, r.enemies().transitionCountdown(0));
                assertEquals(7, r.enemies().enemyHealth(0));
            }
        }
        assertEquals(8, hits);
        assertEquals(EntityStatus.DYING, slots.get(0).status());
        assertEquals(0xA0, r.enemies().transitionCountdown(0));
        for (int i = 0; i < 0xA0; i++) tick(r);
        assertEquals(0xC0, r.enemies().transitionCountdown(0));
        for (int i = 0; i < 0xC0; i++) tick(r);
        assertTrue(!slots.get(0).loaded());
        assertEquals(0x20, r.outbox().consumePendingRoomStatusMask());
    }

    @Test
    void anglerUsesTheLureHitboxSpawnsAllThreeChildrenAndDropsOneHeart() throws Exception {
        var r = room(0xFF);
        r.configuration().setGroundInteractionSideScrolling(true);
        var slots = r.inspection().slots();
        tick(r);
        RoomEntity boss = slots.get(0);
        assertEquals(EntityRomConstants.ENTITY_ANGLER_FISH, boss.type());
        assertEquals(10, r.enemies().enemyHealth(0));
        strike(r, boss, 0x50, boss.x() + 8, boss.y() + 8);
        assertEquals(10, r.enemies().enemyHealth(0));
        strike(r, boss, 0x50, boss.x() - 8, boss.y() - 8);
        assertEquals(9, r.enemies().enemyHealth(0));
        var dialogs = new ArrayList<DialogRequest>();
        boolean rock = false, bubble = false, fry = false, charge = false;
        for (int i = 0; i < 1100; i++) {
            tick(r);
            dialogs.addAll(r.outbox().consumePendingDialogRequests());
            if (r.enemies().transitionCountdown(0) == 0x80) charge = true;
            for (int slot = 1; slot <= 4; slot++) {
                RoomEntity child = slots.get(slot);
                if (!child.loaded() || child.type() != boss.type()) continue;
                if (child.spriteDefinition().shape() == EntitySpriteDefinition.Shape.SINGLE) bubble = true;
                else if (r.enemies().enemyHealth(slot) == 0) fry = true;
                else rock = true;
            }
        }
        assertTrue(charge && rock && bubble && fry);
        assertEquals(0x19, r.outbox().consumePendingMusicTrack());
        assertEquals(List.of(new DialogRequest(0, 0xB2)), dialogs);
        int hits = 1;
        for (int i = 0; i < 400 && slots.get(0).status() == EntityStatus.ACTIVE; i++) {
            boss = slots.get(0);
            int before = r.enemies().enemyHealth(0);
            strike(r, boss, 0x50, boss.x() - 8, boss.y() - 8);
            if (r.enemies().enemyHealth(0) < before) hits++;
            tick(r);
        }
        assertEquals(10, hits);
        assertEquals(255, r.enemies().transitionCountdown(0));
        for (int i = 0; i < 255; i++) tick(r);
        assertEquals(EntityStatus.DISABLED, slots.get(0).status());
        var hearts = slots.view().stream()
                .filter(e -> e.type() == EntityRomConstants.ENTITY_HEART_CONTAINER)
                .toList();
        assertEquals(1, hearts.size());
        assertEquals(boss.x(), hearts.getFirst().x());
        assertEquals(boss.y(), hearts.getFirst().y());
    }
}
