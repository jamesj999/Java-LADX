package linksawakening.app;

import static linksawakening.app.CatfishMawRouteReplay.replayEntrance;

import linksawakening.app.CatfishMawRouteReplay.RouteEnd;
import linksawakening.testing.RequiresRom;
import linksawakening.testing.RouteReplay;
import org.junit.jupiter.api.Test;

@RequiresRom
@RouteReplay
final class CatfishMawBirdKeyRouteTest {
    @Test
    void reachesUndergroundRoosterAfterEarningCoralTriangle() throws Exception {
        replayEntrance(RouteEnd.ROOSTER_GRAVE);
    }

    @Test
    void readsFirstFourMazeSignsWithEarnedCatfishMawFunds() throws Exception {
        replayEntrance(RouteEnd.MAZE_SIGNS);
    }

    @Test
    void revivesRoosterWithEarnedCatfishMawFunds() throws Exception {
        replayEntrance(RouteEnd.MAMU_LESSON);
    }

    @Test
    void collectsBirdKeyAfterFundedCatfishMawRoosterRevival() throws Exception {
        replayEntrance(RouteEnd.BIRD_KEY);
    }
}
