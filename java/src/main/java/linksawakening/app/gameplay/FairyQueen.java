package linksawakening.app.gameplay;

import java.util.function.BooleanSupplier;
import linksawakening.dialog.DialogController;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.entity.Link;
import linksawakening.gameplay.DialogTextLoader;
import linksawakening.gameplay.GameplaySoundEvent;
import linksawakening.gameplay.GameplaySoundSink;
import linksawakening.gameplay.LinkDialogPosition;
import linksawakening.gameplay.SignpostDialogRef;
import linksawakening.state.Direction;
import linksawakening.state.PlayerState;
import linksawakening.state.PowerUp;
import linksawakening.state.Tunic;
import linksawakening.world.room.ActiveRoom;
import linksawakening.world.room.RoomSession;
import linksawakening.world.room.RoomTransitionCoordinator;
import linksawakening.world.transition.Warp;

/** Color Dungeon branch of BigFairyEntityHandler ($06:70A7, $36:505F). */
public final class FairyQueen {
    private enum Phase {
        IDLE,
        CHOICE,
        CONFIRM,
        PREPARE,
        RELAX,
        TRANSFORM,
        REWARD,
        RESTORE,
        FAREWELL
    }

    private final RoomSession rooms;
    private final Link link;
    private final PlayerState player;
    private final DialogController dialog;
    private final DialogTextLoader text;
    private final BooleanSupplier talkPressed;
    private final GameplaySoundSink sounds;
    private final RoomTransitionCoordinator transitions;
    private final Runnable clearAttack;
    private ActiveRoom chamber;
    private Phase phase = Phase.IDLE;
    private int frames;
    private Tunic choice;

    public FairyQueen(
            RoomSession rooms,
            Link link,
            PlayerState player,
            DialogSource dialogSource,
            BooleanSupplier talkPressed,
            GameplaySoundSink sounds,
            RoomTransitionCoordinator transitions,
            Runnable clearAttack) {
        this.rooms = rooms;
        this.link = link;
        this.player = player;
        this.dialog = dialogSource.controller();
        this.text = dialogSource.text();
        this.talkPressed = talkPressed;
        this.sounds = sounds;
        this.transitions = transitions;
        this.clearAttack = clearAttack;
    }

    public record DialogSource(DialogController controller, DialogTextLoader text) {}

    /** Returns true while this sequence owns the gameplay frame. */
    boolean tick(boolean canStart) {
        ActiveRoom room = rooms.rooms().hasActiveRoom() ? rooms.rooms().requireActiveRoom() : null;
        if (chamber != null && chamber != room) {
            clearSequence();
        }
        if (phase == Phase.IDLE) {
            if (!canStart
                    || dialog.isActive()
                    || room == null
                    || room.mapCategory() != Warp.CATEGORY_INDOOR
                    || room.mapId() != 0xFF
                    || room.roomId() != 1
                    || !talkPressed.getAsBoolean()
                    || link.animation().direction() != Direction.UP.javaIndex()) return false;
            var queen = room.entityView().loadedEntities().stream()
                    .filter(entity -> entity.type() == EntitySpriteHandlerCatalog.ENTITY_BIG_FAIRY)
                    .findFirst()
                    .orElse(null);
            if (queen == null
                    || Math.abs(link.position().romEntityX() - queen.x()) >= 0x10
                    || Math.abs(link.position().romEntityY() - queen.y()) >= 0x24) return false;

            chamber = room;
            rooms.rooms().setScriptedInteractionLocked(true);
            player.equipmentLevels().setPowerUp(PowerUp.NONE);
            open(0x268);
            phase = Phase.CHOICE;
            return true;
        }

        if (dialog.isActive()) return true;
        player.vitals().tickInvincibility();
        switch (phase) {
            case CHOICE -> {
                choice = dialog.choiceSelectionIndex() == 0 ? Tunic.RED : Tunic.BLUE;
                open(choice == Tunic.RED ? 0x25D : 0x2AE);
                phase = Phase.CONFIRM;
            }
            case CONFIRM -> {
                if (dialog.choiceSelectionIndex() != 0) {
                    open(0x25C);
                    phase = Phase.CHOICE;
                } else {
                    clearAttack.run();
                    link.equipment().clearRomAttackStepAnimationCountdown();
                    link.animation().showHeldItemPose();
                    sounds.play(GameplaySoundEvent.TREASURE_FOUND);
                    frames = 0x60;
                    phase = Phase.PREPARE;
                }
            }
            case PREPARE -> {
                if (--frames == 0) {
                    open(0x26B);
                    phase = Phase.RELAX;
                }
            }
            case RELAX -> {
                frames = 0;
                phase = Phase.TRANSFORM;
            }
            case TRANSFORM -> {
                if ((++frames & 3) == 0) {
                    link.animation().showTunicTransformation(choice, frames / 4);
                    if (frames == 4 * 0x20) {
                        player.equipmentLevels().setTunic(choice);
                        link.animation().clearTunicTransformationPalette();
                        open(choice == Tunic.RED ? 0x25B : 0x25A);
                        phase = Phase.REWARD;
                    }
                }
            }
            case REWARD -> {
                frames = 4 * 0x60 + 9;
                phase = Phase.RESTORE;
            }
            case RESTORE -> {
                if (--frames == 0) {
                    // TunicFairyStateA writes hLinkPositionY before opening the farewell.
                    link.position().setPixelPosition(link.position().pixelX(), 0x3A - 0x10);
                    open(0x26C);
                    phase = Phase.FAREWELL;
                }
            }
            case FAREWELL -> {
                Warp exit = chamber.firstWarp();
                rooms.rooms().setScriptedInteractionLocked(false);
                clearSequence();
                transitions.startFairyQueenExit(exit, link);
            }
            case IDLE -> throw new IllegalStateException("Fairy Queen sequence has no active phase");
        }
        return true;
    }

    private void clearSequence() {
        chamber = null;
        phase = Phase.IDLE;
        link.animation().clearTunicTransformationPalette();
    }

    private void open(int id) {
        dialog.openPreformattedForLinkY(
                text.load(new SignpostDialogRef(2, id)),
                LinkDialogPosition.dialogYFromTopLeft(link.position().pixelY()),
                id);
    }
}
