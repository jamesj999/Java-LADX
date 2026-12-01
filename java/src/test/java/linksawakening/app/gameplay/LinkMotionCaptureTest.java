package linksawakening.app.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import linksawakening.app.GameSession;
import linksawakening.app.SessionTestAccess;
import linksawakening.entity.Link;
import linksawakening.state.InventoryItem;
import linksawakening.testing.RequiresRom;
import linksawakening.testing.TestRom;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
class LinkMotionCaptureTest {
    @Test
    void airborneWestExitHoldsLinkAtTheEdgeUntilLanding() {
        try (var game = new GameSession()) {
            game.initializeHeadlessNewGame();
            game.debugTeleport(new Warp(0, 0, 0x43, 4, 73, -1));
            game.diagnostics().playerState().inventory().setItemB(InventoryItem.ROCS_FEATHER.romValue());
            game.headlessButton("left+b", true);
            for (int i = 0; i < 24; i++) {
                game.headlessFrame();
                var state = game.diagnostics().headlessState();
                assertTrue(state.z() > 0);
                assertEquals(0x43, state.room());
                assertEquals(4, state.x());
            }
            for (int i = 0; i < 80 && game.diagnostics().headlessState().room() == 0x43; i++) game.headlessFrame();
            assertEquals(0x42, game.diagnostics().headlessState().room());
        }
    }

    @Test
    void airborneSwordUsesTheVerticalAnchorFromBeforeCurrentMotion() {
        var game = new GameSession();
        try (var rom = TestRom.open()) {
            assertTrue(rom.read() >= 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        game.initializeHeadlessNewGame();
        try {
            var c = new PhaseFixture(game);
            var link = c.link();
            link.position().setPixelPosition(72, 56);
            c.playerState().equipmentLevels().setSwordLevel(1);
            c.playerState().inventory().setItemA(InventoryItem.SWORD.romValue());
            c.equipmentController().tickEquippedItems();
            var sword = c.equipmentController().activeSword();
            link.airborne().useRocsFeather();
            sword.onPress();
            for (int frame = 0; frame < 3; frame++) sword.tick(true, frame);

            int startY = link.position().romSwordCollisionY();
            var simulation = game.flows().simulation();
            simulation.linkEquipment(false, false);
            assertNotEquals(startY, link.position().romSwordCollisionY());
            var expected = sword.enemyCollisionBox(
                    link.position().romEntityX(), startY, link.animation().direction());
            assertTrue(expected.active());
            assertEquals(expected, simulation.combat(false));
        } finally {
            SessionTestAccess.cleanup(game);
        }
    }

    @Test
    void finalPositionIsCapturedBeforeRealLinkMotion() {
        var game = new GameSession();
        try (var rom = TestRom.open()) {
            assertTrue(rom.read() >= 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        game.initializeHeadlessNewGame();
        try {
            var c = new PhaseFixture(game);
            var order = new ArrayList<String>();
            var driver = new LinkMotionDriver() {
                @Override
                public void capture(Link l) {
                    order.add("capture");
                    LinkMotionDriver.DIRECT.capture(l);
                }

                @Override
                public void update(Link l) {
                    assertEquals(List.of("capture"), order);
                    order.add("update");
                    LinkMotionDriver.DIRECT.update(l);
                }
            };
            c.linkEquipment(driver).tick(false, false);
            assertEquals(List.of("capture", "update"), order);
        } finally {
            SessionTestAccess.cleanup(game);
        }
    }
}
