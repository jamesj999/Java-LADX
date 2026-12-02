package linksawakening.entity;

import static linksawakening.entity.Link.SUB_PIXEL_SHIFT;

import java.util.Objects;
import linksawakening.equipment.EquipmentItem;
import linksawakening.gameplay.GameplaySoundEvent;
import linksawakening.state.GroundStatus;
import linksawakening.state.InventoryItem;
import linksawakening.state.LinkMotionState;

/** Jump integration and landing for ROM ApplyLinkGroundMotion ($02:4523). */
final class LinkAirborne {

    private final LinkElevation elevation = new LinkElevation();
    private final LinkPitFall pit;
    /** wD475, set by the top-view pit warp and cleared at ground level. */
    private boolean spinningPitWarpArrival;
    /** Mirrors LINK_MOTION_UNSTUCKING after an overworld $10 ledge collision. */
    private boolean overworldLedgeFallActive;
    /** Mirrors wC10A while a directional ledge jump owns Link's XY speed. */
    private boolean directionalLedgeJumpMotionLocked;

    private int directionalLedgeJumpSpeedX;

    private int directionalLedgeJumpSpeedY;
    /** Mirrors wC191, the collision-probe countdown for directional ledges. */
    private int directionalLedgeCollisionCounter;

    private final LinkComponentRef<DialogGotItemSequence> dialogGotItemSequence;
    private final LinkComponentRef<LinkAnimationState> linkAnimationState;
    private final LinkComponentRef<LinkAnimator> linkAnimator;
    private final LinkComponentRef<LinkControls> linkControls;
    private final LinkComponentRef<LinkDamage> linkDamage;
    private final LinkComponentRef<LinkEntityEffects> linkEntityEffects;
    private final LinkComponentRef<LinkItemState> linkItemState;
    private final LinkComponentRef<LinkMotion> linkMotion;
    private final LinkComponentRef<LinkServices> linkServices;
    private final LinkComponentRef<LinkSideView> linkSideView;
    private final LinkComponentRef<LinkSignals> linkSignals;
    private final LinkComponentRef<LinkStateMachine> linkStateMachine;

    LinkAirborne(Dependencies dependencies) {
        dialogGotItemSequence = Objects.requireNonNull(dependencies.dialogGotItemSequence, "dialogGotItemSequence");
        linkAnimationState = Objects.requireNonNull(dependencies.linkAnimationState, "linkAnimationState");
        linkAnimator = Objects.requireNonNull(dependencies.linkAnimator, "linkAnimator");
        linkControls = Objects.requireNonNull(dependencies.linkControls, "linkControls");
        linkDamage = Objects.requireNonNull(dependencies.linkDamage, "linkDamage");
        linkEntityEffects = Objects.requireNonNull(dependencies.linkEntityEffects, "linkEntityEffects");
        linkItemState = Objects.requireNonNull(dependencies.linkItemState, "linkItemState");
        linkMotion = Objects.requireNonNull(dependencies.linkMotion, "linkMotion");
        linkServices = Objects.requireNonNull(dependencies.linkServices, "linkServices");
        linkSideView = Objects.requireNonNull(dependencies.linkSideView, "linkSideView");
        linkSignals = Objects.requireNonNull(dependencies.linkSignals, "linkSignals");
        linkStateMachine = Objects.requireNonNull(dependencies.linkStateMachine, "linkStateMachine");
        pit = new LinkPitFall(linkAnimationState, linkDamage, linkMotion, linkServices, linkSignals, elevation);
    }

    LinkElevation elevation() {
        return elevation;
    }

    LinkPitFall pit() {
        return pit;
    }

    boolean spinningPitWarpArrival() {
        return spinningPitWarpArrival;
    }

    boolean spinningPitWarpArrival(boolean value) {
        spinningPitWarpArrival = value;
        return spinningPitWarpArrival;
    }

    boolean overworldLedgeFallActive() {
        return overworldLedgeFallActive;
    }

    boolean overworldLedgeFallActive(boolean value) {
        overworldLedgeFallActive = value;
        return overworldLedgeFallActive;
    }

    boolean directionalLedgeJumpMotionLocked() {
        return directionalLedgeJumpMotionLocked;
    }

    boolean directionalLedgeJumpMotionLocked(boolean value) {
        directionalLedgeJumpMotionLocked = value;
        return directionalLedgeJumpMotionLocked;
    }

    int directionalLedgeJumpSpeedX() {
        return directionalLedgeJumpSpeedX;
    }

    int directionalLedgeJumpSpeedX(int value) {
        directionalLedgeJumpSpeedX = value;
        return directionalLedgeJumpSpeedX;
    }

    int directionalLedgeJumpSpeedY() {
        return directionalLedgeJumpSpeedY;
    }

    int directionalLedgeJumpSpeedY(int value) {
        directionalLedgeJumpSpeedY = value;
        return directionalLedgeJumpSpeedY;
    }

    int directionalLedgeCollisionCounter() {
        return directionalLedgeCollisionCounter;
    }

    int directionalLedgeCollisionCounter(int value) {
        directionalLedgeCollisionCounter = value;
        return directionalLedgeCollisionCounter;
    }

    // Integer.compare is specified to return -1, 0 or 1; the ROM acceleration uses that signed step.
    @SuppressWarnings("CompareToZero")
    static int steerAirSpeed(int speedByte, int target) {
        int speed = (byte) speedByte;
        return (speed + Integer.compare(target, speed)) & 0xFF;
    }

    void tickJump() {
        tickJump(true);
    }

    void tickJump(boolean animate) {
        if (!elevation.airborne()) {
            return;
        }

        // The rooster handler supplies Z after Link moves, but Link still steers in the air.
        boolean roosterFlight = linkEntityEffects.get().roosterCarryActive;
        if (!roosterFlight) {
            if (animate
                    && !spinningPitWarpArrival
                    && !blainoArrival
                    && !linkEntityEffects.get().marinBedJumpMotionLocked
                    && !swordSuppressesJumpAnimation()) tickJumpAnimation();
            elevation.zSubPixels(elevation.zSubPixels() + elevation.zVelocity());
            elevation.zVelocity(elevation.zVelocity() - 2);
        }
        // $02:4523–4561 changes only axes with held input. With no
        // input, momentum is retained; reversing takes 32 speed steps.
        if (!spinningPitWarpArrival
                && !linkSideView.get().sideScrolling
                && !linkEntityEffects.get().marinBedJumpMotionLocked
                && !directionalLedgeJumpMotionLocked
                && !linkServices.get().playerState.equipmentLevels().runningWithPegasusBoots()) {
            int mask = linkControls.get().accessBuildJoypadMask();
            if ((mask & (LinkRomConstants.JOY_RIGHT | LinkRomConstants.JOY_LEFT)) != 0) {
                int target = linkServices.get().linkMotionTables.airSpeedX(mask & 3);
                linkMotion
                        .get()
                        .position()
                        .lastRomSpeedX(steerAirSpeed(linkMotion.get().position().lastRomSpeedX(), target));
            }
            if ((mask & (LinkRomConstants.JOY_UP | LinkRomConstants.JOY_DOWN)) != 0) {
                int target = linkServices.get().linkMotionTables.airSpeedY((mask >>> 2) & 3);
                linkMotion
                        .get()
                        .position()
                        .lastRomSpeedY(steerAirSpeed(linkMotion.get().position().lastRomSpeedY(), target));
            }
        }
        if (roosterFlight) return;
        // $02:4563 tests hLinkPositionZ, not its fractional byte wC149.
        if ((elevation.zSubPixels() >> Link.SUB_PIXEL_SHIFT) > 0 || elevation.zVelocity() > 0) {
            return;
        }

        elevation.airborne(false);
        spinningPitWarpArrival = false;
        blainoArrival = false;
        linkEntityEffects.get().marinBedJumpMotionLocked = false;
        directionalLedgeJumpMotionLocked = false;
        directionalLedgeJumpSpeedX = 0;
        directionalLedgeJumpSpeedY = 0;
        overworldLedgeFallActive = false;
        if (linkStateMachine.get().status().motionState() == LinkMotionState.UNSTUCKING) {
            linkStateMachine.get().status().motionState(LinkMotionState.DEFAULT);
            linkStateMachine.get().roomPhysics().physicsModifier(0);
        }
        elevation.zSubPixels(0);
        elevation.zVelocity(0);
        linkAnimator.get().jumpAnimationCounter(0);
        linkAnimator.get().jumpAnimationFrame(0);
        // $02:4588 samples and applies ground physics on landing. The later
        // grounded pass re-samples after any displacement from this one.
        if (linkMotion.get().position().romEntityY() < 0x88) {
            linkStateMachine.get().applyPitGroundPhysics();
        }
        if (pit.warpHoleLanding) {
            pit.warpHoleLanding = false;
            linkServices.get().soundSink.play(GameplaySoundEvent.LINK_FOOTSTEP);
        } else {
            playLandingSound();
        }
    }

    void playLandingSound() {
        // ApplyLinkGroundMotion $02:4582-$45AA: room-bottom landings skip
        // ground effects; wells, deep water, lava and pits do not request
        // the footstep noise. Deep-water entry owns its splash request.
        if (linkMotion.get().position().romEntityY() >= 0x88) return;
        int x = linkMotion.get().position().pixelX() + 8;
        int y = linkMotion.get().position().pixelY() + 12;
        {
            if (linkServices.get().collision.objectIdAtPoint(x, y) == 0x61) return;
            int physics = linkServices.get().collision.objectPhysicsFlagAtPoint(x, y);
            if (physics == 5) {
                linkServices.get().soundSink.play(GameplaySoundEvent.WATER_SPLASH);
                return;
            }
            if (physics == 7 || physics == 0x0B || physics == 0x50 || physics == 0x51) return;
        }
        linkServices.get().soundSink.play(GameplaySoundEvent.LINK_FOOTSTEP);
    }

    void tickOverworldLedgeFall() {
        // $02:49AA applies gravity without moving XY, then $49B6 writes
        // wIsLinkInTheAir=1 even on landing, before UpdateLinkAnimation.
        // The next default-motion frame clears it again. hLinkPhysicsModifier
        // remains 1; only wLinkMotionState changes back to default.
        tickJump(false);
        linkStateMachine.get().roomPhysics().physicsModifier(1);
        elevation.airborne(true);
        if (!swordSuppressesJumpAnimation()) tickJumpAnimation();
    }

    boolean swordSuppressesJumpAnimation() {

        EquipmentItem item = linkServices.get().itemRegistry.item(InventoryItem.SWORD.romValue());
        return item instanceof linksawakening.equipment.Sword sword && sword.suppressesJumpAnimation();
    }

    void tickJumpAnimation() {
        // UpdateLinkAnimation ($02:47BC) writes the current pose BEFORE
        // incrementing wC153/wC152. Each pose is displayed for eight full
        // updates; phase 3 stops overriding the normal walking animation.
        // The unstucking handler does not refresh walking animation, so it
        // retains the final flip pose until landing ($02:49AA-$49C7).
        if (linkAnimator.get().jumpAnimationCounter() < 3 * LinkRomConstants.JUMP_FRAME_TICKS) {
            linkAnimator
                    .get()
                    .jumpAnimationFrame(linkAnimator.get().jumpAnimationCounter() / LinkRomConstants.JUMP_FRAME_TICKS);
            linkAnimator.get().jumpAnimationCounter(linkAnimator.get().jumpAnimationCounter() + 1);
        } else if (!overworldLedgeFallActive) {
            linkAnimator.get().jumpAnimationFrame(3);
        }
    }

    private int blainoXStep;
    private boolean blainoArrival;

    boolean blainoArrival() {
        return blainoArrival;
    }

    void landFromBlainoLaunch() {
        accessSetPitWarpArrival(0x70);
        spinningPitWarpArrival = false;
        blainoArrival = true;
    }

    void startBlainoLaunch(int xStep) {
        blainoXStep = xStep;
        linkAnimator.get().latchBlainoLaunchPose();
        linkStateMachine.get().status().motionState(LinkMotionState.UNKNOWN_0A);
        elevation.airborne(true);
        elevation.zVelocity(0x30);
    }

    boolean advanceBlainoLaunch() {
        linkAnimator.get().clearBlainoDaze();
        var pos = linkMotion.get().position();
        pos.offsetRomPosition(blainoXStep, 0);
        elevation.zSubPixels(elevation.zSubPixels() + elevation.zVelocity());
        return (pos.romEntityX() & 0xF0) == 0xE0 || accessZPixels() >= 0x78;
    }

    void accessSetPitWarpArrival(int z) {
        linkStateMachine.get().status().motionState(LinkMotionState.DEFAULT);
        elevation.zSubPixels(z << SUB_PIXEL_SHIFT);
        elevation.zVelocity(0);
        elevation.airborne(z != 0);
        this.spinningPitWarpArrival = z != 0;
        blainoArrival = false;
    }

    int accessRomMotionState() {
        if (pit.fallingIntoPit()) {
            return 0x06;
        }
        return linkStateMachine.get().status().motionState().romValue();
    }

    boolean accessIsAirborne() {
        return elevation.airborne();
    }

    int accessZVelocity() {
        return elevation.zVelocity() & 0xFF;
    }

    boolean accessIsFallingIntoPit() {
        return pit.fallingIntoPit();
    }

    void accessUseRocsFeather() {
        if (elevation.airborne()
                || linkSideView.get().sideViewFeatherPending
                || pit.groundStatus() == GroundStatus.PIT
                || pit.fallingIntoPit()
                || linkStateMachine.get().status().accessIsSwimming()) {
            return;
        }
        if (linkSideView.get().sideScrolling) {
            // The ROM runs $02:68B7 before UseRocsFeather ($00:14E6).
            // Defer its extra XY step until normal side-view motion finishes.
            linkSideView.get().sideViewFeatherPending = true;
            return;
        }
        boolean running = linkServices.get().playerState.equipmentLevels().runningWithPegasusBoots();
        // $00:1511 writes both speed bytes before the airborne motion update.
        if (running) {
            int direction = linkAnimationState.get().direction.romIndex();
            var tables = linkServices.get().linkMotionTables;
            var position = linkMotion.get().position();
            position.lastRomSpeedX(tables.pegasusJumpBoostX(direction) & 0xFF);
            position.lastRomSpeedY(tables.pegasusJumpBoostY(direction) & 0xFF);
        }
        linkAnimationState.get().topDownFeatherStarted = !running;
        elevation.airborne(true);
        elevation.zSubPixels(0);
        elevation.zVelocity(0x20);
        linkAnimator.get().jumpAnimationCounter(0);
        linkAnimator.get().jumpAnimationFrame(0);
        linkServices.get().soundSink.play(GameplaySoundEvent.ROC_FEATHER_JUMP);
    }

    void accessBounceFromGoomba() {
        // $03:6D2E sets only the vertical speed in the active perspective.
        if (linkSideView.get().sideScrolling) {
            linkSideView.get().sideViewSpeedY = -0x10;
            linkMotion.get().position().lastRomSpeedY(0xF0);
        } else {
            elevation.zVelocity(0x10);
        }
    }

    int accessZPixels() {
        return Math.max(0, elevation.zSubPixels() >> SUB_PIXEL_SHIFT);
    }

    int accessTickDialogGotItem(boolean dialogActive) {
        int openForItem = dialogGotItemSequence.get().advance(dialogActive);
        if (dialogGotItemSequence.get().presentedItem() == 0) return openForItem;
        // ApplyGotItem caches body Y before func_21E1 updates Z; the held OAM
        // entry uses the updated Z. Preserve the fractional position at ground.
        linkAnimator.get().bedJumpRenderZ(accessZPixels());
        if (linkServices.get().itemRegistry.item(InventoryItem.SWORD.romValue())
                instanceof linksawakening.equipment.Sword sword) {
            sword.resetSpinAttack();
        }
        linkItemState.get().romAttackStepAnimationCountdown = 0;
        linkDamage.get().collisionIgnoreFramesRemaining = 0;
        int z = (elevation.zSubPixels() + (byte) elevation.zVelocity()) & 0xFFF;
        elevation.zVelocity((byte) (elevation.zVelocity() - 2));
        if (((z >>> SUB_PIXEL_SHIFT) & 0x80) != 0) {
            z = 0;
            elevation.zVelocity(0);
        }
        elevation.zSubPixels(z);
        linkAnimator.get().romAnimationStateOverride(0x6B);
        linkAnimationState.get().movingThisFrame = false;
        linkMotion.get().position().lastRomSpeedX(linkMotion.get().position().lastRomSpeedY(0));
        return openForItem;
    }

    static final class Dependencies {
        LinkComponentRef<DialogGotItemSequence> dialogGotItemSequence;
        LinkComponentRef<LinkAnimationState> linkAnimationState;
        LinkComponentRef<LinkAnimator> linkAnimator;
        LinkComponentRef<LinkControls> linkControls;
        LinkComponentRef<LinkDamage> linkDamage;
        LinkComponentRef<LinkEntityEffects> linkEntityEffects;
        LinkComponentRef<LinkItemState> linkItemState;
        LinkComponentRef<LinkMotion> linkMotion;
        LinkComponentRef<LinkServices> linkServices;
        LinkComponentRef<LinkSideView> linkSideView;
        LinkComponentRef<LinkSignals> linkSignals;
        LinkComponentRef<LinkStateMachine> linkStateMachine;
    }
}
