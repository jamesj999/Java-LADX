package linksawakening.app.screen;

import linksawakening.app.services.InputServices;
import linksawakening.app.state.GameplaySounds;
import linksawakening.app.state.ScreenState;
import linksawakening.gameplay.GameplaySoundEvent;
import linksawakening.render.RenderScreen;
import linksawakening.ui.MenuTransition;

/** PeachPictureEntryPoint ($01:67EE) suspends the room until A, B or Start. */
public record LetterPictureScreen(
        InputServices input,
        ScreenState screens,
        GameplaySounds sounds,
        ScreenNavigator navigator,
        InputCompletion completion)
        implements Screen {
    public void open() {
        screens.menuTransition = new MenuTransition(3);
        navigator.show(ScreenKind.LETTER_PICTURE);
        completion.complete();
    }

    @Override
    public void tick() {
        var transition = screens.menuTransition;
        if (!transition.transitionFinished()) {
            transition.tick();
            if (transition.transitionFinished() && transition.returningToRoom()) {
                screens.menuTransition = null;
                navigator.show(ScreenKind.GAMEPLAY);
            }
        } else {
            var keys = input.inputConfig();
            var buttons = input.inputState();
            if (buttons.wasPressed(keys.aKey())
                    || buttons.wasPressed(keys.bKey())
                    || buttons.wasPressed(keys.menuOpenKey())) {
                sounds.sink().play(GameplaySoundEvent.MENU_VALIDATE);
                transition.close();
            }
        }
        completion.complete();
    }

    @Override
    public void onKey(int key, int action) {}

    @Override
    public RenderScreen renderScreen() {
        return RenderScreen.LETTER_PICTURE;
    }
}
