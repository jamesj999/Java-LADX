package linksawakening.world.room;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.entity.Link;
import linksawakening.equipment.ItemRegistry;
import linksawakening.input.InputConfig;
import linksawakening.input.InputState;
import linksawakening.physics.OverworldCollision;
import linksawakening.rom.RomTables;
import linksawakening.state.PlayerState;
import linksawakening.testing.RequiresRom;
import linksawakening.world.transition.RoomBoundaryController;
import linksawakening.world.transition.ScrollController;
import linksawakening.world.transition.TransitionController;
import org.junit.jupiter.api.Test;

@RequiresRom
final class EggArenaEntryTest {
    @Test
    void pitLoadsTheArenaAndStartsTheShadowAfterLanding() {
        var session = RoomSessionTestSupport.newSession();
        session.rooms().loadIndoor(8, 0x73);
        var link = new Link(
                new InputState(),
                new InputConfig(1, 2, 3, 4, 5, 6, 7),
                RoomSessionInspection.component(session, RomTables.class),
                RoomSessionInspection.component(session, OverworldCollision.class),
                null,
                new PlayerState(),
                new ItemRegistry());
        link.position().setRoomEntryPixelPosition(64, 64);
        var transition = new TransitionController();
        var coordinator =
                session.transitions().coordinator(new RoomBoundaryController(), transition, new ScrollController());
        RoomNavigationFixture.runUntilPitFallStarts(link);
        RoomNavigationFixture.runUntilPitFallFinishes(link);
        coordinator.handleWarpAndIndoorBoundaries(link);
        assertTrue(transition.isActive());
        while (transition.isActive()) transition.tick();
        assertEquals(0x74, session.rooms().currentRoomId());
        assertEquals(0x70, link.animation().romEntityZ());
        var entities = session.entities();
        for (int i = 0; i < 180 && link.airborne().isAirborne(); i++) {
            entities.tickEntities(
                    i,
                    link.position().romEntityX(),
                    link.position().romEntityY(),
                    link.animation().romEntityZ(),
                    link.airborne().isAirborne(),
                    0);
            assertTrue(session.entityState().consumeEntityDialogRequests().isEmpty());
            link.motion().update();
        }
        assertFalse(link.airborne().isAirborne());
        entities.tickEntities(180, link.position().romEntityX(), link.position().romEntityY());
        assertEquals(
                0xF5,
                session.entityState().consumeEntityDialogRequests().getFirst().globalDialogId());
        var arena = RoomSessionInspection.loadedRoom(session);
        assertEquals(
                0xE6, arena.entities().inspection().view().slots().getFirst().type());
        assertFalse(session.entities().endingReached());
    }
}
