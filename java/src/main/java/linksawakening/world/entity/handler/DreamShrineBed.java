package linksawakening.world.entity.handler;

import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.event.DungeonWarpRequest;
import linksawakening.world.entity.event.LinkMotionBlockRequest;
import linksawakening.world.entity.event.WarpDestination;

/** Bank $15:7CF8. Press into the bedside from the left to enter the dream. */
final class DreamShrineBed {
    private int sleepFrame;

    static void install(EntityHandlerRegistry registry) {
        registry.registerTick(0x83, EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES, f -> registry.motion(
                        DreamShrineBed.class, DreamShrineBed::new)
                .advance(f));
    }

    private boolean advance(EntityFrameExecution f) {
        var e = f.slotFrame().entity();
        if (e.status() == EntityStatus.INIT) {
            sleepFrame = 0;
            f.requestMusic(0x24);
            f.replaceEntity(EntitySnapshots.withStatus(e, EntityStatus.ACTIVE));
        }
        int x = f.inputs().linkEntityX();
        int y = f.inputs().linkEntityY();
        if (sleepFrame == 0) {
            if (!f.gates().handlerInteractive()
                    || ((x - e.x() + 14) & 255) >= 28
                    || ((y - e.y() + 12) & 255) >= 24
                    || f.inputs().romLinkDirection() != 0
                    || f.inputs().collisionType() == 0) return false;
            f.requestMusic(0x1E);
            f.story().setScriptedInteractionLocked(true);
            f.emit(new LinkMotionBlockRequest(e.slot(), 0, 0, 0, LinkMotionBlockRequest.Effect.BED_JUMP));
        }
        sleepFrame++;
        if (sleepFrame > 1 && !f.inputs().linkAirborne()) {
            f.emit(new LinkMotionBlockRequest(
                    e.slot(), 0, 0, sleepFrame <= 0x21 ? 1 : 0, LinkMotionBlockRequest.Effect.DREAM_SLEEP));
        }
        if (sleepFrame == 1 + 0xA0) {
            f.emit(new DungeonWarpRequest(
                    e.slot(), new WarpDestination(f.roomInspection().entityMapId(), 0xCE, 0x50, 0x7C)));
            f.lifecycle().disableEntityWithoutPersistence(e.slot());
        }
        return false;
    }
}
