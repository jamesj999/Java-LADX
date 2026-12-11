package linksawakening.audio.sfx;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.audio.apu.GameBoyApu;
import linksawakening.rom.Rom;
import linksawakening.rom.RomBank;
import linksawakening.rom.RomSymbols;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

final class SfxPriorityDispatchTest {
    @ParameterizedTest
    @EnumSource(SoundEffectNamespace.class)
    void dispatcherCanAcceptPreemptionAndRejectRetrigger(SoundEffectNamespace namespace) {
        int slot =
                switch (namespace) {
                    case JINGLE -> 0x60;
                    case WAVE -> 0x70;
                    case NOISE -> 0x78;
                };
        int entry =
                switch (namespace) {
                    case JINGLE -> RomSymbols.PlayActiveJingle.address();
                    case WAVE -> RomSymbols.PlayActiveWaveSfx.address();
                    case NOISE -> RomSymbols.PlayActiveNoiseSfx.address();
                };
        byte[] program = new byte[0x80000];
        // Synthetic dispatcher accepts requests except ID 2 while a continuation is installed.
        int[] instructions = {
            0xFA,
            slot,
            0xD3,
            0xFE,
            2,
            0x20,
            11, // LD A,(slot); CP 2; JR NZ,accept
            0xFA,
            slot + 1,
            0xD3,
            0xA7,
            0x28,
            5, // LD A,(continuation); AND A; JR Z,accept
            0xAF,
            0xEA,
            slot,
            0xD3,
            0xC9, // clear rejected request; RET
            0xFA,
            slot,
            0xD3,
            0xEA,
            slot + 1,
            0xD3,
            0xC9 // accept: copy request to continuation; RET
        };
        int offset = RomBank.romOffset(0x1F, entry);
        for (int i = 0; i < instructions.length; i++) program[offset + i] = (byte) instructions[i];
        var engine = new RomSoundEffectEngine(Rom.of(program), new GameBoyApu(48000));
        var first = new SoundEffect(namespace, 2, "First", "Synthetic");
        var priority = new SoundEffect(namespace, 1, "Priority", "Synthetic");

        assertTrue(engine.start(first));
        assertFalse(engine.start(first));
        assertTrue(engine.start(priority));
        assertFalse(engine.start(first));
    }
}
