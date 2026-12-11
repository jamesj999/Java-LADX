package linksawakening.audio.apu;

import static linksawakening.audio.TestPcm.renderPcm;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

final class ApuAnalogMixerTest {
    private static final int[] DAC_REGISTERS = {GameBoyApu.NR12, GameBoyApu.NR22, GameBoyApu.NR30, GameBoyApu.NR42};
    private static final int[] TRIGGERS = {GameBoyApu.NR14, GameBoyApu.NR24, GameBoyApu.NR34, GameBoyApu.NR44};

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4})
    void dacMaskControlsMixerConnectionAndChannelTrigger(int channel) {
        int dacRegister = DAC_REGISTERS[channel - 1];
        int triggerRegister = TRIGGERS[channel - 1];
        int on = channel == 3 ? 0x80 : 0x08;
        int off = on - 1;
        GameBoyApu apu = powered(0x77, 0x11 << (channel - 1));
        apu.writeRegister(dacRegister, off);
        apu.writeRegister(triggerRegister, 0x80);
        assertFalse(apu.isChannelActive(channel));
        assertArrayEquals(new short[2], renderPcm(apu, 1));

        apu.writeRegister(dacRegister, on);
        assertFalse(apu.isChannelActive(channel), "connecting the DAC does not trigger the generator");
        assertArrayEquals(new short[] {4096, 4096}, renderPcm(apu, 1));
        apu.writeRegister(triggerRegister, 0x80);
        assertTrue(apu.isChannelActive(channel));
        apu.writeRegister(dacRegister, off);
        assertEquals(0x80, apu.readRegister(GameBoyApu.NR52));
        assertArrayEquals(new short[2], renderPcm(apu, 1));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4})
    void nr51RoutesEachDacToEitherOrBothSides(int channel) {
        int rightBit = 1 << (channel - 1);
        int leftBit = rightBit << 4;
        for (int route : new int[] {0, rightBit, leftBit, leftBit | rightBit}) {
            GameBoyApu apu = powered(0x77, route);
            apu.writeRegister(DAC_REGISTERS[channel - 1], 0x80);
            short left = (short) ((route & leftBit) == 0 ? 0 : 4096);
            short right = (short) ((route & rightBit) == 0 ? 0 : 4096);
            assertArrayEquals(new short[] {left, right}, renderPcm(apu, 1));
        }
    }

    @Test
    void nr50ScalesEachSideFromOneToEightAndIgnoresUnconnectedVin() {
        for (int level = 0; level <= 7; level++) {
            GameBoyApu apu = powered(0x88 | (level << 4) | (7 - level), 0x44);
            apu.writeRegister(GameBoyApu.NR30, 0x80);
            assertArrayEquals(
                    new short[] {(short) ((level + 1) * 512), (short) ((8 - level) * 512)}, renderPcm(apu, 1));
        }
    }

    @Test
    void waveDacHasSixteenLinearStepsWithNegativePolarity() {
        for (int digital = 0; digital <= 15; digital++) {
            GameBoyApu apu = powered(0x77, 0x44);
            apu.writeWaveRam(0, (digital << 4) | digital);
            apu.writeRegister(GameBoyApu.NR30, 0x80);
            apu.writeRegister(GameBoyApu.NR32, 0x20);
            apu.writeRegister(GameBoyApu.NR34, 0x80);
            short expected = (short) Math.round(4096.0 * (15 - 2 * digital) / 15);
            assertArrayEquals(new short[] {expected, expected}, renderPcm(apu, 1));
        }
    }

    @Test
    void disablingOneDacRemovesItsInputWhileAnUnroutedDacKeepsTheFilterConnected() {
        GameBoyApu apu = powered(0x77, 0x40);
        apu.writeRegister(GameBoyApu.NR30, 0x80);
        apu.writeRegister(GameBoyApu.NR42, 0x08);
        assertEquals(4096, renderPcm(apu, 1)[0]);
        short[] mixer = new short[2];
        apu.setMixerObserver((left, right) -> {
            mixer[0] = left;
            mixer[1] = right;
        });
        apu.writeRegister(GameBoyApu.NR30, 0);
        assertArrayEquals(new short[] {-362, 0}, renderPcm(apu, 1));
        assertArrayEquals(new short[2], mixer, "DAC off contributes zero before the capacitor tail");
    }

    private static GameBoyApu powered(int volume, int routing) {
        GameBoyApu apu = new GameBoyApu(48_000);
        apu.writeRegister(GameBoyApu.NR52, 0x80);
        apu.writeRegister(GameBoyApu.NR50, volume);
        apu.writeRegister(GameBoyApu.NR51, routing);
        return apu;
    }
}
