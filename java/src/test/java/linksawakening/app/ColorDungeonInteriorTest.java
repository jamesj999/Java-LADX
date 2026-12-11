package linksawakening.app;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_AVALAUNCH;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_COLOR_GHOUL_BLUE;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_COLOR_GHOUL_GREEN;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_COLOR_GHOUL_RED;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_DROPPABLE_FAIRY;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_GIANT_BUZZ_BLOB;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_HARDHIT_BEETLE;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_KEY_DROP_POINT;
import static linksawakening.world.room.DungeonItemState.COMPASS_INDEX;
import static linksawakening.world.room.DungeonItemState.NIGHTMARE_KEY_INDEX;
import static linksawakening.world.room.DungeonItemState.SMALL_KEYS_INDEX;
import static linksawakening.world.room.DungeonItemState.STONE_BEAK_INDEX;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BooleanSupplier;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomBank;
import linksawakening.rom.RomSymbols;
import linksawakening.save.SaveRamStore;
import linksawakening.state.InventoryItem;
import linksawakening.state.Tunic;
import linksawakening.testing.RequiresRom;
import linksawakening.testing.TestRom;
import linksawakening.world.entity.EnemyAttackContext;
import linksawakening.world.entity.RomEnemyCombatTables;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@RequiresRom
final class ColorDungeonInteriorTest {
    @Test
    void playsFromGuardiansToRedMail(@TempDir Path directory) throws Exception {
        try (var route = new Route(0x12, 80, 92)) {
            route.walkX(72);
            route.walkY(41);
            route.press("a");
            route.answer(0x260, 1);
            route.answer(0x265, 0);
            route.answer(0x25F, 0);
            route.frames(40);
            route.walkX(80);
            route.face("up");
            route.press("a");
            route.answer(0x260, 0);
            route.answer(0x265, 0);
            route.answer(0x25E, 0);
            assertEquals(0x10, route.status(0x12) & 0x10);
            route.exit("up", 0x0E);
            route.walkY(104);
            route.defeat(ENTITY_COLOR_GHOUL_RED, ENTITY_COLOR_GHOUL_GREEN, ENTITY_COLOR_GHOUL_BLUE);
            route.exit("right", 0x0F);
            route.switchHit(40, 48);
            route.switchHit(120, 96);
            route.chest(136, 59, COMPASS_INDEX);
            route.exit("right", 0x10);
            route.exit("right", 0x11);
            route.walkX(56);
            route.walkY(42);
            route.walkX(104);
            route.walkY(78);
            route.putShell(0xE9, 40, 48, 0x22);
            route.walkY(110);
            route.walkX(104);
            route.walkY(54);
            route.putShell(0xEA, 120, 96, 0x57);
            route.walkY(65);
            route.walkX(136);
            route.chest(136, 59, STONE_BEAK_INDEX);
            route.walkX(120);
            route.walkY(42);
            route.walkX(72);
            route.exit("up", 0x0D);
            route.exit("up", 0x08);
            route.switchHit(56, 48);
            route.switchHit(56, 48);
            route.switchHit(104, 96);
            route.collectKey();
            route.exit("right", 0x09);
            route.walkX(32);
            route.defeat(ENTITY_COLOR_GHOUL_RED, ENTITY_COLOR_GHOUL_GREEN, ENTITY_COLOR_GHOUL_BLUE);
            route.unlockNorthDoor();
            route.exit("up", 3);
            route.walkY(80);
            route.equipA(InventoryItem.MAGIC_POWDER);
            route.powderBoss();
            route.defeat(ENTITY_GIANT_BUZZ_BLOB);
            assertEquals(0x20, route.status(3) & 0x20);
            route.exit("left", 2);
            route.walkX(120);
            route.walkY(80);
            route.pushBlock("left", 0x46);
            route.walkY(112);
            route.pushBlock("left", 0x66);
            route.walkY(80);
            route.walkX(104);
            route.pushBlock("down", 0x56);
            route.walkY(96);
            route.walkX(72);
            route.chest(72, 42, NIGHTMARE_KEY_INDEX);
            route.walkY(96);
            route.walkX(120);
            route.exit("right", 3);
            route.exit("down", 9);
            route.exit("left", 8);
            route.walkX(72);
            route.exit("down", 0x0D);
            route.exit("down", 0x11);
            route.walkY(42);
            route.walkX(56);
            route.walkY(68);
            route.walkX(40);
            route.walkY(110);
            route.exit("down", 0x15);
            route.walkY(60);
            route.defeat(ENTITY_COLOR_GHOUL_RED, ENTITY_COLOR_GHOUL_GREEN);
            route.walkX(42);
            route.walkY(64);
            route.exit("left", 0x14);
            route.walkX(56);
            route.walkY(103);
            route.chest(40, 107, SMALL_KEYS_INDEX);
            route.walkX(72);
            route.exit("up", 0x10);
            route.unlockNorthDoor();
            route.exit("up", 0x0C);
            route.walkY(104);
            route.defeat(ENTITY_AVALAUNCH);
            assertEquals(0x20, route.status(0x0C) & 0x20);
            route.collectFairy();
            route.exit("left", 0x0B);
            route.equipA(InventoryItem.POWER_BRACELET);
            route.walkX(24);
            route.walkY(43);
            route.face("up");
            route.pullPot();
            route.walkY(29);
            route.frames(60);
            route.walkY(64);
            route.exit("up", 6);
            route.walkY(95);
            route.walkX(42);
            route.walkY(42);
            route.walkX(116);
            route.exit("right", 7);
            route.walkX(56);
            route.spin();
            route.putShell(0xE9, 120, 48, 0x27);
            route.putShell(0xEA, 40, 48, 0x22);
            route.putShell(0xEA, 120, 96, 0x57);
            route.putShell(0xEB, 40, 96, 0x52);
            route.collectKey();
            route.exit("left", 6);
            route.walkX(116);
            route.walkY(34);
            route.walkX(42);
            route.walkY(110);
            route.exit("down", 0x0B);
            route.walkY(43);
            route.walkX(24);
            if (route.object(0x11) == 0x8E) {
                route.face("up");
                route.pullPot();
            }
            route.walkY(29);
            route.frames(60);
            route.exit("left", 0x0A);
            route.walkY(64);
            route.walkX(104);
            route.strikeSwitch("down");
            route.walkX(72);
            route.strikeSwitch("up");
            route.walkX(40);
            route.strikeSwitch("down");
            route.walkX(56);
            route.walkY(96);
            route.walkX(72);
            route.strikeSwitch("down");
            route.walkX(56);
            route.walkY(64);
            route.walkY(32);
            route.exit("up", 5);
            route.walkY(70);
            route.holdUntil("left", () -> route.state().room() == 4, 250, "unlock west door to room $04");
            route.frames(40);
            assertEquals(0, route.state().smallKeys());
            route.walkX(136);
            route.walkY(110);
            route.walkX(40);
            route.strikeSwitch("left");
            route.walkX(136);
            route.walkY(42);
            route.unlockNorthDoor();
            route.exit("up", 0);
            route.walkY(80);
            route.defeatBeetle();
            assertEquals(0x20, route.status(0) & 0x20);
            route.exit("right", 1);
            route.walkX(32);
            route.walkY(96);
            route.walkX(72);
            route.walkY(82);
            route.receiveMail(Tunic.RED, false);
            route.verifyRedDamage();
            route.verifyRedSave(directory.resolve("color-dungeon.sav"));
            route.reportInputTrace("connected Red Mail");
        }
    }

    @Test
    void choosesBlueAndSwitchesOnReturn() throws Exception {
        try (var route = new Route(1, 72, 72)) {
            route.receiveMail(Tunic.BLUE, true);
            assertEquals(4, route.player().vitals().applyRomEnemyDamage(8));
            route.frames(90);
            route.teleport(1, 72, 72);
            route.receiveMail(Tunic.RED, false);
            route.reportInputTrace("Blue Mail and revisit");
        }
    }

    private static Rom rom() throws Exception {
        try (var in = TestRom.open()) {
            return Rom.of(in.readAllBytes());
        }
    }

    private static final class Route implements AutoCloseable {
        final GameSession game = new GameSession((pcm, rate) -> {});
        private final byte[] framebuffer =
                new byte[linksawakening.gpu.Framebuffer.WIDTH * linksawakening.gpu.Framebuffer.HEIGHT * 4];
        private final Set<String> held = new TreeSet<>();
        private final StringBuilder inputTrace = new StringBuilder();
        private int elapsed;

        Route(int room, int x, int y) {
            game.initializeHeadlessNewGame();
            var inventory = player().inventory();
            inventory.setItemA(InventoryItem.POWER_BRACELET.romValue());
            inventory.setItemB(InventoryItem.SWORD.romValue());
            inventory.setSubscreenItems(new int[] {
                InventoryItem.ROCS_FEATHER.romValue(),
                InventoryItem.MAGIC_POWDER.romValue(),
                InventoryItem.BOMBS.romValue(),
                0,
                0,
                0,
                0,
                0,
                0,
                0
            });
            player().equipmentLevels().setSwordLevel(2);
            player().equipmentLevels().setPowerBraceletLevel(1);
            player().ammunition().setMaxMagicPowder(20);
            player().ammunition().setMagicPowderCount(20);
            player().ammunition().setMaxBombs(30);
            player().ammunition().setBombCount(30);
            player().vitals().setMaxHearts(14);
            player().vitals().setHealth(112);
            teleport(room, x, y);
        }

        void teleport(int room, int x, int y) {
            game.debugTeleport(new Warp(Warp.CATEGORY_INDOOR, 0xFF, room, x, y, -1));
            frames(40);
            dismissDialog();
        }

        void receiveMail(Tunic choice, boolean rejectFirst) throws Exception {
            face("up");
            press("a");
            if (rejectFirst) {
                answer(0x268, 0);
                answer(0x25D, 1);
                answer(0x25C, 1);
            } else {
                answer(0x268, choice.romValue() - 1);
            }
            answer(choice == Tunic.RED ? 0x25D : 0x2AE, 0);
            answer(0x26B, 0);
            assertEquals(0x6C, game.diagnostics().link().animation().romAnimationState());
            int reward = choice == Tunic.RED ? 0x25B : 0x25A;
            until(() -> dialog().romDialogId() == reward, 200, "tunic reward dialog");
            assertEquals(choice.romValue(), player().equipmentLevels().tunicType());
            assertPalette(choice == Tunic.RED ? RomSymbols.RedTunicPalette : RomSymbols.BlueTunicPalette);
            answer(reward, 0);
            answer(0x26C, 0);
            until(() -> state().room() == 0x77 && x() == 0x78 && y() == 0x2E, 90, "cemetery exit");
            assertEquals(0, state().map());
        }

        void verifyRedDamage() throws Exception {
            var tables = new RomEnemyCombatTables(rom());
            int swordLevel = 1;
            int green = tables.resolveSwordDamage(
                            ENTITY_COLOR_GHOUL_RED,
                            new EnemyAttackContext(swordLevel, Tunic.GREEN, false, false, false, false, 0, 0))
                    .rawValue();
            assertEquals(
                    green * 2,
                    tables.resolveSwordDamage(
                                    ENTITY_COLOR_GHOUL_RED,
                                    new EnemyAttackContext(
                                            swordLevel,
                                            player().equipmentLevels().tunic(),
                                            false,
                                            false,
                                            false,
                                            false,
                                            0,
                                            0))
                            .rawValue());
        }

        void verifyRedSave(Path path) throws Exception {
            SaveRamStore store = SaveRamStore.open(path);
            store.createNewGame(0, new int[] {1, 0, 0, 0, 0});
            game.saveState().saveRamStore = store;
            game.state().screens().selectSaveSlot(0);
            game.flows().saves().saveCurrentPlayerState();
            var saved = SaveRamStore.open(path).readSlot(0);
            assertEquals(1, saved.tunicType());
            try (var restored = new Route(0x12, 80, 92)) {
                restored.game.flows().saves().startSavedGame(saved);
                assertEquals(Tunic.RED, restored.player().equipmentLevels().tunic());
                restored.assertPalette(RomSymbols.RedTunicPalette);
            }
        }

        void assertPalette(RomAddress address) throws Exception {
            Rom rom = rom();
            int[] expected = new int[4];
            for (int color = 0; color < 4; color++) {
                expected[color] = RomBank.decodeRgb555(rom.u16le(address.plus(2 * color)));
            }
            List<int[]> palettes = new ArrayList<>();
            game.diagnostics()
                    .link()
                    .animation()
                    .submitOam((tile, x, y, fx, fy, colors, behind) -> palettes.add(colors), 0, 0);
            assertFalse(palettes.isEmpty());
            assertArrayEquals(expected, palettes.getFirst());
        }

        void equipA(InventoryItem item) {
            var menu = game.diagnostics().inventoryMenu();
            press("start");
            until(menu::isFullyOpen, 65, "open inventory");
            for (int slot = 0;
                    slot < 10 && player().inventory().subscreenItem(menu.cursorSlot()) != item.romValue();
                    slot++) {
                press("right");
            }
            press("a");
            assertEquals(item.romValue(), player().inventory().itemA());
            press("start");
            until(menu::isFullyClosed, 65, "closed inventory");
        }

        void powderBoss() {
            int powder = player().ammunition().magicPowderCount();
            for (int attempt = 0; attempt < 80; attempt++) {
                RoomEntity boss = entities().stream()
                        .filter(e -> e.type() == ENTITY_GIANT_BUZZ_BLOB)
                        .findFirst()
                        .orElseThrow();
                if (game.diagnostics().roomSession().entityState().entityHealth(boss.slot()) < 12) return;
                approach(boss, "a");
                if (player().ammunition().magicPowderCount() < powder) frames(20);
                powder = player().ammunition().magicPowderCount();
            }
            fail("Magic Powder did not hit Giant Buzz Blob " + position());
        }

        void putShell(int type, int targetX, int targetY, int cell) {
            for (int attempt = 0; attempt < 600; attempt++) {
                if (game.diagnostics().roomSession().rooms().liftedEntityState().active()) {
                    assertEquals(
                            type,
                            game.diagnostics()
                                    .roomSession()
                                    .rooms()
                                    .liftedEntityState()
                                    .type(),
                            position());
                    frames(16);
                    if (state().room() == 7) {
                        frames(1);
                        walkY(targetY < 72 ? 105 : 34);
                    }
                    if (state().room() == 0x11 && targetY < 72) {
                        walkX(104);
                        walkY(50);
                        walkX(58);
                        walkY(64);
                    }
                    walkX(targetX);
                    walkY(targetY < 72 ? 104 : 34);
                    face(targetY < 72 ? "up" : "down");
                    frames(16);
                    press("a");
                    frames(105);
                    if (object(cell) == 0x67 + type - 0xE9
                            || entities().stream().noneMatch(e -> e.type() == type)) return;
                    continue;
                }
                RoomEntity shell = entities().stream()
                        .filter(entity ->
                                entity.type() == type && (entity.x() != 40 || entity.y() != 48 || object(0x22) != 0x68))
                        .findFirst()
                        .orElseThrow(() ->
                                new AssertionError("Missing shell " + type + " " + position() + " " + object(cell)));
                if (state().room() == 0x11
                        && type == 0xE9
                        && shell.status() == linksawakening.world.entity.EntityStatus.STUNNED
                        && shell.x() >= 80
                        && shell.x() < 96
                        && shell.y() < 80) {
                    walkY(92);
                    walkX(91);
                    button("a", true);
                    button("up", true);
                    for (int frame = 0;
                            frame < 12
                                    && !game.diagnostics()
                                            .roomSession()
                                            .rooms()
                                            .liftedEntityState()
                                            .active();
                            frame++) frames(1);
                    button("up", false);
                    button("a", false);
                } else {
                    boolean stunned = shell.status() == linksawakening.world.entity.EntityStatus.STUNNED;
                    if (stunned && state().room() == 7) {
                        until(() -> state().swordAnimation() == 0, 40, "finish sword swing before lifting");
                    }
                    approach(shell, stunned ? "a" : "b");
                }
            }
            fail("Shell did not reach its socket " + position());
        }

        void collectFairy() {
            int health = player().vitals().health();
            for (int frame = 0; frame < 100; frame++) {
                RoomEntity fairy = entities().stream()
                        .filter(e -> e.type() == ENTITY_DROPPABLE_FAIRY)
                        .findFirst()
                        .orElse(null);
                if (fairy == null) break;
                int dx = fairy.x() - x();
                int dy = fairy.y() - y();
                String direction = Math.abs(dx) > Math.abs(dy) ? dx > 0 ? "right" : "left" : dy > 0 ? "down" : "up";
                button(direction, true);
                frames(3);
                button(direction, false);
                frames(1);
            }
            frames(65);
            assertTrue(player().vitals().health() > health, "collect the fairy in " + position());
        }

        void collectKey() {
            frames(40);
            if (state().smallKeys() == 1) {
                dismissDialog();
                return;
            }
            assertEquals(0, state().smallKeys(), position());
            var key = entities().stream()
                    .filter(e -> e.type() == ENTITY_KEY_DROP_POINT)
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("Missing key in " + position() + " actors "
                            + entities().stream()
                                    .map(e -> e.type() + ":" + e.spriteVariant())
                                    .toList() + " room status " + status(state().room())));
            walkX(key.x());
            walkY(key.y());
            until(() -> state().smallKeys() == 1, 120, "small key");
            dismissDialog();
        }

        int object(int cell) {
            return game.diagnostics()
                    .roomSession()
                    .rooms()
                    .requireActiveRoom()
                    .roomObjectsArea()[linksawakening.world.room.RoomConstants.ROOM_OBJECTS_BASE + cell];
        }

        List<RoomEntity> entities() {
            return game.diagnostics()
                    .roomSession()
                    .rooms()
                    .requireActiveRoom()
                    .entities()
                    .loadedEntities();
        }

        void approach(RoomEntity target, String action) {
            int dx = target.x() - x();
            int dy = target.y() - y();
            String direction = Math.abs(dx) > Math.abs(dy) ? dx > 0 ? "right" : "left" : dy > 0 ? "down" : "up";
            if (Math.max(Math.abs(dx), Math.abs(dy)) > (action.equals("a") ? 10 : 15)) {
                button(direction, true);
                frames(5);
                button(direction, false);
                frames(1);
            } else {
                face(direction);
                press(action);
                frames(8);
            }
        }

        void defeatBeetle() {
            for (int attempt = 0; attempt < 16; attempt++) {
                dismissDialog();
                if (entities().stream().noneMatch(e -> e.type() == ENTITY_HARDHIT_BEETLE)) return;
                button("b", true);
                for (int frame = 0; frame < 76; frame++) {
                    RoomEntity boss = entities().stream()
                            .filter(e -> e.type() == ENTITY_HARDHIT_BEETLE)
                            .findFirst()
                            .orElse(null);
                    if (boss == null) break;
                    int dx = boss.x() - x();
                    int dy = boss.y() - y();
                    if (Math.max(Math.abs(dx), Math.abs(dy)) > 19) {
                        String step = Math.abs(dx) > Math.abs(dy) ? dx > 0 ? "right" : "left" : dy > 0 ? "down" : "up";
                        button(step, true);
                        frames(1);
                        button(step, false);
                    } else {
                        frames(1);
                    }
                }
                button("b", false);
                frames(30);
            }
            fail("Hardhit Beetle still present " + position());
        }

        void defeat(int... types) {
            int prior = -1;
            for (int attempt = 0; attempt < 500; attempt++) {
                dismissDialog();
                RoomEntity target =
                        game
                                .diagnostics()
                                .roomSession()
                                .rooms()
                                .requireActiveRoom()
                                .entities()
                                .loadedEntities()
                                .stream()
                                .filter(entity ->
                                        java.util.Arrays.stream(types).anyMatch(type -> type == entity.type()))
                                .min(java.util.Comparator.comparingInt(
                                        entity -> Math.abs(x() - entity.x()) + Math.abs(y() - entity.y())))
                                .orElse(null);
                if (target == null) {
                    frames(32);
                    return;
                }
                if (target.type() == ENTITY_GIANT_BUZZ_BLOB) {
                    int hp = game.diagnostics().roomSession().entityState().entityHealth(target.slot());
                    prior = hp;
                }
                approach(target, target.type() == ENTITY_GIANT_BUZZ_BLOB && prior == 2 ? "a" : "b");
            }
            fail("Enemies still present " + position() + " " + java.util.Arrays.toString(types));
        }

        void switchHit(int targetX, int targetY) {
            walkY(72);
            walkX(targetX);
            walkY(targetY < 72 ? targetY + 16 : targetY - 16);
            strikeSwitch(targetY < 72 ? "up" : "down");
        }

        void strikeSwitch(String direction) {
            face(direction);
            press("b");
            frames(28);
        }

        void chest(int targetX, int targetY, int item) {
            walkX(targetX);
            walkY(targetY);
            face("up");
            press("a");
            until(
                    () -> game.diagnostics().roomSession().dungeon().view().currentItemFlag(item) != 0,
                    200,
                    "chest reward " + item);
            frames(64);
            dismissDialog();
        }

        void spin() {
            button("b", true);
            frames(65);
            button("b", false);
            frames(23);
        }

        void pullPot() {
            button("a", true);
            frames(2);
            holdUntil("down", () -> object(0x11) != 0x8E, 30, "lift the switch pot");
            button("a", false);
            frames(24);
            press("a");
            frames(30);
        }

        void pushBlock(String direction, int cell) {
            assertEquals(0xA7, object(cell));
            holdUntil(direction, () -> object(cell) != 0xA7, 100, "push passage block");
            frames(24);
        }

        void unlockNorthDoor() {
            walkX(80);
            int closed = object(4);
            holdUntil("up", () -> object(4) != closed, 140, "unlock north door");
        }

        void exit(String direction, int destination) {
            if (direction.equals("up") || direction.equals("down")) {
                if (Math.abs(x() - 72) > 3) walkX(72);
            } else if (Math.abs(y() - 64) > 3) {
                walkY(64);
            }
            holdUntil(direction, () -> state().room() == destination, 250, "room $" + Integer.toHexString(destination));
            frames(40);
            dismissDialog();
        }

        void walkX(int target) {
            if (Math.abs(target - x()) <= 1) return;
            boolean increasing = target > x();
            holdUntil(
                    increasing ? "right" : "left",
                    () -> increasing ? x() >= target : x() <= target,
                    220,
                    "x=" + target);
        }

        void walkY(int target) {
            if (Math.abs(target - y()) <= 1) return;
            boolean increasing = target > y();
            holdUntil(increasing ? "down" : "up", () -> increasing ? y() >= target : y() <= target, 220, "y=" + target);
        }

        void face(String direction) {
            press(direction);
        }

        void dismissDialog() {
            for (int frame = 0; frame < 750 && dialog().isActive(); frame++) {
                if (dialog().allowsResourceUpdates() || dialog().isWaitingForPageAdvance()) press("a");
                else frames(1);
            }
            assertFalse(dialog().isActive(), position());
        }

        void answer(int id, int choice) {
            until(() -> dialog().romDialogId() == id, 650, "dialog $" + Integer.toHexString(id));
            for (int frame = 0; frame < 750 && dialog().romDialogId() == id; frame++) {
                if (dialog().isChoicePrompt() && dialog().choiceSelectionIndex() != choice) press("right");
                else if (dialog().allowsResourceUpdates() || dialog().isWaitingForPageAdvance()) press("a");
                else frames(1);
            }
            assertNotEquals(id, dialog().romDialogId(), position());
        }

        void holdUntil(String button, BooleanSupplier condition, int limit, String checkpoint) {
            button(button, true);
            try {
                for (int frame = 0; frame < limit && !condition.getAsBoolean(); frame++) {
                    if (dialog().isActive()) {
                        button(button, false);
                        dismissDialog();
                        button(button, true);
                    }
                    frames(1);
                }
                assertTrue(condition.getAsBoolean(), () -> "Expected " + checkpoint + ", " + position());
            } finally {
                button(button, false);
            }
            frames(1);
        }

        void until(BooleanSupplier condition, int limit, String checkpoint) {
            for (int frame = 0; frame < limit && !condition.getAsBoolean(); frame++) frames(1);
            assertTrue(condition.getAsBoolean(), () -> "Expected " + checkpoint + ", " + position());
        }

        void press(String button) {
            button(button, true);
            frames(1);
            button(button, false);
            frames(1);
        }

        void frames(int count) {
            String frameInput = held.isEmpty() ? "wait" : String.join("+", held);
            inputTrace.append((frameInput + "\n").repeat(count));
            elapsed += count;
            for (int i = 0; i < count; i++) game.headlessFrame(framebuffer);
        }

        private void button(String name, boolean down) {
            if (down) held.add(name);
            else held.remove(name);
            game.headlessButton(name, down);
        }

        void reportInputTrace(String label) throws Exception {
            var digest = MessageDigest.getInstance("SHA-256");
            var hash =
                    HexFormat.of().formatHex(digest.digest(inputTrace.toString().getBytes(StandardCharsets.US_ASCII)));
            System.out.printf("%s, %d frames, SHA-256 %s%n", label, elapsed, hash);
        }

        String position() {
            return "$%02X:$%02X (%d,%d) dialog $%X dir %d motion %d collision %d block %d posY %d HP %d"
                    .formatted(
                            state().map(),
                            state().room(),
                            x(),
                            y(),
                            dialog().romDialogId(),
                            game.diagnostics().link().animation().direction(),
                            game.diagnostics().link().airborne().romMotionState(),
                            game.diagnostics().link().position().romCollisionType(),
                            game.diagnostics().link().motion().romInteractiveMotionBlockValue(),
                            game.diagnostics().link().position().pixelY(),
                            player().vitals().health());
        }

        int status(int room) {
            return game.diagnostics().roomSession().dungeon().colorDungeonRoomStatusSnapshot()[room];
        }

        int x() {
            return game.diagnostics().link().position().romEntityX();
        }

        int y() {
            return game.diagnostics().link().position().romEntityY();
        }

        private linksawakening.state.PlayerState player() {
            return game.diagnostics().playerState();
        }

        private linksawakening.dialog.DialogController dialog() {
            return game.diagnostics().dialogController();
        }

        private HeadlessGameDriver.State state() {
            return game.diagnostics().headlessState();
        }

        @Override
        public void close() {
            game.close();
        }
    }
}
