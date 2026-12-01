package linksawakening.app.screen;

import java.util.function.Supplier;
import linksawakening.app.services.InputServices;
import linksawakening.app.state.GameplaySounds;
import linksawakening.app.story.MusicRequests;
import linksawakening.audio.sfx.SoundEffectNamespace;
import linksawakening.cutscene.RomCinematic;
import linksawakening.render.GameFrameState;
import linksawakening.render.RenderScreen;
import linksawakening.render.RomCinematicLayer;

/** Button sampling and ROM sound requests shared by gameplay cinematics. */
public abstract sealed class RomCinematicScreen<T extends RomCinematic> implements Screen
        permits EndingScreen, RoomPictureScreen {
    private final Supplier<T> entry;
    private final InputServices input;
    private final int[] keys;
    private final MusicRequests music;
    private final GameplaySounds sounds;
    T scene;
    private RomCinematicLayer layer;

    RomCinematicScreen(Supplier<T> entry, InputServices input, MusicRequests music, GameplaySounds sounds) {
        this.entry = entry;
        var config = input.inputConfig();
        keys = new int[] {
            config.rightKey(),
            config.leftKey(),
            config.upKey(),
            config.downKey(),
            config.aKey(),
            config.bKey(),
            config.selectKey(),
            config.menuOpenKey()
        };

        this.input = input;
        this.music = music;
        this.sounds = sounds;
    }

    public void enter() {
        scene = entry.get();
        layer = new RomCinematicLayer(scene);
    }

    @Override
    public void tick() {
        var buttons = input.inputState();
        int pressed = 0, held = 0;
        for (int i = 0; i < keys.length; i++) {
            if (buttons.wasPressed(keys[i])) pressed |= 1 << i;
            if (buttons.isDown(keys[i])) held |= 1 << i;
        }
        scene.tick(held, pressed);
        int track = scene.takeMusic();
        if (track != 0) music.playDirectMusic(track);
        sound(SoundEffectNamespace.JINGLE, scene.takeJingle());
        sound(SoundEffectNamespace.WAVE, scene.takeWave());
        sound(SoundEffectNamespace.NOISE, scene.takeNoise());
        buttons.tickEdges();
        afterFrame();
    }

    private void sound(SoundEffectNamespace channel, int id) {
        if (id != 0) sounds.sink().playRomSound(channel, id);
    }

    @Override
    public void onKey(int key, int action) {
        /* Sample button edges together in tick. */
    }

    final void finishInputFrame() {
        input.inputState().tickEdges();
    }

    void afterFrame() {}

    public int subtype() {
        return scene.subtype();
    }

    public int dialogId() {
        return scene.dialogId();
    }

    @Override
    public GameFrameState renderState(GameFrameState state) {
        return state.withCinematic(layer);
    }

    @Override
    public RenderScreen renderScreen() {
        return RenderScreen.ROM_CINEMATIC;
    }

    abstract int entryBrightness();

    public int fadeRoomColor(int rgb) {
        int step = entryBrightness();
        if (step == 0) return rgb;
        return channel(rgb >> 16, step) << 16 | channel(rgb >> 8, step) << 8 | channel(rgb, step);
    }

    private static int channel(int value, int increment) {
        return Math.min(31, ((value & 255) * 31 + 127) / 255 + increment) * 255 / 31;
    }
}
