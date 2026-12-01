package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_HIDING_SLIME_KEY;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_KANALET_BOMBABLE_WALL;

import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityTickStage;

/** Bank $07:7198 assigns the leaf to the first wall in room load order. */
final class KanaletBombableWallHandler {
    static void install(EntityHandlerRegistry registry) {
        registry.registerTick(
                ENTITY_KANALET_BOMBABLE_WALL,
                EntityTickStage.PHASE_1_AFTER_SPAWN_GUARD,
                0,
                KanaletBombableWallHandler::tick);
    }

    private static boolean tick(EntityFrameExecution frame) {
        var wall = frame.slotFrame().entity();
        int slot = wall.slot();
        if (wall.sourceLoadOrder() == 0) {
            if ((frame.roomInspection().entityRoomStatus() & 0x10) != 0) {
                frame.lifecycle().disableEntityWithoutPersistence(slot);
                return false;
            }
            wall = EntitySnapshots.withSourceLoadOrder(wall, 0xFF);
            frame.slotFrame().entity(wall);
            frame.replaceEntity(wall);
            frame.lifecycle().setDroppedItemBySlot(slot, ENTITY_HIDING_SLIME_KEY);
        }
        if (frame.slot().ignoreHits(slot) != 0 && frame.enemySpawns().spawnKanaletWallMoblin(wall)) {
            frame.lifecycle().disableEntityWithoutPersistence(slot);
            return false;
        }
        return true;
    }
}
