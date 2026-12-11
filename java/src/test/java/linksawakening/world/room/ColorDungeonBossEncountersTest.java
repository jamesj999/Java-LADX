package linksawakening.world.room;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_AVALAUNCH;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_BOUNCING_BOULDER;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_DROPPABLE_FAIRY;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_GIANT_BUZZ_BLOB;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_HARDHIT_BEETLE;
import static linksawakening.world.entity.motion.FloatingItemMotion.ENTITY_FLOATING_ITEM;
import static linksawakening.world.room.RoomSessionTestSupport.newSession;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import linksawakening.gameplay.EnemyProjectileEventConsumer;
import linksawakening.gameplay.GameplaySoundSink;
import linksawakening.state.Direction;
import linksawakening.state.PlayerState;
import linksawakening.state.Tunic;
import linksawakening.testing.RequiresRom;
import linksawakening.world.entity.EnemyAttackContext;
import linksawakening.world.entity.EnemyCombatInputs;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.RoomEntityRuntime;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.EntityProjectileEvent;
import linksawakening.world.entity.event.ScreenShakeRequest;
import linksawakening.world.entity.motion.WarpMotion;
import linksawakening.world.transition.ScrollController;
import org.junit.jupiter.api.Test;

@RequiresRom
final class ColorDungeonBossEncountersTest {
    private static final int MAP = 0xFF;
    private static final SwordBox NO_SWORD = new SwordBox(false, 0, 0, 0, 0);

    @Test
    void buzzBlobRepelsSwordUntilPowderThenStaysCleared() {
        var encounter = new Encounter(3, ENTITY_GIANT_BUZZ_BLOB);
        encounter.session.entityState().setToadstoolPlayerState(false, 10);
        encounter.waitFrames(180);
        assertEquals(12, encounter.health());
        assertTrue(encounter.closedShutters() != 0);
        assertTrue(encounter.dialogs.contains(0x261));

        RoomEntity boss = encounter.boss();
        var player = new PlayerState();
        player.equipmentLevels().setTunic(Tunic.BLUE);
        encounter.tunic = Tunic.BLUE;
        List<EntityProjectileEvent> contact = new ArrayList<>();
        for (int i = 0; i < 8 && contact.isEmpty(); i++) {
            encounter.tick(NO_SWORD, boss.x(), boss.y(), 1).stream()
                    .filter(event -> event.linkDamage() > 0)
                    .forEach(contact::add);
        }
        assertEquals(8, contact.getFirst().linkDamage());
        EnemyProjectileEventConsumer.consume(contact, player, GameplaySoundSink.none());
        assertEquals(4, player.vitals().subtractHealthBuffer());
        encounter.swing(1);
        encounter.waitFrames(40);
        encounter.swing(1);
        assertEquals(12, encounter.health());

        boss = encounter.boss();
        assertTrue(
                encounter.runtime().spawns().spawnMagicPowderSprinkle(boss.x() - 14, boss.y() - boss.z(), 0, 0) >= 0);
        for (int i = 0; i < 24 && encounter.health() == 12; i++) encounter.waitFrames(1);
        assertEquals(10, encounter.health(), "The first powder contact deals two points");
        encounter.waitFrames(72);
        int powderedHealth = encounter.health();
        encounter.swing(2);
        assertTrue(encounter.health() < powderedHealth);
        encounter.spinAttack = true;
        encounter.finishWithSword();
        assertTrue(encounter.runtime().inspection().firstLoadedEntityOfType(ENTITY_DROPPABLE_FAIRY) != null);
        encounter.assertClearedOnReturn();
    }

    @Test
    void buzzBlobArenaSuppliesPowderWhenLinkRunsOut() {
        var encounter = new Encounter(3, ENTITY_GIANT_BUZZ_BLOB);
        encounter.waitFrames(4);
        var refill = encounter.runtime().inspection().firstLoadedEntityOfType(ENTITY_FLOATING_ITEM);
        assertTrue(refill != null && refill.spriteDefinition().supported());
        var pickup = encounter
                .session
                .entities()
                .collectEntityIfNeeded(
                        4, refill.x(), refill.y() - refill.z() + 4, true, true, Direction.UP.javaIndex(), 0x10);
        assertTrue(pickup != null && pickup.type() == ENTITY_FLOATING_ITEM);
        var player = new PlayerState();
        player.ammunition().setMaxMagicPowder(20);
        player.playerRewards().applyFloatingItemPickup(pickup.type(), pickup.sourceVariant());
        assertEquals(10, player.ammunition().magicPowderCount());
    }

    @Test
    void avalaunchThrowsBouldersAndOpensShuttersWithoutADungeonWarp() {
        var encounter = new Encounter(0x0C, ENTITY_AVALAUNCH);
        RoomEntity rock = null;
        for (int i = 0; i < 1500 && rock == null; i++) {
            encounter.tick(NO_SWORD, 0x50, 0x60, 1);
            rock = encounter.runtime().inspection().firstLoadedEntityOfType(ENTITY_BOUNCING_BOULDER);
        }
        assertTrue(rock != null);
        assertTrue(encounter.dialogs.contains(0x26A));
        assertTrue(encounter.shakes.stream().anyMatch(shake -> shake.countdown() > 0));
        assertTrue(encounter.closedShutters() != 0);
        encounter.waitFrames(3);
        RoomEntity moving = encounter.runtime().inspection().firstLoadedEntityOfType(ENTITY_BOUNCING_BOULDER);
        assertTrue(moving != null && moving.spriteDefinition().supported());
        assertNotEquals(rock, moving);
        encounter.finishWithSword();
        encounter.assertClearedOnReturn();
        assertFalse(encounter.runtime().inspection().dungeonMinibossReady());
        assertNull(encounter.runtime().inspection().firstLoadedEntityOfType(WarpMotion.ENTITY_TYPE));
    }

    @Test
    void colorDungeonNightmareDoorUsesItsOwnKeyAndLeadsToTheBoss() {
        RoomSession session = newSession();
        session.dungeon().setDungeonItemForDebug(0, DungeonItemState.NIGHTMARE_KEY_INDEX, 1);
        session.rooms().loadIndoor(MAP, 2);
        session.transitions().startAdjacentIndoorScroll(new ScrollController(), ScrollController.RIGHT, 0x9F, 0x40);
        assertEquals(3, session.rooms().requireActiveRoom().roomId());
        // MapLayout11 places the Nightmare Door in $04, south of $00.
        session.rooms().loadIndoor(MAP, 4);
        assertEquals(0xA4, objectAt(session, 4));
        assertTrue(session.doors().tryUnlockIndoorKeyDoor(0x48, 0, Direction.UP, 1));
        assertEquals(
                7,
                session.entityState().consumeEntityDialogRequests().getFirst().globalDialogId());
        assertEquals(0xA4, objectAt(session, 4));

        session.dungeon().setDungeonItemForDebug(MAP, DungeonItemState.NIGHTMARE_KEY_INDEX, 1);
        assertTrue(session.doors().tryUnlockIndoorKeyDoor(0x48, 0, Direction.UP, 1));
        for (int frame = 0; frame < 8; frame++) session.entities().tickEntities(frame, 0x48, 0);
        assertEquals(0x43, objectAt(session, 4));
        assertEquals(0x08, session.dungeon().colorDungeonRoomStatusSnapshot()[0] & 0x08);
        session.rooms().loadIndoor(MAP, 4);
        assertEquals(0x43, objectAt(session, 4));
        session.transitions().startAdjacentIndoorScroll(new ScrollController(), ScrollController.UP, 0x48, 0);
        assertEquals(0, session.rooms().requireActiveRoom().roomId());
    }

    @Test
    void hardhitBeetleChangesColorRecoversAndOpensTheEastExit() {
        var encounter = new Encounter(0, ENTITY_HARDHIT_BEETLE);
        encounter.waitFrames(160);
        assertTrue(encounter.dialogs.contains(0x26D));
        assertTrue(encounter.closedShutters() != 0);
        int initial = encounter.color();
        encounter.swing(1);
        assertTrue(encounter.health() < 16);
        assertNotEquals(initial, encounter.color());

        encounter.waitFrames(220);
        assertEquals(16, encounter.health());
        assertEquals(initial, encounter.color());
        assertTrue(encounter.dialogs.contains(0x26F));
        RoomEntity boss = encounter.boss();
        assertTrue(encounter.runtime().spawns().spawnArrow(boss.x() - 16, boss.y() + 4, 0, 0) >= 0);
        encounter.waitFrames(8);
        assertEquals(12, encounter.health());
        assertNotEquals(initial, encounter.color());
        encounter.finishWithSword();
        encounter.assertClearedOnReturn();
        encounter
                .session
                .transitions()
                .startAdjacentIndoorScroll(new ScrollController(), ScrollController.RIGHT, 0x9F, 0x40);
        assertEquals(1, encounter.session.rooms().requireActiveRoom().roomId());
    }

    private static int objectAt(RoomSession session, int location) {
        return session.rooms().requireActiveRoom().roomObjectsArea()[RoomConstants.ROOM_OBJECTS_BASE + location];
    }

    private static final class Encounter {
        private final RoomSession session = newSession();
        private final List<Integer> dialogs = new ArrayList<>();
        private final List<ScreenShakeRequest> shakes = new ArrayList<>();
        private Tunic tunic = Tunic.GREEN;
        private boolean spinAttack;
        private final int room, type;
        private int frame;

        Encounter(int room, int type) {
            this.room = room;
            this.type = type;
            session.rooms().loadIndoor(MAP, room);
        }

        RoomEntityRuntime runtime() {
            return RoomSessionInspection.loadedRoom(session).entities();
        }

        RoomEntity boss() {
            return runtime().inspection().firstLoadedEntityOfType(type);
        }

        int health() {
            return runtime().enemies().enemyHealth(boss().slot());
        }

        int color() {
            return runtime().inspection().snapshot().spriteSelection().objectPalettes()[7][2];
        }

        int closedShutters() {
            return RoomSessionInspection.loadedRoom(session)
                    .contents()
                    .puzzles()
                    .closedShutterMask();
        }

        List<EntityProjectileEvent> tick(SwordBox sword, int x, int y, int swordLevel) {
            int current = frame++ & 255;
            session.entities()
                    .resolveEntityCombat(new CombatInput(
                            current,
                            x,
                            y,
                            sword,
                            new EnemyAttackContext(
                                    swordLevel, tunic, false, spinAttack && sword.active(), false, false, 2, 0)));
            var events = session.entities()
                    .tickEntities(new EntityTickInputs(
                            current,
                            new LinkPosition(x, y, 0, Direction.UP.javaIndex(), 0),
                            new LinkMotion(false, 0, false, 0, 0, 0),
                            1,
                            sword));
            session.entityState().consumeEntityDialogRequests().stream()
                    .map(DialogRequest::globalDialogId)
                    .forEach(dialogs::add);
            shakes.addAll(runtime().outbox().consumePendingScreenShakeRequests());
            return events;
        }

        void waitFrames(int count) {
            for (int i = 0; i < count; i++) tick(NO_SWORD, 0x50, 0x60, 1);
        }

        void swing(int level) {
            for (int i = 0; i < 2; i++) {
                RoomEntity target = boss();
                tick(new SwordBox(true, target.x() + 4, 8, target.y() - target.z() + 4, 8), 0x50, 0x60, level);
            }
            waitFrames(1);
        }

        void finishWithSword() {
            for (int i = 0; i < 220 && boss() != null; i++) {
                swing(2);
                waitFrames(12);
            }
            assertNull(boss(), "The bank-$36 defeat sequence should unload the boss");
            waitFrames(32);
        }

        void assertClearedOnReturn() {
            assertTrue((session.dungeon().colorDungeonRoomStatusSnapshot()[room] & 0x20) != 0);
            assertEquals(0, closedShutters());
            session.rooms().loadIndoor(MAP, 4);
            session.rooms().loadIndoor(MAP, room);
            waitFrames(24);
            assertNull(boss());
            assertEquals(0, closedShutters());
        }
    }

    private record CombatInput(
            int frameCounter, int linkEntityX, int linkEntityY, SwordBox sword, EnemyAttackContext attackContext)
            implements EnemyCombatInputs {
        @Override
        public boolean linkAirborne() {
            return false;
        }

        @Override
        public int linkVerticalVelocity() {
            return 0;
        }

        @Override
        public boolean linkInteractive() {
            return true;
        }

        @Override
        public boolean swordCollisionActive() {
            return sword.active();
        }

        @Override
        public int swordAnimationState() {
            return sword.active() ? 4 : 0;
        }

        @Override
        public int swordX() {
            return sword.x();
        }

        @Override
        public int swordWidth() {
            return sword.width();
        }

        @Override
        public int swordY() {
            return sword.y();
        }

        @Override
        public int swordHeight() {
            return sword.height();
        }
    }
}
