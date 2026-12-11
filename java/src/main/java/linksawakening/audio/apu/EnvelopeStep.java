package linksawakening.audio.apu;

/** Shared saturating 4-bit hardware volume step for pulse and noise channels. */
final class EnvelopeStep {
    private EnvelopeStep() {}

    static int next(int volume, int register) {
        return (register & 0x08) != 0 ? Math.min(15, volume + 1) : Math.max(0, volume - 1);
    }

    /** Immediate CGB live-write effect when both envelope paces are zero. */
    static int writeZeroPace(int volume, int previous, int next) {
        if (((previous | next) & 7) != 0) return volume;
        if ((next & 8) != 0) {
            return (previous & 8) != 0 ? (volume + 1) & 0xF : volume ^ 0xF;
        }
        return (previous & 8) != 0 ? -volume & 0xF : volume;
    }
}
