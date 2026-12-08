package linksawakening.app;

import static linksawakening.app.CatfishMawRouteReplay.replayEntrance;

import linksawakening.app.CatfishMawRouteReplay.RouteEnd;
import linksawakening.testing.RequiresRom;
import linksawakening.testing.RouteReplay;
import org.junit.jupiter.api.Test;

@RequiresRom
@RouteReplay
final class CatfishMawTurtleRockRouteTest {
    @Test
    void earnsTurtleRockKeysOnTheFundedFile() throws Exception {
        replayEntrance(RouteEnd.TURTLE_ROCK_GIBDO_KEY);
    }

    @Test
    void learnsTheBalladAndObtainsTheBowOnTheFundedFile() throws Exception {
        replayEntrance(RouteEnd.TURTLE_ROCK_MARIN);
    }

    @Test
    void defeatsBlainoAfterReturningFromMabeOnTheFundedFile() throws Exception {
        replayEntrance(RouteEnd.TURTLE_ROCK_BLAINO);
    }

    @Test
    void earnsTheThunderDrumAndExitsOnTheFundedFile() throws Exception {
        replayEntrance(RouteEnd.TURTLE_ROCK_THUNDER_DRUM_EXIT);
    }

    @Test
    void opensTheEggAfterRecoveringTheCoralTriangleOnTheFundedFile() throws Exception {
        replayEntrance(RouteEnd.WIND_FISH_EGG);
    }

    @Test
    void defeatsFinalNightmareAndReachesTheEndOnTheFundedFile() throws Exception {
        replayEntrance(RouteEnd.WIND_FISH_ENDING);
    }
}
