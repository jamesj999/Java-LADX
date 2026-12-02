package linksawakening.world.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.testing.TestRoms;
import linksawakening.world.entity.event.RoomObjectChange;
import org.junit.jupiter.api.Test;

@linksawakening.testing.RequiresRom
final class EntityRuntimeKanaletTest extends EntityRuntimeTestSupport {

    @Test
    void kanaletKnightAndMadBomberUseNonPersistentGoldenLeafDrops() {
        RoomEntityRuntime knightRuntime = new RoomEntityRuntimeBuilder(snapshot(new RoomEntityBuilder()
                        .sourceLoadOrder(3)
                        .type(0x51)
                        .at(0x40, 0x50)
                        .spriteDefinition(EntitySpriteDefinition.unsupported(0x51))
                        .build()))
                .indoorRoom(true)
                .build();
        EntityRuntimeFixture.debug(knightRuntime).setEntityMapIdForTest(0x14);
        knightRuntime.tick(EntityTestFrames.frame(knightRuntime, 0, 0, 0, () -> 0));
        assertEquals(0xFF, knightRuntime.inspection().snapshot().slots().get(0).sourceLoadOrder());
        assertEquals(0x3C, EntityRuntimeFixture.inspection(knightRuntime).droppedItemForTest(0));

        RoomEntityRuntime bomberRuntime = new RoomEntityRuntimeBuilder(snapshot(new RoomEntityBuilder()
                        .sourceLoadOrder(2)
                        .type(0x93)
                        .at(0x40, 0x50)
                        .spriteDefinition(EntitySpriteDefinition.unsupported(0x93))
                        .build()))
                .indoorRoom(false)
                .build();
        bomberRuntime.tick(EntityTestFrames.frame(bomberRuntime, 0, 0, 0, () -> 0));
        assertEquals(0xFF, bomberRuntime.inspection().snapshot().slots().get(0).sourceLoadOrder());
        assertEquals(0x3C, EntityRuntimeFixture.inspection(bomberRuntime).droppedItemForTest(0));
    }

    @Test
    void kanaletRoomEventDropsGoldenLeafInsteadOfDungeonKey() {
        RoomEntityRuntime runtime =
                new RoomEntityRuntimeBuilder(snapshot()).indoorRoom(true).build();
        EntityRuntimeFixture.debug(runtime).setEntityMapIdForTest(0x14);

        int slot = runtime.spawns().spawnRoomEventKeyDrop();

        RoomEntity leaf = runtime.inspection().snapshot().slots().get(slot);
        assertEquals(0x3C, leaf.type());
        assertEquals(0x28, leaf.x());
        assertEquals(0x3C, leaf.y());
        assertEquals(0x70, leaf.z());
        assertEquals(-1, leaf.sourceLoadOrder());
    }

    @Test
    void kanaletKnightTerminalDeathActuallySpawnsTheGoldenLeaf() throws IOException {
        byte[] rom = loadRom();
        EntitySpriteHandlerCatalog catalog = new EntitySpriteHandlerCatalog(TestRoms.partial(rom));
        RomEnemyCombatTables tables = new RomEnemyCombatTables(linksawakening.world.entity.EntityRomTestData.view(rom));
        RoomEntity knight = new RoomEntityBuilder()
                .slot(15)
                .sourceLoadOrder(3)
                .type(0x51)
                .at(0x44, 0x58)
                .status(EntityStatus.DYING)
                .spriteDefinition(catalog.forEntityType(0x51, EntityRoomLoader.RoomTable.INDOORS_B, -1))
                .build();
        RoomEntityRuntime runtime = new RoomEntityRuntimeBuilder(snapshotAt(knight))
                .indoorRoom(true)
                .randomByteSupplier(() -> 0)
                .spriteHandlers(catalog)
                .enemyCombatTables(tables)
                .build();
        runtime.configuration()
                .setEnemyDropResolver(new EnemyDropResolver(linksawakening.world.entity.EntityRomTestData.view(rom)));
        EntityRuntimeFixture.debug(runtime).setEntityMapIdForTest(0x14);

        runtime.tick(EntityTestFrames.frame(runtime, 0, 0, 0, () -> 0));

        RoomEntity leaf = runtime.inspection().snapshot().slots().stream()
                .filter(entity -> entity.loaded() && entity.type() == 0x3C)
                .findFirst()
                .orElseThrow();
        assertEquals(0x44, leaf.x());
        assertEquals(0x58, leaf.y());
        assertEquals(0, runtime.outbox().consumePendingClearedEntityMask());
    }

    @Test
    void onlyFirstKanaletWallPassesTheLeafToItsSwordMoblin() {
        RoomEntityRuntime runtime = new RoomEntityRuntimeBuilder(snapshot(
                        new RoomEntityBuilder()
                                .sourceLoadOrder(0)
                                .type(0x94)
                                .at(0x28, 0x40)
                                .spriteDefinition(EntitySpriteDefinition.unsupported(0x94))
                                .spriteVariant(-1)
                                .build(),
                        new RoomEntityBuilder()
                                .slot(1)
                                .sourceLoadOrder(1)
                                .type(0x94)
                                .at(0x78, 0x40)
                                .spriteDefinition(EntitySpriteDefinition.unsupported(0x94))
                                .spriteVariant(-1)
                                .build()))
                .indoorRoom(true)
                .build();
        EntityRuntimeFixture.debug(runtime).setEntityMapIdForTest(0x14);
        EntityRuntimeFixture.debug(runtime).setEnemyIgnoreHitsCountdownForTest(0, 0x0A);
        EntityRuntimeFixture.debug(runtime).setEnemyIgnoreHitsCountdownForTest(1, 0x0A);

        runtime.tick(EntityTestFrames.frame(runtime, 0, 0, 0, () -> 0));

        List<RoomEntity> moblins = runtime.inspection().snapshot().slots().stream()
                .filter(entity -> entity.loaded() && entity.type() == 0x14)
                .toList();
        assertEquals(2, moblins.size());
        assertTrue(moblins.stream().anyMatch(entity -> entity.x() == 0x28 && entity.y() == 0x48));
        assertTrue(moblins.stream().anyMatch(entity -> entity.x() == 0x78 && entity.y() == 0x48));
        for (RoomEntity moblin : moblins) {
            assertEquals(0xFF, moblin.sourceLoadOrder());
            assertEquals(
                    moblin.x() == 0x28 ? 0x3C : 0,
                    EntityRuntimeFixture.inspection(runtime).droppedItemForTest(moblin.slot()));
        }
        assertEquals(
                EntityStatus.DISABLED,
                runtime.inspection().snapshot().slots().get(0).status());
        assertEquals(
                EntityStatus.DISABLED,
                runtime.inspection().snapshot().slots().get(1).status());
    }

    @Test
    void completedKanaletWallRoomUnloadsWallsWithoutSpawningMoblins() {
        RoomEntityRuntime runtime = new RoomEntityRuntimeBuilder(snapshot(new RoomEntityBuilder()
                        .sourceLoadOrder(0)
                        .type(0x94)
                        .at(0x28, 0x40)
                        .spriteDefinition(EntitySpriteDefinition.unsupported(0x94))
                        .spriteVariant(-1)
                        .build()))
                .indoorRoom(true)
                .build();
        EntityRuntimeFixture.debug(runtime).setEntityMapIdForTest(0x14);
        EntityRuntimeFixture.debug(runtime).setEntityRoomStatusForTest(0x10);
        EntityRuntimeFixture.debug(runtime).setEnemyIgnoreHitsCountdownForTest(0, 0x0A);

        runtime.tick(EntityTestFrames.frame(runtime, 0, 0, 0, () -> 0));

        assertFalse(runtime.inspection().snapshot().slots().stream()
                .anyMatch(entity -> entity.loaded() && entity.type() == 0x14));
        assertEquals(
                EntityStatus.DISABLED,
                runtime.inspection().snapshot().slots().get(0).status());
    }

    @Test
    void kanaletWallWaitsForAFreeSlotBeforeBreaking() {
        List<RoomEntity> entities = new ArrayList<>();
        entities.add(new RoomEntityBuilder()
                .sourceLoadOrder(0)
                .type(0x94)
                .at(0x28, 0x40)
                .spriteDefinition(EntitySpriteDefinition.unsupported(0x94))
                .spriteVariant(-1)
                .build());
        for (int slot = 1; slot < EntityRoomLoader.MAX_ENTITIES; slot++) {
            entities.add(new RoomEntityBuilder()
                    .slot(slot)
                    .sourceLoadOrder(slot)
                    .type(0xFF)
                    .at(0x20, 0x20)
                    .spriteDefinition(EntitySpriteDefinition.unsupported(0xFF))
                    .spriteVariant(-1)
                    .build());
        }
        RoomEntityRuntime runtime = new RoomEntityRuntimeBuilder(new RoomEntitySnapshot(entities))
                .indoorRoom(true)
                .build();
        EntityRuntimeFixture.debug(runtime).setEntityMapIdForTest(0x14);
        EntityRuntimeFixture.debug(runtime).setEnemyIgnoreHitsCountdownForTest(0, 0x0A);

        runtime.tick(EntityTestFrames.frame(runtime, 0, 0, 0, () -> 0));

        assertEquals(
                EntityStatus.ACTIVE,
                runtime.inspection().snapshot().slots().get(0).status());
        assertFalse(runtime.inspection().snapshot().slots().stream()
                .anyMatch(entity -> entity.loaded() && entity.type() == 0x14));
    }

    @Test
    void bombExplosionTriggersTheKanaletWallMoblinHandler() throws IOException {
        byte[] rom = loadRom();
        EntitySpriteHandlerCatalog catalog = new EntitySpriteHandlerCatalog(TestRoms.partial(rom));
        RomEnemyCombatTables tables = new RomEnemyCombatTables(linksawakening.world.entity.EntityRomTestData.view(rom));
        RoomEntity wall = new RoomEntityBuilder()
                .sourceLoadOrder(0)
                .type(0x94)
                .at(0x48, 0x4F)
                .spriteDefinition(catalog.forEntityType(0x94, EntityRoomLoader.RoomTable.INDOORS_B, 0x14))
                .spriteVariant(-1)
                .build();
        RoomEntityRuntime runtime = new RoomEntityRuntimeBuilder(snapshot(wall))
                .indoorRoom(true)
                .randomByteSupplier(() -> 0)
                .spriteHandlers(catalog)
                .enemyCombatTables(tables)
                .build();
        EntityRuntimeFixture.debug(runtime).setEntityMapIdForTest(0x14);
        int bombSlot = runtime.spawns().spawnBomb(0x40, 0x50, 0, 0);
        EntityRuntimeFixture.debug(runtime).setBombTransitionCountdownForTest(bombSlot, 0x13);

        runtime.tick(EntityTestFrames.frame(runtime, 0, 0, 0, () -> 0));

        RoomEntity moblin = runtime.inspection().snapshot().slots().stream()
                .filter(entity -> entity.loaded() && entity.type() == 0x14)
                .findFirst()
                .orElseThrow();
        assertEquals(
                List.of(new RoomObjectChange(0x34, 0x91)),
                runtime.outbox().consumeRoomObjectChanges());
        assertTrue(runtime.inspection().snapshot().loadedEntities().stream()
                .anyMatch(e -> e.type() == 0x05 && e.x() == wall.x() && e.y() == wall.y()));
        assertEquals(0x48, moblin.x());
        assertEquals(0x57, moblin.y());
        assertEquals(0x3C, EntityRuntimeFixture.inspection(runtime).droppedItemForTest(moblin.slot()));
    }
}
