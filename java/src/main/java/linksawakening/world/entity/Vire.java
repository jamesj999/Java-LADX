package linksawakening.world.entity;

import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;

/** Bank 18 owns the adult, split bats and paired projectiles. */
public final class Vire extends RomEntityRoutine {
    public Vire(Rom rom) {
        super(rom, EntityRomConstants.ENTITY_VIRE, RomSymbols.VireEntityHandler, RomSymbols.EntityInitNoop);
    }

    @Override
    public boolean advance(EntityFrameExecution frame) {
        RoomEntity entity = frame.slotFrame().entity();
        if (entity.status() != EntityStatus.ACTIVE && entity.status() != EntityStatus.INIT) {
            // Only the adult runs the custom death branch at $18:6A0A.
            if (entity.status() != EntityStatus.DYING || read8(0xC2B0 + entity.slot()) != 0) return true;
        }
        return super.advance(frame);
    }
}
