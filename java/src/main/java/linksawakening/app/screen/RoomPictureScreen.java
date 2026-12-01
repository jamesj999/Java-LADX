package linksawakening.app.screen;

import java.util.function.Supplier;
import linksawakening.app.services.InputServices;
import linksawakening.app.state.GameplaySounds;
import linksawakening.app.story.MusicRequests;
import linksawakening.cutscene.RoomPicture;
import linksawakening.render.RenderScreen;

public sealed class RoomPictureScreen<T extends RoomPicture> extends RomCinematicScreen<T> permits MarinBeachScreen {
    private final Runnable resume;
    // FileSaveFadeOut returns to WORLD_LOAD_2. The staged F5 load reaches full color
    // 32 frames later, with the final 16 spent fading the room back in.
    private static final int WORLD_RELOAD_FRAMES = 32;
    private int reloadRemaining;

    public RoomPictureScreen(
            Supplier<T> entry, InputServices input, MusicRequests music, GameplaySounds sounds, Runnable resume) {
        super(entry, input, music, sounds);
        this.resume = resume;
    }

    @Override
    public void enter() {
        super.enter();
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
        if (scene.returnedToWorld()) reloadRemaining = WORLD_RELOAD_FRAMES;
    }

    @Override
    int entryBrightness() {
        return reloadRemaining > 0 ? Math.min(32, ((reloadRemaining + 1) / 2) * 4) : scene.entryBrightness();
    }

    @Override
    public RenderScreen renderScreen() {
        return reloadRemaining > 0 || subtype() < 2 ? RenderScreen.OVERWORLD : super.renderScreen();
    }
}
