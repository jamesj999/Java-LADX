package linksawakening.world.room;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_BLAINO;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_HEART_CONTAINER;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_HOT_HEAD;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.entity.Link;
import linksawakening.entity.LinkSpriteSheet;
import linksawakening.equipment.ItemRegistry;
import linksawakening.input.InputConfig;
import linksawakening.input.InputState;
import linksawakening.physics.OverworldCollision;
import linksawakening.rom.RomSymbols;
import linksawakening.rom.RomTables;
import linksawakening.state.Direction;
import linksawakening.state.PlayerState;
import linksawakening.testing.RequiresRom;
import linksawakening.testing.TestRoms;
import linksawakening.vfx.TransientVfxSystem;
import linksawakening.vfx.TransientVfxType;
import linksawakening.world.entity.EnemyAttackContext;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.event.LinkMotionBlockRequest;
import linksawakening.world.transition.RoomBoundaryController;
import linksawakening.world.transition.ScrollController;
import linksawakening.world.transition.TransitionController;
import org.junit.jupiter.api.Test;

@RequiresRom
final class TurtleRockEncounterTest {
    @Test
    void hotHeadShellBreaksAndTwoMoreRodHitsDropOneCollectibleHeart() {
        var vfx = new TransientVfxSystem(16);
        var session = RoomSessionTestSupport.newSession(vfx);
        session.rooms().loadIndoor(7, 0x34);
        var room = session.rooms().activeRoomOrNull();
        var runtime = RoomSessionInspection.loadedRoom(session).entities();
        var slots = room.entities().slots();
        assertEquals(ENTITY_HOT_HEAD, slots.get(0).type());
        boolean shellBreak = false, lavaDrops = false;
        boolean splashFirstPose = false, splashSecondPose = false, shellFragments = false;
        boolean cracking = false;
        int lastHealth = 255, coreHits = 0, shakeCheckpoints = 0, trailSpawns = 0;
        for (int i = 0; i < 12000; i++) {
            var e = room.entities().slots().get(0);
            if (!e.loaded()) break;
            if (i % 24 == 0 && e.spriteVariant() >= 0 && e.status() == EntityStatus.ACTIVE)
                session.playerItems().fireMagicRodFireball(e.x() + 4, e.y() - e.z() + 8, 0, 2);
            int previousTimer = runtime.enemies().transitionCountdown(0);
            vfx.tick();
            session.entities().tickEntitiesWithProjectileEvents(i & 255, 0x50, 0x70, 0, 0, 0, false);
            int timer = runtime.enemies().transitionCountdown(0);
            var parent = room.entities().slots().get(0);
            if (parent.status() == EntityStatus.ACTIVE && timer == 128 && previousTimer == 0) cracking = true;
            if (cracking && previousTimer == timer + 1 && timer >= 62 && timer <= 69) {
                assertEquals(
                        timer >= 64 ? ((timer & 2) == 0 ? 1 : -1) : 0,
                        parent.x() - e.x(),
                        "frame " + i + " timer " + timer + " status " + parent.status());
                shakeCheckpoints++;
            }
            if (timer == 0 || parent.status() != EntityStatus.ACTIVE) cracking = false;
            for (var trail : vfx.liveSlots()) {
                if (trail.type() != TransientVfxType.LAVA_SPLASH || trail.countdown() != 15) continue;
                assertEquals(0, i & 7);
                assertEquals(0, timer);
                assertEquals(e.x(), trail.worldX());
                assertEquals((e.y() - e.z()) & 255, trail.worldY());
                trailSpawns++;
            }
            int health = runtime.enemies().enemyHealth(0);
            if (health == 8 && lastHealth > 8) shellBreak = true;
            if (shellBreak && health < lastHealth && health < 8) {
                assertEquals(4, lastHealth - health);
                coreHits++;
            }
            lastHealth = health;
            var effects = room.entities().loadedEntities().stream()
                    .filter(d -> d.type() == ENTITY_HOT_HEAD && d.sourceLoadOrder() < 0)
                    .toList();
            lavaDrops |= effects.stream()
                    .anyMatch(d -> d.spriteDefinition().address() == RomSymbols.HotHead1SpriteVariants.address());
            splashFirstPose |= effects.stream()
                    .anyMatch(d -> d.spriteDefinition().address() == RomSymbols.Data_005_66A5.address()
                            && d.spriteVariant() == 4
                            && d.z() == 0);
            splashSecondPose |= effects.stream()
                    .anyMatch(d -> d.spriteDefinition().address() == RomSymbols.Data_005_66A5.address()
                            && d.spriteVariant() == 3
                            && d.z() == 0);
            if (!shellFragments) {
                var fragments = effects.stream()
                        .filter(d -> d.spriteDefinition().address() == RomSymbols.HotHead2SpriteVariants.address())
                        .toList();
                if (!fragments.isEmpty()) {
                    assertEquals(2, fragments.size());
                    var left = fragments.get(0);
                    var right = fragments.get(1);
                    assertEquals(0, left.spriteVariant());
                    assertEquals(1, right.spriteVariant());
                    assertEquals(e.x() - 8, left.x());
                    assertEquals(e.x() + 8, right.x());
                    assertEquals(parent.y(), left.y());
                    assertEquals(parent.y(), right.y());
                    assertEquals(parent.z(), left.z());
                    assertEquals(parent.z(), right.z());
                    shellFragments = true;
                }
            }
        }
        assertEquals(8, shakeCheckpoints);
        assertTrue(trailSpawns > 1);
        assertTrue(lavaDrops);
        assertTrue(splashFirstPose && splashSecondPose);
        assertTrue(shellFragments);
        assertTrue(shellBreak, "last HP " + lastHealth);
        assertEquals(2, coreHits);
        var hearts = room.entities().loadedEntities().stream()
                .filter(e -> e.type() == ENTITY_HEART_CONTAINER)
                .toList();
        assertEquals(1, hearts.size());
        var heart = hearts.getFirst();
        assertEquals(0x50, heart.x());
        assertEquals(0x70, heart.y());
        assertEquals(0x70, heart.z());
        for (int f = 0; f < 200; f++) {
            session.entities().tickEntities(f, heart.x(), heart.y());
            session.entities().collectEntityIfNeeded(f, heart.x(), heart.y(), false, true);
        }
        assertEquals(0x20, RoomDebugFixture.of(session).indoorRoomStatusForTest(7, 0x34) & 0x20);
        assertEquals(0, room.shutterDoorMask());
        session.rooms().loadIndoor(7, 0x34);
        session.entities().tickEntities(0, 0x50, 0x70);
        assertFalse(session.rooms().activeRoomOrNull().entities().slots().get(0).loaded());
    }

    @Test
    void blainoTakesEightSwordHitsAndReleasesTheShuttersAndWarp() {
        var session = RoomSessionTestSupport.newSession();
        session.rooms().loadIndoor(7, 0x3F);
        var room = session.rooms().activeRoomOrNull();
        var runtime = RoomSessionInspection.loadedRoom(session).entities();
        assertEquals(ENTITY_BLAINO, room.entities().slots().get(0).type());
        int hits = 0, previous = 8;
        boolean closed = false;
        for (int f = 0; f < 2000; f++) {
            var e = room.entities().slots().get(0);
            if (!e.loaded() && room.shutterDoorMask() == 0) break;
            if (f > 80 && e.status() == EntityStatus.ACTIVE)
                session.entities()
                        .resolveEntityCombat(new EntityCombatInputs(
                                f & 255,
                                0x18,
                                0x70,
                                false,
                                0,
                                true,
                                new SwordBox(true, e.x() + 8, 4, e.y() - e.z() + 9, 4),
                                new EnemyAttackContext(
                                        1,
                                        false,
                                        false,
                                        false,
                                        false,
                                        false,
                                        (e.entityFlipAttribute() & 0x20) != 0 ? 0 : 1,
                                        0)));
            session.entities().tickEntities(f & 255, 0x50, 0x70);
            int hp = runtime.enemies().enemyHealth(0);
            if (hp < previous) {
                assertEquals(1, previous - hp);
                hits++;
            }
            previous = hp;
            closed |= room.shutterDoorMask() != 0;
        }
        assertTrue(closed);
        assertEquals(8, hits);
        assertEquals(0, room.shutterDoorMask());
        assertEquals(0x20, RoomDebugFixture.of(session).indoorRoomStatusForTest(7, 0x3F) & 0x20);
        assertEquals(1, session.dungeon().dungeonProgressFlagsSnapshot()[7] & 1);
    }

    @Test
    void lateUppercutLaunchesLinkAndLandsAtTheArenaRoomWarp() throws Exception {
        byte[] rom = RoomNavigationFixture.loadRom();
        var tables = RomTables.load(TestRoms.partial(rom));
        var collision = new OverworldCollision(tables);
        var session = RoomNavigationFixture.newSession(rom, tables, collision);
        session.rooms().loadIndoor(7, 0x3F);
        var room = session.rooms().activeRoomOrNull();
        var fade = new TransitionController();
        var coordinator = session.transitions().coordinator(new RoomBoundaryController(), fade, new ScrollController());
        var link = new Link(
                new InputState(),
                new InputConfig(1, 2, 3, 4, 5, 6, 7),
                tables,
                collision,
                LinkSpriteSheet.loadFromRom(TestRoms.partial(rom)),
                new PlayerState(),
                new ItemRegistry(),
                event -> {});
        int step = 0;
        for (int frame = 0; frame < 6000 && step == 0; frame++) {

            var boss = room.entities().slots().get(0);
            if (boss.spriteVariant() < 0x0D) {
                session.entities().tickEntities(frame & 255, 0x50, 0x60);
                continue;
            }
            var hand = boss.spriteDefinition()
                    .rectangleVariant(boss.spriteVariant())
                    .getFirst();
            int x = boss.x() + hand.xOffset() - ((boss.entityFlipAttribute() & 0x20) != 0 ? 8 : 0);
            int y = boss.y() - boss.z() + hand.yOffset();
            session.entities()
                    .resolveEntityCombat(new EntityCombatInputs(
                            frame & 255,
                            x,
                            y,
                            false,
                            0,
                            true,
                            new SwordBox(false, 0, 0, 0, 0),
                            EnemyAttackContext.standard()));
            session.entities().tickEntities(frame & 255, x, y);
            for (var request : session.entityFrameResults().link().consumeLinkMotionBlockRequests()) {
                if (request.effect() == LinkMotionBlockRequest.Effect.BLAINO_UPPERCUT) {
                    link.position().setPixelPosition(x - 8, y - 16);
                    step = request.positionDeltaX();
                    // Stage the fast-punch presentation on the late glove contact, as in the ROM capture.
                    link.animation().showBlainoDaze(0);
                    link.airborne().startBlainoLaunch(step);
                }
            }
        }
        assertEquals(3, Math.abs(step));
        assertEquals(0x6A, link.animation().romAnimationState());
        assertEquals(8, linkSpriteHalves(link));
        int startX = link.position().romEntityX();
        for (int i = 0; i < 12; i++) coordinator.handleWarpAndIndoorBoundaries(link);
        assertEquals(startX + step * 12, link.position().romEntityX());
        assertEquals(36, link.airborne().zPixels());
        assertEquals(0x6A, link.animation().romAnimationState());
        assertEquals(4, linkSpriteHalves(link));
        for (int i = 0; i < 29 && !fade.isActive(); i++) coordinator.handleWarpAndIndoorBoundaries(link);
        assertTrue(fade.isActive());
        for (int i = 0; i < 200 && fade.isActive(); i++) fade.tick();
        assertEquals(0x5D, session.rooms().currentRoomId());
        assertEquals(0x50, link.position().romEntityX());
        assertEquals(0x50, link.position().romEntityY());
        assertEquals(0x70, link.airborne().zPixels());
        link.animation().setRomDirection(Direction.DOWN.romIndex());
        link.motion().update();
        assertEquals(0x01, link.animation().romAnimationState());
        for (int i = 0; i < 60 && link.airborne().isAirborne(); i++)
            link.motion().update();
        assertEquals(0, link.airborne().zPixels());
        link.motion().update();
        assertEquals(0x00, link.animation().romAnimationState());
        assertEquals(0, session.dungeon().dungeonProgressFlagsSnapshot()[7] & 1);
    }

    private static int linkSpriteHalves(Link link) {
        int[] halves = {0};
        link.animation().submitOam((tile, x, y, flipX, flipY, palette, behind) -> halves[0]++, 0, 0);
        return halves[0];
    }
}
