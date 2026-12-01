package linksawakening.world.entity.handler;

import linksawakening.vfx.TransientVfxType;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntityLinkCollisionRules;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.RoomEntityCombatRules;
import linksawakening.world.entity.event.HoleFilled;
import linksawakening.world.entity.event.LinkMotionBlockRequest;
import linksawakening.world.entity.event.TransientVfxRequest;
import linksawakening.world.entity.motion.RomVectorMath;

/** Bank $07:510C. Each of the four ROM rooms loads exactly one filler. */
final class HoleFillerHandler {
    private static final int[] DX = {1, -1, 0, 0};
    private static final int[] DY = {0, 0, -1, 1};
    private final int[] fractionX = new int[RoomEntity.SLOT_COUNT];
    private final int[] fractionY = new int[RoomEntity.SLOT_COUNT];
    private int pushFrames;
    private int travelDirection = -1;
    private int queuedDirection;
    private int previousButtons;
    private int variant;

    static void install(EntityHandlerRegistry registry) {
        var handler = new HoleFillerHandler();
        registry.registerTick(0xB1, EntityTickStage.PHASE_4_BEFORE_FOLLOWER, 0, handler::advance);
    }

    private boolean advance(EntityFrameExecution frame) {
        var slot = frame.slotFrame();
        slot.applyGenericGroundInteraction(false);
        if (slot.wasInitializing() || slot.status() != EntityStatus.ACTIVE) return true;
        var entity = slot.updated();
        int held = frame.link().linkPressedButtonsMask() & 15;
        int pressed = held & ~previousButtons;
        previousButtons = held;
        if (!frame.gates().handlerInteractive()) return true;
        entity = EntitySnapshots.withVariant(entity, variant);
        slot.updated(entity);
        variant = (frame.inputs().frame() >>> 4) & 1;
        if (travelDirection < 0) {
            int x = frame.inputs().linkEntityX(), y = frame.inputs().linkEntityY();
            if (!RoomEntityCombatRules.overlapsLink(entity, x, y)) {
                pushFrames = 0;
                return true;
            }
            frame.background()
                    .requestLinkPush(
                            entity,
                            held == 0 ? EntityLinkCollisionRules.STANDARD_PUSH : EntityLinkCollisionRules.PUSHING);
            if (held == 0) pushFrames = 0;
            else if (++pushFrames == 16) {
                travelDirection = TradeNpcSupport.directionToLink(entity, x, y) ^ 1;
                queuedDirection = travelDirection;
            }
            return true;
        }
        frame.emit(new LinkMotionBlockRequest(entity.slot(), 0, 0, 1));
        if (pressed != 0) {
            int direction = Integer.numberOfTrailingZeros(pressed);
            if ((queuedDirection ^ direction) != 1) queuedDirection = direction;
        }
        int x = RomVectorMath.addSpeedToPosition(entity.x(), DX[travelDirection] * 8, fractionX, entity.slot());
        int y = RomVectorMath.addSpeedToPosition(entity.y(), DY[travelDirection] * 8, fractionY, entity.slot());
        slot.updated(entity.withPosition(x, y));
        boolean stopped = false;
        if ((((x - 8) | y) & 15) == 0) {
            travelDirection = queuedDirection;
            var next = entity.withPosition((x + DX[travelDirection] * 16) & 255, (y + DY[travelDirection] * 16) & 255);
            int physics = frame.background().objectQuery().sampleOrAbsent(next).physicsFlag();
            stopped = physics != 0x0B && physics != 0x50 && physics != 0x51;
            frame.emit(new HoleFilled(((y - 16) & 0xF0) | (((x - 8) & 255) >>> 4), stopped));
        }
        TradeNpcSupport.jingle(frame, entity, stopped ? 0x2F : 0x3E);
        if (stopped) {
            frame.emit(new TransientVfxRequest(TransientVfxType.POOF, entity.x(), entity.y() - entity.z()));
            frame.lifecycle().disableEntityWithoutPersistence(entity.slot());
            return false;
        }
        return true;
    }
}
