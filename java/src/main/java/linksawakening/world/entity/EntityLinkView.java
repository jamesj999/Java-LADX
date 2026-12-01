package linksawakening.world.entity;

import java.util.Objects;

/** Read-only view of the live Link-relative inputs. */
public final class EntityLinkView {
    private final EntityLinkState state;

    EntityLinkView(EntityLinkState state) {
        this.state = Objects.requireNonNull(state, "state");
    }

    public boolean actionButtonAPressed() {
        return state.readActionButtonAPressed();
    }

    public boolean actionButtonAHeld() {
        return state.readActionButtonAHeld();
    }

    public boolean actionButtonBHeld() {
        return state.readActionButtonBHeld();
    }

    public boolean actionButtonsHeld() {
        return state.readActionButtonsHeld();
    }

    public int currentLinkFinalPositionX() {
        return state.readCurrentLinkFinalPositionX();
    }

    public boolean currentLinkFinalPositionXConfigured() {
        return state.readCurrentLinkFinalPositionXConfigured();
    }

    public int currentLinkSpeedX() {
        return state.readCurrentLinkSpeedX();
    }

    public int currentLinkSpeedY() {
        return state.readCurrentLinkSpeedY();
    }

    public boolean dialogActive() {
        return state.readDialogActive();
    }

    /** {@code wDialogAskSelectionIndex} ($C177): 0 for the first answer, 1 for the second. */
    public int dialogAskSelectionIndex() {
        return state.readDialogAskSelectionIndex();
    }

    public int dialogCooldown() {
        return state.readDialogCooldown();
    }

    public int romDialogId() {
        return state.readRomDialogId();
    }

    public int dialogCharacterIndex() {
        return state.readDialogCharacterIndex();
    }

    public boolean inventoryAppearing() {
        return state.readInventoryAppearing();
    }

    public boolean joypadHeld() {
        return state.readJoypadHeld();
    }

    public int linkAttackStepAnimationCountdown() {
        return state.readLinkAttackStepAnimationCountdown();
    }

    public int linkItemA() {
        return state.readLinkItemA();
    }

    public int linkItemB() {
        return state.readLinkItemB();
    }

    public boolean balladSelectedAndLearned() {
        return state.readSelectedSongIndex() == 0 && (state.readOcarinaSongFlags() & 4) != 0;
    }

    public int linkPlayingOcarinaCountdown() {
        return state.readLinkPlayingOcarinaCountdown();
    }

    public int linkPressedButtonsMask() {
        return state.readLinkPressedButtonsMask();
    }

    public boolean runningWithPegasusBoots() {
        return state.readRunningWithPegasusBoots();
    }

    public int windowY() {
        return state.readWindowY();
    }
}
