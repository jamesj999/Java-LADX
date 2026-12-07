package linksawakening.world.entity.handler;

import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.RoomEntityCombatRules;
import linksawakening.world.entity.event.RoomObjectChange;
import linksawakening.world.entity.event.SideViewPlatformLinkRequest;
import linksawakening.world.entity.motion.RomVectorMath;

/** Paired counterweights, bank $07:61D2. The partner is selected by ROM placement order. */
final class SideViewWeightHandler {
    private static final int TYPE = 0xA6;
    private final int[] speed = new int[RoomEntity.SLOT_COUNT];
    private final int[] fraction = new int[RoomEntity.SLOT_COUNT];
    private final int[] driven = new int[RoomEntity.SLOT_COUNT];

    static void install(EntityHandlerRegistry registry) {
        var handler = new SideViewWeightHandler();
        registry.registerInitializer(TYPE, (e, random) -> handler.reset(e.slot()));
        registry.registerTick(TYPE, EntityTickStage.PHASE_2_BEFORE_RECOIL, 0, handler::advance);
    }

    private void reset(int slot) {
        speed[slot] = fraction[slot] = driven[slot] = 0;
    }

    private boolean advance(EntityFrameExecution frame) {
        var state = frame.slotFrame();
        if (state.wasInitializing()
                || state.status() != EntityStatus.ACTIVE
                || !frame.gates().handlerInteractive()) return true;
        var weight = state.entity();
        int slot = weight.slot();
        int y = RomVectorMath.addSpeedToPosition(weight.y(), speed[slot], fraction, slot);
        var moved = weight.withPosition(weight.x(), y);
        state.updated(moved);
        int linkY = frame.inputs().linkEntityY();
        boolean standing = (frame.link().currentLinkSpeedY() & 0x80) == 0
                && (byte) (linkY - y + 8) < 0
                && RoomEntityCombatRules.overlapsLink(weight, frame.inputs().linkEntityX(), linkY, 8, 8, 2, 8);
        if (standing) frame.emit(new SideViewPlatformLinkRequest(slot, 0, y - 16, 2, true, false));

        for (var partner : frame.entities()) {
            if (!partner.loaded()
                    || partner.type() != TYPE
                    || partner.sourceLoadOrder() != (weight.sourceLoadOrder() ^ 1)) continue;
            int target = driven[slot];
            if (target == 0) {
                driven[partner.slot()] = standing ? -16 : 0;
                if (standing) target = 16;
            }
            if (target == 0 || (frame.inputs().frame() & 1) == 0) speed[slot] += Integer.compare(target, speed[slot]);
            if (target != 0 && frame.inputs().backgroundCollision().blocks(moved, target < 0 ? 2 : 3, moved.x(), y)) {
                speed[slot] = speed[partner.slot()] = 0;
            }
            // The handler draws at the cached pre-move coordinate.
            if ((weight.y() & 15) == 0 && speed[slot] != 0) {
                int location = ((weight.y() - 16) & 0xF0) | ((weight.x() - 8) >> 4);
                frame.emit(new RoomObjectChange(location, speed[slot] > 0 ? 0x4D : 0x04));
            }
            break;
        }
        return true;
    }
}
