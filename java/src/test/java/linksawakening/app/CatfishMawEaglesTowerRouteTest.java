package linksawakening.app;

import static linksawakening.app.CatfishMawRouteReplay.replayEntrance;

import linksawakening.app.CatfishMawRouteReplay.RouteEnd;
import linksawakening.testing.RequiresRom;
import linksawakening.testing.RouteReplay;
import org.junit.jupiter.api.Test;

@RequiresRom
@RouteReplay
final class CatfishMawEaglesTowerRouteTest {
    @Test
    void entersEaglesTowerWithTheFundedBirdKeyAndRooster() throws Exception {
        replayEntrance(RouteEnd.EAGLES_TOWER);
    }

    @Test
    void collectsMirrorShieldFromFundedEaglesTowerEntry() throws Exception {
        replayEntrance(RouteEnd.MIRROR_SHIELD);
    }

    @Test
    void collapsesFundedEaglesTowerAfterMirrorShield() throws Exception {
        replayEntrance(RouteEnd.TOWER_PILLARS);
    }
}
