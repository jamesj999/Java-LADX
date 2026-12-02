package linksawakening.app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import linksawakening.state.InventoryItem;
import linksawakening.testing.RequiresRom;
import linksawakening.world.room.RoomConstants;
import linksawakening.world.transition.Warp;
import org.junit.jupiter.api.Test;

@RequiresRom
final class ColorDungeonEntranceTest {
    @Test
    void pushTheCemeteryStonesAndEnterTheColorDungeon() {
        try (var game = new GameSession((pcm, rate) -> {})) {
            game.initializeHeadlessNewGame();
            var diagnostics = game.diagnostics();
            var player = diagnostics.playerState();
            player.inventory().giveInventoryItem(InventoryItem.POWER_BRACELET.romValue());
            player.equipmentLevels().setPowerBraceletLevel(1);
            player.vitals().setMaxHearts(8);
            player.vitals().setHealth(64);
            game.debugTeleport(new Warp(Warp.CATEGORY_OVERWORLD, 0, 0x77, 88, 50, -1));

            frames(game, 120);
            push(game, "down", 91, 0x35, 0x45, 0x03);
            hold(game, "left", 16);
            hold(game, "down", 23);
            // Take the hit, then realign to the east of the second stone.
            hold(game, "left", 32);
            frames(game, 24);
            hold(game, "up", 5);
            push(game, "left", 56, 0x33, 0x32, 0x03);
            hold(game, "left", 13);
            hold(game, "up", 20);
            hold(game, "left", 24);
            push(game, "up", 52, 0x13, 0x03, 0x03);
            hold(game, "up", 47);
            push(game, "right", 72, 0x15, 0x16, 0x03);
            hold(game, "down", 16);
            hold(game, "right", 87);
            push(game, "up", 53, 0x17, 0x07, 0xC6);

            hold(game, "up", 25);
            frames(game, 35);
            var arrived = diagnostics.headlessState();
            assertEquals(0xFF, arrived.map());
            assertEquals(0x12, arrived.room());
            assertEquals(80, arrived.x());
            assertEquals(92, arrived.y());
            assertEquals(
                    List.of(0xF6, 0xF7),
                    diagnostics.roomSession().rooms().requireActiveRoom().entities().loadedEntities().stream()
                            .map(entity -> entity.type())
                            .toList());
        }
    }

    private static void push(GameSession game, String direction, int count, int source, int destination, int floor) {
        assertEquals(0x77, game.diagnostics().headlessState().room());
        assertObject(game, source, 0xC5);
        hold(game, direction, count);
        frames(game, 35);
        assertObject(game, source, floor);
        assertObject(game, destination, 0xC4);
    }

    private static void assertObject(GameSession game, int location, int expected) {
        int[] objects =
                game.diagnostics().roomSession().rooms().requireActiveRoom().roomObjectsArea();
        assertEquals(expected, objects[RoomConstants.ROOM_OBJECTS_BASE + location], "cell $%02X".formatted(location));
    }

    private static void hold(GameSession game, String button, int count) {
        game.headlessButton(button, true);
        frames(game, count);
        game.headlessButton(button, false);
    }

    private static void frames(GameSession game, int count) {
        for (int frame = 0; frame < count; frame++) game.headlessFrame();
    }
}
