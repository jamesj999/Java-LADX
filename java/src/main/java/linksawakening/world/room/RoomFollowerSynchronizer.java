package linksawakening.world.room;

import java.util.Objects;
import java.util.function.Consumer;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomTables;
import linksawakening.world.entity.FollowingNpcEntitySpawner;
import linksawakening.world.entity.FollowingNpcRoomContext;
import linksawakening.world.entity.RomEnemyCombatTables;
import linksawakening.world.entity.RomRandomByteSource;
import linksawakening.world.entity.RoomEntityRuntime;
import linksawakening.world.entity.RoomEntityRuntimeBuilder;
import linksawakening.world.transition.Warp;

final class RoomFollowerSynchronizer {
    private final Dependencies dependencies;

    RoomFollowerSynchronizer(Dependencies dependencies) {
        this.dependencies = Objects.requireNonNull(dependencies, "dependencies");
    }

    RoomRuntime synchronizeFollowingNpcEntitiesIfNeeded(RoomRuntime loaded) {
        if (!dependencies.followers().followingNpcRoomNeedsSync()) {
            return loaded;
        }
        FollowingNpcRoomContext room = new FollowingNpcRoomContext(
                loaded.room().mapCategory() != Warp.CATEGORY_OVERWORLD,
                loaded.room().mapCategory() == Warp.CATEGORY_SIDESCROLL,
                loaded.room().mapId(),
                loaded.room().roomId());
        FollowingNpcEntitySpawner.Result result = dependencies
                .followingNpcEntitySpawner()
                .synchronize(new linksawakening.world.entity.FollowingNpcSpawn(
                        loaded.room().entityView().ownedCopy(),
                        room,
                        dependencies.followers().followingNpcState(),
                        dependencies.followers().followingLinkX(),
                        dependencies.followers().followingLinkY(),
                        dependencies.followers().followingLinkZ(),
                        dependencies.followers().followingEntityYOffset(),
                        dependencies.followers().followingLinkDirection(),
                        dependencies.followers().followingLinkPositionHistory()));
        dependencies.followers().followingNpcState(result.state());
        dependencies.followers().followingNpcRoomNeedsSync(false);
        var snapshot = result.snapshot();
        var flags = result.state();
        if (flags.marinFollowing()
                && !flags.bowWowFollowing()
                && flags.ghostFollowingState() == 0
                && !flags.roosterFollowing()
                && result.changed()
                && snapshot.spriteSelection() != null
                && snapshot.spriteSelection().hasStandardSheets()) {
            // LoadEntitySpritesheet ($00:2EC9): Marin overrides only the first sheet row.
            var selection = snapshot.spriteSelection().withFirstSheet(0x8F);
            dependencies.gpu().loadEntitySpriteSheets(dependencies.romData(), new int[] {0x8F, 0xFF, 0xFF, 0xFF});
            snapshot = snapshot.withSpriteSelection(selection)
                    .withSpriteTiles(dependencies.gpu().snapshotEntityTiles());
        }
        loaded.room().replaceEntities(snapshot);
        RoomEntityRuntime replacementRuntime = new RoomEntityRuntimeBuilder(snapshot)
                .eggSong(loaded.contents().puzzles().eggSong())
                .tileGlintPuzzle(loaded.contents().puzzles().tileGlints())
                .indoorRoom(loaded.room().mapCategory() != Warp.CATEGORY_OVERWORLD)
                .randomByteSupplier(dependencies.entityRandomByteSource())
                .seashellMansionRewards(dependencies.dropState().seashellMansionRewards())
                .ocarinaLessons(dependencies.dropState().ocarinaLessons())
                .shopPurchases(dependencies.dropState().shopPurchases())
                .minigame(dependencies.dropState().minigameFor(loaded.room()))
                .spriteHandlers(dependencies.entitySpriteHandlerCatalog())
                .enemyCombatTables(dependencies.enemyCombatTables())
                .chestContentsTable(dependencies.chestContentsTable())
                .romTables(dependencies.romTables())
                .rom(dependencies.romData())
                .build();
        loaded = new RoomRuntime(loaded.contents(), replacementRuntime, dependencies.roomRuntimeServices());
        dependencies.installRoom().accept(loaded);
        configureFollowerWorld(loaded);
        configureFollowerCollision(loaded);
        configureFollowerInputs(loaded);
        configureFollowerProgress(loaded);
        configureHouseNpcStoryState(loaded);
        if (loaded.room().mapCategory() != Warp.CATEGORY_OVERWORLD
                && loaded.room().mapId() == 0x10
                && loaded.room().roomId() == 0xA3) {
            loaded.entities()
                    .configuration()
                    .setChestPlayerLevels(
                            dependencies.followers().playerShieldLevel(),
                            dependencies.followers().playerSwordLevel(),
                            dependencies.followers().playerBraceletLevel());
            loaded.room().replaceEntities(loaded.entities().inspection().view());
        }
        dependencies
                .dropState()
                .configureEnemyDropRuntime(loaded, dependencies.dropResolver(), dependencies.entityInputs());
        return loaded;
    }

    record Dependencies(
            linksawakening.gpu.GPU gpu,
            ChestContentsTable chestContentsTable,
            RomEnemyCombatTables enemyCombatTables,
            RoomEntityInputs entityInputs,
            RomRandomByteSource entityRandomByteSource,
            EntitySpriteHandlerCatalog entitySpriteHandlerCatalog,
            RoomFollowerState followers,
            FollowingNpcEntitySpawner followingNpcEntitySpawner,
            OwlEventDialogResolver owlEventDialogResolver,
            Rom romData,
            RomTables romTables,
            RoomEntitySessionState dropState,
            RoomSessionViews roomSessionViews,
            RoomWorldState roomState,
            linksawakening.world.entity.EnemyDropResolver dropResolver,
            Consumer<RoomRuntime> installRoom,
            RoomRuntime.Services roomRuntimeServices) {
        Dependencies {
            Objects.requireNonNull(chestContentsTable, "chestContentsTable");
            Objects.requireNonNull(enemyCombatTables, "enemyCombatTables");
            Objects.requireNonNull(entityInputs, "entityInputs");
            Objects.requireNonNull(entityRandomByteSource, "entityRandomByteSource");
            Objects.requireNonNull(entitySpriteHandlerCatalog, "entitySpriteHandlerCatalog");
            Objects.requireNonNull(followers, "followers");
            Objects.requireNonNull(followingNpcEntitySpawner, "followingNpcEntitySpawner");
            Objects.requireNonNull(owlEventDialogResolver, "owlEventDialogResolver");
            Objects.requireNonNull(romData, "romData");
            Objects.requireNonNull(romTables, "romTables");
            Objects.requireNonNull(dropState, "dropState");
            Objects.requireNonNull(roomSessionViews, "roomSessionViews");
            Objects.requireNonNull(roomState, "roomState");
        }
    }

    private void configureFollowerWorld(RoomRuntime loaded) {
        var configuration = loaded.entities().configuration();
        configuration.setColorShellWorld(loaded.colorShellWorld());
        configuration.setFollowingNpcState(dependencies.followers().followingNpcState());
        configuration.setEntityMapId(loaded.room().mapId());
        configuration.setEntityRoomId(loaded.room().roomId());
        configuration.setDungeonMinibossReady(loaded.room().mapId() >= 0
                && loaded.room().mapId() < dependencies.roomState().dungeonProgressFlags().length
                && (dependencies.roomState()
                                        .dungeonProgressFlags()[loaded.room().mapId()]
                                & 0x01)
                        != 0);
        configuration.setOwlDialogResolver(dependencies.owlEventDialogResolver()::globalDialogId);
    }

    private void configureFollowerCollision(RoomRuntime loaded) {
        var configuration = loaded.entities().configuration();

        configuration.setOwlDefaultMusicResolver(dependencies.owlEventDialogResolver()::defaultMusicTrack);
        configuration.setGroundInteraction(loaded.groundInteraction());
        configuration.setBackgroundInteraction(loaded.backgroundInteraction());
        configuration.setObjectQuery(loaded.objectQuery());
        configuration.setObjectIntersectionQuery(loaded.objectIntersectionQuery());
        configuration.setGroundInteractionSideScrolling(loaded.room().mapCategory() == Warp.CATEGORY_SIDESCROLL);
    }

    private void configureFollowerInputs(RoomRuntime loaded) {
        var configuration = loaded.entities().configuration();

        configuration.setActionButtonsHeld(
                dependencies.entityInputs().actionButtonAHeld(),
                dependencies.entityInputs().actionButtonBHeld());
        configuration.setTalkState(
                dependencies.entityInputs().entityInventoryAppearing(),
                dependencies.entityInputs().entityDialogCooldown(),
                dependencies.entityInputs().entityWindowY());
        configuration.setJoypadHeld(dependencies.entityInputs().joypadHeld());
        configuration.setPressedButtonsMask(dependencies.entityInputs().entityPressedButtonsMask());
        configuration.setPowerBraceletButtonHeld(dependencies.entityInputs().powerBraceletButtonHeld());
        configuration.setBombButtonHeld(dependencies.entityInputs().bombButtonHeld());
    }

    private void configureFollowerProgress(RoomRuntime loaded) {
        var configuration = loaded.entities().configuration();

        configuration.setLiftedLinkC13B(dependencies.followers().followingEntityYOffset());
        configuration.setSavedRoomStatus(dependencies.roomState().savedRoomStatusView());
        configuration.setEntityRoomStatus(dependencies.roomSessionViews().activeRoomStatusFlags(loaded.room()));
        configuration.setDungeonMinibossReady(loaded.room().mapId() >= 0
                && loaded.room().mapId() < dependencies.roomState().dungeonProgressFlags().length
                && (dependencies.roomState()
                                        .dungeonProgressFlags()[loaded.room().mapId()]
                                & 0x01)
                        != 0);
        configuration.setTailKeyOwned(dependencies.followers().hasTailKey());
        configuration.setSecretSeashellPegasusCollisionState(
                dependencies.entityInputs().secretSeashellScreenShakeActive(),
                        dependencies.entityInputs().secretSeashellPegasusCollisionActive(),
                dependencies.entityInputs().secretSeashellPegasusCollisionX(),
                        dependencies.entityInputs().secretSeashellPegasusCollisionY());
    }

    void configureHouseNpcStoryState(RoomRuntime loaded) {
        // $19:502D tests the entire D7 progress byte after checking the follower flag.
        loaded.entities()
                .configuration()
                .setHasEaglesTowerProgress(dependencies.roomState().dungeonProgressFlags()[6] != 0);
        loaded.entities()
                .configuration()
                .setHasInstrument5((dependencies.roomState().dungeonProgressFlags()[4] & 2) != 0);
        loaded.entities()
                .configuration()
                .setHouseNpcStoryState(
                        dependencies.followers().tarinFlag(),
                        dependencies.followers().houseNpcTradeItem(),
                        Byte.toUnsignedInt(dependencies.roomState().dungeonProgressFlags()[2]),
                        Byte.toUnsignedInt(dependencies.roomState().overworldRoomStatus()[0xFD]));
    }
}
