package linksawakening.app.screen;

import java.util.function.Supplier;
import linksawakening.app.services.InputServices;
import linksawakening.app.state.GameplaySounds;
import linksawakening.app.story.MusicRequests;
import linksawakening.cutscene.MarinBeach;

public final class MarinBeachScreen extends RoomPictureScreen<MarinBeach> {
    private final Runnable recruit;
    private boolean recruited;

    public MarinBeachScreen(
            Supplier<MarinBeach> entry,
            InputServices input,
            MusicRequests music,
            GameplaySounds sounds,
            Runnable recruit,
            Runnable resume) {
        super(entry, input, music, sounds, resume);
        this.recruit = recruit;
    }

    @Override
    public void enter() {
        super.enter();
        recruited = false;
    }

    @Override
    void afterFrame() {
        if (!recruited && scene.recruiting()) {
            recruited = true;
            recruit.run();
        }
        super.afterFrame();
    }

    public int scrollY() {
        return scene.scrollY(0);
    }
}
