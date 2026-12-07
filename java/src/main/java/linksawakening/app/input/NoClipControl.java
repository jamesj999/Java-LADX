package linksawakening.app.input;

import java.util.Objects;
import linksawakening.app.state.DebugState;
import linksawakening.diagnostics.DebugLog;
import linksawakening.entity.Link;

/**
 * Keeps the session debug flag and Link's motion gate synchronized. One instance is retained for the owning
 * session.
 */
public final class NoClipControl {
    private final DebugState state;
    private final Link link;

    public NoClipControl(DebugState state, Link link) {
        this.state = Objects.requireNonNull(state);
        this.link = Objects.requireNonNull(link);
    }

    public void toggleNoClip() {
        state.setNoClip(!state.debugNoClip());
        link.motion().setDebugNoClip(state.debugNoClip());
        DebugLog.log("Debug no-clip: " + (state.debugNoClip() ? "ON" : "OFF"));
    }
}
