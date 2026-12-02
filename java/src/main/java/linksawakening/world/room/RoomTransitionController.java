package linksawakening.world.room;

import static linksawakening.world.room.RoomSessionRules.ENTITY_OWL_EVENT;
import static linksawakening.world.room.RoomSessionRules.ENTITY_TARIN;
import static linksawakening.world.room.RoomSessionRules.OCARINA_MARIN_DIALOG_ID;
import static linksawakening.world.room.RoomSessionRules.OCARINA_MARIN_DIALOG_TABLE;
import static linksawakening.world.room.RoomSessionRules.OCARINA_NO_SONG_DIALOG_ID;
import static linksawakening.world.room.RoomSessionRules.OCARINA_NO_SONG_DIALOG_TABLE;
import static linksawakening.world.room.RoomSessionRules.ROOM_OW_MYSTERIOUS_WOODS_LOST;
import static linksawakening.world.room.RoomSessionRules.ROOM_OW_TAIL_KEY_CHEST;
import static linksawakening.world.room.RoomSessionRules.ROOM_STATUS_DISCOVERED;
import static linksawakening.world.room.RoomSessionRules.STAIRCASE_ACTIVE;
import static linksawakening.world.room.RoomSessionRules.STAIRCASE_INACTIVE;
import static linksawakening.world.room.RoomSessionRules.STAIRCASE_NONE;

import java.util.Objects;
import linksawakening.entity.Link;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.transition.ScrollController;
import linksawakening.world.transition.Warp;

/** Room replacement and scroll setup for GameplayWorldLoadRoomHandler ($01:442B). */
final class RoomTransitionController implements RoomTransitions, RoomBoundaryOperations {
    private final LoadedRoomHandle rooms;

    @Override
    public void applyWarp(Warp warp, Link link) {
        int merchandise = dependencies.roomLoadCoordinator().shopItemInHand();
        var destination =
                dependencies.roomLoadCoordinator().loadWarpGeneration(warp).room();
        if (merchandise > 0) {
            var entities = dependencies.entityRuntimeState();
            entities.shopPurchases().orElseThrow().steal(merchandise);
            entities.outbox().pendingRoomDialogRequests().add(new DialogRequest(0, 0x36));
        }
        link.motion()
                .setRoomPhysicsForRoom(
                        dependencies.roomSessionViews().roomLoadToken(),
                        destination.mapId(),
                        destination.roomId(),
                        destination.mapCategory());
        link.position().setRoomEntryPixelPosition(warp.javaPixelX(), warp.javaPixelY());
    }

    @Override
    public boolean handlePendingInstrumentTransition(RoomTransitionCoordinator coordinator, Link link) {
        RoomRuntime loaded = rooms.currentOrNull();
        return loaded != null && coordinator.handlePendingInstrumentTransition(loaded, link);
    }

    @Override
    public boolean handlePendingManboTransition(RoomTransitionCoordinator coordinator, Link link) {
        RoomRuntime loaded = rooms.currentOrNull();
        return loaded != null && coordinator.handlePendingManboTransition(loaded, link);
    }

    @Override
    public void handleOverworldBoundary(RoomTransitionCoordinator coordinator, Link link) {
        RoomRuntime loaded = rooms.currentOrNull();
        if (loaded != null) coordinator.handleOverworldBoundary(loaded, link);
    }

    @Override
    public void handleWarpAndIndoorBoundaries(RoomTransitionCoordinator coordinator, Link link) {
        RoomRuntime loaded = rooms.currentOrNull();
        if (loaded != null) coordinator.handleWarpAndIndoorBoundaries(loaded, link);
    }

    @Override
    public Warp pollStaircaseWarp(int x, int y, int z, boolean carrying) {
        RoomRuntime loaded = rooms.currentOrNull();
        return loaded != null ? pollStaircaseWarp(loaded, x, y, z, carrying) : null;
    }

    @Override
    public Warp consumeInstrumentTransitionRequest() {
        return rooms.readOr(this, null, (room, transitions) -> transitions.consumeInstrumentTransitionRequest(room));
    }

    @Override
    public Warp consumeManboPondTransitionRequest() {
        return rooms.readOr(this, null, (room, transitions) -> transitions.consumeManboPondTransitionRequest(room));
    }

    @Override
    public boolean startOcarina(int countdown, int flags, int song) {
        RoomRuntime loaded = rooms.currentOrNull();
        RoomTransitionController.validateOcarina(countdown, flags, song);
        return loaded != null && beginOcarina(countdown, flags, song);
    }

    @Override
    public void startAdjacentIndoorScroll(
            linksawakening.world.transition.ScrollController scroll, int direction, int x, int y) {
        RoomRuntime loaded = rooms.currentOrNull();
        startAdjacentIndoorScroll(Objects.requireNonNull(loaded), scroll, direction, x, y);
    }

    @Override
    public void startAdjacentOverworldScroll(
            linksawakening.world.transition.ScrollController scroll, int direction, int x, int y) {
        RoomRuntime loaded = rooms.currentOrNull();
        startAdjacentOverworldScroll(Objects.requireNonNull(loaded), scroll, direction, x, y);
    }

    @Override
    public void loadWarpDestination(Warp warp) {
        dependencies.roomLoadCoordinator().loadWarpGeneration(warp);
    }

    @Override
    public int tickDungeonTitleMessage(
            boolean dialogActive, boolean inventoryClosed, int linkMotionState, boolean freeMovement) {
        RoomRuntime loaded = rooms.currentOrNull();
        if (dependencies.puzzles().dungeonTitleMessageCountdown() == 0 || dialogActive || !inventoryClosed) return -1;
        if (dependencies.puzzles().decrementDungeonTitleMessageCountdown() != 0 || linkMotionState != 0 || freeMovement)
            return -1;
        return 0x56 + Objects.requireNonNull(loaded).room().mapId();
    }

    @Override
    public RoomTransitionCoordinator coordinator(
            linksawakening.world.transition.RoomBoundaryController boundary,
            linksawakening.world.transition.TransitionController transition,
            ScrollController scroll,
            linksawakening.gameplay.GameplaySoundSink sound) {
        return new RoomTransitionCoordinator(
                new RoomTransitionCoordinator.Dependencies(
                        dependencies.roomCollisionQueries(),
                        dependencies.roomSessionViews(),
                        dependencies.roomStoryState(),
                        this),
                this,
                boundary,
                transition,
                scroll,
                sound);
    }

    private final Dependencies dependencies;

    RoomTransitionController(LoadedRoomHandle rooms, Dependencies dependencies) {
        this.rooms = Objects.requireNonNull(rooms);
        this.dependencies = Objects.requireNonNull(dependencies, "dependencies");
    }

    void startAdjacentOverworldScroll(
            RoomRuntime loaded, ScrollController scrollController, int direction, int linkScreenX, int linkScreenY) {
        RoomRenderSnapshot previousRoom = loaded.renderSnapshot();
        int nextRoomId = this.adjacentOverworldRoomId(loaded, direction);
        boolean discoveredTailKeyRoom = nextRoomId == ROOM_OW_TAIL_KEY_CHEST
                && direction == ScrollController.UP
                && (dependencies.roomState().overworldRoomStatus()[nextRoomId] & ROOM_STATUS_DISCOVERED) == 0;
        if (discoveredTailKeyRoom) {
            dependencies.roomState().overworldRoomStatus()[nextRoomId] |= (byte) ROOM_STATUS_DISCOVERED;
        }
        dependencies.roomLoadCoordinator().loadRoomSpecificTilesIfNeeded(nextRoomId);
        dependencies.roomLoadCoordinator().loadOverworldGeneration(nextRoomId, true);
        if (discoveredTailKeyRoom) {
            dependencies
                    .entityRuntimeState()
                    .outbox()
                    .pendingRoomEntityEvents()
                    .add(new EntityCombatEvent(
                            0, ENTITY_OWL_EVENT, 0, false, EntityCombatEvent.SoundChannel.JINGLE, 0x02));
        }
        scrollController.startRoomTransition(
                direction,
                linkScreenX,
                linkScreenY,
                previousRoom,
                RoomInteractionGeometry.scrollTarget(direction),
                dependencies.roomLoadCoordinator().scrollPreparation());
    }

    void startMysteriousWoodsLostScroll(
            RoomRuntime loaded, ScrollController scrollController, int linkScreenX, int linkScreenY) {
        RoomRenderSnapshot previousRoom = loaded.renderSnapshot();
        dependencies.roomLoadCoordinator().loadRoomSpecificTilesIfNeeded(ROOM_OW_MYSTERIOUS_WOODS_LOST);
        dependencies.roomLoadCoordinator().loadOverworldGeneration(ROOM_OW_MYSTERIOUS_WOODS_LOST, true);
        scrollController.startRoomTransition(
                ScrollController.UP,
                linkScreenX,
                linkScreenY,
                previousRoom,
                RoomInteractionGeometry.scrollTarget(ScrollController.UP),
                dependencies.roomLoadCoordinator().scrollPreparation());
        dependencies
                .entityRuntimeState()
                .outbox()
                .pendingRoomEntityEvents()
                .add(new EntityCombatEvent(0, ENTITY_TARIN, 0, false, EntityCombatEvent.SoundChannel.JINGLE, 0x1E));
    }

    void startAdjacentIndoorScroll(
            RoomRuntime loaded, ScrollController scrollController, int direction, int linkScreenX, int linkScreenY) {
        RoomRenderSnapshot previousRoom = loaded.renderSnapshot();
        int romDirection =
                switch (direction) {
                    case ScrollController.RIGHT -> 0;
                    case ScrollController.LEFT -> 1;
                    case ScrollController.UP -> 2;
                    case ScrollController.DOWN -> 3;
                    default -> throw new IllegalArgumentException("Indoor scroll direction " + direction);
                };
        var destination = adjacentIndoorRoom(loaded, direction);
        var room = loaded.room();
        var world = dependencies.roomState();
        if (room.mapId() == 8 && room.roomId() == 0x71 && direction != ScrollController.DOWN) {
            if (world.followEggMazeExit(romDirection)) {
                dependencies
                        .entityRuntimeState()
                        .colorShellSoundSink()
                        .play(linksawakening.gameplay.GameplaySoundEvent.PUZZLE_SOLVED);
            } else {
                destination = new RoomScrollNavigation.IndoorRoomDestination(
                        room.roomId(), dependencies.location().indoorMapPosition());
            }
        } else {
            world.resetEggMazeProgress();
        }
        dependencies
                .roomLoadCoordinator()
                .loadIndoor(
                        RoomLoadCoordinator.PreviousPalettes.from(loaded),
                        room.mapId(),
                        destination.roomId(),
                        room.mapCategory(),
                        romDirection);
        dependencies.location().indoorMapPosition(destination.mapPosition());
        scrollController.startRoomTransition(
                direction,
                linkScreenX,
                linkScreenY,
                previousRoom,
                RoomInteractionGeometry.scrollTarget(direction),
                dependencies.roomLoadCoordinator().scrollPreparation());
    }

    boolean beginOcarina(int countdown, int songFlags, int selectedSong) {
        if (dependencies.items().ocarinaPlaybackCountdown() != 0) {
            return false;
        }
        dependencies.items().ocarinaPlaybackCountdown(countdown);
        dependencies.items().ocarinaSongFlags(songFlags & 0xFF);
        dependencies.items().selectedSongIndex(selectedSong & 0xFF);
        dependencies.items().ocarinaAnimationCounter(0);
        dependencies.items().ocarinaAnimationPhase(0);
        dependencies.items().pendingManboTransition(false);
        dependencies.items().pendingInstrumentTransition(false);
        return true;
    }

    @Override
    public boolean ocarinaPlaying() {
        return dependencies.items().ocarinaPlaybackCountdown() != 0;
    }

    @Override
    public int ocarinaAnimationState() {
        if (!this.ocarinaPlaying()) {
            return -1;
        }
        return dependencies.items().ocarinaAnimationPhase() == 0 ? 0x76 : 0x75;
    }

    Warp overworldWarpHoleDestination(int sourceRoom) {
        return new Warp(
                Warp.CATEGORY_OVERWORLD, 0, dependencies.roomState().nextVisitedWarpHole(sourceRoom), 0x68, 0x70, 0x66);
    }

    Warp consumeManboPondTransitionRequest(RoomRuntime loaded) {
        if (!dependencies.items().pendingManboTransition()) {
            return null;
        }
        dependencies.items().pendingManboTransition(false);
        return dependencies
                .manboWarpResolver()
                .resolve(loaded.room().mapCategory(), loaded.room().mapId());
    }

    Warp consumeInstrumentTransitionRequest(RoomRuntime loaded) {
        if (!dependencies.items().pendingInstrumentTransition()
                || !loaded.room().hasWarps()) {
            return null;
        }
        dependencies.items().pendingInstrumentTransition(false);
        return loaded.room().firstWarp();
    }

    Warp consumeClearedDungeonWarp() {
        Warp pending = dependencies.location().pendingDungeonWarp();
        dependencies.location().pendingDungeonWarp(null);
        return pending;
    }

    boolean ghostRefusesDoor(int room) {
        if (dependencies.followers().followingNpcState().ghostFollowingState() != 1) return false;
        return switch (room) {
            case 0x77, 0xD3, 0x24, 0xB5, 0x2B, 0xD9, 0xAC, 0x8C, 0x0E -> {
                dependencies
                        .entityRuntimeState()
                        .outbox()
                        .pendingRoomDialogRequests()
                        .add(new DialogRequest(2, 0x12));
                yield true;
            }
            default -> false;
        };
    }

    void finishOcarinaPlayback(RoomRuntime loaded) {
        if (dependencies.followers().followingNpcState().marinFollowing()) {
            if (dependencies.items().selectedSong() == linksawakening.state.OcarinaSong.MANBO_MAMBO) {
                dependencies.items().pendingManboTransition(true);
            } else if (loaded.room().mapCategory() == Warp.CATEGORY_OVERWORLD) {
                dependencies
                        .entityRuntimeState()
                        .outbox()
                        .pendingRoomDialogRequests()
                        .add(new DialogRequest(OCARINA_MARIN_DIALOG_TABLE, OCARINA_MARIN_DIALOG_ID));
            }
            return;
        }
        if (dependencies.items().ocarinaSongFlags() == 0) {
            dependencies
                    .entityRuntimeState()
                    .outbox()
                    .pendingRoomDialogRequests()
                    .add(new DialogRequest(OCARINA_NO_SONG_DIALOG_TABLE, OCARINA_NO_SONG_DIALOG_ID));
        } else if (dependencies.items().selectedSong() == linksawakening.state.OcarinaSong.MANBO_MAMBO) {
            dependencies.items().pendingManboTransition(true);
        }
    }

    void tickOcarinaAnimationHandler() {
        if (!this.ocarinaPlaying()) {
            return;
        }
        dependencies.items().postIncrementOcarinaAnimationCounter();
        if (dependencies.items().ocarinaAnimationCounter() >= 0x38) {
            dependencies.items().ocarinaAnimationCounter(0);
            dependencies.items().xorOcarinaAnimationPhase(0x01);
        }
    }

    Warp pollStaircaseWarp(RoomRuntime loaded, int linkEntityX, int linkEntityY, int linkZ, boolean carryingObject) {
        if (loaded.contents().puzzles().staircaseState() == STAIRCASE_NONE) {
            return null;
        }
        if (loaded.contents().puzzles().staircaseState() == STAIRCASE_INACTIVE) {
            if (!RoomInteractionGeometry.withinUnsignedByteRange(
                            linkEntityX, loaded.contents().puzzles().staircaseX(), 0x06, 0x0C)
                    || !RoomInteractionGeometry.withinUnsignedByteRange(
                            linkEntityY, loaded.contents().puzzles().staircaseY(), 0x06, 0x0C)) {
                loaded.contents().puzzles().staircaseState(STAIRCASE_ACTIVE);
            }
            return null;
        }
        if (linkZ != 0
                || carryingObject
                || !RoomInteractionGeometry.withinUnsignedByteRange(
                        linkEntityX, loaded.contents().puzzles().staircaseX(), 0x05, 0x0A)
                || !RoomInteractionGeometry.withinUnsignedByteRange(
                        linkEntityY, loaded.contents().puzzles().staircaseY(), 0x05, 0x0A)
                || !loaded.room().hasWarps()
                || (RoomSessionRules.isColorDungeonCemetery(loaded.room())
                        && !loaded.contents().puzzles().cemeteryStairsOpen())) {
            return null;
        }
        ActiveRoom room = loaded.room();
        Warp destination = room.firstWarp();
        if (room.mapCategory() == Warp.CATEGORY_OVERWORLD && room.warps().size() > 1) {
            // The shared fade selects the warp at Link's tile on the overworld ($00:18B5).
            int tile = Warp.packTileLocation(linkEntityX - 8, linkEntityY - 16);
            destination = null;
            for (Warp warp : room.warps()) {
                if (warp.tileLocation() == tile) {
                    destination = warp;
                    break;
                }
            }
        }
        if (destination != null) {
            loaded.contents().puzzles().staircaseState(STAIRCASE_NONE);
        }
        return destination;
    }

    void configureStaircase(RoomRuntime loaded, int location) {
        loaded.contents().puzzles().configureStaircase(location);
    }

    int adjacentOverworldRoomId(RoomRuntime loaded, int direction) {
        return dependencies.scrollNavigation().adjacentOverworldRoomId(loaded.room(), direction);
    }

    RoomScrollNavigation.IndoorRoomDestination adjacentIndoorRoom(RoomRuntime loaded, int direction) {
        return dependencies
                .scrollNavigation()
                .adjacentIndoorRoom(loaded.room(), dependencies.location().indoorMapPosition(), direction);
    }

    record Dependencies(
            RoomFollowerState followers,
            RoomPuzzleState puzzles,
            RoomCollisionQueries roomCollisionQueries,
            RoomSessionViews roomSessionViews,
            RoomStoryState roomStoryState,
            RoomItemUseState items,
            RoomLocationState location,
            RoomEntitySessionState entityRuntimeState,
            ManboWarpResolver manboWarpResolver,
            RoomLoadCoordinator roomLoadCoordinator,
            RoomWorldState roomState,
            RoomScrollNavigation scrollNavigation) {
        Dependencies {
            Objects.requireNonNull(followers, "followers");
            Objects.requireNonNull(puzzles, "puzzles");
            Objects.requireNonNull(roomCollisionQueries, "roomCollisionQueries");
            Objects.requireNonNull(roomSessionViews, "roomSessionViews");
            Objects.requireNonNull(roomStoryState, "roomStoryState");
            Objects.requireNonNull(items, "items");
            Objects.requireNonNull(location, "location");
            Objects.requireNonNull(entityRuntimeState, "entityRuntimeState");
            Objects.requireNonNull(manboWarpResolver, "manboWarpResolver");
            Objects.requireNonNull(roomLoadCoordinator, "roomLoadCoordinator");
            Objects.requireNonNull(roomState, "roomState");
            Objects.requireNonNull(scrollNavigation, "scrollNavigation");
        }
    }

    static void validateOcarina(int countdown, int songFlags, int selectedSong) {
        if (countdown < 0 || countdown > 0xFF) {
            throw new IllegalArgumentException("Ocarina countdown must be an unsigned byte: " + countdown);
        }
        if (songFlags < 0 || songFlags > 0xFF) {
            throw new IllegalArgumentException("Ocarina song flags must be an unsigned byte: " + songFlags);
        }
        if (selectedSong < 0 || selectedSong > 0xFF) {
            throw new IllegalArgumentException("Selected Ocarina song must be an unsigned byte: " + selectedSong);
        }
    }
}
