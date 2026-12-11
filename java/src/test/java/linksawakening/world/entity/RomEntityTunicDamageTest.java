package linksawakening.world.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

import linksawakening.gameplay.EnemyProjectileEventConsumer;
import linksawakening.gameplay.GameplaySoundSink;
import linksawakening.state.PlayerState;
import linksawakening.state.Tunic;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.event.EntityProjectileEvent;
import org.junit.jupiter.api.Test;

@RequiresRom
final class RomEntityTunicDamageTest {
    @Test
    void vireReceivesBlueMailAndTheHostAppliesItsDefenseOnce() throws Exception {
        var runtime = DungeonBossRooms.load(6, 0x4A);
        var player = new PlayerState();
        player.equipmentLevels().setTunic(Tunic.BLUE);
        for (int frame = 0; frame < 240; frame++) {
            var vire = runtime.inspection().firstLoadedEntityOfType(EntityRomConstants.ENTITY_VIRE);
            int x = vire.x();
            int y = vire.y() - vire.z();
            var attack = new EnemyAttackContext(1, Tunic.BLUE, false, false, false, false, 0, 0);
            runtime.combat()
                    .resolveCombat(new EnemyCombatFrame(frame, x, y, false, 0, true, false, 0, 0, 0, 0, attack));
            var input = EntityTestFrames.frame(runtime, frame, x, y, () -> 0x20).toBuilder()
                    .projectileLinkState(new EnemyProjectileCollision.LinkState(x, y, 0, 0, 0, false, 0, 0, false, 0))
                    .build();
            var events = runtime.tick(input);
            var hit = events.stream()
                    .filter(e -> e.kind() == EntityProjectileEvent.Kind.LINK_DAMAGE && e.linkDamage() != 0)
                    .findFirst();
            if (hit.isPresent()) {
                assertEquals(4, hit.orElseThrow().linkDamage());
                var machine = runtime.execution().motion(Vire.class, () -> fail("Vire routine was not installed"));
                assertEquals(2, machine.read8(0xDC0F));
                EnemyProjectileEventConsumer.consume(events, player, GameplaySoundSink.none());
                assertEquals(2, player.vitals().subtractHealthBuffer());
                return;
            }
        }
        fail("Vire never contacted Link");
    }
}
