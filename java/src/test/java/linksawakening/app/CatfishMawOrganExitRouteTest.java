package linksawakening.app;

import static linksawakening.app.CatfishMawRouteReplay.replayEntrance;

import linksawakening.app.CatfishMawRouteReplay.RouteEnd;
import linksawakening.testing.RequiresRom;
import linksawakening.testing.RouteReplay;
import org.junit.jupiter.api.Test;

@RequiresRom
@RouteReplay
final class CatfishMawOrganExitRouteTest {
    @Test
    void earnsNightmareKeyAfterFundedEaglesTowerCollapse() throws Exception {
        replayEntrance(RouteEnd.TOWER_NIGHTMARE_KEY);
    }

    @Test
    void exitsFundedEaglesTowerWithTheOrganAndMirrorShield() throws Exception {
        replayEntrance(RouteEnd.TOWER_ORGAN_EXIT);
    }

    @Test
    void entersTurtleRockFromTheFundedOrganExit() throws Exception {
        replayEntrance(RouteEnd.TURTLE_ROCK_ENTRANCE);
    }
}
