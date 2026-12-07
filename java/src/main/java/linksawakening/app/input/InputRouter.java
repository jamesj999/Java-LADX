package linksawakening.app.input;

import static linksawakening.app.input.ApplicationKeys.KEY_F1;
import static linksawakening.app.input.ApplicationKeys.KEY_F2;
import static linksawakening.app.input.ApplicationKeys.KEY_F3;
import static linksawakening.input.KeyCodes.KEY_ENTER;
import static linksawakening.input.KeyCodes.KEY_ESCAPE;
import static linksawakening.input.KeyCodes.KEY_LEFT_SHIFT;
import static linksawakening.input.KeyCodes.KEY_RIGHT_SHIFT;
import static linksawakening.input.KeyCodes.PRESS;
import static linksawakening.input.KeyCodes.RELEASE;
import static linksawakening.world.room.RoomConstants.ROOM_OBJECTS_BASE;
import static linksawakening.world.room.RoomConstants.ROOM_OBJECT_ROW_STRIDE;

import java.util.Objects;
import linksawakening.app.gameplay.DebugScroll;
import linksawakening.app.screen.FileSaveScreen;
import linksawakening.app.screen.GameplayScreen;
import linksawakening.app.screen.LetterPictureScreen;
import linksawakening.app.screen.Screen;
import linksawakening.app.screen.ScreenKind;
import linksawakening.app.screen.TitleScreen;
import linksawakening.app.screen.WorldMapScreen;
import linksawakening.app.services.InputServices;
import linksawakening.app.services.PlayerServices;
import linksawakening.app.services.UiServices;
import linksawakening.app.services.WorldServices;
import linksawakening.app.state.SessionState;
import linksawakening.config.AppConfig;
import linksawakening.cutscene.CutsceneManager;
import linksawakening.diagnostics.DebugLog;
import linksawakening.gameplay.GameplayDialogInput;
import linksawakening.input.InputConfig;
import linksawakening.input.InputState;
import linksawakening.rom.RomTables;
import linksawakening.state.InventoryItem;
import linksawakening.world.room.ActiveRoom;
import linksawakening.world.transition.ScrollController;
import linksawakening.world.transition.Warp;

/**
 * Routes host keys and queued gameplay edges to their screen and interaction owners. One instance is
 * retained for the owning session.
 */
// Menu direction is a signed selection step, not a cardinal facing.
public final class InputRouter implements DebugScroll {

    private final InputServices input;
    private final WorldServices world;
    private final PlayerServices player;
    private final UiServices ui;
    private final SessionState state;
    private final InputActions actions;

    public InputRouter(
            InputServices input,
            WorldServices world,
            PlayerServices player,
            UiServices ui,
            SessionState state,
            InputActions actions) {
        this.input = Objects.requireNonNull(input);
        this.world = Objects.requireNonNull(world);
        this.player = Objects.requireNonNull(player);
        this.ui = Objects.requireNonNull(ui);
        this.state = Objects.requireNonNull(state);
        this.actions = Objects.requireNonNull(actions);
    }

    public void onKeyEvent(int key, int action) {
        var fileLoad = state.screens().fileLoad;
        if (fileLoad != null && fileLoad.blocksControl()) {
            input.inputState().onKeyEvent(key, action);
            return;
        }
        // Desktop shortcut only: Escape never enters the Game Boy button state.
        if (key == KEY_ESCAPE) {
            if (action == PRESS) {
                Screen current = actions.navigator().current();
                if (current instanceof GameplayScreen gameplay) {
                    gameplay.requestFileSave();
                } else if (!(current instanceof FileSaveScreen)
                        && !(current instanceof WorldMapScreen)
                        && !(current instanceof LetterPictureScreen)) {
                    actions.lifecycle().requestStop();
                }
            }
            return;
        }
        {
            input.inputState().onKeyEvent(key, action);
        }

        if (action == PRESS && state.options().config().debugEnabled()) {
            if (key == KEY_F2) {
                actions.navigator().startDebugGameplay();
                return;
            }
            if (key == KEY_F3) {
                actions.debug().toggleNoClip();
                return;
            }
        }

        actions.navigator().current().onKey(key, action);
    }

    public void gameplayKey(int key, int action) {
        if (player.link().airborne().romMotionState() == 0x0A
                || player.link().status().isPassingOut()
                || player.link().airborne().warpHoleControlsLink()) return;
        if (action != PRESS) return;

        if (world.roomSession().doors().tailCaveKeyholeSequenceActive()) {
            return;
        }

        if (actions.story().marinWakeUpBlocksKeyInput()) {
            if (GameplayDialogInput.handleOverworldKeyPress(key, action, input.inputConfig(), ui.dialogController())) {
                state.input().consume();
            }
            return;
        }

        if (GameplayDialogInput.handleOverworldKeyPress(key, action, input.inputConfig(), ui.dialogController())) {
            state.input().consume();
            return;
        }
        // ApplyGotItem bypasses InitGotItemSequence ($00:1040-1077),
        // including its inventory/map and normal interaction input.
        if (player.link().animation().dialogGotItemActive()
                || world.roomSession().entityState().saleTradeInProgress()
                || world.roomSession().rooms().scriptedInteractionLocked()) return;

        if (actions.story().tryOpenTarinShieldDialog(key)) {
            return;
        }
        if (actions.story().tryOpenMarinFollowUpDialog(key)) {
            return;
        }
        if (actions.dialogs().tryOpenChest(key)) {
            var inventory = player.playerState().inventory();
            int item = key == input.inputConfig().aKey() ? inventory.itemA() : inventory.itemB();
            if (item == InventoryItem.BOMBS.romValue()) {
                // The chest interaction owns this press. The ROM spawns the chest item
                // without a bomb, even when the opening button has Bombs equipped.
                input.inputState().consumePress(key);
            }
            return;
        }
        if (actions.dialogs().tryOpenOverworldDialog(key)) {
            return;
        }

        if (!player.link().status().recoveryBlocksInput())
            ui.inventoryController().dispatchToggleInput();

        // Debug: F1 dumps Link's surrounding cells with object IDs and
        // physics flags, to diagnose walk-through-wall/tree reports.
        if (shouldRunDebugDump(state.options().config(), key, action)) {
            dumpLinkSurroundings();
        }
    }

    public static boolean skipIntroCutsceneIfRequested(int key, int action, CutsceneManager manager) {
        return key == KEY_ENTER && action == PRESS && manager != null && manager.skipIntroToTitle();
    }

    public static boolean shouldRunDebugDump(AppConfig config, int key, int action) {
        return config.debugEnabled() && key == KEY_F1 && action == PRESS;
    }

    public void dumpLinkSurroundings() {
        if (!world.roomSession().rooms().hasActiveRoom()) return;
        ActiveRoom room = world.roomSession().rooms().activeRoomOrNull();
        int[] roomObjectsArea = room.roomObjectsArea();
        int lx = player.link().position().pixelX();
        int ly = player.link().position().pixelY();
        DebugLog.log("=== Link debug dump ===");
        DebugLog.log("roomId=" + String.format("%02X", room.roomId()) + " mapCat=" + room.mapCategory() + " mapId="
                + String.format("%02X", room.mapId()));
        DebugLog.log("Link pixel (" + lx + "," + ly + ") tile=" + String.format("%02X", Warp.packTileLocation(lx, ly)));
        int centerCol = (lx + 8) >> 4;
        int centerRow = (ly + 8) >> 4;
        int tableIdx = (room.mapCategory() == Warp.CATEGORY_OVERWORLD)
                ? RomTables.PHYSICS_TABLE_OVERWORLD
                : RomTables.PHYSICS_TABLE_INDOORS1;
        for (int dy = -1; dy <= 2; dy++) {
            StringBuilder sb = new StringBuilder(" row " + (centerRow + dy) + ":");
            for (int dx = -1; dx <= 2; dx++) {
                int col = centerCol + dx;
                int row = centerRow + dy;
                if (col < 0 || col > 9 || row < 0 || row > 7) {
                    sb.append(" --");
                    continue;
                }
                int areaIndex = ROOM_OBJECTS_BASE + row * ROOM_OBJECT_ROW_STRIDE + col;
                int id = roomObjectsArea[areaIndex];
                int flag = actions.tables().physicsTables().objectPhysicsFlag(tableIdx, id);
                sb.append(" id=")
                        .append(String.format("%02X", id))
                        .append("(fl=")
                        .append(String.format("%02X", flag))
                        .append(")");
            }
            DebugLog.log(sb.toString());
        }
    }

    @Override
    public boolean tryDebugScreenScroll() {
        if (!input.inputState().isDown(KEY_LEFT_SHIFT) && !input.inputState().isDown(KEY_RIGHT_SHIFT)) {
            return false;
        }
        int direction = input.inputState().isDown(input.inputConfig().leftKey())
                ? ScrollController.LEFT
                : input.inputState().isDown(input.inputConfig().rightKey())
                        ? ScrollController.RIGHT
                        : input.inputState().isDown(input.inputConfig().upKey())
                                ? ScrollController.UP
                                : input.inputState().isDown(input.inputConfig().downKey())
                                        ? ScrollController.DOWN
                                        : ScrollController.NONE;
        if (direction == ScrollController.NONE
                || world.scrollController().isActive()
                || world.transitionController().isInputBlocked()
                || !world.roomSession().rooms().hasActiveRoom()) {
            return false;
        }
        int category = world.roomSession().rooms().activeRoomOrNull().mapCategory();
        var position = player.link().position();
        int x = position.pixelX();
        int y = position.pixelY();
        switch (direction) {
            case ScrollController.LEFT -> position.setPixelPosition(-4, y);
            case ScrollController.RIGHT -> position.setPixelPosition(147, y);
            case ScrollController.UP -> position.setPixelPosition(x, -4);
            case ScrollController.DOWN -> position.setPixelPosition(x, 115);
            default -> throw new AssertionError(direction);
        }
        position.captureRomFinalPosition();
        switch (direction) {
            case ScrollController.LEFT -> position.applyRomFinalPosition(0xF0, 0);
            case ScrollController.RIGHT -> position.applyRomFinalPosition(0x10, 0);
            case ScrollController.UP -> position.applyRomFinalPosition(0, 0xF0);
            case ScrollController.DOWN -> position.applyRomFinalPosition(0, 0x10);
            default -> throw new AssertionError(direction);
        }
        if (category == Warp.CATEGORY_OVERWORLD) {
            world.roomTransitionCoordinator().handleOverworldBoundary(player.link());
        } else {
            world.roomTransitionCoordinator().handleWarpAndIndoorBoundaries(player.link());
        }
        return world.scrollController().isActive();
    }

    public static boolean shouldEnterFileSelection(Screen screen, int key, int action) {
        return screen instanceof TitleScreen && key == KEY_ENTER && action == PRESS;
    }
    /** presentSaveScreenIfNeeded ($00:0E46), before ordinary frame input. */
    public boolean tryPresentFileSave() {
        // Consume before gating: a blocked desktop request must not fire later.
        boolean requested =
                actions.navigator().current() instanceof GameplayScreen gameplay && gameplay.consumeFileSaveRequest();
        if (player.link().status().isPassingOut()
                || world.roomSession().doors().tailCaveKeyholeSequenceActive()
                || actions.story().marinWakeUpBlocksKeyInput()) return false;
        if ((requested
                        || shouldEnterFileSave(
                                input.inputConfig(),
                                input.inputState(),
                                input.inputConfig().selectKey(),
                                PRESS))
                && canPresentFileSave()) {
            actions.saves().startFileSave();
            return true;
        }
        return false;
    }

    public boolean tryPresentLetterPicture() {
        if (!world.roomSession().entities().consumeLetterPictureRequest()) return false;
        ((LetterPictureScreen) actions.navigator().screen(ScreenKind.LETTER_PICTURE)).open();
        return true;
    }

    public boolean tryPresentWorldMap() {
        var keys = input.inputConfig();
        var buttons = input.inputState();
        var rooms = world.roomSession();
        if (rooms.entities().consumeLibraryMapRequest()) {
            ((WorldMapScreen) actions.navigator().screen(ScreenKind.WORLD_MAP)).open(true);
            return true;
        }
        if (!buttons.wasPressed(keys.selectKey())
                || buttons.isDown(keys.aKey())
                || buttons.isDown(keys.bKey())
                || buttons.isDown(keys.menuOpenKey())
                || !rooms.hasRoom()
                || rooms.doors().tailCaveKeyholeSequenceActive()
                || rooms.entityState().gotItemPresentationActive()
                || player.link().animation().dialogGotItemActive()
                || ui.dialogController().isActive()
                || actions.story().marinWakeUpBlocksKeyInput()
                || !canPresentFileSave()) {
            return false;
        }
        if (actions.navigator().screen(ScreenKind.WORLD_MAP) instanceof WorldMapScreen map) {
            map.open();
            return true;
        }
        return false;
    }

    public static boolean shouldEnterFileSave(InputConfig inputConfig, InputState inputState, int key, int action) {
        if (inputConfig == null || inputState == null || action != PRESS) {
            return false;
        }
        return inputState.isDown(inputConfig.aKey())
                && inputState.isDown(inputConfig.bKey())
                && inputState.isDown(inputConfig.menuOpenKey())
                && inputState.isDown(inputConfig.selectKey())
                // The ROM compares the whole mask with $F0: all directions must be released.
                && !inputState.isDown(inputConfig.upKey())
                && !inputState.isDown(inputConfig.downKey())
                && !inputState.isDown(inputConfig.leftKey())
                && !inputState.isDown(inputConfig.rightKey());
    }

    public boolean canPresentFileSave() {
        return !world.roomSession().rooms().scriptedInteractionLocked()
                && !player.link().status().recoveryBlocksInput()
                && player.link().airborne().romMotionState() != 0x0A
                && !player.link().airborne().warpHoleControlsLink()
                && !world.scrollController().isActive()
                && !world.transitionController().isInputBlocked()
                && !world.roomSession().entityState().saleTradeInProgress()
                && !ui.inventoryController().shouldBlockOverworldInput()
                && !GameplayDialogInput.blocksGameplay(ui.dialogController());
    }

    // Keep JDK regex/trailing-empty-field semantics for diagnostic and fixture parsing without a Guava dependency.
    @SuppressWarnings("StringSplitter")
    public void headlessButton(String button, boolean pressed) {
        if (button.equals("none")) return;
        if (button.contains("+")) {
            for (String part : button.split("\\+")) headlessButton(part, pressed);
            return;
        }
        int key =
                switch (button) {
                    case "up" -> input.inputConfig().upKey();
                    case "down" -> input.inputConfig().downKey();
                    case "left" -> input.inputConfig().leftKey();
                    case "right" -> input.inputConfig().rightKey();
                    case "a" -> input.inputConfig().aKey();
                    case "b" -> input.inputConfig().bKey();
                    case "start" -> input.inputConfig().menuOpenKey();
                    case "select" -> input.inputConfig().selectKey();
                    case "escape" -> KEY_ESCAPE;
                    default -> throw new IllegalArgumentException("Unknown button: " + button);
                };
        onKeyEvent(key, pressed ? PRESS : RELEASE);
    }
}
