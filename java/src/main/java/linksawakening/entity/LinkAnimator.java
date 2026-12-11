package linksawakening.entity;

import java.util.Objects;
import linksawakening.equipment.EquipmentItem;
import linksawakening.rom.RomBank;
import linksawakening.state.Direction;
import linksawakening.state.InventoryItem;
import linksawakening.state.LinkMotionState;
import linksawakening.state.Tunic;

/** Pose selection and scripted presentation for ROM UpdateLinkAnimation ($02:47BC). */
final class LinkAnimator {
    // No shield presentation until Tarin supplies the got-item palette.
    private static final int[] NO_TARIN_SHIELD_PALETTE = new int[0];

    private final LinkSpriteComposer sprites;

    private final LinkComponentRef<DialogGotItemSequence> dialogGotItemSequence;
    private final LinkComponentRef<LinkAirborne> linkAirborne;
    private final LinkComponentRef<LinkAnimationState> linkAnimationState;
    private final LinkComponentRef<LinkDamage> linkDamage;
    private final LinkComponentRef<LinkEntityEffects> linkEntityEffects;
    private final LinkComponentRef<LinkEquipment> linkEquipment;
    private final LinkComponentRef<LinkItemState> linkItemState;
    private final LinkComponentRef<LinkMotion> linkMotion;
    private final LinkComponentRef<LinkServices> linkServices;
    private final LinkComponentRef<LinkStateMachine> linkStateMachine;

    private boolean tarinShieldPresentation;
    private int[] tarinShieldPalette = NO_TARIN_SHIELD_PALETTE;
    private int romAnimationStateOverride = -1;
    private int swordAcquisitionBaseRomDirection = -1;
    private int swordAcquisitionAnimationState = -1;
    int dreamBedPalette = -1;
    private int marinWakeUpBedVariant = -1;
    private int bedJumpRenderZ = -1;
    /** DrawLinkSprite uses wC145, cached before ledge motion ($00:1033). */
    private int ledgeJumpRenderY = Integer.MIN_VALUE;

    private int jumpAnimationCounter;
    private int jumpAnimationFrame;

    private int pushingAnimationState = -1;
    // ROM $20:54F5 uploads the four OBJ tiles and both half-flip attributes together.
    private int uploadedBodyPose = -1;

    LinkAnimator(Dependencies dependencies) {
        dialogGotItemSequence = Objects.requireNonNull(dependencies.dialogGotItemSequence, "dialogGotItemSequence");
        linkAirborne = Objects.requireNonNull(dependencies.linkAirborne, "linkAirborne");
        linkAnimationState = Objects.requireNonNull(dependencies.linkAnimationState, "linkAnimationState");
        linkDamage = Objects.requireNonNull(dependencies.linkDamage, "linkDamage");
        linkEntityEffects = Objects.requireNonNull(dependencies.linkEntityEffects, "linkEntityEffects");
        linkEquipment = Objects.requireNonNull(dependencies.linkEquipment, "linkEquipment");
        linkItemState = Objects.requireNonNull(dependencies.linkItemState, "linkItemState");
        linkMotion = Objects.requireNonNull(dependencies.linkMotion, "linkMotion");
        linkServices = Objects.requireNonNull(dependencies.linkServices, "linkServices");
        linkStateMachine = Objects.requireNonNull(dependencies.linkStateMachine, "linkStateMachine");
        sprites = new LinkSpriteComposer(linkAirborne, linkAnimationState, linkMotion, linkServices, linkStateMachine);
    }

    // Data_018_69B5 / Data_018_69BD in the Blaino OAM writer.
    private static final int[] DAZE_Y = {0, -2, -3, -2, 0, 2, 3, 2};
    private static final int[] DAZE_X = {0, 4, 8, 12, 16, 12, 8, 4};

    private int blainoDazeFrame = -1;
    private int blainoLaunchPose;

    void showBlainoDaze(int frame) {
        blainoDazeFrame = frame;
    }

    void clearBlainoDaze() {
        blainoDazeFrame = -1;
    }

    void latchBlainoLaunchPose() {
        blainoLaunchPose = resolveAnimationState();
    }

    int resolveAnimationState() {
        if (blainoDazeFrame >= 0) return 0x6A;
        if (linkStateMachine.get().status().motionState() == LinkMotionState.UNKNOWN_0A) {
            return blainoLaunchPose;
        }
        int warpCharge = linkAirborne.get().pit().warpHoleCharge;
        if (warpCharge > 0 && warpCharge < 67) return 0xFF;
        if (romAnimationStateOverride >= 0) {
            return romAnimationStateOverride;
        }
        if (swordAcquisitionAnimationState >= 0) {
            return swordAcquisitionAnimationState;
        }
        if (linkAirborne.get().pit().fallingIntoPit()) {
            int frame = Math.min(
                    LinkPoseTables.FALL_ANIMATION_STATE.length - 1,
                    linkAirborne.get().pit().fallingFrameCounter() / LinkRomConstants.FALL_FRAME_TICKS);
            return LinkPoseTables.FALL_ANIMATION_STATE[frame];
        }

        if (linkStateMachine.get().status().motionState() == LinkMotionState.SWIMMING) {
            return linkStateMachine.get().roomPhysics().physicsModifier() != 0
                    ? LinkPoseTables.DIVING_ANIMATION_STATE[linkAnimationState.get().walkFrame]
                    : LinkPoseTables.SWIMMING_ANIMATION_STATE[
                            linkAnimationState.get().direction.javaIndex()][linkAnimationState.get().walkFrame];
        }

        if (linkEntityEffects.get().grabbingObject) {
            return 0x36
                    + 2 * linkAnimationState.get().direction.romIndex()
                    + (linkEntityEffects.get().pullingObject ? 1 : 0);
        }
        // func_002_4338 copies the intermediate ROM carry animation state
        // directly (for example $37/$39/$3B/$3D). The final carry state is
        // the regular two-frame lifting list below.
        if (linkEntityEffects.get().carryingLiftedObjectState >= 2) {
            return linkEntityEffects.get().carryingLiftedObjectState;
        }
        return resolveNormalAnimation();
    }

    /** $02:42C7 selects walking poses before this frame's movement/collisions. */
    void cachePushingAnimation() {
        pushingAnimationState = -1;
        if (linkItemState.get().accessIsRomLinkPushing()
                && !linkServices
                        .get()
                        .collision
                        .linkOnSlowGround(
                                linkMotion.get().position().pixelX(),
                                linkMotion.get().position().pixelY())) {
            int frame = (linkAnimationState.get().romConsecutiveStepsCount >> 3) & 1;
            pushingAnimationState = linkServices
                    .get()
                    .spriteSheet
                    .pushingAnimationState(linkAnimationState.get().direction.romIndex(), frame);
        }
    }

    int queryOverride(EquipmentItem item) {

        return item.overrideAnimationState(
                linkAnimationState.get().direction.javaIndex(), linkAnimationState.get().walkFrame);
    }

    /** Applies the ROM's explicit hLinkAnimationState=$6A fallen-pose write. */
    void showRomFallenPose() {
        linkStateMachine.get().status().romInteractiveMotionBlocked(true);
        romAnimationStateOverride = 0x6A;
        linkAnimationState.get().movingThisFrame = false;
    }

    /** Mad Batter's standing-up pose ($18:50D9), preserving Link's facing. */
    void showRomStandingUpPose() {
        romAnimationStateOverride = 0x04;
        linkItemState.get().romAttackStepAnimationCountdown = 0;
        linkAnimationState.get().movingThisFrame = false;
    }

    /** Applies HoldEntityAboveLink's got-item pose and interaction lock. */
    void showHeldItemPose() {
        linkStateMachine.get().status().romInteractiveMotionBlocked(true);
        romAnimationStateOverride = 0x6C;
        linkAnimationState.get().direction = Direction.DOWN;
        linkItemState.get().romAttackStepAnimationCountdown = 0;
        linkAnimationState.get().movingThisFrame = false;
    }

    /** Recolors palette entry 2 once every four frames as in TunicFairyState6. */
    void showTunicTransformation(Tunic choice, int step) {
        var services = linkServices.get();
        int[] palette = services.tunicPalette.forTunic(
                services.playerState.equipmentLevels().tunicType());
        int color = palette[2];
        int red = toRgb555Component(color >>> 16);
        int green = toRgb555Component(color >>> 8);
        int blue = toRgb555Component(color);
        if (choice == Tunic.RED) {
            red = Math.min(31, red + step);
            green = Math.max(1, green - step);
            blue = Math.max(5, blue - step);
        } else {
            red = Math.max(3, red - step);
            green += Integer.signum(16 - green) * Math.min(step, Math.abs(16 - green));
            blue = Math.min(31, blue + step);
        }
        palette[2] = RomBank.decodeRgb555(red | (green << 5) | (blue << 10));
        linkAnimationState.get().tunicTransformationPalette = palette;
    }

    private static int toRgb555Component(int decoded) {
        return ((decoded & 0xFF) * 31 + 127) / 255;
    }

    /** HandleGotItemB's power-up pose, distinct from lifting a physical object. */
    void showPowerUpPickupPose() {
        linkStateMachine.get().status().romInteractiveMotionBlocked(true);
        romAnimationStateOverride = 0x6B;
        linkDamage.get().collisionIgnoreFramesRemaining = 0;
        linkMotion.get().position().forcedSpeedPending(false);
        linkItemState.get().romAttackStepAnimationCountdown = 0;
        linkAnimationState.get().movingThisFrame = false;
    }

    /** Applies TarinShield2Handler's shield-specific got-item presentation. */
    void showTarinShieldPresentation(int[] palette) {
        if (palette == null || palette.length < 4) {
            throw new IllegalArgumentException("Tarin shield palette must contain four colors");
        }
        showHeldItemPose();
        tarinShieldPresentation = true;
        tarinShieldPalette = palette.clone();
    }

    void clearTarinShieldPresentation() {
        tarinShieldPresentation = false;
    }

    /** Mirrors TarinShield2Handler's final LINK_ANIMATION_STATE_STANDING_SHIELD_DOWN write. */
    void showStandingShieldDownPose() {
        tarinShieldPresentation = false;
        romAnimationStateOverride = 0x22;
        linkStateMachine.get().status().romInteractiveMotionBlocked(false);
        linkAnimationState.get().direction = Direction.DOWN;
        linkAnimationState.get().movingThisFrame = false;
    }

    /** Applies one ROM spin sector while obtaining the beach sword. */
    void showSwordAcquisitionSpinPose(int countdown) {
        if (countdown < 0 || countdown > 0x20) {
            throw new IllegalArgumentException("Sword-spin countdown must be between 0 and 32");
        }

        if (swordAcquisitionBaseRomDirection < 0) {
            swordAcquisitionBaseRomDirection =
                    linkAnimationState.get().direction.romIndex();
            swordAcquisitionAnimationState = resolveAnimationState();
        }
        // The spin handler writes a fresh hLinkAnimationState. Do not let a
        // preceding generic motion-block request leave its $6A butt pose in
        // front of this ROM-driven sword pose.
        romAnimationStateOverride = -1;
        int sector = Math.min(7, countdown >> 2);
        int swordState =
                linkServices.get().swordTables.swordSpinAnimationState(swordAcquisitionBaseRomDirection, sector);
        int absoluteRomDirection =
                linkServices.get().swordTables.swordSpinAbsoluteDirection(swordAcquisitionBaseRomDirection, sector);
        int animationState = linkServices.get().swordTables.swordDirectionAnimState(absoluteRomDirection, swordState);
        // UpdateSpinAttackAnimation leaves hLinkAnimationState unchanged for
        // LINK_ANIMATION_STATE_HIDDEN, so retain the previous ROM pose.
        if (animationState != 0xFF) {
            swordAcquisitionAnimationState = animationState;
        }
        linkStateMachine.get().status().romInteractiveMotionBlocked(true);
        linkAnimationState.get().direction = Direction.fromRom(absoluteRomDirection);
        linkAnimationState.get().movingThisFrame = false;
    }

    /** Mirrors the sword handler's final hLinkAnimationState=$6B write. */
    void showSwordAcquisitionFinalPose() {
        linkStateMachine.get().status().romInteractiveMotionBlocked(true);
        swordAcquisitionBaseRomDirection = -1;
        swordAcquisitionAnimationState = -1;
        romAnimationStateOverride = 0x6B;
        linkAnimationState.get().direction = Direction.DOWN;
        linkAnimationState.get().movingThisFrame = false;
    }

    /** Hides ordinary Link OAM and selects Marin's dedicated bed display list. */
    void showMarinWakeUpBed(int spriteVariant) {
        if (spriteVariant < 0 || spriteVariant > 4) {
            throw new IllegalArgumentException("Bed sprite variant must be between 0 and 4");
        }
        marinWakeUpBedVariant = spriteVariant;
    }

    int renderY() {
        return ledgeJumpRenderY != Integer.MIN_VALUE
                ? ledgeJumpRenderY
                : linkMotion.get().position().pixelY()
                        - (bedJumpRenderZ >= 0
                                ? bedJumpRenderZ
                                : linkAirborne.get().accessZPixels());
    }

    boolean accessIsTarinShieldPresentationVisible() {
        return this.tarinShieldPresentation;
    }

    int[] accessTarinShieldPalette() {
        return this.tarinShieldPalette == NO_TARIN_SHIELD_PALETTE ? null : this.tarinShieldPalette.clone();
    }

    boolean accessIsMarinWakeUpBedVisible() {
        return this.marinWakeUpBedVariant >= 0;
    }

    int accessMarinWakeUpBedVariant() {
        return this.marinWakeUpBedVariant;
    }

    boolean accessDialogGotItemActive() {
        return dialogGotItemSequence.get().item() != 0;
    }

    int accessDialogGotItem() {
        return dialogGotItemSequence.get().item();
    }

    int accessDialogGotItemCountdown() {
        return dialogGotItemSequence.get().countdown();
    }

    int accessPresentedDialogGotItem() {
        return dialogGotItemSequence.get().presentedItem();
    }

    void accessPresentToadstool() {
        if (linkAnimationState.get().accessRomEntityZ() != 0) return;
        dialogGotItemSequence.get().start(2, 0x2A);
    }

    void accessClearDialogGotItem() {
        dialogGotItemSequence.get().clear();
    }

    boolean tarinShieldPresentation(boolean value) {
        tarinShieldPresentation = value;
        return tarinShieldPresentation;
    }

    int[] tarinShieldPalette(int[] value) {
        tarinShieldPalette = Objects.requireNonNullElse(value, NO_TARIN_SHIELD_PALETTE);
        return value;
    }

    int romAnimationStateOverride(int value) {
        romAnimationStateOverride = value;
        return romAnimationStateOverride;
    }

    int swordAcquisitionBaseRomDirection(int value) {
        swordAcquisitionBaseRomDirection = value;
        return swordAcquisitionBaseRomDirection;
    }

    int swordAcquisitionAnimationState(int value) {
        swordAcquisitionAnimationState = value;
        return swordAcquisitionAnimationState;
    }

    int marinWakeUpBedVariant(int value) {
        marinWakeUpBedVariant = value;
        return marinWakeUpBedVariant;
    }

    int bedJumpRenderZ() {
        return bedJumpRenderZ;
    }

    int bedJumpRenderZ(int value) {
        bedJumpRenderZ = value;
        return bedJumpRenderZ;
    }

    int ledgeJumpRenderY(int value) {
        ledgeJumpRenderY = value;
        return ledgeJumpRenderY;
    }

    int jumpAnimationCounter() {
        return jumpAnimationCounter;
    }

    int jumpAnimationCounter(int value) {
        jumpAnimationCounter = value;
        return jumpAnimationCounter;
    }

    int jumpAnimationFrame(int value) {
        jumpAnimationFrame = value;
        return jumpAnimationFrame;
    }

    int pushingAnimationState() {
        return pushingAnimationState;
    }

    int pushingAnimationState(int value) {
        pushingAnimationState = value;
        return pushingAnimationState;
    }

    void uploadBodyTiles() {
        int pose = resolveAnimationState();
        if (pose != 0xFF) uploadedBodyPose = pose;
    }

    private void submitBlainoStars(linksawakening.render.OamSink sink, int offsetX, int offsetY) {
        if (blainoDazeFrame < 0) return;
        var position = linkMotion.get().position();
        var sheet = linkServices.get().spriteSheet;
        int[] palette = linkServices.get().tunicPalette.objectPaletteView(0);
        for (int star = 0; star < 2; star++) {
            int phase = ((blainoDazeFrame >>> 3) + 4 * star) & 7;
            int x = position.pixelX() + offsetX - 4 + DAZE_X[phase];
            int y = position.pixelY() + offsetY - 10 + DAZE_Y[phase];
            sink.append8x16(sheet.dazeStar(0), sheet.dazeStar(1), x, y, false, false, palette, false);
        }
    }

    void render(byte[] displayBuffer, int offsetX, int offsetY) {
        if (linkEntityEffects.get().likeLikeCaptured) return;
        int state = resolveAnimationState();
        if (state == 0xFF) return;
        sprites.render(
                displayBuffer,
                offsetX,
                offsetY,
                uploadedBodyPose >= 0 ? uploadedBodyPose : state,
                renderY(),
                swordAcquisitionAnimationState >= 0);
        if (blainoDazeFrame >= 0) {
            submitBlainoStars(
                    (tile, x, y, fx, fy, palette, behind) ->
                            LinkSpriteComposer.drawTile(displayBuffer, tile, x, y, fx, fy, palette),
                    offsetX,
                    offsetY);
        }
    }

    void submitOam(linksawakening.render.OamSink sink, int offsetX, int offsetY) {
        if (linkEntityEffects.get().likeLikeCaptured) return;
        int state = resolveAnimationState();
        if (state == 0xFF) return;
        sprites.submitOam(
                sink,
                offsetX,
                offsetY,
                uploadedBodyPose >= 0 ? uploadedBodyPose : state,
                renderY(),
                swordAcquisitionAnimationState >= 0);
        submitBlainoStars(sink, offsetX, offsetY);
    }

    private int resolveNormalAnimation() {
        // ApplyLinkGroundMotion ($02:4503) sets the step counter to $FF
        // while airborne, selecting the alternate normal pose after the flip.
        int normalFrame = linkAirborne.get().elevation().airborne()
                        || (ledgeJumpRenderY != Integer.MIN_VALUE
                                && linkAnimationState.get().romConsecutiveStepsCount == 0xFF)
                ? 1
                : linkAnimationState.get().walkFrame;
        if (linkEntityEffects.get().carryingLiftedObjectState == 1) {
            return LinkPoseTables.LIFTING_ANIMATION_STATE[
                    linkAnimationState.get().direction.javaIndex()][linkAnimationState.get().walkFrame];
        }
        int override = queryOverride(linkEquipment.get().itemInSlotA());
        if (override >= 0) {
            return override;
        }
        override = queryOverride(linkEquipment.get().itemInSlotB());
        if (override >= 0) {
            return override;
        }
        if (linkAirborne.get().elevation().airborne()
                && !linkAirborne.get().spinningPitWarpArrival()
                && !linkAirborne.get().blainoArrival()
                && jumpAnimationFrame < 3
                && !linkAirborne.get().swordSuppressesJumpAnimation()) {
            return LinkPoseTables.JUMP_ANIMATION_STATE[
                    linkAnimationState.get().direction.javaIndex()][jumpAnimationFrame];
        }
        if (pushingAnimationState >= 0) return pushingAnimationState;
        {
            int carriedShield = !linkStateMachine.get().status().gelClinging()
                            && (linkServices.get().playerState.inventory().itemA() == InventoryItem.SHIELD.romValue()
                                    || linkServices
                                                    .get()
                                                    .playerState
                                                    .inventory()
                                                    .itemB()
                                            == InventoryItem.SHIELD.romValue())
                    ? linkServices.get().playerState.equipmentLevels().shieldLevel()
                    : 0;
            return linkServices
                    .get()
                    .spriteSheet
                    .walkingAnimationState(
                            linkAnimationState.get().direction.romIndex(),
                            normalFrame,
                            carriedShield,
                            linkEquipment.get().isUsingShield());
        }
    }

    static final class Dependencies {
        LinkComponentRef<DialogGotItemSequence> dialogGotItemSequence;
        LinkComponentRef<LinkAirborne> linkAirborne;
        LinkComponentRef<LinkAnimationState> linkAnimationState;
        LinkComponentRef<LinkDamage> linkDamage;
        LinkComponentRef<LinkEntityEffects> linkEntityEffects;
        LinkComponentRef<LinkEquipment> linkEquipment;
        LinkComponentRef<LinkItemState> linkItemState;
        LinkComponentRef<LinkMotion> linkMotion;
        LinkComponentRef<LinkServices> linkServices;
        LinkComponentRef<LinkStateMachine> linkStateMachine;
    }
}
