package linksawakening.app;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_SEASHELL_MANSION;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_SWORD_BEAM;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.function.BooleanSupplier;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.save.SaveRamStore;
import linksawakening.state.InventoryItem;
import linksawakening.testing.RequiresRom;
import linksawakening.testing.TestRom;
import linksawakening.world.entity.EnemyAttackContext;
import linksawakening.world.entity.RomEnemyCombatTables;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@RequiresRom
final class SeashellMansionAndL2SwordTest {
    @ParameterizedTest
    @CsvSource({"5, 32", "10, 64"})
    void exactShellCountsDropOneBonusAndRememberItsCollection(int shells, int flag) throws Exception {
        try (var route = new Route(shells)) {
            route.enterMansion();
            route.walkRightUntil(route::counting, 70);
            route.until(route::rewardOnFloor, 800);
            assertEquals(shells, route.seashells());
            assertEquals(0, route.roomStatus() & flag);

            route.walkRightUntil(() -> route.dialogId() == 0x0EF, 100);
            assertEquals(shells + 1, route.seashells());
            assertEquals(flag, route.roomStatus() & flag);
            route.dismissDialog();

            // Re-enter with the exact same count so the saved flag, rather than the count, blocks another prize.
            route.walkOutOfMansion();
            route.player().progression().setSeashells(shells);
            route.walkIntoMansion();
            route.walkRightUntil(route::counting, 70);
            route.until(() -> route.dialogId() == 0x17A, 800);
            assertFalse(route.rewardVisible());
            assertEquals(shells, route.seashells());
            assertEquals(flag, route.roomStatus() & flag);
        }
    }

    @ParameterizedTest
    @CsvSource({"6", "11", "19"})
    void countsBetweenMilestonesDoNotDropShells(int shells) throws Exception {
        try (var route = new Route(shells)) {
            route.enterMansion();
            route.walkRightUntil(route::counting, 70);
            route.until(() -> route.dialogId() == 0x17A, 720);
            assertFalse(route.rewardVisible());
            assertEquals(shells, route.seashells());
            assertEquals(0, route.roomStatus() & 0x70);
        }
    }

    @Test
    void emptyMansionVisitIntroducesTheSpiritAndLeavesMovementAvailable() throws Exception {
        try (var route = new Route(0)) {
            route.enterMansion();
            route.walkRightUntil(() -> route.dialogId() == 0x179, 50);
            route.dismissDialog();
            route.walkRightUntil(() -> route.linkX() >= 0x3C, 50);
            assertFalse(route.counting());
            assertFalse(route.rewardVisible());
        }
    }

    @ParameterizedTest
    @CsvSource({"20", "24"})
    void swordRevealAwardsOnContactAndPersistsThroughSram(int shells, @TempDir Path directory) throws Exception {
        Path path = directory.resolve("mansion.sav");
        try (var route = new Route(shells)) {
            var store = SaveRamStore.open(path);
            store.createNewGame(0, new int[] {1, 0, 0, 0, 0});
            route.game.saveState().saveRamStore = store;
            route.game.state().screens().selectSaveSlot(0);
            route.player().vitals().setHealth(8);
            route.enterMansion();
            route.walkRightUntil(route::counting, 70);
            route.until(() -> route.dialogId() == 0x17B, 690);
            assertEquals(1, route.player().equipmentLevels().swordLevel());
            route.dismissDialog();
            route.until(() -> !route.counting() && route.rewardVisible(), 900);
            assertEquals(1, route.player().equipmentLevels().swordLevel());
            route.walkRightUntil(route::counting, 100);
            route.until(() -> route.dialogId() == 0x09F, 275);
            assertEquals(2, route.player().equipmentLevels().swordLevel());
            assertEquals(0, route.seashells());
            assertEquals(0x10, route.roomStatus() & 0x70);
            assertTrue(route.player().vitals().addHealthBuffer() > 0);
            route.dismissDialog();
            route.leaveMansion();
            route.enterMansion();
            route.walkRightUntil(() -> route.linkX() >= 0x48, 100);
            assertFalse(route.counting());
            assertFalse(route.rewardVisible());
            route.leaveMansion();
            route.game.flows().saves().saveCurrentPlayerState();
        }
        var saved = SaveRamStore.open(path).readSlot(0);
        assertEquals(2, saved.swordLevel());
        assertEquals(0, saved.seashells());
        try (var reloaded = new Route(0)) {
            reloaded.game.flows().saves().startSavedGame(saved);
            assertEquals(2, reloaded.player().equipmentLevels().swordLevel());
            assertEquals(0, reloaded.seashells());
            assertEquals(0x10, reloaded.roomStatus() & 0x70);
        }
    }

    @ParameterizedTest
    @CsvSource({"1, 24, 0", "2, 23, 0", "2, 24, 1"})
    void swordSwingFiresOnlyAtLevelTwoWithFullHealth(int level, int health, int beams) throws Exception {
        try (var route = new Route(0)) {
            route.game.debugTeleport(new Warp(Warp.CATEGORY_OVERWORLD, 0, 6, 88, 88, -1));
            for (int i = 0; i < 8; i++) route.frame();
            route.player().equipmentLevels().setSwordLevel(level);
            route.player().vitals().setHealth(health);
            route.game.headlessButton("right+b", true);
            route.frame();
            route.game.headlessButton("right+b", false);
            route.frame();
            assertEquals(beams, route.entityCount(ENTITY_SWORD_BEAM));
        }
    }

    @Test
    void meleeBoostsSelectOneHigherRomDamageTierForEnemiesAndBosses() throws Exception {
        try (var input = TestRom.open()) {
            var rom = Rom.of(input.readAllBytes());
            assertEquals(ENTITY_SEASHELL_MANSION, rom.u8(RomSymbols.IndoorsBE9Entities.plus(1)));
            var tables = new RomEnemyCombatTables(rom);
            for (int type : new int[] {0x09, 0x5B}) { // Octorok and Slime Eye
                assertDamage(tables, type, new EnemyAttackContext(1, false, false, false, false), 0);
                assertDamage(tables, type, new EnemyAttackContext(1, true, false, false, false), 1);
                assertDamage(tables, type, new EnemyAttackContext(2, false, false, false, false), 1);
                assertDamage(tables, type, new EnemyAttackContext(2, true, false, false, false), 2);
                assertDamage(tables, type, new EnemyAttackContext(2, false, true, false, false), 2);
                assertDamage(tables, type, new EnemyAttackContext(2, true, true, true, false), 2);
            }
        }
    }

    private static void assertDamage(RomEnemyCombatTables tables, int type, EnemyAttackContext attack, int tier) {
        var damage = tables.resolveSwordDamage(type, attack);
        assertEquals(tier, damage.effectiveDamageType());
        int entry = tables.damageTypeEntry(damage.healthGroup(), tier);
        assertEquals(tables.damageValue(tier, entry), damage.rawValue());
        if (type == 0x09) assertEquals(1 << tier, damage.numericDamage());
    }

    private static final class Route implements AutoCloseable {
        private final GameSession game = new GameSession((pcm, rate) -> {});
        private final byte[] framebuffer = new byte[160 * 144 * 4];

        Route(int shells) throws Exception {
            game.initializeHeadlessNewGame();
            player().progression().setSeashells(shells);
            player().equipmentLevels().setSwordLevel(1);
            player().inventory().setItemB(InventoryItem.SWORD.romValue());
        }

        void enterMansion() {
            game.debugTeleport(new Warp(Warp.CATEGORY_SIDESCROLL, 0x10, 0xE9, 0x08, 0x70, -1));
            frame();
            assertEquals(1, entityCount(ENTITY_SEASHELL_MANSION));
        }

        void leaveMansion() {
            game.debugTeleport(new Warp(Warp.CATEGORY_OVERWORLD, 0, 0x8A, 56, 88, -1));
            frame();
        }

        void walkOutOfMansion() {
            game.headlessButton("left", true);
            try {
                until(() -> rooms().rooms().mapCategory() == Warp.CATEGORY_OVERWORLD, 150);
            } finally {
                game.headlessButton("left", false);
            }
            assertEquals(0x8A, rooms().rooms().currentRoomId());
        }

        void walkIntoMansion() {
            until(() -> !game.services().world().transitionController().isInputBlocked(), 70);
            game.headlessButton("up", true);
            try {
                until(() -> rooms().rooms().currentRoomId() == 0xE9, 150);
            } finally {
                game.headlessButton("up", false);
            }
            until(() -> !game.services().world().transitionController().isInputBlocked(), 70);
            assertEquals(Warp.CATEGORY_SIDESCROLL, rooms().rooms().mapCategory());
        }

        boolean rewardOnFloor() {
            return rooms().rooms().requireActiveRoom().entityView().loadedEntities().stream()
                    .anyMatch(entity -> entity.type() == ENTITY_SEASHELL_MANSION
                            && entity.sourceLoadOrder() < 0
                            && entity.y() == 0x70);
        }

        int entityCount(int type) {
            return (int) rooms().rooms().requireActiveRoom().entityView().loadedEntities().stream()
                    .filter(entity -> entity.type() == type)
                    .count();
        }

        boolean rewardVisible() {
            return rooms().rooms().requireActiveRoom().entityView().loadedEntities().stream()
                    .anyMatch(entity -> entity.type() == ENTITY_SEASHELL_MANSION
                            && entity.sourceLoadOrder() < 0
                            && entity.spriteVariant() >= 0);
        }

        boolean counting() {
            return game.diagnostics().link().motion().romInteractiveMotionBlockValue() != 0;
        }

        int linkX() {
            return game.diagnostics().link().position().romEntityX();
        }

        int roomStatus() {
            return Byte.toUnsignedInt(rooms().dungeon().indoorBRoomStatusSnapshot()[0xE9]);
        }

        int seashells() {
            return player().progression().seashells();
        }

        int dialogId() {
            return game.diagnostics().dialogController().romDialogId();
        }

        void dismissDialog() {
            var dialog = game.diagnostics().dialogController();
            for (int i = 0; i < 900 && dialog.isActive(); i++) {
                boolean advance = dialog.allowsResourceUpdates() || dialog.isWaitingForPageAdvance();
                game.headlessButton("a", advance);
                frame();
                if (advance) {
                    game.headlessButton("a", false);
                    frame();
                }
            }
            assertFalse(dialog.isActive());
        }

        void walkRightUntil(BooleanSupplier condition, int limit) {
            game.headlessButton("right", true);
            try {
                until(condition, limit);
            } finally {
                game.headlessButton("right", false);
            }
        }

        void until(BooleanSupplier condition, int limit) {
            for (int i = 0; i < limit && !condition.getAsBoolean(); i++) frame();
            assertTrue(
                    condition.getAsBoolean(),
                    () -> "Link X/Y " + linkX() + "/"
                            + game.diagnostics().link().position().romEntityY()
                            + ", dialog " + Integer.toHexString(dialogId()) + ", shells " + seashells()
                            + ", entities "
                            + rooms().rooms().requireActiveRoom().entityView().loadedEntities());
        }

        void frame() {
            game.headlessFrame(framebuffer);
        }

        private linksawakening.state.PlayerState player() {
            return game.diagnostics().playerState();
        }

        private linksawakening.world.room.RoomSession rooms() {
            return game.diagnostics().roomSession();
        }

        @Override
        public void close() {
            game.close();
        }
    }
}
