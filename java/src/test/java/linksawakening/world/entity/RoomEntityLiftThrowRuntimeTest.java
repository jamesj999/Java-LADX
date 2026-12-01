package linksawakening.world.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.Link;
import linksawakening.equipment.ItemRegistry;
import linksawakening.input.InputConfig;
import linksawakening.input.InputState;
import linksawakening.state.PlayerState;
import linksawakening.testing.TestRoms;
import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.entity.event.LinkAttackClearRequest;
import linksawakening.world.entity.event.LinkAttackStepRequest;
import linksawakening.world.entity.event.SideViewPotLinkRequest;
import linksawakening.world.entity.event.ThrownBackgroundCollisionEvent;
import linksawakening.world.entity.motion.LiftedEntityMotion;
import linksawakening.world.entity.motion.ThrownEntityMotion;
import org.junit.jupiter.api.Test;

@linksawakening.testing.RequiresRom
final class RoomEntityLiftThrowRuntimeTest {

    @Test
    void thrownStatueBreaksIntoSixRomRubbleSpritesAndTheyExpire() {
        var catalog = new linksawakening.entity.EntitySpriteHandlerCatalog(TestRoms.partial(loadRom()));
        var runtime = new RoomEntityRuntimeBuilder(runtimeWithEntity(EntityStatus.ACTIVE, 0x9D)
                        .inspection()
                        .snapshot())
                .indoorRoom(true)
                .randomByteSupplier(() -> 0)
                .spriteHandlers(catalog)
                .build();
        runtime.configuration().setChestPlayerLevels(1, 1, 2);
        assertTrue(runtime.commands().beginLift(0, 0));
        for (int frame = 0; frame < 12; frame++) {
            runtime.tick(EntityTestFrames.frame(runtime, frame, 0x50, 0x60, () -> 0));
        }
        assertTrue(runtime.commands().throwLiftedEntity(0));
        runtime.configuration()
                .setBackgroundInteraction((e, d, x, y) -> EntityBackgroundCollisionResult.blocked(d, 0x35, 3, x, y));
        runtime.tick(EntityTestFrames.frame(runtime, 12, 0x50, 0x60, () -> 0));
        runtime.tick(EntityTestFrames.frame(runtime, 13, 0x50, 0x60, () -> 0));
        var pieces = runtime.inspection().snapshot().loadedEntities();
        assertEquals(6, pieces.size());
        for (var piece : pieces) {
            assertEquals(
                    EntitySpriteDefinition.Shape.SINGLE,
                    piece.spriteDefinition().shape());
            assertEquals(0x16, piece.spriteDefinition().variant(0).first().tile());
        }
        for (int frame = 14; frame < 80; frame++) {
            runtime.tick(EntityTestFrames.frame(runtime, frame, 0x50, 0x60, () -> 0));
        }
        assertTrue(runtime.inspection().snapshot().loadedEntities().isEmpty());
    }

    @Test
    void strengthBoostsUseFastTimingWithoutChangingBraceletLevel() {
        for (boolean red : new boolean[] {false, true}) {
            var runtime = runtimeWithEntity(EntityStatus.ACTIVE);
            runtime.configuration().setChestPlayerLevels(1, 1, 1);
            runtime.configuration().setLiftStrengthBoost(red, !red);
            assertTrue(runtime.commands().beginLift(0, 0));
            for (int frame = 0; frame < 11; frame++) {
                runtime.tick(EntityTestFrames.frame(runtime, frame, 0x50, 0x60, () -> 0));
                assertEquals(0x37, runtime.inspection().liftedEntityState().carryState());
            }
            runtime.tick(EntityTestFrames.frame(runtime, 11, 0x50, 0x60, () -> 0));
            assertEquals(1, runtime.inspection().liftedEntityState().carryState());
        }
    }

    @Test
    void levelTwoBraceletUsesTheFastCarryTransition() {
        int[] frames = new int[2];
        for (int level = 1; level <= 2; level++) {
            RoomEntityRuntime runtime = runtimeWithEntity(EntityStatus.ACTIVE);
            runtime.configuration().setChestPlayerLevels(1, 1, level);
            assertTrue(runtime.commands().beginLift(0, 0));
            while (runtime.inspection().liftedEntityState().carryState() != 1 && frames[level - 1] < 64) {
                runtime.tick(EntityTestFrames.frame(runtime, frames[level - 1]++, 0x50, 0x60, () -> 0));
            }
            assertEquals(1, runtime.inspection().liftedEntityState().carryState());
        }
        assertEquals(20, frames[0]);
        assertEquals(12, frames[1]);
    }

    @Test
    void liftedStatusUsesTheLinkAnchorAndPublishesTheRomCarryState() {
        RoomEntityRuntime runtime = runtimeWithEntity(EntityStatus.ACTIVE);

        assertTrue(runtime.commands().beginLift(0, LiftedEntityMotion.ROM_DIRECTION_RIGHT));
        runtime.tick(EntityTestFrames.frame(
                runtime,
                0,
                0x50,
                0x60,
                () -> 0,
                linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                null,
                0x04,
                3,
                0));

        RoomEntity lifted = runtime.inspection().snapshot().slots().get(0);
        assertEquals(EntityStatus.LIFTED, lifted.status());
        assertEquals(0x60, lifted.x());
        assertEquals(0x60, lifted.y());
        assertEquals(0x04, lifted.z());
        assertEquals(0, runtime.inspection().liftedEntityState().phase());
        assertEquals(0x37, runtime.inspection().liftedEntityState().carryState());
    }

    @Test
    void fullyHeldEntityCanHandOffToThrownMotion() {
        RoomEntityRuntime runtime = runtimeWithEntity(EntityStatus.ACTIVE);
        assertTrue(runtime.commands().beginLift(0, LiftedEntityMotion.ROM_DIRECTION_RIGHT));

        int frame = 0;
        while (runtime.inspection().liftedEntityState().carryState() != 0x01 && frame < 64) {
            runtime.tick(EntityTestFrames.frame(
                    runtime,
                    frame++,
                    0x50,
                    0x60,
                    () -> 0,
                    linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                    null,
                    0x00,
                    3,
                    0));
        }
        assertEquals(0x01, runtime.inspection().liftedEntityState().carryState());

        assertTrue(runtime.commands().throwLiftedEntity(ThrownEntityMotion.ROM_DIRECTION_RIGHT));
        assertEquals(
                EntityStatus.THROWN,
                runtime.inspection().snapshot().slots().get(0).status());
        assertEquals(0, runtime.inspection().liftedEntityState().carryState());

        runtime.tick(EntityTestFrames.frame(runtime, frame, 0, 0, () -> 0));
        RoomEntity thrown = runtime.inspection().snapshot().slots().get(0);
        assertEquals(EntityStatus.THROWN, thrown.status());
        assertEquals(0x53, thrown.x());
        assertEquals(0x0E, thrown.z());
    }

    @Test
    void thrownEntityPublishesTheRichObjectIdFromABlockedBackgroundProbe() {
        RoomEntityRuntime runtime = runtimeWithEntity(EntityStatus.THROWN);
        runtime.configuration()
                .setBackgroundInteraction((entity, direction, nextX, nextY) ->
                        EntityBackgroundCollisionResult.blocked(direction, 0x35, 0x03, nextX, nextY));

        runtime.tick(EntityTestFrames.frame(runtime, 0, 0, 0, () -> 0));

        assertEquals(
                List.of(new ThrownBackgroundCollisionEvent(0, 0x05, ThrownEntityMotion.ROM_DIRECTION_DOWN, 0x35)),
                runtime.outbox().consumePendingThrownBackgroundCollisions());
    }

    @Test
    void thrownBombAlsoPublishesDoorCollisionLikeTheGenericRomThrownHandler() {
        RoomEntityRuntime runtime = runtimeWithEntity(EntityStatus.ACTIVE, 0x02);
        assertTrue(runtime.commands().beginLift(0, ThrownEntityMotion.ROM_DIRECTION_DOWN));
        int frame = 0;
        while (runtime.inspection().liftedEntityState().carryState() != 0x01 && frame < 0x40) {
            runtime.tick(EntityTestFrames.frame(
                    runtime,
                    frame++,
                    0x20,
                    0x30,
                    () -> 0,
                    linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                    null,
                    0,
                    0,
                    0));
        }
        assertTrue(runtime.commands().throwLiftedEntity(ThrownEntityMotion.ROM_DIRECTION_DOWN));
        runtime.configuration()
                .setBackgroundInteraction((entity, direction, nextX, nextY) ->
                        EntityBackgroundCollisionResult.blocked(direction, 0x3C, 0x03, nextX, nextY));

        runtime.tick(EntityTestFrames.frame(runtime, frame, 0, 0, () -> 0));

        assertTrue(runtime.outbox().consumePendingThrownBackgroundCollisions().stream()
                .anyMatch(event -> event.entityType() == 0x02 && event.objectId() == 0x3C));
    }

    @Test
    void thrownEntityDamagesOverlappingEnemyAfterBounceMotion() {
        EntitySpriteDefinition potDefinition = definition(0x05);
        EntitySpriteDefinition polsVoiceDefinition = definition(0x18);
        List<RoomEntity> slots = new ArrayList<>();
        int targetSlot = 0;
        slots.add(new RoomEntityBuilder()
                .slot(targetSlot)
                .sourceLoadOrder(1)
                .type(0x18)
                .at(0x53, 0x63)
                .spriteDefinition(polsVoiceDefinition)
                .build());
        for (int slot = 1; slot < EntityRoomLoader.MAX_ENTITIES - 1; slot++) {
            slots.add(RoomEntity.disabled(slot));
        }
        int thrownSlot = EntityRoomLoader.MAX_ENTITIES - 1;
        slots.add(new RoomEntityBuilder()
                .slot(thrownSlot)
                .sourceLoadOrder(0)
                .type(0x05)
                .at(0x53, 0x60)
                .status(EntityStatus.THROWN)
                .spriteDefinition(potDefinition)
                .build());
        RoomEntityRuntime runtime = new RoomEntityRuntimeBuilder(new RoomEntitySnapshot(slots))
                .indoorRoom(false)
                .randomByteSupplier(() -> 0)
                .spriteHandlers(null)
                .enemyCombatTables(
                        new RomEnemyCombatTables(linksawakening.world.entity.EntityRomTestData.view(loadRom())))
                .build();
        int initialHealth = runtime.enemies().enemyHealth(targetSlot);

        runtime.tick(EntityTestFrames.frame(runtime, 0, 0, 0, () -> 0));

        RoomEntity thrown = runtime.inspection().snapshot().slots().get(thrownSlot);
        assertEquals(0x53, thrown.x());
        assertEquals(0x63, thrown.y());
        assertEquals(0, thrown.z());
        assertEquals(4, initialHealth);
        assertEquals(0, runtime.enemies().enemyHealth(targetSlot));
        assertEquals(
                EntityStatus.DYING,
                runtime.inspection().snapshot().slots().get(targetSlot).status());
    }

    @Test
    void stunnedLiftableEntityUsesTheHeldPowerBraceletButtonGate() {
        RoomEntityRuntime runtime = runtimeWithEntity(EntityStatus.STUNNED);
        runtime.configuration().setPowerBraceletButtonHeld(true);

        runtime.tick(EntityTestFrames.frame(
                runtime,
                0,
                0x20,
                0x30,
                () -> 0,
                linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                null,
                0x00,
                3,
                0));

        assertEquals(
                EntityStatus.LIFTED,
                runtime.inspection().snapshot().slots().get(0).status());
        assertEquals(0x37, runtime.inspection().liftedEntityState().carryState());
    }

    @Test
    void activeSideViewPotUsesItsBraceletPickupHandler() {
        EntitySpriteDefinition definition = definition(0xD6);
        List<RoomEntity> slots = new ArrayList<>();
        slots.add(new RoomEntityBuilder()
                .sourceLoadOrder(0)
                .type(0xD6)
                .at(0x50, 0x60)
                .spriteDefinition(definition)
                .build());
        for (int slot = 1; slot < EntityRoomLoader.MAX_ENTITIES; slot++) {
            slots.add(RoomEntity.disabled(slot));
        }
        RoomEntityRuntime runtime =
                new RoomEntityRuntimeBuilder(new RoomEntitySnapshot(slots).withSideScrolling(true)).build();
        runtime.configuration().setPowerBraceletButtonHeld(true);

        runtime.tick(EntityTestFrames.projectileFrame(
                runtime,
                0,
                0x50,
                0x60,
                () -> 0,
                linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                new EnemyProjectileCollision.LinkState(0x50, 0x60, 0, 0, 3, false)));

        assertEquals(
                EntityStatus.LIFTED,
                runtime.inspection().snapshot().slots().get(0).status());
        assertEquals(0, runtime.inspection().liftedEntityState().slot());
        assertEquals(0, runtime.inspection().liftedEntityState().phase());
        assertEquals(0, runtime.inspection().liftedEntityState().carryState());
        assertEquals(0x50, runtime.inspection().snapshot().slots().get(0).x());
        assertEquals(0x60, runtime.inspection().snapshot().slots().get(0).y());
        assertEquals(
                1,
                runtime.outbox().consumePendingEntityEvents().stream()
                        .filter(event ->
                                event.soundChannel() == EntityCombatEvent.SoundChannel.WAVE && event.soundId() == 0x02)
                        .count());
        assertEquals(0x02, runtime.enemies().transitionCountdown(0));
        runtime.tick(EntityTestFrames.projectileFrame(
                runtime,
                1,
                0x50,
                0x60,
                () -> 0,
                linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                new EnemyProjectileCollision.LinkState(0x50, 0x60, 0, 0, 3, false)));
        assertEquals(0x50, runtime.inspection().snapshot().slots().get(0).x());
        assertEquals(0x60, runtime.inspection().snapshot().slots().get(0).y());
        assertEquals(0, runtime.inspection().liftedEntityState().phase());
        assertEquals(0, runtime.inspection().liftedEntityState().carryState());
        assertEquals(0x01, runtime.enemies().transitionCountdown(0));
        runtime.tick(EntityTestFrames.projectileFrame(
                runtime,
                2,
                0x50,
                0x60,
                () -> 0,
                linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                new EnemyProjectileCollision.LinkState(0x50, 0x60, 0, 0, 3, false)));
        assertEquals(0x60, runtime.inspection().snapshot().slots().get(0).x());
        assertEquals(0x37, runtime.inspection().liftedEntityState().carryState());
        assertEquals(1, runtime.inspection().liftedEntityState().phase());
        runtime.tick(EntityTestFrames.frame(
                runtime,
                2,
                0x50,
                0x60,
                () -> 0,
                linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                null,
                0,
                3,
                0));
        assertTrue(runtime.outbox().consumePendingEntityEvents().stream()
                .noneMatch(event ->
                        event.soundChannel() == EntityCombatEvent.SoundChannel.WAVE && event.soundId() == 0x02));
    }

    @Test
    void activeSideViewPotCannotBeLiftedWithoutTheInitialCollision() {
        RoomEntityRuntime runtime = sideViewPotRuntime();
        runtime.configuration().setPowerBraceletButtonHeld(true);

        runtime.tick(EntityTestFrames.frame(
                runtime,
                0,
                0x62,
                0x60,
                () -> 0,
                linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                null,
                0,
                3,
                0));

        assertEquals(
                EntityStatus.ACTIVE,
                runtime.inspection().snapshot().slots().get(0).status());
    }

    @Test
    void activeSideViewPotContactRequiresInteractiveLinkButPickupDoesNot() {
        RoomEntityRuntime airborne = sideViewPotRuntime();
        airborne.configuration().setPowerBraceletButtonHeld(true);
        airborne.tick(EntityTestFrames.projectileFrame(
                airborne,
                0,
                0x50,
                0x60,
                () -> 0,
                linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                new EnemyProjectileCollision.LinkState(0x50, 0x60, 1, 0, 0, false)));
        assertEquals(
                EntityStatus.LIFTED,
                airborne.inspection().snapshot().slots().get(0).status());

        RoomEntityRuntime nonInteractive = sideViewPotRuntime();
        nonInteractive.configuration().setPowerBraceletButtonHeld(true);
        nonInteractive.tick(EntityTestFrames.projectileFrame(
                nonInteractive,
                0,
                0x50,
                0x60,
                () -> 0,
                linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                EnemyProjectileCollision.LinkState.nonInteractive()));
        assertEquals(
                EntityStatus.LIFTED,
                nonInteractive.inspection().snapshot().slots().get(0).status());
    }

    @Test
    void sideViewPotState0PublishesGroundedPushRequest() {
        RoomEntityRuntime runtime = sideViewPotRuntime();
        runtime.tick(EntityTestFrames.projectileFrame(
                runtime,
                0,
                0x50,
                0x60,
                0,
                () -> 0,
                linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                linksawakening.world.entity.RoomEntityObjectCollision.NONE,
                null,
                0,
                3,
                0,
                new EnemyProjectileCollision.LinkState(0x50, 0x60, 0, 0, 3, false),
                false,
                0,
                0,
                0,
                0,
                0,
                0));

        SideViewPotLinkRequest request =
                runtime.outbox().consumePendingSideViewPotLinkRequests().getFirst();
        assertTrue(request.resetPegasusBoots());
        assertFalse(request.restoreFinalPositionX());
        assertEquals(0x02, request.ignoreCollisionCountdown());
        assertEquals(0x10, request.speedX());
        assertFalse(request.snapTop());
    }

    @Test
    void sideViewPotState0PublishesAirborneFinalXRestore() {
        RoomEntityRuntime runtime = sideViewPotRuntime();
        runtime.tick(EntityTestFrames.projectileFrame(
                runtime,
                0,
                0x50,
                0x60,
                0,
                () -> 0,
                linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                linksawakening.world.entity.RoomEntityObjectCollision.NONE,
                null,
                0,
                true,
                3,
                0,
                new EnemyProjectileCollision.LinkState(0x50, 0x60, 0, 0, 3, false),
                false,
                0,
                0,
                0,
                0,
                0,
                0));

        SideViewPotLinkRequest request =
                runtime.outbox().consumePendingSideViewPotLinkRequests().getFirst();
        assertTrue(request.restoreFinalPositionX());
        assertTrue(request.resetPegasusBoots());
        assertEquals(0, request.speedX());
    }

    @Test
    void sideViewPotState0PublishesTopSnapAndStandingSpeed() {
        RoomEntityRuntime runtime = sideViewPotRuntime();
        runtime.tick(EntityTestFrames.projectileFrame(
                runtime,
                0,
                0x50,
                0x57,
                0,
                () -> 0,
                linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                linksawakening.world.entity.RoomEntityObjectCollision.NONE,
                null,
                0,
                3,
                0,
                new EnemyProjectileCollision.LinkState(0x50, 0x57, 0, 0, 3, false),
                false,
                0,
                0,
                0,
                0,
                0,
                0));

        SideViewPotLinkRequest request =
                runtime.outbox().consumePendingSideViewPotLinkRequests().getFirst();
        assertTrue(request.snapTop());
        assertEquals(0x50, request.positionY());
        assertEquals(0x02, request.speedY());
    }

    @Test
    void sideViewPotLiftUsesTheTopSnapYWrittenEarlierInTheHandler() {
        RoomEntityRuntime runtime = sideViewPotRuntime();
        runtime.configuration().setPowerBraceletButtonHeld(true);
        runtime.tick(EntityTestFrames.projectileFrame(
                runtime,
                0,
                0x50,
                0x57,
                0,
                () -> 0,
                linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                linksawakening.world.entity.RoomEntityObjectCollision.NONE,
                null,
                0,
                3,
                0,
                new EnemyProjectileCollision.LinkState(0x50, 0x57, 0, 0, 3, false),
                false,
                0,
                0,
                0,
                0,
                0,
                0));

        assertEquals(
                EntityStatus.LIFTED,
                runtime.inspection().snapshot().slots().get(0).status());
        // Pickup enters the lifted state at the end of this handler frame; the
        // EntityLiftedHandler first advances on the following frame.
        assertEquals(0, runtime.inspection().liftedEntityState().phase());
        assertEquals(0x60, runtime.inspection().snapshot().slots().get(0).y());

        runtime.tick(EntityTestFrames.projectileFrame(
                runtime,
                1,
                0x50,
                0x50,
                0,
                () -> 0,
                linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                linksawakening.world.entity.RoomEntityObjectCollision.NONE,
                null,
                0,
                3,
                0,
                new EnemyProjectileCollision.LinkState(0x50, 0x50, 0, 0, 3, false),
                false,
                0,
                0,
                0,
                0,
                0,
                0));
        assertEquals(0x60, runtime.inspection().snapshot().slots().get(0).y());
        assertEquals(0, runtime.inspection().liftedEntityState().phase());

        runtime.tick(EntityTestFrames.projectileFrame(
                runtime,
                2,
                0x50,
                0x50,
                0,
                () -> 0,
                linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                linksawakening.world.entity.RoomEntityObjectCollision.NONE,
                null,
                0,
                3,
                0,
                new EnemyProjectileCollision.LinkState(0x50, 0x50, 0, 0, 3, false),
                false,
                0,
                0,
                0,
                0,
                0,
                0));
        assertEquals(0x50, runtime.inspection().snapshot().slots().get(0).y());
    }

    @Test
    void airbornePotLiftUsesCapturedFinalXAfterTheRestoreWrite() {
        RoomEntityRuntime runtime = sideViewPotRuntime();
        runtime.configuration().setPowerBraceletButtonHeld(true);
        runtime.configuration().setLinkFinalPositionX(0x80);
        runtime.tick(EntityTestFrames.projectileFrame(
                runtime,
                0,
                0x50,
                0x60,
                0,
                () -> 0,
                linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                linksawakening.world.entity.RoomEntityObjectCollision.NONE,
                null,
                0,
                true,
                3,
                0,
                new EnemyProjectileCollision.LinkState(0x50, 0x60, 0, 0, 3, false),
                false,
                0,
                0,
                0,
                0,
                0,
                0));

        assertEquals(
                EntityStatus.ACTIVE,
                runtime.inspection().snapshot().slots().get(0).status());
    }

    @Test
    void sideViewPotState0DoesNotContactNonInteractiveLink() {
        RoomEntityRuntime runtime = sideViewPotRuntime();
        runtime.tick(EntityTestFrames.projectileFrame(
                runtime,
                0,
                0x50,
                0x60,
                () -> 0,
                linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                EnemyProjectileCollision.LinkState.nonInteractive()));

        assertTrue(runtime.outbox().consumePendingSideViewPotLinkRequests().isEmpty());
    }

    @Test
    void sideViewPotPickupUsesBSlotBraceletPriority() {
        RoomEntityRuntime runtime = sideViewPotRuntime();
        EntityRuntimeFixture.debug(runtime).setLikeLikeLinkInventoryForTest(0x03, 0x03);
        runtime.configuration().setActionButtonsHeld(true, false);
        runtime.configuration().setPowerBraceletButtonHeld(true);
        runtime.tick(EntityTestFrames.projectileFrame(
                runtime,
                0,
                0x50,
                0x60,
                () -> 0,
                linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                new EnemyProjectileCollision.LinkState(0x50, 0x60, 0, 0, 3, false)));
        assertEquals(
                EntityStatus.ACTIVE,
                runtime.inspection().snapshot().slots().get(0).status());

        runtime.configuration().setActionButtonsHeld(false, true);
        runtime.tick(EntityTestFrames.projectileFrame(
                runtime,
                1,
                0x50,
                0x60,
                () -> 0,
                linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                new EnemyProjectileCollision.LinkState(0x50, 0x60, 0, 0, 3, false)));
        assertEquals(
                EntityStatus.LIFTED,
                runtime.inspection().snapshot().slots().get(0).status());
    }

    @Test
    void fullyHeldSideViewPotEntersDedicatedActiveMotionOnThrow() {
        RoomEntityRuntime runtime = sideViewPotRuntime();
        assertTrue(runtime.commands().beginLift(0, ThrownEntityMotion.ROM_DIRECTION_RIGHT));
        int frame = 0;
        while (runtime.inspection().liftedEntityState().carryState() != 0x01 && frame < 64) {
            runtime.tick(EntityTestFrames.frame(
                    runtime,
                    frame++,
                    0x50,
                    0x60,
                    () -> 0,
                    linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                    null,
                    0,
                    3,
                    0));
        }
        assertEquals(0x01, runtime.inspection().liftedEntityState().carryState());

        assertTrue(runtime.commands().throwLiftedEntity(ThrownEntityMotion.ROM_DIRECTION_RIGHT));
        assertEquals(
                EntityStatus.ACTIVE,
                runtime.inspection().snapshot().slots().get(0).status());
        assertEquals(ThrownEntityMotion.ROM_DIRECTION_RIGHT, runtime.commands().thrownDirection(0));
        assertTrue(runtime.outbox().consumePendingEntityEvents().stream()
                .anyMatch(event ->
                        event.soundChannel() == EntityCombatEvent.SoundChannel.JINGLE && event.soundId() == 0x08));
        RoomEntity beforeMotion = runtime.inspection().snapshot().slots().get(0);

        runtime.tick(EntityTestFrames.frame(runtime, frame, 0, 0, () -> 0));
        RoomEntity moved = runtime.inspection().snapshot().slots().get(0);
        assertEquals((beforeMotion.x() + 3) & 0xFF, moved.x());
        assertEquals((beforeMotion.y() - 1) & 0xFF, moved.y());
        assertEquals(EntityStatus.ACTIVE, moved.status());
    }

    @Test
    void liftedThrowJingleSurvivesTheFollowingEntityTick() {
        RoomEntityRuntime runtime = thrownSideViewPotRuntime();
        runtime.tick(EntityTestFrames.frame(runtime, 0, 0, 0, () -> 0));

        assertTrue(runtime.outbox().consumePendingEntityEvents().stream()
                .anyMatch(event ->
                        event.soundChannel() == EntityCombatEvent.SoundChannel.JINGLE && event.soundId() == 0x08));
    }

    @Test
    void liftedThrowAttackStepIsAppliedAfterTheThrowFrame() {
        RoomEntityRuntime runtime = thrownSideViewPotRuntime();
        Link link = new Link(
                new InputState(),
                new InputConfig(1, 2, 3, 4, 5, 6, 7),
                null,
                null,
                null,
                new PlayerState(),
                new ItemRegistry());
        assertEquals(0, link.equipment().romAttackStepAnimationCountdown());

        runtime.tick(EntityTestFrames.frame(runtime, 0, 0, 0, () -> 0));
        for (LinkAttackStepRequest unused : runtime.outbox().consumePendingLinkAttackStepRequests()) {
            link.equipment().startRomItemAttackStep();
        }

        assertEquals(0x0C, link.equipment().romAttackStepAnimationCountdown());
    }

    @Test
    void linkAttackRequestsMergeByDescendingEntitySlot() {
        assertEquals(0, attackCountdownAfterOrderedRequests(15, 0));
        assertEquals(0x0C, attackCountdownAfterOrderedRequests(0, 15));
    }

    private static int attackCountdownAfterOrderedRequests(int potSlot, int tarinSlot) {
        RoomEntityRuntime runtime = sideViewPotAndTarinRuntime(potSlot, tarinSlot);
        assertTrue(runtime.commands().beginLift(potSlot, ThrownEntityMotion.ROM_DIRECTION_RIGHT));
        int frame = 0;
        while (runtime.inspection().liftedEntityState().carryState() != 0x01 && frame < 64) {
            runtime.tick(EntityTestFrames.frame(
                    runtime,
                    frame++,
                    0x50,
                    0x60,
                    () -> 0,
                    linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                    null,
                    0,
                    3,
                    0));
        }
        assertTrue(runtime.commands().throwLiftedEntity(ThrownEntityMotion.ROM_DIRECTION_RIGHT));
        EntityRuntimeFixture.debug(runtime).setTarinRaccoonStateForTest(tarinSlot, 1, 0, 0, 0, 0, 0, false);
        runtime.tick(EntityTestFrames.frame(runtime, frame, 0, 0, () -> 0));

        Link link = new Link(
                new InputState(),
                new InputConfig(1, 2, 3, 4, 5, 6, 7),
                null,
                null,
                null,
                new PlayerState(),
                new ItemRegistry());
        List<LinkAttackClearRequest> clears = runtime.outbox().consumePendingLinkAttackClearRequests();
        List<LinkAttackStepRequest> steps = runtime.outbox().consumePendingLinkAttackStepRequests();
        int clearIndex = 0;
        int stepIndex = 0;
        while (clearIndex < clears.size() || stepIndex < steps.size()) {
            boolean applyClear = stepIndex >= steps.size()
                    || (clearIndex < clears.size()
                            && clears.get(clearIndex).sourceSlot()
                                    > steps.get(stepIndex).sourceSlot());
            if (applyClear) {
                clearIndex++;
                link.equipment().clearRomAttackStepAnimationCountdown();
            } else {
                stepIndex++;
                link.equipment().startRomItemAttackStep();
            }
        }
        return link.equipment().romAttackStepAnimationCountdown();
    }

    private static RoomEntityRuntime sideViewPotAndTarinRuntime(int potSlot, int tarinSlot) {
        EntitySpriteDefinition potDefinition = definition(0xD6);
        EntitySpriteDefinition tarinDefinition = EntitySpriteDefinition.unsupported(0x3F);
        List<RoomEntity> slots = new ArrayList<>();
        for (int slot = 0; slot < EntityRoomLoader.MAX_ENTITIES; slot++) {
            slots.add(RoomEntity.disabled(slot));
        }
        slots.set(
                potSlot,
                new RoomEntityBuilder()
                        .slot(potSlot)
                        .sourceLoadOrder(0)
                        .type(0xD6)
                        .at(0x50, 0x60)
                        .spriteDefinition(potDefinition)
                        .build());
        slots.set(
                tarinSlot,
                new RoomEntityBuilder()
                        .slot(tarinSlot)
                        .sourceLoadOrder(1)
                        .type(0x3F)
                        .at(0x20, 0x40)
                        .spriteDefinition(tarinDefinition)
                        .spriteVariant(-1)
                        .build());
        return new RoomEntityRuntimeBuilder(new RoomEntitySnapshot(slots).withSideScrolling(true)).build();
    }

    @Test
    void sideViewPotCollisionSpawnsRockSmashAndClearsPot() {
        RoomEntityRuntime runtime = sideViewPotRuntime();
        assertTrue(runtime.commands().beginLift(0, ThrownEntityMotion.ROM_DIRECTION_RIGHT));
        int frame = 0;
        while (runtime.inspection().liftedEntityState().carryState() != 0x01 && frame < 64) {
            runtime.tick(EntityTestFrames.frame(
                    runtime,
                    frame++,
                    0x50,
                    0x60,
                    () -> 0,
                    linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                    null,
                    0,
                    3,
                    0));
        }
        assertTrue(runtime.commands().throwLiftedEntity(ThrownEntityMotion.ROM_DIRECTION_RIGHT));

        runtime.tick(EntityTestFrames.frame(runtime, frame, 0, 0, () -> 0, (entity, direction, nextX, nextY) -> true));

        assertTrue(runtime.inspection().snapshot().slots().get(0).status() == EntityStatus.DISABLED
                || runtime.inspection().snapshot().slots().get(0).type() == 0x05);
        assertTrue(runtime.inspection().snapshot().slots().stream()
                .anyMatch(entity -> entity.loaded() && entity.type() == 0x05));
        assertTrue(runtime.outbox().consumePendingEntityEvents().stream()
                .anyMatch(event ->
                        event.soundChannel() == EntityCombatEvent.SoundChannel.NOISE && event.soundId() == 0x09));
    }

    @Test
    void sideViewPotProbesNonzeroSpeedsWithoutWholePixelMovement() {
        RoomEntityRuntime runtime = thrownSideViewPotRuntime();
        EntityRuntimeFixture.debug(runtime).setSideViewPotSpeedForTest(0, 0x01, 0x01);
        List<Integer> probeDirections = new ArrayList<>();
        runtime.configuration().setBackgroundInteraction((entity, direction, nextX, nextY) -> {
            probeDirections.add(direction);
            return EntityBackgroundCollisionResult.blocked(direction, 0x20, 0x01, nextX, nextY);
        });

        runtime.tick(EntityTestFrames.frame(runtime, 0, 0, 0, () -> 0));

        assertEquals(
                List.of(EntityBackgroundCollisionResult.RIGHT, EntityBackgroundCollisionResult.DOWN), probeDirections);
        assertTrue(runtime.inspection().snapshot().slots().stream()
                .anyMatch(entity -> entity.loaded() && entity.type() == 0x05));
    }

    @Test
    void sideViewPotSmashUsesTheMovedEntityCoordinates() {
        RoomEntityRuntime runtime = sideViewPotRuntime();
        assertTrue(runtime.commands().beginLift(0, ThrownEntityMotion.ROM_DIRECTION_RIGHT));
        int frame = 0;
        while (runtime.inspection().liftedEntityState().carryState() != 0x01 && frame < 64) {
            runtime.tick(EntityTestFrames.frame(
                    runtime,
                    frame++,
                    0x50,
                    0x60,
                    () -> 0,
                    linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                    null,
                    0,
                    3,
                    0));
        }
        assertTrue(runtime.commands().throwLiftedEntity(ThrownEntityMotion.ROM_DIRECTION_RIGHT));
        RoomEntity beforeMotion = runtime.inspection().snapshot().slots().get(0);
        runtime.configuration()
                .setBackgroundInteraction((entity, direction, nextX, nextY) ->
                        EntityBackgroundCollisionResult.blocked(direction, 0x20, 0x01, 0x53, 0x52));
        runtime.tick(EntityTestFrames.frame(runtime, frame, 0, 0, () -> 0));

        RoomEntity smash = runtime.inspection().snapshot().slots().stream()
                .filter(entity -> entity.loaded() && entity.type() == 0x05)
                .findFirst()
                .orElseThrow();
        // SpawnNewEntity repopulates hMultiPurpose0/1/3 from the moved source
        // entity immediately before SmashRock reads them.
        assertEquals((beforeMotion.x() + 3) & 0xFF, smash.x());
        assertEquals((beforeMotion.y() - 1) & 0xFF, smash.y());
    }

    @Test
    void sideViewPotDoesNotEnterGenericThrownDamagePass() {
        RoomEntityRuntime runtime = sideViewPotWithTargetRuntime();
        int initialHealth = runtime.enemies().enemyHealth(1);
        assertTrue(runtime.commands().beginLift(0, ThrownEntityMotion.ROM_DIRECTION_RIGHT));
        int frame = 0;
        while (runtime.inspection().liftedEntityState().carryState() != 0x01 && frame < 64) {
            runtime.tick(EntityTestFrames.frame(
                    runtime,
                    frame++,
                    0x50,
                    0x60,
                    () -> 0,
                    linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                    null,
                    0,
                    3,
                    0));
        }
        assertTrue(runtime.commands().throwLiftedEntity(ThrownEntityMotion.ROM_DIRECTION_RIGHT));

        runtime.tick(EntityTestFrames.frame(runtime, frame, 0, 0, () -> 0));

        assertEquals(initialHealth, runtime.enemies().enemyHealth(1));
        assertEquals(
                EntityStatus.ACTIVE,
                runtime.inspection().snapshot().slots().get(0).status());
    }

    @Test
    void sideViewPotMotionContinuesWhenLinkIsNonInteractive() {
        RoomEntityRuntime runtime = sideViewPotRuntime();
        assertTrue(runtime.commands().beginLift(0, ThrownEntityMotion.ROM_DIRECTION_RIGHT));
        int frame = 0;
        while (runtime.inspection().liftedEntityState().carryState() != 0x01 && frame < 64) {
            runtime.tick(EntityTestFrames.frame(
                    runtime,
                    frame++,
                    0x50,
                    0x60,
                    () -> 0,
                    linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                    null,
                    0,
                    3,
                    0));
        }
        assertTrue(runtime.commands().throwLiftedEntity(ThrownEntityMotion.ROM_DIRECTION_RIGHT));
        RoomEntity before = runtime.inspection().snapshot().slots().get(0);

        runtime.tick(EntityTestFrames.projectileFrame(
                runtime,
                frame,
                0,
                0,
                () -> 0,
                linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                EnemyProjectileCollision.LinkState.nonInteractive()));

        assertEquals(
                (before.x() + 3) & 0xFF,
                runtime.inspection().snapshot().slots().get(0).x());
        assertEquals(
                (before.y() - 1) & 0xFF,
                runtime.inspection().snapshot().slots().get(0).y());
        assertEquals(
                EntityStatus.ACTIVE,
                runtime.inspection().snapshot().slots().get(0).status());
    }

    @Test
    void sideViewPotMotionUsesTheExactReturnIfNonInteractiveGate() {
        RoomEntityRuntime dialog = thrownSideViewPotRuntime();
        dialog.configuration().setDialogActive(true);
        RoomEntity dialogBefore = dialog.inspection().snapshot().slots().get(0);
        dialog.tick(EntityTestFrames.frame(dialog, 0, 0, 0, () -> 0));
        assertEquals(
                dialogBefore.x(), dialog.inspection().snapshot().slots().get(0).x());

        RoomEntityRuntime inventory = thrownSideViewPotRuntime();
        inventory.configuration().setTalkState(true, 0, 0x80);
        RoomEntity inventoryBefore = inventory.inspection().snapshot().slots().get(0);
        inventory.tick(EntityTestFrames.frame(inventory, 0, 0, 0, () -> 0));
        assertEquals(
                inventoryBefore.x(),
                inventory.inspection().snapshot().slots().get(0).x());

        RoomEntityRuntime gotItem = thrownSideViewPotRuntime();
        EntityRuntimeFixture.debug(gotItem).setWitchGotItemPresentationActiveForTest(true);
        RoomEntity gotItemBefore = gotItem.inspection().snapshot().slots().get(0);
        gotItem.tick(EntityTestFrames.frame(gotItem, 0, 0, 0, () -> 0));
        assertEquals(
                gotItemBefore.x(),
                gotItem.inspection().snapshot().slots().get(0).x());

        RoomEntityRuntime roomTransition = thrownSideViewPotRuntime();
        EntityRuntimeFixture.debug(roomTransition).setRoomTransitionStateForTest(true);
        RoomEntity roomTransitionBefore =
                roomTransition.inspection().snapshot().slots().get(0);
        roomTransition.tick(EntityTestFrames.frame(roomTransition, 0, 0, 0, () -> 0));
        assertEquals(
                roomTransitionBefore.x(),
                roomTransition.inspection().snapshot().slots().get(0).x());

        RoomEntityRuntime worldMap = thrownSideViewPotRuntime();
        EntityRuntimeFixture.debug(worldMap).setGameplayWorldForTest(false);
        RoomEntity worldMapBefore = worldMap.inspection().snapshot().slots().get(0);
        worldMap.tick(EntityTestFrames.frame(worldMap, 0, 0, 0, () -> 0));
        assertEquals(
                worldMapBefore.x(),
                worldMap.inspection().snapshot().slots().get(0).x());

        RoomEntityRuntime ocarina = thrownSideViewPotRuntime();
        EntityRuntimeFixture.debug(ocarina).setOcarinaPlaybackForTest(0x01, 0, 0);
        RoomEntity ocarinaBefore = ocarina.inspection().snapshot().slots().get(0);
        ocarina.tick(EntityTestFrames.frame(ocarina, 0, 0, 0, () -> 0));
        assertEquals(
                (ocarinaBefore.x() + 3) & 0xFF,
                ocarina.inspection().snapshot().slots().get(0).x());

        RoomEntityRuntime transition = thrownSideViewPotRuntime();
        EntityRuntimeFixture.debug(transition).setTransitionSequenceCounterForTest(0x03);
        RoomEntity transitionBefore = transition.inspection().snapshot().slots().get(0);
        transition.tick(EntityTestFrames.frame(transition, 0, 0, 0, () -> 0));
        assertEquals(
                transitionBefore.x(),
                transition.inspection().snapshot().slots().get(0).x());

        RoomEntityRuntime credits = thrownSideViewPotRuntime();
        EntityRuntimeFixture.debug(credits).setTransitionSequenceCounterForTest(0x03);
        RoomEntity creditsBefore = credits.inspection().snapshot().slots().get(0);
        credits.tick(EntityTestFrames.frame(credits, 0, 0, 0, () -> 0, true));
        assertEquals(
                (creditsBefore.x() + 3) & 0xFF,
                credits.inspection().snapshot().slots().get(0).x());
    }

    private static RoomEntityRuntime thrownSideViewPotRuntime() {
        RoomEntityRuntime runtime = sideViewPotRuntime();
        assertTrue(runtime.commands().beginLift(0, ThrownEntityMotion.ROM_DIRECTION_RIGHT));
        int frame = 0;
        while (runtime.inspection().liftedEntityState().carryState() != 0x01 && frame < 64) {
            runtime.tick(EntityTestFrames.frame(
                    runtime,
                    frame++,
                    0x50,
                    0x60,
                    () -> 0,
                    linksawakening.world.entity.RoomEntityBackgroundCollision.OPEN,
                    null,
                    0,
                    3,
                    0));
        }
        assertTrue(runtime.commands().throwLiftedEntity(ThrownEntityMotion.ROM_DIRECTION_RIGHT));
        return runtime;
    }

    private static RoomEntityRuntime sideViewPotRuntime() {
        EntitySpriteDefinition definition = definition(0xD6);
        List<RoomEntity> slots = new ArrayList<>();
        slots.add(new RoomEntityBuilder()
                .sourceLoadOrder(0)
                .type(0xD6)
                .at(0x50, 0x60)
                .spriteDefinition(definition)
                .build());
        for (int slot = 1; slot < EntityRoomLoader.MAX_ENTITIES; slot++) {
            slots.add(RoomEntity.disabled(slot));
        }
        return new RoomEntityRuntimeBuilder(new RoomEntitySnapshot(slots).withSideScrolling(true)).build();
    }

    private static RoomEntityRuntime sideViewPotWithTargetRuntime() {
        EntitySpriteDefinition potDefinition = definition(0xD6);
        EntitySpriteDefinition targetDefinition = definition(0x18);
        List<RoomEntity> slots = new ArrayList<>();
        slots.add(new RoomEntityBuilder()
                .sourceLoadOrder(0)
                .type(0xD6)
                .at(0x50, 0x60)
                .spriteDefinition(potDefinition)
                .build());
        slots.add(new RoomEntityBuilder()
                .slot(1)
                .sourceLoadOrder(1)
                .type(0x18)
                .at(0x50, 0x52)
                .spriteDefinition(targetDefinition)
                .build());
        for (int slot = 2; slot < EntityRoomLoader.MAX_ENTITIES; slot++) {
            slots.add(RoomEntity.disabled(slot));
        }
        return new RoomEntityRuntimeBuilder(new RoomEntitySnapshot(slots).withSideScrolling(true)).build();
    }

    private static RoomEntityRuntime runtimeWithEntity(EntityStatus status) {
        return runtimeWithEntity(status, 0x05);
    }

    private static RoomEntityRuntime runtimeWithEntity(EntityStatus status, int type) {
        EntitySpriteDefinition definition = definition(type);
        List<RoomEntity> slots = new ArrayList<>();
        slots.add(new RoomEntityBuilder()
                .sourceLoadOrder(0)
                .type(type)
                .at(0x20, 0x30)
                .status(status)
                .spriteDefinition(definition)
                .build());
        for (int slot = 1; slot < EntityRoomLoader.MAX_ENTITIES; slot++) {
            slots.add(RoomEntity.disabled(slot));
        }
        return new RoomEntityRuntimeBuilder(new RoomEntitySnapshot(slots)).build();
    }

    private static EntitySpriteDefinition definition(int type) {
        return new EntitySpriteDefinition(
                type,
                0x03,
                0x5B65,
                EntitySpriteDefinition.Shape.PAIR,
                0,
                List.of(new EntitySpriteDefinition.Variant(
                        new EntitySpriteDefinition.OamAttribute(0x14, 0x02),
                        new EntitySpriteDefinition.OamAttribute(0x14, 0x22))));
    }

    private static byte[] loadRom() {
        try (var stream = linksawakening.testing.TestRom.open()) {
            if (stream == null) {
                throw new IllegalStateException("ROM resource missing");
            }
            return stream.readAllBytes();
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to load ROM", exception);
        }
    }
}
