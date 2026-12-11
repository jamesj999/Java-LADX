package linksawakening.audio.apu;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

final class CgbEnvelopeWriteTest {
    @ParameterizedTest
    @CsvSource({"0x12, 0x13, 0x14, 0x11", "0x17, 0x18, 0x19, 0x22", "0x21, 0x22, 0x23, 0x88"})
    void activeZeroPaceWritesStepOrInvertLiveVolume(int envelope, int frequency, int trigger, int routing) {
        var apu = new GameBoyApu(48_000);
        apu.writeRegister(GameBoyApu.NR52, 0x80);
        apu.writeRegister(GameBoyApu.NR50, 0x77);
        apu.writeRegister(GameBoyApu.NR51, routing);
        apu.writeRegister(frequency, envelope == 0x21 ? 3 : 0);
        int triggerValue = envelope == 0x21 ? 0x80 : 0x87;

        // PyBoy 2.8.1 CGB digital peaks for this sequence are 3, 4, 12, 7.
        apu.writeRegister(envelope, 0x38);
        apu.writeRegister(trigger, triggerValue);
        assertDigitalPeak(apu, 3);
        apu.writeRegister(envelope, 0x78);
        assertDigitalPeak(apu, 4);
        apu.writeRegister(envelope, 0x70);
        assertDigitalPeak(apu, 12);
        apu.writeRegister(trigger, triggerValue);
        assertDigitalPeak(apu, 7);

        apu.writeRegister(envelope, 0xF8);
        apu.writeRegister(trigger, triggerValue);
        assertDigitalPeak(apu, 15);
        apu.writeRegister(envelope, 0x78);
        assertDigitalPeak(apu, 0);

        apu.writeRegister(envelope, 0x30);
        apu.writeRegister(trigger, triggerValue);
        apu.writeRegister(envelope, 0x78);
        assertDigitalPeak(apu, 12);
    }

    private static void assertDigitalPeak(GameBoyApu apu, int expected) {
        int[] limits = {Short.MAX_VALUE, Short.MIN_VALUE};
        apu.setMixerObserver((left, right) -> {
            limits[0] = Math.min(limits[0], left);
            limits[1] = Math.max(limits[1], left);
        });
        apu.renderInto(new short[3200], 0, 1600);
        // The pre-filter bipolar DAC maps 15 digital steps across 8192 PCM16 units.
        assertEquals(expected, (limits[1] - limits[0]) * 15.0 / 8192, 0.01);
    }
}
