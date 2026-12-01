package linksawakening.app.screen;

import java.util.function.Supplier;
import linksawakening.app.services.InputServices;
import linksawakening.app.state.GameplaySounds;
import linksawakening.app.story.MusicRequests;
import linksawakening.cutscene.MarinBeach;
import linksawakening.render.RenderScreen;

public final class MarinBeachScreen extends RomCinematicScreen<MarinBeach> {
    private final Runnable recruit, resume;
    // FileSaveFadeOut returns to WORLD_LOAD_2. The staged F5 load reaches full color
    // 32 frames later, with the final 16 spent fading the room back in.
    private static final int WORLD_RELOAD_FRAMES = 32;
    private int reloadRemaining;
    private boolean recruited;

    public MarinBeachScreen(
            Supplier<MarinBeach> entry,
            InputServices input,
            MusicRequests music,
            GameplaySounds sounds,
            Runnable recruit,
            Runnable resume) {
        super(entry, input, music, sounds);
        this.recruit = recruit;
        this.resume = resume;
    }

    @Override
    public void enter() {
        super.enter();
        recruited = false;
        reloadRemaining = 0;
    }

    @Override
    public void tick() {
        if (reloadRemaining == 0) {
            super.tick();
        } else {
            finishInputFrame();
            if (--reloadRemaining == 0) resume.run();
        }
    }

    @Override
    void afterFrame() {
        if (!recruited && scene.recruiting()) {
            recruited = true;
            recruit.run();
        }
        if (scene.returnedToWorld()) reloadRemaining = WORLD_RELOAD_FRAMES;
    }

    @Override
    int entryBrightness() {
        return reloadRemaining > 0 ? Math.min(32, ((reloadRemaining + 1) / 2) * 4) : scene.entryBrightness();
    }

    public int scrollY() {
        return scene.scrollY(0);
    }

    @Override
    public RenderScreen renderScreen() {
        return reloadRemaining > 0 || subtype() < 2 ? RenderScreen.OVERWORLD : super.renderScreen();
    }
}
