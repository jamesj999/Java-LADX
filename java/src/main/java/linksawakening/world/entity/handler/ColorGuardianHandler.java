package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_COLOR_GUARDIAN_BLUE;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_COLOR_GUARDIAN_RED;

import linksawakening.world.entity.EnemyProjectileCollision;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntityLinkCollisionRules;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.RoomEntityCombatRules;
import linksawakening.world.entity.event.LinkMotionBlockRequest;

/** The pair of Color Dungeon entrance guards ($36:593F). */
final class ColorGuardianHandler {
    private static final int ROOM_STATUS_PASSED = 0x10;
    private static final int ASK = 0;
    private static final int ANSWER = 1;
    private static final int WRONG = 2;
    private static final int STEP_ASIDE = 3;
    private static final int PASSED = 4;
    private static final int CLOSE_GAP = 5;

    private final int[] state = new int[RoomEntity.SLOT_COUNT];
    private final int[] xFraction = new int[RoomEntity.SLOT_COUNT];

    static void install(EntityHandlerRegistry registry) {
        for (int type = ENTITY_COLOR_GUARDIAN_BLUE; type <= ENTITY_COLOR_GUARDIAN_RED; type++) {
            registry.registerTick(type, EntityTickStage.PHASE_2_AFTER_RECOIL_APPLICATION, 4, frame -> frame.motion(
                            ColorGuardianHandler.class, ColorGuardianHandler::new)
                    .tick(frame));
        }
    }

    private boolean tick(EntityFrameExecution frame) {
        var visit = frame.slotFrame();
        RoomEntity entity = visit.updated();
        int slot = entity.slot();
        boolean blue = entity.type() == ENTITY_COLOR_GUARDIAN_BLUE;
        int outsideX = blue ? 0x3C : 0x63;
        frame.slot().setHealth(slot, 0xFF);
        frame.slot().setFlashCountdown(slot, 0);
        frame.slot().setIgnoreHits(slot, 0);
        if (visit.wasInitializing()) {
            boolean passed = (frame.roomInspection().entityRoomStatus() & ROOM_STATUS_PASSED) != 0;
            state[slot] = passed ? PASSED : ASK;
            xFraction[slot] = 0;
            if (passed) visit.updated(entity.withPosition(outsideX, entity.y()));
            return true;
        }
        if (!frame.link().dialogActive()
                && frame.gates().handlerLinkCollisionEnabled()
                && frame.inputs().projectileLinkState().motionState()
                        < EnemyProjectileCollision.LINK_MOTION_NON_INTERACTIVE
                && RoomEntityCombatRules.overlapsLink(
                        entity, frame.inputs().linkEntityX(), frame.inputs().linkEntityY(), 8, 5, 6, 6)) {
            frame.background().requestLinkPush(entity, EntityLinkCollisionRules.STANDARD_PUSH);
        }
        if (frame.link().dialogActive() || !frame.gates().handlerInteractive()) return true;
        RoomEntity other = frame.roomInspection().firstLoadedEntityOfType(entity.type() ^ 1);
        switch (state[slot]) {
            case ASK -> {
                if (other != null && state[other.slot()] == STEP_ASIDE) {
                    state[slot] = CLOSE_GAP;
                    visit.updated(entity.withSpriteVariant(4));
                    frame.emit(new LinkMotionBlockRequest(slot, 0, 0, 1));
                } else {
                    int dx = Math.abs((byte) (frame.inputs().linkEntityX() - entity.x()));
                    int dy = (byte) (frame.inputs().linkEntityY() - entity.y());
                    if (dx < 4 && dy >= 0 && dy < 0x0B) {
                        frame.reserveAForNpcTalk();
                        if (TradeNpcSupport.talkButtonAvailable(frame)) {
                            TradeNpcSupport.dialog(frame, 0x260);
                            state[slot] = ANSWER;
                        }
                    }
                    idleSprite(frame, entity);
                }
            }
            case ANSWER -> {
                boolean correct = frame.dialogSelection() == (blue ? 1 : 0);
                TradeNpcSupport.dialog(frame, correct ? 0x265 : 0x264);
                state[slot] = correct ? STEP_ASIDE : WRONG;
                if (correct) visit.updated(entity.withSpriteVariant(2));
            }
            case WRONG -> state[slot] = ASK;
            case STEP_ASIDE -> {
                frame.emit(new LinkMotionBlockRequest(slot));
                if (entity.x() == outsideX) {
                    state[slot] = PASSED;
                    TradeNpcSupport.dialog(frame, blue ? 0x25F : 0x25E);
                    if (other != null && state[other.slot()] == PASSED) {
                        frame.lifecycle().requestRoomStatusMask(ROOM_STATUS_PASSED);
                    }
                } else {
                    move(frame, entity, blue ? -6 : 6);
                }
            }
            case PASSED -> idleSprite(frame, entity);
            case CLOSE_GAP -> {
                if (entity.x() == 0x50) state[slot] = ASK;
                else move(frame, entity, blue ? 6 : -6);
            }
            default -> throw new IllegalStateException("Invalid Color Guardian state");
        }
        return true;
    }

    private static void idleSprite(EntityFrameExecution frame, RoomEntity entity) {
        frame.slotFrame().updated(entity.withSpriteVariant((frame.inputs().frame() >>> 4) & 1));
    }

    private void move(EntityFrameExecution frame, RoomEntity entity, int speedX) {
        int fixedX = (entity.x() << 4) + xFraction[entity.slot()] + speedX;
        xFraction[entity.slot()] = fixedX & 0x0F;
        int gait = (frame.inputs().frame() >>> 3) & 1;
        frame.slotFrame()
                .updated(
                        entity.withPosition(fixedX >>> 4, entity.y()).withSpriteVariant(entity.spriteVariant() ^ gait));
    }
}
