package linksawakening.audio.sfx;

import java.util.Locale;
import java.util.Objects;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;

/** Reads banked ROM SFX handler pointer tables. */
final class RomSoundEffectTables {
    static final int SFX_BANK = RomSymbols.SfxPointersTable1.bank();

    private final Rom romData;

    public RomSoundEffectTables(Rom romData) {
        this.romData = Objects.requireNonNull(romData, "romData");
    }

    public int beginHandlerAddress(SoundEffect effect) {
        return handlerAddress(effect.namespace(), effect.id(), true);
    }

    public int continueHandlerAddress(SoundEffect effect) {
        return handlerAddress(effect.namespace(), effect.id(), false);
    }

    public int handlerAddress(SoundEffectNamespace namespace, int id, boolean begin) {
        Objects.requireNonNull(namespace, "namespace");
        if (id <= 0 || id > 0xFF) {
            throw new IllegalArgumentException("SFX id out of range: " + id);
        }
        RomAddress entry = table(namespace, begin).plus((id - 1) * 2);
        requireReadable(entry.offset(), 2);
        return romData.u16le(entry);
    }

    int tableBase(SoundEffectNamespace namespace, boolean begin) {
        return table(namespace, begin).address();
    }

    private static RomAddress table(SoundEffectNamespace namespace, boolean begin) {
        return switch (namespace) {
            case JINGLE -> begin ? RomSymbols.SfxPointersTable1 : RomSymbols.SfxPointersTable2;
            case WAVE -> begin ? RomSymbols.WaveSfxHandlersTable1 : RomSymbols.WaveSfxHandlersTable2;
            case NOISE -> begin ? RomSymbols.NoiseSfxHandlersTable1 : RomSymbols.NoiseSfxHandlersTable2;
        };
    }

    private void requireReadable(int offset, int length) {
        if (offset < 0 || offset + length > romData.size()) {
            throw new IllegalArgumentException("SFX table read outside ROM at offset 0x"
                    + Integer.toHexString(offset).toUpperCase(Locale.ROOT));
        }
    }
}
