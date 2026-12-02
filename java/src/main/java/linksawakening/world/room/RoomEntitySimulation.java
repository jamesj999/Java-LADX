package linksawakening.world.room;

import java.util.List;
import java.util.Objects;
import linksawakening.vfx.TransientVfxSystem;
import linksawakening.world.entity.EnemyProjectileCollision;
import linksawakening.world.entity.EntityFrameContext;
import linksawakening.world.entity.EntityFrameContextBuilder;
import linksawakening.world.entity.RomRandomByteSource;
import linksawakening.world.entity.event.BombExplosionEvent;
import linksawakening.world.entity.event.ChestRewardEvent;
import linksawakening.world.entity.event.DungeonWarpRequest;
import linksawakening.world.entity.event.EntityProjectileEvent;
import linksawakening.world.entity.event.RoomStatusPersistenceRequest;
import linksawakening.world.entity.event.TransientVfxRequest;
import linksawakening.world.object.SwitchBlockAnimation;
import linksawakening.world.transition.Warp;

/** LoadRoomEntities runtime: configure inputs, tick descending slots, then apply room effects in source order. */
final class RoomEntitySimulation {
    private final Dependencies dependencies;
    private final SetupDependencies setup;
    private final EffectsDependencies effects;
    private final EntityFrameContextBuilder frameInputs = EntityFrameContext.builder();
    private final EntityFrameContextBuilder incomingScrollFrame = EntityFrameContext.builder()
            .projectileLinkState(EnemyProjectileCollision.LinkState.nonInteractive())
            .handlerLinkCollisionEnabled(false)
            .incomingScrollOnly(true);

    RoomEntitySimulation(Dependencies dependencies, SetupDependencies setup, EffectsDependencies effects) {
        this.setup = Objects.requireNonNull(setup, "setup");
        this.effects = Objects.requireNonNull(effects, "effects");
        this.dependencies = Objects.requireNonNull(dependencies, "dependencies");
    }

    List<EntityProjectileEvent> tickEntities(RoomRuntime loaded, EntityTickValues inputs) {
        int frameCounter = inputs.frameCounter();
        if (inputs.incomingScrollOnly()) {
            loaded.entities()
                    .tick(incomingScrollFrame
                            .frameCounter(frameCounter)
                            .randomByteSupplier(dependencies.entityRandomByteSource())
                            .build());
            loaded.room().replaceEntities(loaded.entities().inspection().view());
            return List.of();
        }
        int linkEntityX = inputs.position().x();
        int linkEntityY = inputs.position().y();
        int linkEntityZ = inputs.position().z();
        boolean linkAirborne = inputs.motion().airborne();
        int linkMotionState = inputs.motion().rawState();
        int linkDirection = inputs.position().rawDirection();
        int collisionType = inputs.position().collisionType();
        boolean usingShield = inputs.motion().shield();
        int shieldLevel = inputs.shieldLevel();
        int invincibilityCounter = inputs.motion().invincibility();
        boolean swordCollisionActive = inputs.sword().active();
        int swordX = inputs.sword().x();
        int swordWidth = inputs.sword().width();
        int swordY = inputs.sword().y();
        int swordHeight = inputs.sword().height();
        int linkSpeedX = inputs.motion().speedX();
        int linkSpeedY = inputs.motion().speedY();

        if (RoomPuzzleController.isKanaletGateSwitchRoom(loaded.room())
                && !linkAirborne
                && !setup.entityInputs().entityDialogActive()
                && !setup.entityInputs().entityInventoryAppearing()) {
            effects.roomPuzzleController().tickSwitchButton(loaded.contents(), linkEntityX, linkEntityY);
        }
        if (dependencies.followers().followingNpcState().marinFollowing()) {
            dependencies.followers().followingLinkZ(linkEntityZ);
            dependencies
                    .followers()
                    .followingLinkDirection(RoomInteractionGeometry.romDirectionForProjectileCollision(linkDirection));
        }
        setup.roomStoryState().prepareMarinLocation(loaded);
        boolean muralRoom = loaded.room().mapId() == 0x16 && loaded.room().roomId() == 0x6F;
        var light = setup.indoorTorchPaletteEffect();
        int bgPalette = muralRoom ? light.backgroundPalette(frameCounter) : 0;
        configureRuntimeForFrame(loaded);
        if (muralRoom) loaded.entities().inspection().mural().setLight(light.effectAddress(), bgPalette);
        var towerPuzzle = isEaglesTower(loaded)
                ? loaded.entities().inspection().wreckingBallPuzzle()
                : null;
        if (towerPuzzle != null) towerPuzzle.setFinalPillar(effects.roomState().eaglesTower().pillars() == 3);
        // rLY is not a meaningful value in the host renderer. Keep the
        // non-emulator policy explicit while preserving the ROM seed update.
        dependencies.entityRandomByteSource().beginFrame(frameCounter & 0xFF, 0);
        spawnPendingShovelDrop(loaded);
        List<EntityProjectileEvent> events = loaded.entities()
                .tick(frameInputs
                        .frameCounter(frameCounter)
                        .linkEntityX(linkEntityX)
                        .linkEntityY(linkEntityY)
                        .collisionType(collisionType & 0xFF)
                        .randomByteSupplier(dependencies.entityRandomByteSource())
                        .backgroundCollision(loaded.backgroundCollision())
                        .objectCollision(loaded.objectCollision())
                        .linkPositionHistory(dependencies.followers().followingLinkPositionHistory())
                        .linkZ(dependencies.followers().followingLinkZ())
                        .linkAirborne(linkAirborne)
                        .linkDirection(dependencies.followers().followingLinkDirection())
                        .entityYOffset(dependencies.followers().followingEntityYOffset())
                        .projectileLinkState(new EnemyProjectileCollision.LinkState(
                                linkEntityX,
                                linkEntityY,
                                linkEntityZ,
                                linkMotionState,
                                RoomInteractionGeometry.romDirectionForProjectileCollision(linkDirection),
                                usingShield,
                                shieldLevel,
                                invincibilityCounter,
                                inputs.motion().ignoringContactCollisions(),
                                inputs.motion().physicsModifier(),
                                inputs.motion().animationState()))
                        .swordCollisionActive(swordCollisionActive)
                        .swordX(swordX)
                        .swordWidth(swordWidth)
                        .swordY(swordY)
                        .swordHeight(swordHeight)
                        .linkSpeedX(linkSpeedX)
                        .linkSpeedY(linkSpeedY)
                        .build());
        applyFrameEffects(loaded, linkEntityX, linkEntityY);
        if (towerPuzzle != null) {
            switch (towerPuzzle.consumePillarEvent()) {
                case BROKEN -> effects.roomState().countTowerPillar();
                case START_COLLAPSE -> setup.roomStoryState().startTowerCollapse();
                case FINISH_COLLAPSE -> effects.roomState().finishTowerCollapse();
                case NONE -> {}
            }
        }
        setup.roomStoryState().applyMarinHandoff(loaded);
        if (muralRoom && loaded.entities().inspection().mural().consumeStart())
            setup.roomStoryState().startMural();
        return events;
    }

    private static boolean isEaglesTower(RoomRuntime loaded) {
        return loaded.room().mapCategory() == Warp.CATEGORY_INDOOR
                && loaded.room().mapId() == 6;
    }

    record Dependencies(
            RoomEntitySessionState entityFrame,
            RomRandomByteSource entityRandomByteSource,
            RoomFollowerState followers,
            RoomItemUseState items,
            RoomLocationState location) {
        Dependencies {
            Objects.requireNonNull(entityFrame, "entityFrame");
            Objects.requireNonNull(entityRandomByteSource, "entityRandomByteSource");
            Objects.requireNonNull(followers, "followers");
            Objects.requireNonNull(items, "items");
            Objects.requireNonNull(location, "location");
        }
    }

    private void spawnPendingShovelDrop(RoomRuntime loaded) {
        if (dependencies.items().pendingShovelDrop() != null) {
            PendingShovelDrop drop = dependencies.items().pendingShovelDrop();
            dependencies.items().pendingShovelDrop(null);
            loaded.entities()
                    .spawns()
                    .spawnShovelDrop(
                            drop.objectLeft(),
                            drop.objectTop(),
                            drop.linkEntityX(),
                            drop.linkEntityY(),
                            drop.allowDrop());
        }
    }

    void configureRuntimeForFrame(RoomRuntime loaded) {
        loaded.entities()
                .configuration()
                .setStatueEyeTriggerActive(
                        (loaded.contents().puzzles().activeRoomEvent() & RoomSessionRules.EVENT_TRIGGER_MASK)
                                == RoomSessionRules.EVENT_TRIGGER_SHOOT_STATUE_EYE);
        loaded.entities()
                .configuration()
                .setRoomEventResolved(loaded.contents().puzzles().roomEventEffectExecuted());
        loaded.entities()
                .configuration()
                .setFloorSwitchPressed(effects.roomPuzzleController().floorSwitchPressed());
        configurePresentation(loaded);
        configureInteraction(loaded);
        configureItems(loaded);
    }

    private void configurePresentation(RoomRuntime loaded) {
        if (!setup.entityFrame().boomerangSoundClockProvided()) {
            setup.entityBridge().advanceBoomerangSoundClock(true);
        }
        loaded.entities()
                .configuration()
                .setBoomerangSoundCounterForFrame(setup.entityFrame().boomerangSoundCounter());
        setup.entityFrame().boomerangSoundClockProvided(false);
        setup.indoorTorchPaletteEffect()
                .tick(
                        setup.entityInputs().entityDialogActive(),
                        false,
                        setup.entityFrame().currentLinkMotionState(),
                        loaded.room().mapId());
        loaded.entities()
                .configuration()
                .setTorchPaletteTransitionState(
                        setup.indoorTorchPaletteEffect().targetAddress(),
                        setup.indoorTorchPaletteEffect().transitionActive());
        setup.roomObjectMutations().copyIndoorTorchPalettesToActiveRoom(loaded.contents());
        setup.roomTransitionController().tickOcarinaAnimationHandler();
        loaded.entities()
                .configuration()
                .setSwitchBlockAnimationActive(
                        SwitchBlockAnimation.isAnimating(setup.terrain().switchableObjectAnimationStage()));
        loaded.entities().configuration().setDialogActive(setup.entityInputs().entityDialogActive());
        loaded.entities()
                .configuration()
                .setTalkState(
                        setup.entityInputs().entityInventoryAppearing(),
                        setup.entityInputs().entityDialogCooldown(),
                        setup.entityInputs().entityWindowY());
        loaded.entities()
                .configuration()
                .setDialogAskSelectionIndex(setup.entityInputs().entityDialogAskSelectionIndex());
        loaded.entities().configuration().setActiveMusic(setup.entityInputs().entityMusicActive());
        loaded.entities().configuration().setBowWowState(setup.followers().bowWowState());
        loaded.entities().configuration().setLinkVelocityZ(setup.entityInputs().entityLinkVelocityZ());
    }

    private void configureInteraction(RoomRuntime loaded) {
        loaded.entities()
                .configuration()
                .setOwlInstrumentFlags(
                        Byte.toUnsignedInt(setup.roomState().dungeonProgressFlags()[0]),
                        Byte.toUnsignedInt(setup.roomState().dungeonProgressFlags()[1]));
        loaded.entities()
                .configuration()
                .setActionButtonsHeld(
                        setup.entityInputs().actionButtonAHeld(),
                        setup.entityInputs().actionButtonBHeld());
        int statueMapId = loaded.room().mapId();
        loaded.entities()
                .configuration()
                .setOwlStatueDialogId(
                        loaded.room().mapCategory() != Warp.CATEGORY_OVERWORLD
                                        && (statueMapId < 8 || statueMapId == 0xFF)
                                ? setup.owlStatueDialogResolver()
                                        .globalDialogId(
                                                statueMapId,
                                                loaded.room().roomId(),
                                                setup.roomState()
                                                                .dungeonItemState()
                                                                .currentFlag(DungeonItemState.STONE_BEAK_INDEX)
                                                        != 0)
                                : -1);
        loaded.entities().configuration().setJoypadHeld(setup.entityInputs().joypadHeld());
        loaded.entities()
                .configuration()
                .setPressedButtonsMask(setup.entityInputs().entityPressedButtonsMask());
        loaded.entities()
                .configuration()
                .setPowerBraceletButtonHeld(setup.entityInputs().powerBraceletButtonHeld());
        loaded.entities().configuration().setBombButtonHeld(setup.entityInputs().bombButtonHeld());
        loaded.entities().configuration().setLiftedLinkC13B(setup.followers().followingEntityYOffset());
        loaded.entities()
                .configuration()
                .setBooBuddyTriggerCount(loaded.contents().puzzles().roomTriggerCount());
    }

    private void configureItems(RoomRuntime loaded) {
        setup.roomStoryState().updateWitchEnvironment(loaded);
        loaded.entities().configuration().setShovelActive(setup.items().shovelUseState() != 0);
        loaded.entities()
                .configuration()
                .setOcarinaPlayback(
                        setup.items().ocarinaPlaybackCountdown(),
                        setup.items().ocarinaSongFlags(),
                        setup.items().selectedSongIndex(),
                        setup.items().ocarinaAnimationCounter(),
                        setup.items().ocarinaAnimationPhase());
        loaded.entities()
                .configuration()
                .setGoldenLeavesCount(setup.entityInputs().entityGoldenLeavesCount());
        loaded.entities()
                .configuration()
                .setSecretSeashellPegasusCollisionState(
                        setup.entityInputs().secretSeashellScreenShakeActive(),
                                setup.entityInputs().secretSeashellPegasusCollisionActive(),
                        setup.entityInputs().secretSeashellPegasusCollisionX(),
                                setup.entityInputs().secretSeashellPegasusCollisionY());
    }

    record SetupDependencies(
            RoomEntitySessionState entityFrame,
            RoomFollowerState followers,
            RoomItemUseState items,
            RoomLocationState location,
            RoomPuzzleState puzzles,
            RoomTerrainState terrain,
            RoomEntitySessionState entityBridge,
            RoomEntityInputs entityInputs,
            IndoorTorchPaletteEffect indoorTorchPaletteEffect,
            OwlStatueDialogResolver owlStatueDialogResolver,
            RoomObjectMutations roomObjectMutations,
            RoomWorldState roomState,
            RoomStoryState roomStoryState,
            RoomTransitionController roomTransitionController) {
        SetupDependencies {
            Objects.requireNonNull(entityFrame, "entityFrame");
            Objects.requireNonNull(followers, "followers");
            Objects.requireNonNull(items, "items");
            Objects.requireNonNull(location, "location");
            Objects.requireNonNull(puzzles, "puzzles");
            Objects.requireNonNull(terrain, "terrain");
            Objects.requireNonNull(entityInputs, "entityInputs");
            Objects.requireNonNull(indoorTorchPaletteEffect, "indoorTorchPaletteEffect");
            Objects.requireNonNull(owlStatueDialogResolver, "owlStatueDialogResolver");
            Objects.requireNonNull(roomObjectMutations, "roomObjectMutations");
            Objects.requireNonNull(roomState, "roomState");
            Objects.requireNonNull(roomStoryState, "roomStoryState");
            Objects.requireNonNull(roomTransitionController, "roomTransitionController");
        }
    }

    void applyFrameEffects(RoomRuntime loaded, int linkEntityX, int linkEntityY) {
        synchronizeQuestState(loaded);
        var bombs = harvestRewards(loaded);
        persistEffects(loaded);
        applyObjects(loaded, bombs, linkEntityX, linkEntityY);
    }

    private void synchronizeQuestState(RoomRuntime loaded) {
        var ghostEvents = loaded.entities().outbox().consumeGhostQuestEvents();
        for (int i = 0; i < ghostEvents.size(); i++) {
            var event = ghostEvents.get(i);
            var followers = effects.followers().followingNpcState();
            switch (event) {
                case HOUSE_VISITED -> {
                    followers = followers.withGhostQuest(1, true);
                    effects.roomState().indoorARoomStatus()[0xE3] |= 0x20;
                    effects.location().pendingDungeonWarp(loaded.room().firstWarp());
                }
                case LAID_TO_REST -> {
                    followers = followers.withGhostQuest(0, false);
                    effects.roomState().indoorARoomStatus()[0xE3] |= 0x40;
                }
            }
            effects.followers().followingNpcState(followers);
            loaded.entities().configuration().setFollowingNpcState(followers);
        }
        var dungeonWarpRequests = loaded.entities().outbox().consumePendingDungeonWarpRequests();
        for (int requestIndex = 0; requestIndex < dungeonWarpRequests.size(); requestIndex++) {
            DungeonWarpRequest request = dungeonWarpRequests.get(requestIndex);

            linksawakening.world.entity.event.WarpDestination destination = request.destination();
            effects.location()
                    .pendingDungeonWarp(new Warp(
                            destination.category(),
                            destination.mapId(),
                            destination.roomId(),
                            destination.x(),
                            destination.y(),
                            destination.tileLocation()));
        }
        effects.location()
                .shouldGetLostInMysteriousWoods(loaded.entities().inspection().shouldGetLostInMysteriousWoods());
        int runtimeBowWowState = loaded.entities().inspection().bowWowState();
        if (runtimeBowWowState != effects.followers().bowWowState()) {
            effects.followers().bowWowState(runtimeBowWowState);
            effects.followers()
                    .followingNpcState(
                            effects.followers().followingNpcState().withBowWowFollowing(runtimeBowWowState == 0x01));
            // The rescue/return handler changes the existing entity in place.
            // CreateFollowingNpcEntity runs on room entry, not on this quest
            // flag write: respawning here teleports BowWow onto Link and
            // reconstructs every other entity's runtime state.
        }
        var egg = loaded.contents().puzzles().eggSong().orElse(null);
        if (egg != null && egg.playingEnsemble()) {
            effects.items().ocarinaPlaybackCountdown(0xFF);
        } else if (egg != null && effects.items().ocarinaPlaybackCountdown() == 0xFF) {
            effects.items().finishOcarinaPlayback();
        } else if (effects.items().ocarinaPlaybackCountdown() > 0) {
            effects.items().postDecrementOcarinaPlaybackCountdown();
            if (effects.items().ocarinaPlaybackCountdown() == 0) {
                effects.roomTransitionController().finishOcarinaPlayback(loaded);
            }
        }
    }

    private List<BombExplosionEvent> harvestRewards(RoomRuntime loaded) {
        List<BombExplosionEvent> bombExplosionEvents =
                loaded.entities().outbox().consumeBombExplosionEvents();
        effects.entityBridge().outbox().pendingBombExplosionEvents().clear();
        RoomEntityOutbox.append(effects.entityBridge().outbox().pendingBombExplosionEvents(), bombExplosionEvents);
        List<ChestRewardEvent> chestRewards = loaded.entities().outbox().consumePendingChestRewardEvents();
        for (int rewardIndex = 0; rewardIndex < chestRewards.size(); rewardIndex++) {
            ChestRewardEvent reward = chestRewards.get(rewardIndex);

            if (reward.itemType() >= ChestContentsTable.CHEST_MAP
                    && reward.itemType() <= ChestContentsTable.CHEST_SMALL_KEY) {
                effects.roomState().dungeonItemState().incrementCurrentFlag(reward.itemType());
            }
        }
        RoomEntityOutbox.append(effects.entityBridge().outbox().pendingChestRewardEvents(), chestRewards);
        effects.roomEntityRewards().harvestKeyQuicksandEvents(loaded);
        loaded.interactions().harvestKeyRewardEvents();
        effects.roomEntityRewards().harvestSlimeKeyRewardEvents(loaded);
        effects.roomPuzzleController().harvestThrownRoomEventCollisions(loaded);
        effects.roomEntityRewards().harvestHeartContainerRewards(loaded);
        RoomEntityOutbox.append(
                effects.entityBridge().outbox().pendingMadamMeowMeowFullHealRequests(),
                loaded.entities().outbox().consumePendingMadamMeowMeowFullHealRequests());
        effects.roomEntityRewards().harvestSwordPickupRewards(loaded);
        effects.roomEntityRewards().harvestToadstoolRewards(loaded);
        effects.roomEntityRewards().harvestInstrumentRewards(loaded);
        effects.roomEntityRewards().harvestInstrumentCompletions(loaded);
        effects.roomEntityRewards().harvestRichardProgressEvents(loaded);
        effects.roomEntityRewards().harvestWitchEvents(loaded);
        effects.roomEntityRewards().harvestTradeSequenceEvents(loaded);
        effects.roomEntityRewards().harvestOwlEventCompletions(loaded);
        return bombExplosionEvents;
    }

    private void persistEffects(RoomRuntime loaded) {
        var roomStatusPersistenceRequests = loaded.entities().outbox().consumePendingRoomStatusPersistenceRequests();
        for (int requestIndex = 0; requestIndex < roomStatusPersistenceRequests.size(); requestIndex++) {
            RoomStatusPersistenceRequest request = roomStatusPersistenceRequests.get(requestIndex);

            if (loaded.room().mapCategory() == Warp.CATEGORY_OVERWORLD) {
                effects.roomState().overworldRoomStatus()[loaded.room().roomId()] |= (byte) request.roomStatusMask();
            }
            effects.followers().tarinFlag(request.tarinFlag());
        }
        if (loaded.entities().outbox().consumePendingSwitchBlockAnimationRequest()
                && effects.terrain().switchableObjectAnimationStage() == 0) {
            effects.terrain().switchableObjectAnimationStage(0x01);
        }
        effects.entityFrame().enemyDropCounters(loaded.entities().inspection().enemyDropCounters());
        if (effects.transientVfxEnabled()) {
            var transientVfxRequests = loaded.entities().enemies().transientVfxRequests();
            for (int requestIndex = 0; requestIndex < transientVfxRequests.size(); requestIndex++) {
                TransientVfxRequest request = transientVfxRequests.get(requestIndex);

                effects.transientVfxSystem()
                        .spawn(request.type(), request.worldX(), request.worldY(), request.variant());
            }
        }
        int clearedMask = loaded.entities().outbox().consumePendingClearedEntityMask();
        if (clearedMask != 0) {
            effects.entityFrame().recentRoomEntityClears().addMask(loaded.room().roomId(), clearedMask);
        }
        if (isEaglesTower(loaded)) {
            var tower = effects.roomState().eaglesTower();
            var ball = loaded.entities().inspection().firstLoadedEntityOfType(0xA8);
            if (ball != null) {
                if (tower.room() != loaded.room().roomId() || tower.x() != ball.x() || tower.y() != ball.y())
                    effects.roomState()
                            .restoreEaglesTower(tower.withBall(loaded.room().roomId(), ball.x(), ball.y()));
            } else if (tower.room() == loaded.room().roomId()) {
                effects.roomState().restoreEaglesTower(tower.resetBall());
            }
        }
        int roomStatusMask = loaded.entities().outbox().consumePendingRoomStatusMask();
        if (roomStatusMask != 0) {
            byte[] status = loaded.room().mapCategory() == Warp.CATEGORY_OVERWORLD
                    ? effects.roomState().overworldRoomStatus()
                    : effects.roomSessionViews()
                            .indoorStatusTableForMap(loaded.room().mapId());
            if (loaded.room().mapId() == 0x1F && loaded.room().roomId() == 0xE4 && (roomStatusMask & 0x20) != 0) {
                var followers = effects.followers().followingNpcState().withRoosterFollowing(true);
                effects.followers().followingNpcState(followers);
                loaded.entities().configuration().setFollowingNpcState(followers);
            }
            status[loaded.room().roomId()] |= (byte) roomStatusMask;
            loaded.entities()
                    .configuration()
                    .setEntityRoomStatus(Byte.toUnsignedInt(status[loaded.room().roomId()]));
        }
    }

    private void applyObjects(
            RoomRuntime loaded, List<BombExplosionEvent> bombExplosionEvents, int linkEntityX, int linkEntityY) {
        loaded.entities().outbox().applyPendingBackgroundPalettes(loaded.room().palettes());
        var concert = loaded.entities().outbox().consumeMamuStageCues();
        for (int i = 0; i < concert.size(); i++) {
            effects.roomObjectMutations().applyMamuStageCue(loaded.contents(), concert.get(i));
        }
        var planks = loaded.entities().outbox().consumeBridgePlanks();
        for (int i = 0; i < planks.size(); i++)
            effects.roomObjectMutations()
                    .buildKikiBridgePlank(loaded.contents(), planks.get(i).row());
        var shifts = loaded.entities().outbox().consumeWeatherVaneShifts();
        for (int i = 0; i < shifts.size(); i++) {
            effects.roomObjectMutations().shiftWeatherVane(loaded.contents(), shifts.get(i));
        }
        var objectChanges = loaded.entities().outbox().consumeRoomObjectChanges();
        for (int i = 0; i < objectChanges.size(); i++) {
            var cell = objectChanges.get(i);
            int index = RoomConstants.ROOM_OBJECTS_BASE + cell.location();
            int object = cell.objectId();
            loaded.room().roomObjectsArea()[index] = object;
            if (loaded.room().renderValues() != null) loaded.room().renderValues()[index] = object;
        }
        if (!objectChanges.isEmpty()) effects.roomObjectMutations().refreshActiveRoomTilemap(loaded.contents());
        var filled = loaded.entities().outbox().consumeHolesFilled();
        for (int i = 0; i < filled.size(); i++) {
            effects.roomObjectMutations().fillHole(loaded, filled.get(i));
        }
        effects.roomTileRedraw().advanceFacadeTerrain(loaded);
        effects.roomTileRedraw().advanceSlimeEelTerrain(loaded);
        effects.roomTileRedraw()
                .applyHookshotBridgeUpdates(
                        loaded.contents(), loaded.entities().inspection().hookshotBridgeUpdates());
        effects.roomTileRedraw()
                .applyBackgroundDrawCommands(
                        loaded.contents(), loaded.entities().inspection().backgroundDrawCommands());
        loaded.room().replaceEntities(loaded.entities().inspection().view());
        boolean objectRequests = !bombExplosionEvents.isEmpty();
        effects.roomObjectMutations().applyBombObjectInteractions(loaded, bombExplosionEvents);
        var boomerangs = loaded.entities().enemies().boomerangObjectRequests();
        objectRequests |= !boomerangs.isEmpty();
        effects.roomObjectMutations().applyBoomerangObjectInteractions(loaded.contents(), boomerangs);
        var rods = loaded.entities().enemies().magicRodObjectRequests();
        objectRequests |= !rods.isEmpty();
        effects.roomObjectMutations().applyMagicRodObjectInteractions(loaded.contents(), rods);
        var powders = loaded.entities().enemies().magicPowderObjectRequests();
        objectRequests |= !powders.isEmpty();
        effects.roomObjectMutations().applyMagicPowderObjectInteractions(loaded.contents(), powders);
        // Empty object-request lists return without mutating runtime entities. The first
        // immutable snapshot already contains their final state in that common case.
        if (objectRequests)
            loaded.room().replaceEntities(loaded.entities().inspection().view());
        effects.roomPuzzleController().tickPushedBlockMotion(loaded, linkEntityX, linkEntityY);
        effects.roomPuzzleController().tickRoomEvent(loaded, linkEntityX, linkEntityY);
    }

    record EffectsDependencies(
            RoomEntitySessionState entityFrame,
            RoomFollowerState followers,
            RoomItemUseState items,
            RoomLocationState location,
            RoomTerrainState terrain,
            RoomEntitySessionState entityBridge,
            RoomEntityRewards roomEntityRewards,
            RoomObjectMutations roomObjectMutations,
            RoomPuzzleController roomPuzzleController,
            RoomSessionViews roomSessionViews,
            RoomWorldState roomState,
            RoomObjectMutations roomTileRedraw,
            RoomTransitionController roomTransitionController,
            TransientVfxSystem transientVfxSystem,
            boolean transientVfxEnabled) {
        EffectsDependencies {
            Objects.requireNonNull(entityFrame, "entityFrame");
            Objects.requireNonNull(followers, "followers");
            Objects.requireNonNull(items, "items");
            Objects.requireNonNull(location, "location");
            Objects.requireNonNull(terrain, "terrain");
            Objects.requireNonNull(roomEntityRewards, "roomEntityRewards");
            Objects.requireNonNull(roomObjectMutations, "roomObjectMutations");
            Objects.requireNonNull(roomPuzzleController, "roomPuzzleController");
            Objects.requireNonNull(roomSessionViews, "roomSessionViews");
            Objects.requireNonNull(roomState, "roomState");
            Objects.requireNonNull(roomTileRedraw, "roomTileRedraw");
            Objects.requireNonNull(roomTransitionController, "roomTransitionController");
            Objects.requireNonNull(transientVfxSystem, "transientVfxSystem");
        }
    }
}
