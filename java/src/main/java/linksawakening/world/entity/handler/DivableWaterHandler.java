package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_DIVABLE_WATER;

import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.event.DungeonWarpRequest;
import linksawakening.world.entity.event.LinkMotionBlockRequest;
import linksawakening.world.entity.event.WarpDestination;

/** DivableWaterEntityHandler ($19:4847), shared by both D5 tunnels and the fisherman. */
final class DivableWaterHandler {
    static void install(EntityHandlerRegistry registry, Rom rom) {
        registry.registerTick(
                ENTITY_DIVABLE_WATER, EntityTickStage.PHASE_4_BEFORE_FOLLOWER, 0, frame -> advance(frame, rom));
    }

    private static boolean advance(EntityFrameExecution frame, Rom rom) {
        var slotFrame = frame.slotFrame();
        slotFrame.applyGenericGroundInteraction(false);
        if (slotFrame.status() != EntityStatus.ACTIVE
                || slotFrame.wasInitializing()
                || !frame.gates().handlerInteractive()) return true;
        var entity = slotFrame.entity();
        int slot = entity.slot();
        int countdown = frame.slot().transitionCountdown(slot);
        var link = frame.inputs().projectileLinkState();
        if (countdown == 0) {
            if (link.motionState() == 1
                    && link.physicsModifier() != 0
                    && ((link.x() - entity.x() + 12) & 255) < 24
                    && ((link.y() - entity.y() + 12) & 255) < 24) {
                frame.slot().setTransitionCountdown(slot, 0x10);
            }
            return true;
        }
        frame.emit(new LinkMotionBlockRequest(slot));
        if (countdown != 1) return true;
        var address = frame.roomInspection().entityRoomId() == 0xEA
                ? RomSymbols.FisherUnderBridgeWarpData
                : link.x() < 0x30 ? RomSymbols.CatfishMawSwimWarpDataLeft : RomSymbols.CatfishMawSwimWarpDataRight;
        var data = rom.u8Table(address, 5);
        int tile = ((link.y() - 8) & 0xF0) | (link.x() >>> 4);
        frame.emit(
                new DungeonWarpRequest(slot, new WarpDestination(data[0], data[1], data[2], data[3], data[4], tile)));
        frame.lifecycle().disableEntityWithoutPersistence(slot);
        return false;
    }
}
