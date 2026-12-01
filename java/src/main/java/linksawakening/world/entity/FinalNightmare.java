package linksawakening.world.entity;

import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;

/** Egg-specific weapon input, sprite sheets and ending handoff. */
public final class FinalNightmare extends RomEntityRoutine {
    private static final int wFinalNightmareForm = 0xD219, sheet2 = 0xC195, sheet3 = 0xC196, arenaStatus = 0xDA74;
    private static final int swordOriginY = 0xC145, hLinkPositionZ = 0xFFA2;
    private int sheets = -1;

    public FinalNightmare(Rom rom) {
        super(
                rom,
                EntityRomConstants.ENTITY_FINAL_NIGHTMARE,
                RomSymbols.FinalNightmareEntityHandler,
                RomSymbols.EntityInitFinalNightmare);
    }

    @Override
    void importSpecialInput(EntityFrameExecution f) {
        if (read8(wFinalNightmareForm) == 2 && f.linkState().shovelActive()) {
            // Bank 02:4B55 enables the directional shovel rectangle only against Agahnim.
            write8(swordOriginY, f.inputs().linkEntityY() - read8(hLinkPositionZ));
            run(RomSymbols.func_020_4B4A, 0);
            write8(wSwordCollisionEnabled, 1);
        }
    }

    @Override
    void publishSpecialEffects(EntityFrameExecution f) {
        f.roomVariables().setDethlForm(read8(wFinalNightmareForm) == 5);
        int selectors = read8(sheet2) * 256 + read8(sheet3);
        if (selectors != sheets && f.roomInspection().spriteTiles() != null) {
            f.roomInspection()
                    .setSpriteTiles(f.roomInspection()
                            .spriteTiles()
                            .withNightmareSheets(rom(), selectors >>> 8, selectors & 255));
            sheets = selectors;
        }
        if (read8(arenaStatus) != 0) {
            f.lifecycle().requestRoomStatusMask(read8(arenaStatus));
            write8(arenaStatus, 0);
        }
        if (read8(0xDB95) == 1) f.roomInspection().reachEnding();
    }
}
