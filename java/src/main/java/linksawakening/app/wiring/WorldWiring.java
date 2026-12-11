package linksawakening.app.wiring;

import linksawakening.app.services.RomServices;
import linksawakening.app.services.VisualServices;
import linksawakening.gameplay.GameplaySoundSink;
import linksawakening.physics.OverworldCollision;
import linksawakening.rom.Rom;
import linksawakening.rom.RomBank;
import linksawakening.rom.RomSymbols;
import linksawakening.state.OcarinaLessons;
import linksawakening.state.PlayerState;
import linksawakening.state.ShopPurchases;
import linksawakening.vfx.CutLeavesEffectRenderer;
import linksawakening.vfx.TransientVfxSpriteSheet;
import linksawakening.vfx.TransientVfxSystem;
import linksawakening.world.entity.RomRandomByteSource;
import linksawakening.world.room.DroppableRupeeSystem;
import linksawakening.world.room.OverworldTilesetTable;
import linksawakening.world.room.RoomLoadListener;
import linksawakening.world.room.RoomLoader;
import linksawakening.world.room.RoomSession;
import linksawakening.world.room.RoomSessionConfig;
import linksawakening.world.room.RoomTransitionCoordinator;
import linksawakening.world.transition.RoomBoundaryController;
import linksawakening.world.transition.ScrollController;
import linksawakening.world.transition.TransitionController;

/**
 * Constructs the room runtime and its presentation collaborators. Stateless factory used during session
 * initialization.
 */
final class WorldWiring {
    private WorldWiring() {}

    static VisualServices visuals(Rom romData, RomRandomByteSource random, byte[] framebuffer) {
        int[] shield = RomBank.loadPalettes(romData, RomSymbols.data_005_4C94, 1)[0];
        var sheet = TransientVfxSpriteSheet.loadFromRom(romData);
        return new VisualServices(
                new TransientVfxSystem(16),
                new DroppableRupeeSystem(16, random),
                new CutLeavesEffectRenderer(sheet),
                shield,
                framebuffer);
    }

    static RoomSession rooms(
            RomServices rom,
            VisualServices visuals,
            OverworldCollision collision,
            RomRandomByteSource random,
            PlayerState player,
            RoomLoadListener music,
            GameplaySoundSink sounds) {
        Rom romData = rom.romData();
        var roomSession = new RoomSession(new RoomSessionConfig(
                romData,
                rom.gpu(),
                new RoomLoader(romData, player.equipmentLevels()::tunic),
                new OverworldTilesetTable(romData),
                collision,
                new RoomSessionConfig.Presentation(visuals.transientVfxSystem(), visuals.droppableRupeeSystem(), music),
                random));
        roomSession.entityState().setColorShellSoundSink(sounds);
        return roomSession;
    }

    static RoomTransitionCoordinator transitions(
            RoomSession rooms,
            PlayerState player,
            TransitionController transition,
            ScrollController scroll,
            GameplaySoundSink sounds) {
        rooms.story().bindMarinLocation(player.progression()::marinInAnimalVillage, () -> player.progression()
                .setMarinInAnimalVillage(true));
        rooms.entityState().setOcarinaLessons(new OcarinaLessons(player));
        rooms.entityState().setSeashellMansionRewards(player.playerRewards());
        rooms.entityState().setMinigamePlayer(player);
        rooms.entityState().setShopPurchases(new ShopPurchases(player));

        rooms.progress().onMapBoundaryWarp(player.equipmentLevels()::clearActivePowerUpForWarp);
        return rooms.transitions().coordinator(new RoomBoundaryController(), transition, scroll, sounds);
    }
}
