package linksawakening.world.entity.motion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.RoomEntityBackgroundCollision;
import linksawakening.world.entity.RoomEntityBackgroundInteraction;
import linksawakening.world.entity.RoomEntityBuilder;
import linksawakening.world.entity.motion.MoblinSwordMotion.MoblinSwordFrame;
import org.junit.jupiter.api.Test;

final class MoblinSwordMotionTest {

    @Test
    void walkingAndIncomingRecoilUseTheSamePositionFraction() {
        MoblinSwordMotion motion = new MoblinSwordMotion();
        RoomEntity current = entity(0, 0x50, 0x40);
        for (int frame = 0; frame < 3; frame++) {
            current = motion.advance(current, 0xC0, 0x40, RoomEntityBackgroundInteraction.NONE, 0, frame)
                    .entity();
        }
        assertEquals(0x50, current.x());
        // Two ordinary +6 steps leave $C0 in the fraction; the -24 step keeps its carry.
        RoomEntity moved = motion.applyRecoil(current, RoomEntityBackgroundCollision.OPEN, 0xE8, 0)
                .entity();
        assertEquals(0x4F, moved.x());
        assertEquals(
                0x4F,
                motion.advance(moved, 0xC0, 0x40, RoomEntityBackgroundInteraction.NONE, 0, 4)
                        .entity()
                        .x());
    }

    @Test
    void clashRefreshesThePursuitTimerOnTheNextDispatch() {
        MoblinSwordMotion motion = new MoblinSwordMotion();
        RoomEntity current = entity(0, 0x50, 0x40);
        current = motion.advance(current, 0xC0, 0x40, RoomEntityBackgroundInteraction.NONE, 0, 0)
                .entity();
        current = motion.advance(current, 0x70, 0x40, RoomEntityBackgroundInteraction.NONE, 0, 1)
                .entity();
        current = motion.advance(new MoblinSwordFrame(
                        current, 0x70, 0x40, RoomEntityBackgroundInteraction.NONE, 8, 4, 0, 4, 2, 0))
                .entity();
        assertEquals(0x7F, motion.transitionCountdown(0));
        motion.advance(
                new MoblinSwordFrame(current, 0x70, 0x40, RoomEntityBackgroundInteraction.NONE, 7, 3, 0, 4, 3, 8));
        assertEquals(0x80, motion.transitionCountdown(0));
    }

    @Test
    void idleStateStartsTheRomWalkingTimerAndFlipsTheInitDirection() {
        MoblinSwordMotion motion = new MoblinSwordMotion();
        motion.initialize(0, 0x50);
        RoomEntity source = entity(0, 0x50, 0x40);

        MoblinSwordMotion.Update update = motion.advance(
                source, 0xC0, 0x40, linksawakening.world.entity.RoomEntityBackgroundInteraction.NONE, 0, 0);

        assertEquals(source, update.entity());
        assertEquals(1, motion.state(0));
        assertEquals(0x80, motion.transitionCountdown(0));
        assertEquals(0, motion.direction(0));
        assertEquals(0x06, motion.speedX(0));
        assertEquals(0, motion.speedY(0));
    }

    @Test
    void alertingWithinTheRomWindowEntersStateTwoAndFacesLink() {
        MoblinSwordMotion motion = new MoblinSwordMotion();
        motion.initialize(0, 0x50);
        RoomEntity source = entity(0, 0x50, 0x40);

        motion.advance(source, 0xC0, 0x40, linksawakening.world.entity.RoomEntityBackgroundInteraction.NONE, 0, 0);
        MoblinSwordMotion.Update update = motion.advance(
                source, 0x70, 0x40, linksawakening.world.entity.RoomEntityBackgroundInteraction.NONE, 0, 1);

        assertEquals(source.x(), update.entity().x());
        assertEquals(source.y(), update.entity().y());
        assertEquals(2, motion.state(0));
        assertEquals(0x80, motion.transitionCountdown(0));
        assertEquals(0x10, motion.attackCountdown(0));
        assertEquals(0, motion.direction(0));
    }

    @Test
    void patrolStopsForFortyEightFramesBeforeReversing() {
        MoblinSwordMotion motion = new MoblinSwordMotion();
        motion.initialize(0, 0x50);
        RoomEntity current = entity(0, 0x50, 0x40);

        current = motion.advance(
                        current, 0xC0, 0x40, linksawakening.world.entity.RoomEntityBackgroundInteraction.NONE, 0, 0)
                .entity();
        for (int frame = 1; frame <= 0x80; frame++) {
            current = motion.advance(
                            current,
                            0xC0,
                            0x40,
                            linksawakening.world.entity.RoomEntityBackgroundInteraction.NONE,
                            0,
                            frame)
                    .entity();
        }

        assertEquals(0, motion.state(0));
        assertEquals(0x30, motion.transitionCountdown(0));
        assertEquals(0x80, motion.inertia(0));
        int stoppedX = current.x();
        for (int frame = 0x81; frame <= 0xB0; frame++) {
            current = motion.advance(current, 0x10, 0xD0, RoomEntityBackgroundInteraction.NONE, 0, frame)
                    .entity();
            assertEquals(stoppedX, current.x());
        }
        assertEquals(1, motion.state(0));
        assertEquals(0xFA, motion.speedX(0));
    }

    @Test
    void pursuingMoblinKeepsFacingUntilItsNextVectorUpdate() {
        var motion = new MoblinSwordMotion();
        RoomEntity current = entity(0, 0x50, 0x40);
        current = motion.advance(current, 0x70, 0x40, RoomEntityBackgroundInteraction.NONE, 0, 4, 0)
                .entity();
        for (int frame = 1; frame <= 0x10; frame++) {
            current = motion.advance(current, 0x70, 0x40, RoomEntityBackgroundInteraction.NONE, 0, frame)
                    .entity();
        }
        assertEquals(0, motion.direction(0));
        for (int frame = 0x11; frame < 0x20; frame++) {
            current = motion.advance(current, 0x20, 0x40, RoomEntityBackgroundInteraction.NONE, 0, frame)
                    .entity();
            assertEquals(0, motion.direction(0));
        }
        motion.advance(current, 0x20, 0x40, RoomEntityBackgroundInteraction.NONE, 0, 0x20);
        assertEquals(1, motion.direction(0));
    }

    @Test
    void stateTwoTransitionLeavesSpeedUntilStateZeroStartsAgain() {
        MoblinSwordMotion motion = new MoblinSwordMotion();
        motion.initialize(1, 0x50);
        RoomEntity current = entity(1, 0x50, 0x40);

        current = motion.advance(current, 0x70, 0x40, RoomEntityBackgroundInteraction.NONE, 0, 4, 0)
                .entity();
        assertEquals(2, motion.state(1));
        for (int frame = 1; frame <= 0x80; frame++) {
            current = motion.advance(current, 0xC0, 0x40, RoomEntityBackgroundInteraction.NONE, 0, frame)
                    .entity();
        }

        assertEquals(0, motion.state(1));
        assertEquals(0x18, motion.transitionCountdown(1));
        // The state-2 attraction refresh has selected +$0A by this point;
        // the state-2 -> state-0 transition must not reverse it prematurely.
        assertEquals(0x0A, motion.speedX(1));
    }

    @Test
    void hideoutAlertOpensDialog190OnceAtTransitionSequenceFour() {
        MoblinSwordMotion motion = new MoblinSwordMotion();
        motion.initialize(0, 0x50);
        RoomEntity current = entity(0, 0x50, 0x40);

        current = motion.advance(
                        current, 0xC0, 0x40, linksawakening.world.entity.RoomEntityBackgroundInteraction.NONE, 0, 0)
                .entity();
        current = motion.advance(
                        current, 0x70, 0x40, linksawakening.world.entity.RoomEntityBackgroundInteraction.NONE, 0, 1)
                .entity();

        MoblinSwordMotion.Update dialogFrame = motion.advance(new MoblinSwordFrame(
                current,
                0x70,
                0x40,
                linksawakening.world.entity.RoomEntityBackgroundInteraction.NONE,
                0,
                0,
                0x15,
                0x04,
                2));
        assertTrue(dialogFrame.dialogRequested());
        assertEquals(1, motion.hideoutDialogShown(0));

        MoblinSwordMotion.Update followingFrame = motion.advance(new MoblinSwordFrame(
                dialogFrame.entity(),
                0x70,
                0x40,
                linksawakening.world.entity.RoomEntityBackgroundInteraction.NONE,
                0,
                0,
                0x15,
                0x04,
                3));
        assertFalse(followingFrame.dialogRequested());
        assertEquals(1, motion.hideoutDialogShown(0));
    }

    @Test
    void hideoutGuardAlertsImmediatelyEvenWhenLinkIsOutsideDetectionRange() {
        MoblinSwordMotion motion = new MoblinSwordMotion();
        RoomEntity source = entity(0, 104, 64);
        var update = motion.advance(new MoblinSwordFrame(
                source, 80, 124, linksawakening.world.entity.RoomEntityBackgroundInteraction.NONE, 0, 0, 0x15, 4, 0));
        assertTrue(update.dialogRequested());
        assertEquals(source.x(), update.entity().x());
        assertEquals(source.y(), update.entity().y());
        assertEquals(2, motion.state(0));
        assertEquals(0x10, motion.attackCountdown(0));
    }

    private static RoomEntity entity(int slot, int x, int y) {
        return new RoomEntityBuilder()
                .slot(slot)
                .sourceLoadOrder(0)
                .type(0x14)
                .at(x, y)
                .spriteDefinition(EntitySpriteDefinition.unsupported(0x14))
                .spriteVariant(-1)
                .build();
    }
}
