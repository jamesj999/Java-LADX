package linksawakening.world.room;

import static linksawakening.world.room.RoomSessionRules.EVENT_CLEAR_MIDBOSS;
import static linksawakening.world.room.RoomSessionRules.EVENT_EFFECT_MASK;
import static linksawakening.world.room.RoomSessionRules.EVENT_EFFECT_OPEN_LOCKED_DOORS;
import static linksawakening.world.room.RoomSessionRules.ROOM_STATUS_EVENT_1;
import static linksawakening.world.room.RoomSessionRules.ROOM_STATUS_EVENT_2;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.gpu.GPU;
import linksawakening.physics.OverworldCollision;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.rom.RomTables;
import linksawakening.world.entity.ColorDungeonBoss;
import linksawakening.world.entity.EnemyDropResolver;
import linksawakening.world.entity.EntityRomConstants;
import linksawakening.world.entity.EntityRoomLoader;
import linksawakening.world.entity.LibraryBooks;
import linksawakening.world.entity.MinigameRoom;
import linksawakening.world.entity.RomEnemyCombatTables;
import linksawakening.world.entity.RomRandomByteSource;
import linksawakening.world.entity.RoomEntityRuntimeBuilder;
import linksawakening.world.entity.RoomEntitySnapshot;
import linksawakening.world.entity.TileGlintPuzzle;
import linksawakening.world.entity.event.LiftedEntityState;
import linksawakening.world.object.SwitchBlockAnimation;
import linksawakening.world.transition.ScrollController;
import linksawakening.world.transition.Warp;

/** LoadRoom: coordinates ROM room acquisition, initialization and entity replacement. */
final class RoomLoadCoordinator implements RoomRooms {
    private final LoadedRoomHandle rooms;
    private final RoomScrollTileTransfers scrollTileTransfers = new RoomScrollTileTransfers();

    RoomRuntime loadWarpGeneration(Warp warp) {
        RoomRuntime previous = rooms.currentOrNull();
        // GameplayWorldLoadRoomHandler ($01:442B) clears $C000..$D2FF,
        // including the recent-room ring and transient entity-clear masks.
        // Scrolling between adjacent rooms does not take this path.
        int category = warp.category();
        var story = dependencies.roomStoryState();
        if (story.followingNpcState().ghostFollowingState() == 1) {
            story.rememberFollowingNpcPosition(warp.destX(), warp.destY());
        }
        boolean wasIndoor = previous != null && previous.room().mapCategory() != Warp.CATEGORY_OVERWORLD;
        if (category != Warp.CATEGORY_SIDESCROLL) {
            Warp spawn = warp;
            int indoorRoom = wasIndoor ? dependencies.location().indoorMapPosition() : -1;
            if (indoorRoom < 0) indoorRoom = dependencies.location().respawnIndoorRoom();
            if (category == Warp.CATEGORY_INDOOR && (warp.destMap() < 0x0A || warp.destMap() == 0xFF)) {
                var rom = dependencies.romData();
                var address = warp.destMap() == 0xFF
                        ? RomSymbols.Data_014_4E3C
                        : RomSymbols.Data_014_4DF1.plus(warp.destMap() * 5);
                spawn = new Warp(
                        rom.u8(address),
                        rom.u8(address.plus(1)),
                        rom.u8(address.plus(2)),
                        rom.u8(address.plus(3)),
                        rom.u8(address.plus(4)),
                        -1);
                indoorRoom = warp.destMap() == 0xFF ? 0x3A : rom.u8(RomSymbols.Data_014_4E41.plus(warp.destMap()));
            } else if (category == Warp.CATEGORY_INDOOR
                    && dependencies.roomSessionViews().indoorMapLayoutOffset(warp.destMap()) >= 0) {
                // MapFadeOut ($00:190F–1949) saves the layout index, or $40 after a full scan.
                int position = dependencies.roomSessionViews().findIndoorMapPosition(warp.destMap(), warp.destRoom());
                indoorRoom = position >= 0 ? position : 0x40;
            }
            dependencies.location().setRespawnPoint(spawn, indoorRoom);
        }
        dependencies.entityFrame().recentRoomEntityClears().reset();
        dependencies.puzzles().switchButtonPressed(0); // wSwitchButtonPressed ($C1CB)
        // hFreeWarpDataAddress is the source wIsIndoor ($00:18AD–18B0).
        // $00:1904/$00:1952 clear only when destination indoor status differs.
        if (wasIndoor != (warp.category() != Warp.CATEGORY_OVERWORLD)) {
            dependencies.location().mapBoundaryWarp().run();
        }
        dependencies.puzzles().dungeonTitleMessageCountdown(0);
        RoomRuntime loaded;
        if (warp.category() == Warp.CATEGORY_OVERWORLD) {
            selectOverworldGlintSequence();
            if (wasIndoor) {
                dependencies.gpu().loadBaseOverworldTiles(dependencies.romData());
                dependencies.location().currentOverworldTilesetId(RoomSessionRules.W_TILESET_NO_UPDATE);
            }
            loaded = loadOverworldGeneration(warp.destRoom());
            loadRoomSpecificTilesIfNeeded(warp.destRoom());
        } else {
            loaded = loadIndoor(previousPalettes(), warp.destMap(), warp.destRoom(), warp.category());
            // $00:194C-1965: old wIsIndoor is hFreeWarpDataAddress.
            if (!wasIndoor && warp.destMap() < 0x0A) dependencies.puzzles().dungeonTitleMessageCountdown(0x30);
        }
        return loaded;
    }

    private final Dependencies dependencies;

    PreviousPalettes previousPalettes() {
        return rooms.readOr(PreviousPalettes.NONE, PreviousPalettes::from);
    }

    @Override
    public boolean musicSelectionIsScroll() {
        return musicSelectionIsScroll;
    }

    @Override
    public ActiveRoom requireActiveRoom() {
        RoomRuntime loaded = rooms.currentOrNull();
        return Objects.requireNonNull(loaded).room();
    }

    @Override
    public void loadIndoorFromSavedPosition(int map, int room, int position) {
        loadIndoorFromSavedPosition(previousPalettes(), map, room, position);
    }

    @Override
    public void loadIndoor(int map, int room, int category) {
        loadIndoor(previousPalettes(), map, room, category);
    }

    @Override
    public void loadIndoor(int map, int room) {
        loadIndoor(previousPalettes(), map, room);
    }

    @Override
    public void loadOverworld(int room) {
        loadOverworldGeneration(room);
    }

    @Override
    public void loadInitialOverworld(int room) {
        loadInitialOverworldGeneration(room);
    }

    @Override
    public void setScriptedInteractionLocked(boolean locked) {
        rooms.update(locked, (room, value) -> room.entities().configuration().setScriptedInteractionLocked(value));
    }

    @Override
    public boolean scriptedInteractionLocked() {
        return rooms.test(room -> room.entities().inspection().scriptedInteractionLocked());
    }

    @Override
    public int shopItemInHand() {
        return rooms.readOr(-1, r -> r.entities().inspection().shopItemInHand());
    }

    @Override
    public LiftedEntityState liftedEntityState() {
        return rooms.readOrGet(
                linksawakening.world.entity.event.LiftedEntityState::none,
                room -> room.entities().inspection().liftedEntityState());
    }

    @Override
    public RoomRenderSnapshot renderSnapshotOrNull() {
        return rooms.readOr(null, room -> room.renderSnapshot());
    }

    @Override
    public RoomRenderSnapshot.View renderViewOrNull() {
        return rooms.readOr(null, room -> room.renderView());
    }

    @Override
    public String moblinKingTrace() {
        return rooms.readOr("-1", room -> room.entities().inspection().moblinKingTrace());
    }

    @Override
    public String instrumentTrace() {
        return rooms.readOr("", room -> room.entities().inspection().instrumentTrace());
    }

    @Override
    public boolean fishingPondActive() {
        RoomRuntime loaded = rooms.currentOrNull();
        if (loaded == null) return false;
        var room = loaded.room();
        return MinigameRoom.isPond(room.mapCategory(), room.mapId(), room.roomId());
    }

    @Override
    public boolean heartPiecePickupActive() {
        return rooms.test(room -> room.entities().inspection().heartPiecePickupActive());
    }

    @Override
    public int[][] palettesOrNull() {
        return rooms.readOr(null, room -> room.room().palettes());
    }

    @Override
    public int indoorRoomPositionForSave() {
        RoomRuntime loaded = rooms.currentOrNull();
        if (loaded == null || loaded.room().mapCategory() == Warp.CATEGORY_OVERWORLD) {
            return -1;
        }
        return dependencies.location().indoorMapPosition();
    }

    @Override
    public int mapId() {
        RoomRuntime loaded = rooms.currentOrNull();
        return Objects.requireNonNull(loaded).room().mapId();
    }

    @Override
    public int mapCategory() {
        RoomRuntime loaded = rooms.currentOrNull();
        return Objects.requireNonNull(loaded).room().mapCategory();
    }

    @Override
    public int currentRoomId() {
        RoomRuntime loaded = rooms.currentOrNull();
        return Objects.requireNonNull(loaded).room().roomId();
    }

    @Override
    public boolean hasActiveRoom() {
        return rooms.hasRoom();
    }

    @Override
    public ActiveRoom activeRoomOrNull() {
        return rooms.readOr(null, room -> room.room());
    }

    private boolean musicSelectionIsScroll;
    private int tileGlintSequence;

    private void selectOverworldGlintSequence() {
        // GameplayWorldLoad0Handler, $01:4419. Neither a scroll nor the Start menu reloads the world.
        var random = dependencies.entityRandomByteSource();
        tileGlintSequence = (random.getAsInt() | random.frameCounter()) & 3;
        random.clearWorldSeed();
    }

    RoomLoadCoordinator(LoadedRoomHandle rooms, Dependencies dependencies) {
        this.rooms = Objects.requireNonNull(rooms);
        this.dependencies = Objects.requireNonNull(dependencies, "dependencies");
    }

    RoomRuntime loadInitialOverworldGeneration(int roomId) {
        selectOverworldGlintSequence();
        dependencies.location().currentOverworldTilesetId(RoomSessionRules.W_TILESET_NO_UPDATE);
        dependencies.gpu().loadBaseOverworldTiles(dependencies.romData());
        this.loadRoomSpecificTilesIfNeeded(roomId);
        return this.loadOverworldGeneration(roomId);
    }

    RoomRuntime loadOverworldGeneration(int roomId) {
        return loadOverworldGeneration(roomId, false);
    }

    private int outgoingEntitySlots(boolean scrolling) {
        RoomRuntime outgoing = rooms.currentOrNull();
        return scrolling && outgoing != null ? outgoing.entities().inspection().occupiedSlotMask() : 0;
    }

    RoomRuntime loadOverworldGeneration(int roomId, boolean scrolling) {
        // The controller in the approach room clears wMazeSignpostGoal ($18:6298).
        if (roomId == 0xB4) dependencies.puzzles().nextMazeSign(0);
        musicSelectionIsScroll = scrolling;
        var raft = dependencies.entityFrame().raft();
        if (!scrolling) raft.leaveCourse();
        int occupiedSlots = outgoingEntitySlots(scrolling);
        dependencies.location().postIncrementRoomLoadSerial();
        dependencies.location().indoorMapPosition(-1);
        dependencies.resetRoomTransients().run();
        var puzzles = new RoomPuzzleState.PerRoom();
        var overrides = new RoomTerrainState.Overrides();
        dependencies.indoorTorchPaletteEffect().clear();
        dependencies.entityFrame().recentRoomEntityClears().visit(roomId);
        // LoadRoom $00:3162 marks non-side-view rooms visited while retaining other status bits.
        dependencies.roomState().overworldRoomStatus()[roomId] |= (byte) 0x80;
        LoadedRoom room = dependencies
                .roomLoader()
                .loadOverworld(
                        roomId,
                        dependencies.entityFrame().recentRoomEntityClears().mask(roomId),
                        dependencies.roomState().overworldRoomStatus(),
                        occupiedSlots);
        dependencies.gpu().loadAnimatedTilesGroup(dependencies.romData(), room.animatedTilesGroup());
        RoomRuntime loaded = this.setActiveRoom(room, null, puzzles, overrides);
        if (raft.mounted() && room.entities().loadedEntities().stream().noneMatch(e -> e.type() == MinigameRoom.RAFT)) {
            int slot = loaded.entities()
                    .enemySpawns()
                    .spawnPuzzleActor(
                            MinigameRoom.RAFT,
                            dependencies.followers().followingLinkX() & 0xFF,
                            (dependencies.followers().followingLinkY() + 5) & 0xFF,
                            0);
            if (slot < 0) raft.leaveCourse();
            loaded.room().replaceEntities(loaded.entities().inspection().view());
        }
        dependencies.roomStoryState().updateWitchEnvironment(loaded);
        dependencies.overworldCollision().setRoom(loaded.room().roomObjectsArea());
        dependencies.overworldCollision().setGbcOverlay(loaded.room().gbcOverlay());
        dependencies.overworldCollision().setPhysicsTable(RomTables.PHYSICS_TABLE_OVERWORLD);
        this.synchronizeSwitchBlockCollisionState();
        return loaded;
    }

    RoomRuntime loadIndoor(PreviousPalettes previous, int mapId, int roomId) {
        return this.loadIndoor(previous, mapId, roomId, Warp.CATEGORY_INDOOR);
    }

    RoomRuntime loadIndoorFromSavedPosition(
            PreviousPalettes previous, int mapId, int roomId, int savedIndoorMapPosition) {
        RoomRuntime loaded = this.loadIndoor(previous, mapId, roomId, Warp.CATEGORY_INDOOR);
        dependencies.location().indoorMapPosition(savedIndoorMapPosition & 0xFF);
        return loaded;
    }

    RoomRuntime loadIndoor(PreviousPalettes previous, int mapId, int roomId, int mapCategory) {
        return this.loadIndoor(previous, mapId, roomId, mapCategory, 4);
    }

    RoomRuntime loadIndoor(PreviousPalettes previous, int mapId, int roomId, int mapCategory, int transitionDirection) {
        musicSelectionIsScroll = transitionDirection < 4;
        dependencies.entityFrame().raft().leaveCourse();
        if (!musicSelectionIsScroll) dependencies.roomState().resetEggMazeProgress();
        if (!musicSelectionIsScroll) dependencies.entityRandomByteSource().clearWorldSeed();
        LiftedEntityState carried = musicSelectionIsScroll && mapId == 6 && mapCategory == Warp.CATEGORY_INDOOR
                ? liftedEntityState()
                : LiftedEntityState.none();
        var carriedBall = carried.type() == EntityRomConstants.ENTITY_WRECKING_BALL
                ? rooms.currentOrNull().entities().inspection().view().slots().get(carried.slot())
                : null;
        int occupiedSlots = outgoingEntitySlots(musicSelectionIsScroll);
        dependencies.location().postIncrementRoomLoadSerial();
        dependencies
                .location()
                .indoorMapPosition(dependencies.roomSessionViews().findIndoorMapPosition(mapId, roomId));
        dependencies.resetRoomTransients().run();
        var puzzles = new RoomPuzzleState.PerRoom();
        var overrides = new RoomTerrainState.Overrides();
        dependencies.entityFrame().recentRoomEntityClears().visit(roomId);
        dependencies.roomState().dungeonItemState().loadForMap(mapId, true);
        // LoadRoom $00:3162: side-view passages do not mark the map visited.
        if (mapCategory != Warp.CATEGORY_SIDESCROLL)
            dependencies.roomSessionViews().indoorStatusTableForMap(mapId)[roomId] |= (byte) 0x80;
        puzzles.activeRoomEvent(dependencies.dungeonRoomEventTable().eventFor(mapId, roomId));
        dependencies
                .gpu()
                .loadIndoorTiles(dependencies.romData(), mapId, roomId, mapCategory == Warp.CATEGORY_SIDESCROLL);
        LoadedRoom room = dependencies
                .roomLoader()
                .loadIndoor(new IndoorRoomLoadInputs(
                        mapId,
                        roomId,
                        previous.background(),
                        mapCategory,
                        dependencies.entityFrame().recentRoomEntityClears().mask(roomId),
                        dependencies.roomSessionViews().indoorStatusTableForMap(mapId),
                        dependencies.followers().hasBirdKey(),
                        dependencies.followers().houseNpcTradeItem() == 14,
                        new RoomNpcPaletteInputs(
                                dependencies.followers().tarinFlag(),
                                dependencies.followers().playerShieldLevel()),
                        occupiedSlots));
        dependencies.gpu().loadAnimatedTilesGroup(dependencies.romData(), room.animatedTilesGroup());
        // $21:5197 samples hMapRoom before an adjacent scroll changes it.
        int paletteRoom = musicSelectionIsScroll ? currentRoomId() : roomId;
        var palettes = dependencies
                .roomPaletteLoader()
                .indoorTransition(
                        mapId,
                        paletteRoom,
                        transitionDirection,
                        room.palettes(),
                        room.entities().spriteSelection().objectPalettes(),
                        previous.background(),
                        previous.objects());
        RoomRuntime loaded = this.setActiveRoom(room, palettes.objects(), puzzles, overrides);
        if (mapCategory == Warp.CATEGORY_INDOOR && mapId == 0x1D && roomId == 0xFA) {
            loaded.entities().inspection().configureLibrary(new LibraryBooks(dependencies.romData(), () -> dependencies
                    .roomState()
                    .readEggMazeClue(dependencies.entityRandomByteSource())));
        }
        if (mapCategory == Warp.CATEGORY_INDOOR && mapId == 6) {
            var tower = dependencies.roomState().eaglesTower();
            boolean transfer = carriedBall != null;
            if (transfer || tower.room() == roomId) {
                // ApplyRoomTransition displaces the carrier by 145 or 116 pixels.
                int x = transfer
                        ? (carriedBall.x() + (transitionDirection == 0 ? -145 : transitionDirection == 1 ? 145 : 0))
                                & 255
                        : tower.x();
                int y = transfer
                        ? (carriedBall.y() + (transitionDirection == 2 ? 116 : transitionDirection == 3 ? -116 : 0))
                                & 255
                        : tower.y();
                int slot = loaded.entities().spawns().spawnWreckingBall(x, y, transfer ? carriedBall.z() : 0);
                if (slot >= 0 && transfer) {
                    loaded.entities().commands().resumeWreckingBallCarry(slot, carried);
                    dependencies.roomState().restoreEaglesTower(tower.withBall(roomId, x, y));
                }
                loaded.room().replaceEntities(loaded.entities().inspection().view());
            }
        }
        for (int row = 0; row < 8; row++)
            System.arraycopy(palettes.background()[row], 0, loaded.room().palettes()[row], 0, 4);
        this.initializeSwitchBlockTiles(loaded);
        dependencies
                .indoorTorchPaletteEffect()
                .reset(
                        loaded.room().palettes(),
                        dependencies.roomObjectMutations().countUnlitTorches(loaded.contents()));
        dependencies.roomObjectMutations().copyIndoorTorchPalettesToActiveRoom(loaded.contents());
        dependencies.roomStoryState().updateWitchEnvironment(loaded);
        dependencies.overworldCollision().setRoom(loaded.room().roomObjectsArea());
        dependencies.overworldCollision().setGbcOverlay(null);
        // GetObjectPhysicsFlags ($00:2A12) adds wIsIndoor to the table page.
        // Map $FF starts one page later, so its indoor lookups use Indoors2.
        dependencies
                .overworldCollision()
                .setPhysicsTable(mapId == 0xFF ? RomTables.PHYSICS_TABLE_INDOORS2 : RomTables.PHYSICS_TABLE_INDOORS1);
        this.synchronizeSwitchBlockCollisionState();
        return loaded;
    }

    RoomRuntime setActiveRoom(
            LoadedRoom room,
            int[][] objectPalettes,
            RoomPuzzleState.PerRoom puzzles,
            RoomTerrainState.Overrides overrides) {
        dependencies.entityInputs().secretSeashellScreenShakeActive(false);
        dependencies.entityInputs().secretSeashellPegasusCollisionActive(false);
        dependencies.entityInputs().secretSeashellPegasusCollisionX(0);
        dependencies.entityInputs().secretSeashellPegasusCollisionY(0);
        RoomEntitySnapshot entities = prepareEntities(room, objectPalettes);
        dependencies
                .overworldCollision()
                .setTractorDevicePresent(
                        entities.loadedEntities().stream().anyMatch(e -> e.type() == 0x52 || e.type() == 0x53));
        scrollTileTransfers.select(
                dependencies.romData(),
                dependencies.overworldTilesetTable(),
                room,
                entities.spriteSelection(),
                musicSelectionIsScroll,
                room.mapCategory() != Warp.CATEGORY_OVERWORLD && hasSwitchBlocks(room.roomObjectsArea()));
        ActiveRoom active = ActiveRoom.from(room, entities);
        RoomContents contents = new RoomContents(active, puzzles, overrides);
        configureDoorAndEventState(contents);
        if ((puzzles.activeRoomEvent() & RoomSessionRules.EVENT_TRIGGER_MASK)
                == RoomSessionRules.EVENT_TRIGGER_GLOWING_TILES) {
            puzzles.setTileGlints(new TileGlintPuzzle(
                    dependencies.romData(), tileGlintSequence, dependencies.terrain()::linkGroundObjectUnderEntity));
        }
        if (active.mapCategory() == Warp.CATEGORY_OVERWORLD && active.roomId() == 6) {
            puzzles.setEggSong(new linksawakening.world.entity.EggSongEvent(
                    dependencies.romData(),
                    dependencies.roomState().dungeonProgressFlags(),
                    () -> dependencies.roomObjectMutations().openEgg(contents)));
        }
        var runtime = new RoomEntityRuntimeBuilder(entities)
                .eggSong(puzzles.eggSong())
                .tileGlintPuzzle(puzzles.tileGlints())
                .indoorRoom(active.mapCategory() != Warp.CATEGORY_OVERWORLD)
                .randomByteSupplier(dependencies.entityRandomByteSource())
                .seashellMansionRewards(dependencies.entityFrame().seashellMansionRewards())
                .ocarinaLessons(dependencies.entityFrame().ocarinaLessons())
                .shopPurchases(dependencies.entityFrame().shopPurchases())
                .minigame(dependencies.entityFrame().minigameFor(active))
                .spriteHandlers(dependencies.entitySpriteHandlerCatalog())
                .enemyCombatTables(dependencies.enemyCombatTables())
                .chestContentsTable(dependencies.chestContentsTable())
                .romTables(dependencies.romTables())
                .rom(dependencies.romData())
                .build();
        RoomRuntime loaded = new RoomRuntime(contents, runtime, dependencies.roomRuntimeServices());
        if (active.mapCategory() == Warp.CATEGORY_OVERWORLD) {
            dependencies.location().setWorldMapRoom(active.roomId());
        }
        dependencies.installRoom().accept(loaded);
        configureRuntimeWorld(loaded);
        configureRuntimeInputs(loaded);
        configureRuntimeProgress(loaded);
        applyMasterStalfosEntryGate(loaded);
        dependencies.followers().followingNpcRoomNeedsSync(true);
        loaded = dependencies.roomStoryState().synchronizeFollowingNpcEntitiesIfNeeded(loaded);
        // Full world loads reset the frame count after spawning followers ($01:4460).
        // Adjacent rooms do this later, when ApplyRoomTransition finishes the scroll.
        if (!musicSelectionIsScroll) dependencies.gpu().resetFrameCountForRoomEntry();
        return dependencies.roomLoaded().apply(loaded);
    }

    /** EntityInitHandler $03:48BE-$48EE. Missing prior encounters resolve only this visit's room event. */
    private void applyMasterStalfosEntryGate(RoomRuntime loaded) {
        var room = loaded.room();
        if (room.mapCategory() != Warp.CATEGORY_INDOOR || room.mapId() != 4) return;
        int roomId = room.roomId();
        byte[] flags = dependencies.roomSessionViews().indoorStatusTableForMap(4);
        for (var entity : room.entities().loadedEntities()) {
            if (entity.type() != EntityRomConstants.ENTITY_MASTER_STALFOS) continue;
            if ((flags[roomId] & 0x30) == 0) {
                if (roomId == 0x95 || roomId == 0x92) return;
                if ((flags[0x95] & 0x30) != 0
                        && (flags[0x92] & 0x30) != 0
                        && (roomId == 0x84 || (flags[0x84] & 0x30) != 0)) return;
                loaded.contents().puzzles().roomEventEffectExecuted(true);
            }
            loaded.entities().lifecycle().disableEntityWithoutPersistence(entity.slot());
            room.replaceEntities(loaded.entities().inspection().view());
            return;
        }
    }

    ScrollController.Preparation scrollPreparation() {
        return scrollTileTransfers.preparation();
    }

    void initializeSwitchBlockTiles(RoomRuntime loaded) {
        // LoadRoom configures wRoomSwitchableObject only for $DB/$DC.
        // These VRAM slots hold furniture in houses and must stay intact there.
        if (!hasSwitchBlocks(loaded.room().roomObjectsArea())) return;
        for (SwitchBlockAnimation.TileCopy copy :
                SwitchBlockAnimation.initialCopies(dependencies.terrain().switchBlocksState())) {
            dependencies
                    .gpu()
                    .copySwitchBlockTiles(dependencies.romData(), copy.sourceOffset(), copy.destinationTile());
        }
    }

    private static boolean hasSwitchBlocks(int[] roomObjects) {
        for (int row = 0; row < RoomConstants.OBJECTS_PER_COLUMN; row++) {
            for (int col = 0; col < RoomConstants.OBJECTS_PER_ROW; col++) {
                int object =
                        roomObjects[RoomConstants.ROOM_OBJECTS_BASE + row * RoomConstants.ROOM_OBJECT_ROW_STRIDE + col];
                if (object == 0xDB || object == 0xDC) return true;
            }
        }
        return false;
    }

    void synchronizeSwitchBlockCollisionState() {
        dependencies
                .overworldCollision()
                .setSwitchBlocksState(dependencies.terrain().switchBlocksState());
    }

    void configureEnemyDropRuntime(RoomRuntime loaded) {
        dependencies
                .entityFrame()
                .configureEnemyDropRuntime(loaded, dependencies.enemyDropResolver(), dependencies.entityInputs());
    }

    void loadRoomSpecificTilesIfNeeded(int roomId) {
        int tilesetId = dependencies.overworldTilesetTable().tilesetIdForRoom(roomId);
        if (OverworldTilesetTable.shouldLoadRoomSpecificTileset(
                roomId, tilesetId, dependencies.location().currentOverworldTilesetId())) {
            dependencies.gpu().loadRoomSpecificTiles(dependencies.romData(), roomId, tilesetId);
            dependencies.location().currentOverworldTilesetId(tilesetId);
        }
    }

    record Dependencies(
            RoomEntitySessionState entityFrame,
            RoomPuzzleState puzzles,
            RoomFollowerState followers,
            RoomLocationState location,
            RoomTerrainState terrain,
            ChestContentsTable chestContentsTable,
            DungeonRoomEventTable dungeonRoomEventTable,
            RomEnemyCombatTables enemyCombatTables,
            EnemyDropResolver enemyDropResolver,
            RoomEntityInputs entityInputs,
            RomRandomByteSource entityRandomByteSource,
            EntitySpriteHandlerCatalog entitySpriteHandlerCatalog,
            GPU gpu,
            IndoorTorchPaletteEffect indoorTorchPaletteEffect,
            OverworldCollision overworldCollision,
            OverworldTilesetTable overworldTilesetTable,
            OwlEventDialogResolver owlEventDialogResolver,
            Rom romData,
            RomTables romTables,
            UnaryOperator<RoomRuntime> roomLoaded,
            RoomLoader roomLoader,
            RoomObjectMutations roomObjectMutations,
            RoomPaletteLoader roomPaletteLoader,
            RoomPuzzleController roomPuzzleController,
            RoomSessionViews roomSessionViews,
            RoomWorldState roomState,
            RoomStoryState roomStoryState,
            Runnable resetRoomTransients,
            Consumer<RoomRuntime> installRoom,
            RoomRuntime.Services roomRuntimeServices) {
        Dependencies {
            Objects.requireNonNull(entityFrame, "entityFrame");
            Objects.requireNonNull(puzzles, "puzzles");
            Objects.requireNonNull(followers, "followers");
            Objects.requireNonNull(location, "location");
            Objects.requireNonNull(terrain, "terrain");
            Objects.requireNonNull(chestContentsTable, "chestContentsTable");
            Objects.requireNonNull(dungeonRoomEventTable, "dungeonRoomEventTable");
            Objects.requireNonNull(enemyCombatTables, "enemyCombatTables");
            Objects.requireNonNull(enemyDropResolver, "enemyDropResolver");
            Objects.requireNonNull(entityInputs, "entityInputs");
            Objects.requireNonNull(entityRandomByteSource, "entityRandomByteSource");
            Objects.requireNonNull(entitySpriteHandlerCatalog, "entitySpriteHandlerCatalog");
            Objects.requireNonNull(gpu, "gpu");
            Objects.requireNonNull(indoorTorchPaletteEffect, "indoorTorchPaletteEffect");
            Objects.requireNonNull(overworldCollision, "overworldCollision");
            Objects.requireNonNull(overworldTilesetTable, "overworldTilesetTable");
            Objects.requireNonNull(owlEventDialogResolver, "owlEventDialogResolver");
            Objects.requireNonNull(romData, "romData");
            Objects.requireNonNull(romTables, "romTables");
            Objects.requireNonNull(roomLoader, "roomLoader");
            Objects.requireNonNull(roomObjectMutations, "roomObjectMutations");
            Objects.requireNonNull(roomPaletteLoader, "roomPaletteLoader");
            Objects.requireNonNull(roomPuzzleController, "roomPuzzleController");
            Objects.requireNonNull(roomSessionViews, "roomSessionViews");
            Objects.requireNonNull(roomState, "roomState");
            Objects.requireNonNull(roomStoryState, "roomStoryState");
            Objects.requireNonNull(resetRoomTransients, "resetRoomTransients");
            Objects.requireNonNull(installRoom, "installRoom");
            Objects.requireNonNull(roomLoaded, "roomLoaded");
            Objects.requireNonNull(roomRuntimeServices, "roomRuntimeServices");
        }
    }

    private RoomEntitySnapshot prepareEntities(LoadedRoom room, int[][] objectPalettes) {
        RoomEntitySnapshot entities = Objects.requireNonNull(room.entities(), "loaded room entities");
        if (objectPalettes != null && entities.spriteSelection() != null) {
            entities = entities.withSpriteSelection(entities.spriteSelection().withObjectPalettes(objectPalettes));
        }
        if (entities.spriteSelection() != null) {
            var selection = entities.spriteSelection();
            if (selection.hasStandardSheets()) {
                dependencies.gpu().loadEntitySpriteSheets(dependencies.romData(), selection.sheetValues());
                entities = entities.withSpriteTiles(dependencies.gpu().snapshotEntityTiles());
            } else if (selection.roomTable() == EntityRoomLoader.RoomTable.COLOR_DUNGEON) {
                dependencies.gpu().loadColorDungeonEntitySheets(dependencies.romData(), selection.roomId());
                entities = entities.withSpriteTiles(dependencies.gpu().snapshotEntityTiles());
            }
        }
        entities = entities.withSideScrolling(room.mapCategory() == Warp.CATEGORY_SIDESCROLL);
        return entities;
    }

    private void configureDoorAndEventState(RoomContents contents) {
        if (ColorDungeonBoss.bossForRoom(
                                contents.room().mapId(), contents.room().roomId())
                        >= 0
                && (dependencies.roomSessionViews().activeRoomStatusFlags(contents.room())
                                & (ROOM_STATUS_EVENT_1 | ROOM_STATUS_EVENT_2))
                        != 0) {
            contents.puzzles().activeRoomEvent(0);
        }
        if (contents.room().shutterDoorMask() != 0 && contents.room().mapCategory() != Warp.CATEGORY_OVERWORLD) {
            boolean ordinaryEventPending = contents.puzzles().activeRoomEvent() != 0
                    && ((contents.puzzles().activeRoomEvent() & EVENT_EFFECT_MASK) == EVENT_EFFECT_OPEN_LOCKED_DOORS
                            || (dependencies.roomSessionViews().activeRoomStatusFlags(contents.room())
                                            & ROOM_STATUS_EVENT_1)
                                    == 0);
            if (ordinaryEventPending) {
                // $02:5E7B keeps entry doors open until Link is inside the room.
                contents.puzzles().pendingShutterCloseMask(contents.room().shutterDoorMask());
            } else {
                dependencies.roomPuzzleController().openActiveRoomShutterDoors(contents);
            }
        }
        contents.puzzles().configureStaircase(contents.room().staircaseLocation());
        boolean minibossDefeated = contents.room().mapCategory() != Warp.CATEGORY_OVERWORLD
                && contents.room().mapId() >= 0
                && contents.room().mapId() < dependencies.roomState().dungeonProgressFlags().length
                && ((dependencies.roomState()
                                                .dungeonProgressFlags()[
                                                contents.room().mapId()]
                                        & 0x01)
                                != 0
                        || (dependencies.roomSessionViews().activeRoomStatusFlags(contents.room())
                                        & ROOM_STATUS_EVENT_2)
                                != 0);
        if (minibossDefeated && contents.puzzles().activeRoomEvent() == EVENT_CLEAR_MIDBOSS) {
            dependencies.roomState().dungeonProgressFlags()[contents.room().mapId()] |= 0x01;
            dependencies.roomPuzzleController().openActiveRoomShutterDoors(contents);
            contents.puzzles().activeRoomEvent(0);
        }
    }

    private void configureRuntimeWorld(RoomRuntime loaded) {
        var configuration = loaded.entities().configuration();

        configuration.setBooBuddyTriggerCount(loaded.contents().puzzles().roomTriggerCount());
        configuration.setColorShellWorld(loaded.colorShellWorld());
        configuration.setFollowingNpcState(dependencies.followers().followingNpcState());
        configuration.setEntityMapId(loaded.room().mapId());
        configuration.setEntityRoomId(loaded.room().roomId());
        configuration.setOwlDialogResolver(dependencies.owlEventDialogResolver()::globalDialogId);
        configuration.setOwlDefaultMusicResolver(dependencies.owlEventDialogResolver()::defaultMusicTrack);
        configuration.setGroundInteraction(loaded.groundInteraction());
        configuration.setBackgroundInteraction(loaded.backgroundInteraction());
    }

    private void configureRuntimeInputs(RoomRuntime loaded) {
        var configuration = loaded.entities().configuration();

        configuration.setObjectQuery(loaded.objectQuery());
        configuration.setObjectIntersectionQuery(loaded.objectIntersectionQuery());
        configuration.setGroundInteractionSideScrolling(loaded.room().mapCategory() == Warp.CATEGORY_SIDESCROLL);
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

    private void configureRuntimeProgress(RoomRuntime loaded) {
        var configuration = loaded.entities().configuration();

        configuration.setLiftedLinkC13B(dependencies.followers().followingEntityYOffset());
        configuration.setEntityRoomStatus(dependencies.roomSessionViews().activeRoomStatusFlags(loaded.room()));
        configuration.setDungeonMinibossReady(loaded.room().mapId() >= 0
                && loaded.room().mapId() < dependencies.roomState().dungeonProgressFlags().length
                && (dependencies.roomState()
                                        .dungeonProgressFlags()[loaded.room().mapId()]
                                & 0x01)
                        != 0);
        configuration.setTailKeyOwned(dependencies.followers().hasTailKey());
        configuration.setSavedRoomStatus(dependencies.roomState().savedRoomStatusView());
        configuration.setOwlInstrumentFlags(
                Byte.toUnsignedInt(dependencies.roomState().dungeonProgressFlags()[0]),
                Byte.toUnsignedInt(dependencies.roomState().dungeonProgressFlags()[1]));
        configuration.setSecretSeashellPegasusCollisionState(
                dependencies.entityInputs().secretSeashellScreenShakeActive(),
                        dependencies.entityInputs().secretSeashellPegasusCollisionActive(),
                dependencies.entityInputs().secretSeashellPegasusCollisionX(),
                        dependencies.entityInputs().secretSeashellPegasusCollisionY());
        this.configureEnemyDropRuntime(loaded);
    }

    /** Optional previous palette planes; absence means the first room or missing sprite metadata. */
    record PreviousPalettes(int[][] background, int[][] objects) {
        static final PreviousPalettes NONE = new PreviousPalettes(null, null);

        static PreviousPalettes from(RoomRuntime loaded) {
            var selection = loaded.room().entityView().spriteSelection();
            return new PreviousPalettes(
                    loaded.room().palettes(), selection == null ? null : selection.objectPalettes());
        }
    }
}
