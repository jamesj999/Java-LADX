package linksawakening.audio.apu;

final class SquareChannel {
    private static final double SWEEP_CLOCK_HZ = 128.0;
    private static final double ENVELOPE_CLOCK_HZ = 64.0;
    private static final int[][] DUTY_PATTERNS = {
        {0, 0, 0, 0, 0, 0, 0, 1},
        {1, 0, 0, 0, 0, 0, 0, 1},
        {1, 0, 0, 0, 0, 1, 1, 1},
        {0, 1, 1, 1, 1, 1, 1, 0}
    };

    private final int sampleRate;
    private final LengthCounter length;
    private boolean sweepNegateUsed;
    private int sweepRegister;
    private int dutyRegister;
    private int envelopeRegister;
    private int frequencyLow;
    private int frequencyHigh;
    private boolean active;
    private int volume;
    private double phase;
    private int sweepShadowFrequency;
    private int sweepTimer;
    private boolean sweepEnabled;
    private double sweepClockAccumulator;
    private double envelopeClockAccumulator;

    SquareChannel(int sampleRate) {
        this.sampleRate = sampleRate;
        length = new LengthCounter(64, sampleRate, true);
        reset();
    }

    void reset() {
        length.reset();
        sweepNegateUsed = false;
        sweepRegister = 0;
        dutyRegister = 0;
        envelopeRegister = 0;
        frequencyLow = 0;
        frequencyHigh = 0;
        active = false;
        volume = 0;
        phase = 0.0;
        sweepShadowFrequency = 0;
        sweepTimer = 0;
        sweepEnabled = false;
        sweepClockAccumulator = 0.0;
        envelopeClockAccumulator = 0.0;
    }

    void writeSweep(int value) {
        if (sweepNegateUsed && (sweepRegister & 0x08) != 0 && (value & 0x08) == 0) {
            active = false;
        }
        sweepRegister = value & 0xFF;
    }

    void writeDuty(int value) {
        dutyRegister = value & 0xFF;
        length.load(value);
    }

    void writeEnvelope(int value) {
        if (active && (value & 0xF8) != 0) {
            volume = EnvelopeStep.writeZeroPace(volume, envelopeRegister, value);
        }
        envelopeRegister = value & 0xFF;
        // The initial volume is reloaded by trigger, not by an NRx2 write.
        if (!dacEnabled()) {
            active = false;
        }
    }

    void writeFrequencyLow(int value) {
        frequencyLow = value & 0xFF;
    }

    void writeFrequencyHigh(int value) {
        boolean enablingLength = (frequencyHigh & 0x40) == 0 && (value & 0x40) != 0;
        frequencyHigh = value & 0xFF;
        if (enablingLength && length.enableLength()) active = false;
        if ((frequencyHigh & 0x80) != 0) {
            trigger();
        }
    }

    boolean isActive() {
        return active;
    }

    void tick() {
        if (length.tick((frequencyHigh & 0x40) != 0)) {
            active = false;
        }
        if (!active) {
            return;
        }

        tickSweep();
        tickEnvelope();
    }

    double render() {
        if (!dacEnabled()) return 0.0;
        if (!active) return GameBoyApu.dacOutput(0);

        int duty = (dutyRegister >>> 6) & 0x03;
        double steps = frequencyHertz() * 8.0 / sampleRate;
        double remaining = steps;
        double highTime = 0;
        // Integrate every duty edge in this output interval rather than point sampling.
        while (remaining > 0) {
            double span = Math.min(remaining, 1.0 - (phase - Math.floor(phase)));
            highTime += DUTY_PATTERNS[duty][(int) phase & 7] * span;
            phase = (phase + span) % 8.0;
            remaining -= span;
        }
        return GameBoyApu.dacOutput((highTime / steps) * volume);
    }

    boolean dacEnabled() {
        return (envelopeRegister & 0xF8) != 0;
    }

    private void tickSweep() {
        sweepClockAccumulator += SWEEP_CLOCK_HZ / sampleRate;
        if (sweepClockAccumulator < 1.0) {
            return;
        }

        sweepClockAccumulator -= 1.0;
        sweepTimer--;
        if (sweepTimer > 0) {
            return;
        }

        sweepTimer = sweepPeriodReload();
        int period = sweepPeriod();
        if (!sweepEnabled || period == 0) {
            return;
        }

        int newFrequency = calculateSweepFrequency();
        if (newFrequency > 0x7FF) {
            active = false;
            return;
        }

        if (sweepShift() == 0) {
            return;
        }
        sweepShadowFrequency = newFrequency;
        writeFrequency(newFrequency);
        if (calculateSweepFrequency() > 0x7FF) {
            active = false;
        }
    }

    private void tickEnvelope() {
        int envelopePeriod = envelopeRegister & 0x07;
        if (envelopePeriod == 0) {
            return;
        }

        envelopeClockAccumulator += ENVELOPE_CLOCK_HZ / sampleRate;
        if (envelopeClockAccumulator < envelopePeriod) {
            return;
        }

        envelopeClockAccumulator -= envelopePeriod;
        volume = EnvelopeStep.next(volume, envelopeRegister);
    }

    private void trigger() {
        length.trigger((frequencyHigh & 0x40) != 0);
        sweepNegateUsed = false;
        active = dacEnabled();
        volume = (envelopeRegister >>> 4) & 0x0F;
        // Trigger reloads the period timer, but does not reset the duty step.
        phase = Math.floor(phase);
        sweepShadowFrequency = frequencyRegister();
        sweepTimer = sweepPeriodReload();
        sweepEnabled = sweepPeriod() != 0 || sweepShift() != 0;
        sweepClockAccumulator = 0.0;
        envelopeClockAccumulator = 0.0;
        if (sweepShift() != 0 && calculateSweepFrequency() > 0x7FF) {
            active = false;
        }
    }

    private double frequencyHertz() {
        int frequency = frequencyRegister();
        int denominator = 2048 - frequency;
        if (denominator <= 0) {
            return 0.0;
        }
        return 131_072.0 / denominator;
    }

    private int frequencyRegister() {
        return frequencyLow | ((frequencyHigh & 0x07) << 8);
    }

    private void writeFrequency(int frequency) {
        frequencyLow = frequency & 0xFF;
        frequencyHigh = (frequencyHigh & 0xF8) | ((frequency >>> 8) & 0x07);
    }

    private int calculateSweepFrequency() {
        int delta = sweepShadowFrequency >>> sweepShift();
        if ((sweepRegister & 0x08) != 0) {
            sweepNegateUsed = true;
            return sweepShadowFrequency - delta;
        }
        return sweepShadowFrequency + delta;
    }

    private int sweepPeriod() {
        return (sweepRegister >>> 4) & 0x07;
    }

    private int sweepPeriodReload() {
        int period = sweepPeriod();
        return period == 0 ? 8 : period;
    }

    private int sweepShift() {
        return sweepRegister & 0x07;
    }
}
