package linksawakening.app.screen;

import java.util.function.Supplier;
import linksawakening.app.services.InputServices;
import linksawakening.app.state.GameplaySounds;
import linksawakening.app.story.MusicRequests;
import linksawakening.audio.sfx.SoundEffectNamespace;
import linksawakening.cutscene.EggEnding;
import linksawakening.render.*;

/** The Egg stairs transfer input ownership here until the standalone sea sequence. */
public final class EndingScreen implements Screen {
    private final Supplier<EggEnding> entry;
    private final InputServices input;
    private final MusicRequests music;
    private final GameplaySounds sounds;
    private EggEnding scene;
    private EggEndingLayer layer;

    public EndingScreen(Supplier<EggEnding> entry, InputServices input, MusicRequests music, GameplaySounds sounds) {
        this.entry = entry;
        this.input = input;
        this.music = music;
        this.sounds = sounds;
    }

    public void enter() {
        scene = entry.get();
        layer = new EggEndingLayer(scene);
    }

    public int subtype() {
        return scene.subtype();
    }

    public int subscene() {
        return scene.subscene();
    }

    public int dialogId() {
        return scene.dialogId();
    }

    @Override
    public void tick() {
        var config = input.inputConfig();
        var buttons = input.inputState();
        int a = config.aKey(), b = config.bKey();
        int pressed = (buttons.wasPressed(a) ? 16 : 0) | (buttons.wasPressed(b) ? 32 : 0);
        int held = (buttons.isDown(a) ? 16 : 0) | (buttons.isDown(b) ? 32 : 0);
        scene.tick(held, pressed);
        int track = scene.takeMusic();
        if (track != 0) music.playDirectMusic(track);
        sound(SoundEffectNamespace.JINGLE, scene.takeJingle());
        sound(SoundEffectNamespace.WAVE, scene.takeWave());
        sound(SoundEffectNamespace.NOISE, scene.takeNoise());
        buttons.tickEdges();
    }

    private void sound(SoundEffectNamespace channel, int id) {
        if (id != 0) sounds.sink().playRomSound(channel, id);
    }

    @Override
    public void onKey(int key, int action) {
        /* Sample button edges together in tick. */
    }

    @Override
    public GameFrameState renderState(GameFrameState state) {
        return state.withEnding(layer);
    }

    @Override
    public RenderScreen renderScreen() {
        return scene.subtype() < 2 ? RenderScreen.OVERWORLD : RenderScreen.ENDING;
    }

    /** $17:7F57 saturates RGB555 channels in increments of 6, 12 and 24. */
    public int fadeRoomColor(int rgb) {
        int step = scene.roomFadeStep();
        if (step == 0) return rgb;
        return channel(rgb >> 16, step * 6) << 16 | channel(rgb >> 8, step * 12) << 8 | channel(rgb, step * 24);
    }

    private static int channel(int value, int increment) {
        return Math.min(31, ((value & 255) * 31 + 127) / 255 + increment) * 255 / 31;
    }
}
