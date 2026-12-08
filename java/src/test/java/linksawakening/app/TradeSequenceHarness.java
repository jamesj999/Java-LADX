package linksawakening.app;

import static org.lwjgl.glfw.GLFW.GLFW_KEY_F2;
import static org.lwjgl.glfw.GLFW.GLFW_PRESS;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import linksawakening.config.AppConfig;
import linksawakening.gameplay.DialogTextLoader;
import linksawakening.gameplay.SignpostDialogRef;
import linksawakening.rom.Rom;
import linksawakening.testing.TestRom;
import linksawakening.world.entity.RoomEntity;

/** Production-session driver for trading-sequence ROM tests: real rooms, real button edges. */
final class TradeSequenceHarness {
    final GameSession game;
    private final DialogTextLoader dialogs;
    private final Runnable stepFrame;

    private TradeSequenceHarness(GameSession game, DialogTextLoader dialogs, Runnable stepFrame) {
        this.game = game;
        this.dialogs = dialogs;
        this.stepFrame = stepFrame;
    }

    static TradeSequenceHarness start() throws Exception {
        var game = new GameSession((pcm, sampleRate) -> {});
        game.initializeHeadlessIntro();
        game.state().options().replace(AppConfig.parse("{\"debugEnabled\":true}"));
        game.onKeyEvent(GLFW_KEY_F2, GLFW_PRESS);
        return withDialogs(game, game::headlessFrame);
    }

    static TradeSequenceHarness newGame() throws Exception {
        return newGame(true);
    }

    static TradeSequenceHarness newGame(boolean renderFrames) throws Exception {
        var game = new GameSession((pcm, sampleRate) -> {});
        game.initializeHeadlessNewGame();
        return withDialogs(game, renderFrames ? game::headlessFrame : game::stepWithoutRender);
    }

    private static TradeSequenceHarness withDialogs(GameSession game, Runnable stepFrame) throws Exception {
        Rom rom;
        try (InputStream stream = TestRom.open()) {
            if (stream == null) throw new IOException("ROM required");
            rom = Rom.of(stream.readAllBytes());
        }
        return new TradeSequenceHarness(game, DialogTextLoader.loadFromRom(rom), stepFrame);
    }

    HeadlessGameDriver.Diagnostics d() {
        return game.diagnostics();
    }

    void frames(int count) {
        for (int i = 0; i < count; i++) stepFrame.run();
    }

    void press(String button) {
        game.headlessButton(button, true);
        stepFrame.run();
        game.headlessButton(button, false);
    }

    RoomEntity entity(int type) {
        return d().roomSession().rooms().activeRoomOrNull().entities().loadedEntities().stream()
                .filter(e -> e.type() == type)
                .findFirst()
                .orElse(null);
    }

    /** Runs frames until a dialog is open, failing after {@code limit}. */
    boolean runUntilDialog(int limit) {
        for (int i = 0; i < limit; i++) {
            if (d().dialogController().isActive()) return true;
            stepFrame.run();
        }
        return d().dialogController().isActive();
    }

    /** Advances every page with A edges until the dialog closes; {@code choice} 0/1 picks an answer. */
    void finishDialog(int choice) {
        for (int frame = 0; frame < 4000 && d().dialogController().isActive(); frame++) {
            if (d().dialogController().isChoicePrompt()
                    && d().dialogController().choiceSelectionIndex() != choice) {
                game.headlessButton("right", frame % 16 < 4);
            } else {
                game.headlessButton("right", false);
                game.headlessButton("a", frame % 24 < 8);
            }
            int cooldown = d().dialogController().dialogCooldown();
            stepFrame.run();
            // The entity may open its reply on the very frame the previous dialog finishes closing.
            if (d().dialogController().dialogCooldown() > cooldown) break;
        }
        game.headlessButton("a", false);
        game.headlessButton("right", false);
    }

    /**
     * True when the open dialog's revealed text is the start of the ROM dialog {@code globalId}. Text is read
     * from the user's ROM at runtime and compared as letters only; no ROM text is stored in tests.
     */
    boolean showsDialog(int globalId) {
        String expected = letters(dialogs.load(new SignpostDialogRef(globalId >>> 8, globalId & 0xFF))
                .replace("#####", "LINK "));
        String visible = letters(d().dialogController().visibleText());
        for (int frame = 0;
                frame < 240 && visible.length() < 12 && d().dialogController().isActive();
                frame++) {
            stepFrame.run();
            visible = letters(d().dialogController().visibleText());
        }
        if (visible.length() < 4) return false;
        String prefix = visible.substring(0, Math.min(visible.length(), 12));
        lastComparison = prefix + " / " + expected;
        return expected.startsWith(prefix);
    }

    /** The last compared revealed prefix and ROM text, for assertion messages. */
    String lastComparison = "";

    private static String letters(String text) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isLetter(c)) out.append(c);
        }
        return out.toString().toLowerCase(Locale.ROOT);
    }
}
