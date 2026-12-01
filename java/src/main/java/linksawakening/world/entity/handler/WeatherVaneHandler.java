package linksawakening.world.entity.handler;

import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.event.LinkMotionBlockRequest;
import linksawakening.world.entity.event.WeatherVaneShift;

/** Outdoor branch of FlyingRoosterEventsEntityHandler ($19:51D2). */
final class WeatherVaneHandler {
    private static final int SHIFT_FRAMES = 0x40;
    private int pushFrames;
    private boolean moving;
    private int startY;
    private EntitySpriteDefinition sprite;

    static void install(EntityHandlerRegistry registry) {
        var handler = new WeatherVaneHandler();
        registry.registerTick(0xDC, EntityTickStage.PHASE_4_BEFORE_FOLLOWER, handler::tick);
    }

    private boolean tick(EntityFrameExecution frame) {
        var slotState = frame.slotFrame();
        if (frame.roomInspection().entityRoomId() != 0x92 || slotState.status() != EntityStatus.ACTIVE) return true;
        var entity = slotState.updated();
        int slot = entity.slot();
        if ((frame.roomInspection().entityRoomStatus() & 0x20) != 0) {
            frame.lifecycle().disableEntityWithoutPersistence(slot);
            return false;
        }
        if (!frame.gates().handlerInteractive()) return true;
        if (!moving) {
            int dx = frame.inputs().linkEntityX() - entity.x();
            int dy = frame.inputs().linkEntityY() - entity.y();
            if (frame.pickups().powerBraceletLevel() < 2
                    || dx < -8
                    || dx >= 8
                    || dy < -16
                    || dy >= 16
                    || frame.inputs().romCollisionType() == 0
                    || frame.inputs().romLinkDirection() != 2) {
                pushFrames = 0;
                return true;
            }
            if (++pushFrames < 0x18) return true;
            moving = true;
            startY = entity.y();
            var rectangle = RomSymbols.Data_019_51AD;
            sprite = frame.sprites().decodeRectangle(entity.type(), rectangle.bank(), rectangle.address(), 1, 4);
            frame.slot().setTransitionCountdown(slot, SHIFT_FRAMES);
            frame.emit(WeatherVaneShift.START);
            TradeNpcSupport.noiseSfx(frame, entity, 0x11);
        }
        frame.emit(new LinkMotionBlockRequest(slot));
        int remaining = frame.slot().transitionCountdown(slot);
        if (remaining == 0) {
            frame.emit(WeatherVaneShift.FINISH);
            frame.story().orCurrentRoomStatus(slot, 0x20);
            TradeNpcSupport.jingle(frame, entity, 0x23);
            frame.lifecycle().disableEntityWithoutPersistence(slot);
            return false;
        }
        // The first frame also applies the signed $FC subpixel speed.
        int elapsed = SHIFT_FRAMES - remaining + 1;
        entity = entity.withPosition(entity.x(), startY + ((-4 * elapsed) >> 4));
        slotState.updated(frame.sprites().present(entity, sprite, 0));
        return true;
    }
}
