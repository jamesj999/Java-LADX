package linksawakening.app.screen;

import java.util.function.Supplier;
import linksawakening.app.services.InputServices;
import linksawakening.app.state.GameplaySounds;
import linksawakening.app.story.MusicRequests;
import linksawakening.cutscene.EggEnding;
import linksawakening.render.GameFrameState;
import linksawakening.render.RenderScreen;

public final class EndingScreen extends RomCinematicScreen<EggEnding> {
    public EndingScreen(Supplier<EggEnding> entry, InputServices input, MusicRequests music, GameplaySounds sounds) {
        super(entry, input, music, sounds);
    }

    public int subscene() {
        return scene.subscene();
    }

    @Override
    public GameFrameState renderState(GameFrameState state) {
        // CreditsFadeoutHandler animates the stairs after HideAllSprites clears Link.
        if (scene.subtype() == 1)
            state.withLink(null).withTransientVfx(null, null, null).withDroppableRupees(null);
        return super.renderState(state);
    }

    @Override
    public RenderScreen renderScreen() {
        return scene.subtype() < 2 ? RenderScreen.OVERWORLD : RenderScreen.ROM_CINEMATIC;
    }

    /** $17:7F57 adds six to each RGB555 component (green and blue are shifted in the packed bytes). */
    @Override
    int entryBrightness() {
        return scene.roomFadeStep() * 6;
    }
}
