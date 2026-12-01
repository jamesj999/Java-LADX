package linksawakening.world.entity.handler;

import linksawakening.vfx.TransientVfxType;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityLinkCollisionRules;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.RoomEntityCombatRules;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.entity.event.TransientVfxRequest;

/**
 * Bank-local NPC helpers shared by the trading-sequence handlers. Each method names the original routine;
 * the bank 07, 18 and 19 copies have the same instruction sequence apart from the documented exemptions.
 */
final class TradeNpcSupport {
    static final int DIRECTION_RIGHT = 0;
    static final int DIRECTION_LEFT = 1;
    static final int DIRECTION_UP = 2;
    static final int DIRECTION_DOWN = 3;

    private TradeNpcSupport() {}

    /** GetEntityXDistanceToLink_07 ($07:7E5D) {@code e}: right unless Link's X difference is negative. */
    static int xDirectionToLink(RoomEntity entity, int linkX) {
        return ((linkX - entity.x()) & 0x80) != 0 ? DIRECTION_LEFT : DIRECTION_RIGHT;
    }

    /** GetEntityYDistanceToLink_07 ($07:7E6D) {@code e}: up when Link's Y difference is negative. */
    static int yDirectionToLink(RoomEntity entity, int linkY) {
        return ((linkY - entity.y()) & 0x80) != 0 ? DIRECTION_UP : DIRECTION_DOWN;
    }

    /**
     * GetEntityDirectionToLink_07 ($07:7E7D) / _18: unsigned byte magnitudes, and the vertical
     * direction wins when {@code |dy| >= |dx|}.
     */
    static int directionToLink(RoomEntity entity, int linkX, int linkY) {
        int dx = (linkX - entity.x()) & 0xFF;
        int dy = (linkY - entity.y()) & 0xFF;
        int absX = (dx & 0x80) != 0 ? -dx & 0xFF : dx;
        int absY = (dy & 0x80) != 0 ? -dy & 0xFF : dy;
        return absY >= absX ? yDirectionToLink(entity, linkY) : xDirectionToLink(entity, linkX);
    }

    /**
     * func_007_7D43 ($07:7D43, window {@code $28}) and func_007_7D36 ($07:7D36, window {@code $38});
     * func_018_7D95 and func_019_7CF0 are the same test. {@code requireFacing} is false for the
     * types each bank exempts from the facing check (Bear in bank 07, Walrus in bank 18).
     */
    static boolean talkRequested(EntityFrameExecution frame, RoomEntity entity, int yWindow, boolean requireFacing) {
        return talkRequested(frame, entity, 0x14, yWindow, requireFacing);
    }

    static boolean talkRequested(
            EntityFrameExecution frame, RoomEntity entity, int yOffset, int yWindow, boolean requireFacing) {
        int linkX = frame.inputs().linkEntityX();
        int linkY = frame.inputs().linkEntityY();
        if (!EntityLinkCollisionRules.withinNpcTalkRange(entity, linkX, linkY, yOffset, yWindow)) return false;
        if (requireFacing
                && directionToLink(entity, linkX, linkY) != (frame.inputs().romLinkDirection() ^ 0x01)) {
            return false;
        }
        frame.reserveAForNpcTalk();
        return talkButtonAvailable(frame);
    }

    static boolean talkButtonAvailable(EntityFrameExecution frame) {
        var link = frame.link();
        return !link.dialogActive()
                && !link.inventoryAppearing()
                && !frame.inputs().linkAirborne()
                && link.dialogCooldown() == 0
                && link.windowY() == 0x80
                && link.actionButtonAPressed();
    }

    static boolean talkRequested(EntityFrameExecution frame, RoomEntity entity) {
        return talkRequested(frame, entity, 0x28, true);
    }

    /** PushLinkOutOfEntity_07 ($07:7CF0) / _18 / _19: restore Link's final position on hitbox contact. */
    static boolean pushLinkOut(EntityFrameExecution frame, RoomEntity entity) {
        if (!RoomEntityCombatRules.overlapsLink(
                entity, frame.inputs().linkEntityX(), frame.inputs().linkEntityY())) {
            return false;
        }
        frame.background().requestLinkPush(entity, EntityLinkCollisionRules.STANDARD_PUSH);
        return true;
    }

    /** OpenDialogInTable0/1/2 with a 9-bit global dialog id. */
    static void dialog(EntityFrameExecution frame, int globalDialogId) {
        frame.emit(new DialogRequest(globalDialogId >>> 8, globalDialogId & 0xFF));
    }

    static void jingle(EntityFrameExecution frame, RoomEntity entity, int id) {
        frame.emit(new EntityCombatEvent(
                entity.slot(), entity.type(), 0, false, EntityCombatEvent.SoundChannel.JINGLE, id));
    }

    static void noiseSfx(EntityFrameExecution frame, RoomEntity entity, int id) {
        frame.emit(new EntityCombatEvent(
                entity.slot(), entity.type(), 0, false, EntityCombatEvent.SoundChannel.NOISE, id));
    }

    static void splash(EntityFrameExecution f, RoomEntity source, int x, int y) {
        f.emit(new TransientVfxRequest(TransientVfxType.WATER_SPLASH, x, y));
        TradeNpcSupport.jingle(f, source, 0x0E);
    }
}
