package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomBank;
import linksawakening.rom.RomSymbols;
import linksawakening.save.SaveRamStore;
import linksawakening.state.PlayerState;
import linksawakening.state.PowerUp;
import linksawakening.state.Tunic;
import linksawakening.testing.RequiresRom;
import linksawakening.testing.TestRom;
import linksawakening.world.entity.EnemyAttackContext;
import linksawakening.world.entity.RomEnemyCombatTables;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@RequiresRom
final class TunicEffectsTest {
    @Test
    void redUsesTheNextSwordTierAndBlueUsesTheNormalTier() throws Exception {
        var tables = new RomEnemyCombatTables(rom());
        int ghoul = 0xEC;
        int green = tables.resolveSwordDamage(ghoul, attack(Tunic.GREEN, false)).rawValue();
        int red = tables.resolveSwordDamage(ghoul, attack(Tunic.RED, false)).rawValue();
        assertEquals(green * 2, red);
        assertEquals(
                green,
                tables.resolveSwordDamage(ghoul, attack(Tunic.BLUE, false)).rawValue());
        for (Tunic tunic : Tunic.values()) {
            assertEquals(
                    red, tables.resolveSwordDamage(ghoul, attack(tunic, true)).rawValue());
            assertEquals(tunic == Tunic.RED, attack(tunic, false).powerRecoil());
        }
    }

    @Test
    void blueRoundsDownWithoutAMinimumAndTakesPriorityOverTheAcorn() {
        var player = new PlayerState();
        for (Tunic tunic : Tunic.values()) {
            player.equipmentLevels().setTunic(tunic);
            player.vitals().clearSubtractHealthBuffer();
            assertEquals(tunic == Tunic.BLUE ? 0 : 1, player.vitals().applyRomEnemyDamage(1));
            assertEquals(tunic == Tunic.BLUE ? 2 : 5, player.vitals().applyRomEnemyDamage(5));
            assertEquals(tunic == Tunic.BLUE ? 2 : 6, player.vitals().subtractHealthBuffer());
            assertEquals(0x50, player.vitals().invincibilityCounter());
        }
        player.equipmentLevels().setActivePowerUp(PowerUp.GUARDIAN_ACORN.romValue());
        assertEquals(2, player.vitals().applyRomEnemyDamage(4));
    }

    @Test
    void liveLinkUsesAllThreeRomPaletteRowsAcrossRoomLoadsAndSaveReload(@TempDir Path directory) throws Exception {
        Path path = directory.resolve("tunics.sav");
        var rom = rom();
        for (Tunic tunic : Tunic.values()) {
            int[] palette = readPalette(
                    rom,
                    switch (tunic) {
                        case GREEN -> RomSymbols.ObjectPalettes;
                        case RED -> RomSymbols.RedTunicPalette;
                        case BLUE -> RomSymbols.BlueTunicPalette;
                    });
            try (var game = new GameSession((pcm, rate) -> {})) {
                game.initializeHeadlessNewGame();
                var store = SaveRamStore.open(path);
                store.createNewGame(0, new int[] {1, 0, 0, 0, 0});
                game.saveState().saveRamStore = store;
                game.state().screens().selectSaveSlot(0);
                game.diagnostics().playerState().equipmentLevels().setTunic(tunic);
                assertLinkOamPalette(game, palette);

                game.debugTeleport(new Warp(Warp.CATEGORY_INDOOR, 0xFF, 0x12, 80, 96, -1));
                assertLinkOamPalette(game, palette);
                game.flows().saves().saveCurrentPlayerState();
            }

            var saved = SaveRamStore.open(path).readSlot(0);
            assertEquals(tunic.romValue(), saved.tunicType());
            try (var restored = new GameSession((pcm, rate) -> {})) {
                restored.initializeHeadlessNewGame();
                restored.flows().saves().startSavedGame(saved);
                assertEquals(
                        tunic,
                        restored.diagnostics().playerState().equipmentLevels().tunic());
                assertLinkOamPalette(restored, palette);
            }
        }
    }

    private static EnemyAttackContext attack(Tunic tunic, boolean spin) {
        return new EnemyAttackContext(1, tunic, false, spin, false, false, 0, 0);
    }

    private static void assertLinkOamPalette(GameSession game, int[] expected) {
        game.diagnostics().playerState().vitals().setInvincibilityCounter(0);
        List<int[]> palettes = new ArrayList<>();
        game.diagnostics()
                .link()
                .animation()
                .submitOam((tile, x, y, fx, fy, colors, behind) -> palettes.add(colors), 0, 0);
        assertFalse(palettes.isEmpty());
        assertArrayEquals(expected, palettes.getFirst());
    }

    private static int[] readPalette(Rom rom, RomAddress address) {
        int[] palette = new int[4];
        for (int color = 0; color < palette.length; color++) {
            palette[color] = RomBank.decodeRgb555(rom.u16le(address.plus(color * 2)));
        }
        return palette;
    }

    private static Rom rom() throws Exception {
        try (var in = TestRom.open()) {
            return Rom.of(in.readAllBytes());
        }
    }
}
