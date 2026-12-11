package linksawakening.audio.music;

import static linksawakening.audio.apu.GameBoyApu.NR14;
import static linksawakening.audio.apu.GameBoyApu.NR30;
import static linksawakening.audio.apu.GameBoyApu.NR34;
import static linksawakening.audio.apu.GameBoyApu.NR52;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.IntPredicate;
import linksawakening.audio.apu.GameBoyApu;
import linksawakening.rom.Rom;
import org.junit.jupiter.api.Test;

final class ChannelStealingAndPriorityTest {
    private final GameBoyApu apu = new GameBoyApu(48_000);
    private final List<Integer> writes = new ArrayList<>();
    private final AtomicBoolean owned = new AtomicBoolean();
    private final AtomicBoolean waveRestore = new AtomicBoolean();

    @Test
    void jingleSuppressesNotesAndMusicArticulationResumesAtItsScheduledTick() {
        MusicDriver music = start(1, 0x9D, 0x70, 0x81, 0x80, 0xA0, 0x10, 0x20, 0x4A, 0);
        music.tick60Hz();
        owned.set(true);
        apu.writeRegister(NR14, 0x87);
        writes.clear();

        for (int tick = 1; tick <= 9; tick++) music.tick60Hz();
        assertTrue(writes.isEmpty(), "the second note and the first note's articulation are both inhibited");

        owned.set(false);
        for (int tick = 10; tick <= 12; tick++) music.tick60Hz(); // halfway through the second note
        assertEquals(List.of(0x1210, 0x1484), writes, "articulation uses the score's frequency high byte");
        writes.clear();
        for (int tick = 13; tick <= 16; tick++) music.tick60Hz();
        assertTrue(writes.contains(0x1306), "the third note remains on the score's original timeline");
    }

    @Test
    void waveRestRestoresTheLatestInstrumentWithoutTriggeringASkippedNote() {
        MusicDriver music = start(3, 0x9D, 0x40, 0x40, 0x20, 0xA0, 0x10, 0x9D, 0x50, 0x40, 0x40, 0x20, 0x01, 0x4A, 0);
        music.tick60Hz();
        assertWaveform(0xA0);
        owned.set(true);
        for (int i = 0; i < 16; i++) apu.writeWaveRam(i, 0xEE);
        writes.clear();
        for (int tick = 1; tick <= 9; tick++) music.tick60Hz();
        assertTrue(writes.isEmpty());
        assertEquals(0xEE, apu.readWaveRam(0));

        owned.set(false);
        waveRestore.set(true);
        for (int tick = 10; tick < 16; tick++) music.tick60Hz();
        assertTrue(writes.isEmpty(), "release waits for a music event");
        music.tick60Hz();
        assertWaveform(0xB0);
        assertEquals(0, apu.readRegister(NR30));
        assertTrue(writes.stream().noneMatch(write -> write >>> 8 == NR34));

        writes.clear();
        for (int tick = 17; tick <= 24; tick++) music.tick60Hz();
        assertTrue(writes.contains(0x1E87));
        assertWaveform(0xB0);
    }

    @Test
    void noiseEffectDropsCompetingPercussionIncludingTheSpecialFfSequence() {
        MusicDriver music = start(4, 0xA0, 0x1A, 0xFF, 0x24, 0);
        owned.set(true);
        for (int tick = 0; tick <= 9; tick++) music.tick60Hz();
        assertTrue(writes.isEmpty());

        owned.set(false);
        for (int tick = 10; tick < 16; tick++) music.tick60Hz();
        assertTrue(writes.isEmpty(), "a suppressed FF sequence must not play after release");
        music.tick60Hz();
        assertEquals(List.of(0x2000, 0x21F2, 0x2218, 0x2380), writes);
    }

    private MusicDriver start(int channel, int... commands) {
        byte[] score = new byte[0x8000];
        score[0x4000 + 1] = 0x10;
        score[0x4000 + 2] = 0x40;
        score[0x4000 + 1 + 2 * channel] = 0x20;
        score[0x4000 + 2 + 2 * channel] = 0x40;
        score[0x4000 + 0x10] = 8;
        score[0x4000 + 0x20] = 0x30;
        score[0x4000 + 0x21] = 0x40;
        for (int i = 0; i < commands.length; i++) score[0x4000 + 0x30 + i] = (byte) commands[i];
        for (int i = 0; i < 32; i++) score[0x4000 + 0x40 + i] = (byte) (0xA0 + i);
        MusicDriver driver = new MusicDriver(Rom.of(score), apu);
        IntPredicate ownsChannel = candidate -> candidate == channel && owned.get();
        driver.setSoundEffectState(ownsChannel, () -> waveRestore.getAndSet(false));
        apu.writeRegister(NR52, 0x80);
        apu.setPrimitiveRegisterObserver((register, value) -> writes.add(register << 8 | value));
        driver.startShared(new MusicTrack(1, "Synthetic", 1, 0x4000, 0x4000, 0x4000));
        return driver;
    }

    private void assertWaveform(int firstByte) {
        for (int i = 0; i < 16; i++) assertEquals(firstByte + i, apu.readWaveRam(i));
    }
}
