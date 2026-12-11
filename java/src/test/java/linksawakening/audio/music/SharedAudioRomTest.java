package linksawakening.audio.music;

import static linksawakening.audio.sfx.SoundEffectNamespace.JINGLE;
import static linksawakening.audio.sfx.SoundEffectNamespace.NOISE;
import static linksawakening.audio.sfx.SoundEffectNamespace.WAVE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import linksawakening.audio.apu.GameBoyApu;
import linksawakening.audio.sfx.SoundEffectNamespace;
import linksawakening.audio.sfx.SoundEffectPlayer;
import linksawakening.rom.Rom;
import linksawakening.testing.RequiresRom;
import linksawakening.testing.TestRom;
import org.junit.jupiter.api.Test;

@RequiresRom
public final class SharedAudioRomTest {
    private record Request(int tick, int id) {}

    private record Scenario(
            SoundEffectNamespace namespace,
            int track,
            int firstRegister,
            int lastRegister,
            int release,
            int firstMusicNote,
            List<Request> requests,
            List<Integer> resumedWrites) {
        int requestAt(int tick) {
            return requests.stream()
                    .filter(request -> request.tick() == tick)
                    .findFirst()
                    .map(Request::id)
                    .orElse(0);
        }
    }

    // Release and resumed note expectations are from CGB ROM instruction hooks.
    private static final List<Scenario> SCENARIOS = List.of(
            new Scenario(
                    JINGLE,
                    0x05,
                    0x10,
                    0x14,
                    123,
                    128,
                    List.of(new Request(7, 2), new Request(8, 3), new Request(13, 1)),
                    List.of(0x1180, 0x1245, 0x135B, 0x1486)),
            new Scenario(
                    WAVE,
                    0x05,
                    0x1A,
                    0x1E,
                    44,
                    48,
                    List.of(new Request(7, 3), new Request(8, 1), new Request(13, 4)),
                    List.of(0x1C20, 0x1D89, 0x1E86)),
            new Scenario(
                    NOISE,
                    0x09,
                    0x20,
                    0x23,
                    86,
                    90,
                    List.of(new Request(7, 5), new Request(8, 0x0C), new Request(9, 5)),
                    List.of(0x203A, 0x2181, 0x2210, 0x23C0)));

    @Test
    void mixedChannelsMatchRomHandoffAndFollowTheOriginalScoreTimeline() throws IOException {
        Rom rom = loadRom();
        for (Scenario scenario : SCENARIOS) {
            var mixed = capture(rom, scenario, true, true);
            var effects = capture(rom, scenario, false, true);
            var music = capture(rom, scenario, true, false);
            int start = scenario.requests().getFirst().tick();
            assertTrue(music.subList(start, scenario.release()).stream().anyMatch(frame -> !frame.isEmpty()));
            for (int tick = start; tick <= scenario.release(); tick++) {
                assertEquals(effects.get(tick), mixed.get(tick), scenario.namespace() + " tick " + tick);
            }
            for (int tick = scenario.release() + 1; tick < scenario.firstMusicNote(); tick++) {
                // The ROM pauses the wave volume counter during SFX while the note countdown continues.
                var expected = scenario.namespace() == WAVE && tick == 46 ? List.of(0x1C40) : List.of();
                assertEquals(expected, mixed.get(tick), scenario.namespace() + " tick " + tick);
            }
            int resume = scenario.firstMusicNote();
            var resumed = mixed.get(resume);
            assertEquals(
                    scenario.resumedWrites(),
                    resumed.subList(resumed.size() - scenario.resumedWrites().size(), resumed.size()),
                    scenario.namespace().toString());
            assertTrue(music.get(resume).containsAll(scenario.resumedWrites()));
        }
    }

    @Test
    void romPriorityPreemptsAndRejectsExpectedAuditionRequests() throws IOException {
        Rom rom = loadRom();
        for (Scenario scenario : SCENARIOS) {
            var effects = new SoundEffectPlayer(new GameBoyApu(48000), rom);
            for (Request request : scenario.requests()) {
                effects.play(effects.catalog()
                        .find(scenario.namespace(), request.id())
                        .orElseThrow());
                int accepted =
                        switch (scenario.namespace()) {
                            case JINGLE -> request.tick() < 13 ? 2 : 1;
                            case WAVE -> request.tick() < 8 ? 3 : 1;
                            case NOISE -> request.tick() < 8 ? 5 : 0x0C;
                        };
                assertEquals(accepted, effects.currentEffect().id(), scenario.namespace() + " tick " + request.tick());
            }
        }
    }

    @Test
    void waveSlotCanOwnSquare2AndSeparatelyBlockWaveformLoads() throws IOException {
        Rom rom = loadRom();
        var effects = new SoundEffectPlayer(new GameBoyApu(48000), rom);
        effects.request(effects.catalog().find(WAVE, 0x21).orElseThrow());
        effects.advanceSharedFrame();
        assertTrue(effects.ownsChannel(2));
        assertFalse(effects.ownsChannel(3));
        assertTrue(effects.blocksWaveformLoad());
    }

    @Test
    void realOverworldWavePatternReturnsAtTheResumedNote() throws IOException {
        Rom rom = loadRom();
        var apu = new GameBoyApu(48000);
        var effects = new SoundEffectPlayer(apu, rom);
        var driver = new MusicDriver(rom, apu);
        driver.setSoundEffectState(effects::ownsChannel, effects::blocksWaveformLoad, effects::takeWaveRestoreRequest);
        effects.advanceSharedFrame();
        driver.startShared(MusicCatalog.fromRom(rom).requireTrack(0x05));
        driver.tick60Hz();
        int[] pattern =
                java.util.stream.IntStream.range(0, 16).map(apu::readWaveRam).toArray();

        for (int tick = 1; tick <= 48; tick++) {
            if (tick == 7) effects.request(effects.catalog().find(WAVE, 3).orElseThrow());
            if (tick == 8) effects.request(effects.catalog().find(WAVE, 1).orElseThrow());
            effects.advanceSharedFrame();
            driver.tick60Hz();
            if (tick == 8 || tick == 47)
                assertFalse(java.util.Arrays.equals(
                        pattern,
                        java.util.stream.IntStream.range(0, 16)
                                .map(apu::readWaveRam)
                                .toArray()));
        }
        for (int i = 0; i < pattern.length; i++) assertEquals(pattern[i], apu.readWaveRam(i));
    }

    @Test
    void silenceAndTrackChangesClearSquareAndWaveInBothBanks() throws IOException {
        Rom rom = loadRom();
        for (int bank : new int[] {0x1B, 0x1E}) {
            for (boolean silence : new boolean[] {false, true}) {
                var effects = new SoundEffectPlayer(new GameBoyApu(48000), rom);
                effects.request(effects.catalog().find(JINGLE, 2).orElseThrow());
                effects.request(effects.catalog().find(WAVE, 1).orElseThrow());
                effects.request(effects.catalog().find(NOISE, 0x0C).orElseThrow());
                effects.advanceSharedFrame();
                assertTrue(effects.ownsChannel(1));
                assertTrue(effects.ownsChannel(3));
                assertTrue(effects.ownsChannel(4));

                effects.changeMusicTrack(bank, silence);
                assertFalse(effects.ownsChannel(1));
                assertFalse(effects.ownsChannel(3));
                assertTrue(effects.ownsChannel(4));
            }
        }
    }

    /** Writes local register evidence consumed by tools/audio/compare_channel_stealing.py. */
    public static void main(String[] args) throws IOException {
        Rom rom = loadRom();
        try (var output = Files.newBufferedWriter(Path.of(args[0]))) {
            for (Scenario scenario : SCENARIOS) {
                var trace = capture(rom, scenario, true, true);
                for (int tick = 0; tick < trace.size(); tick++) {
                    output.write("%s %d %d %d %d %d %d %d"
                            .formatted(
                                    scenario.namespace(),
                                    tick,
                                    scenario.track(),
                                    scenario.requestAt(tick),
                                    scenario.firstRegister(),
                                    scenario.lastRegister(),
                                    scenario.release(),
                                    scenario.firstMusicNote()));
                    for (int write : trace.get(tick)) output.write(" %04x".formatted(write));
                    output.newLine();
                }
            }
        }
    }

    private static List<List<Integer>> capture(Rom rom, Scenario scenario, boolean music, boolean effects) {
        var trace = new ArrayList<List<Integer>>();
        List<Integer> writes = new ArrayList<>();
        try (var player = new FrameAudioPlayer(rom, 48_000, (pcm, rate) -> {})) {
            player.setRegisterObserver((register, value) -> {
                if (register >= scenario.firstRegister() && register <= scenario.lastRegister()) {
                    writes.add(register << 8 | value);
                }
            });
            if (music) player.play(MusicCatalog.fromRom(rom).requireTrack(scenario.track()));
            for (int tick = 0; tick <= scenario.firstMusicNote(); tick++) {
                int id = scenario.requestAt(tick);
                if (effects && id != 0) player.requestSoundEffect(scenario.namespace(), id);
                player.update();
                trace.add(List.copyOf(writes));
                writes.clear();
            }
        }
        return trace;
    }

    private static Rom loadRom() throws IOException {
        try (var input = TestRom.open()) {
            return Rom.of(input.readAllBytes());
        }
    }
}
