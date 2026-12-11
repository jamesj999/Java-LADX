package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_BIG_FAIRY;

import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityTickStage;

/** Wing frames and Z inertia from the Color Dungeon branch at $36:505F. */
final class FairyQueenPresentation {
    private int inertia;
    private int height;

    static void install(EntityHandlerRegistry registry) {
        registry.registerTick(
                ENTITY_BIG_FAIRY, EntityTickStage.PHASE_2_AFTER_RECOIL_APPLICATION, 4, frame -> frame.motion(
                                FairyQueenPresentation.class, FairyQueenPresentation::new)
                        .tick(frame));
    }

    private boolean tick(EntityFrameExecution frame) {
        var room = frame.roomInspection();
        if (!room.indoorRoom() || room.entityMapId() != 0xFF || room.entityRoomId() != 1) return true;

        var visit = frame.slotFrame();
        if (visit.wasInitializing()) {
            inertia = 0;
            height = 0x10 << 4;
        }
        inertia++;
        height += (inertia & 0x40) == 0 ? -2 : 2;
        var entity = visit.updated().withSpriteVariant((frame.inputs().frame() >>> 3) & 1);
        visit.updated(EntitySnapshots.withZ(entity, height >>> 4));
        return true;
    }
}
