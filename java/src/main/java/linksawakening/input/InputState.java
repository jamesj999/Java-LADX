package linksawakening.input;

import static linksawakening.input.KeyCodes.PRESS;
import static linksawakening.input.KeyCodes.RELEASE;

import java.util.Arrays;

/**
 * Polled held-key state, separate from GLFW's one-shot press/release events.
 * The GLFW key callback feeds {@link #onKeyEvent(int, int)}; game logic then
 * queries {@link #isDown(int)} each frame.
 *
 * <p>{@link #wasPressed(int)} / {@link #wasReleased(int)} retain host
 * edges, including a short tap between frames. Call {@link #tickEdges()} once per frame
 * after all game logic has consumed the edges to arm the next frame.
 */
public final class InputState {

    private static final int MAX_KEYS = 512;

    private final boolean[] down = new boolean[MAX_KEYS];
    private final boolean[] previouslyDown = new boolean[MAX_KEYS];
    private final boolean[] pressed = new boolean[MAX_KEYS];
    private final boolean[] released = new boolean[MAX_KEYS];

    public void onKeyEvent(int key, int action) {
        if (key < 0 || key >= MAX_KEYS) {
            return;
        }
        if (action == PRESS && !down[key]) {
            down[key] = true;
            pressed[key] = true;
        } else if (action == RELEASE && down[key]) {
            down[key] = false;
            released[key] = true;
        }
    }

    public boolean isDown(int key) {
        if (key < 0 || key >= MAX_KEYS) {
            return false;
        }
        return down[key];
    }

    /** ReadJoypadState ($00:2879–2880) sees a continuous hold when both samples are down. */
    public boolean wasDownLastFrame(int key) {
        return key >= 0 && key < MAX_KEYS && previouslyDown[key];
    }

    public boolean wasPressed(int key) {
        if (key < 0 || key >= MAX_KEYS) {
            return false;
        }
        return pressed[key];
    }

    /** Consume a press handled by an interaction before equipment dispatch. */
    public void consumePress(int key) {
        if (key >= 0 && key < MAX_KEYS) pressed[key] = false;
    }

    public boolean wasReleased(int key) {
        if (key < 0 || key >= MAX_KEYS) {
            return false;
        }
        return released[key];
    }

    /** Discard held keys and edges when entering/leaving a modal debug UI. */
    public void clear() {
        Arrays.fill(down, false);
        tickEdges();
    }

    /** Clear consumed edges while retaining held state for the next frame. */
    public void tickEdges() {
        System.arraycopy(down, 0, previouslyDown, 0, down.length);
        Arrays.fill(pressed, false);
        Arrays.fill(released, false);
    }
}
