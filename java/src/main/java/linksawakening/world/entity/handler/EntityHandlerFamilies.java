package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_CUE_BALL;

import java.util.List;
import java.util.function.Consumer;
import linksawakening.rom.Rom;
import linksawakening.state.OcarinaLessons;
import linksawakening.state.PlayerRewards;
import linksawakening.state.ShopPurchases;
import linksawakening.world.entity.AnglerFishController;
import linksawakening.world.entity.BlainoController;
import linksawakening.world.entity.ColorDungeonBoss;
import linksawakening.world.entity.CueBallController;
import linksawakening.world.entity.DesertLanmola;
import linksawakening.world.entity.DodongoSnakeController;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntityRomConstants;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.EvilEagleController;
import linksawakening.world.entity.FacadeController;
import linksawakening.world.entity.FlameShooter;
import linksawakening.world.entity.GenieEntityController;
import linksawakening.world.entity.GhomaController;
import linksawakening.world.entity.GrimCreeperController;
import linksawakening.world.entity.HorsePieceMotion;
import linksawakening.world.entity.HotHeadController;
import linksawakening.world.entity.KanaletKnight;
import linksawakening.world.entity.MasterStalfosController;
import linksawakening.world.entity.MinigameRoom;
import linksawakening.world.entity.MinigameRoutine;
import linksawakening.world.entity.RammableThwomp;
import linksawakening.world.entity.RoosterRevival;
import linksawakening.world.entity.SlimeEelController;
import linksawakening.world.entity.SlimeEyeController;
import linksawakening.world.entity.SmasherController;
import linksawakening.world.entity.TurtleRockHeadController;
import linksawakening.world.entity.WreckingBallMotion;
import linksawakening.world.entity.motion.FloatingItemMotion;

/** Ordered family registration; the slot phases establish tick execution order. */
public final class EntityHandlerFamilies {
    private static final List<Consumer<EntityHandlerRegistry>> INSTALLERS = List.of(
            KanaletBombableWallHandler::install,
            TarinHandler::install,
            MarinIndoorHandler::install,
            BooBuddyHandler::install,
            BowWowHandler::install,
            MoldormHandler::install,
            SideViewPotHandler::install,
            DogHandler::install,
            HookshotBridgeHandler::install,
            HookshotChainHandler::install,
            BoomerangHandler::install,
            SwordBeamHandler::install,
            MagicRodFireballHandler::install,
            MagicPowderSprinkleHandler::install,
            MusicalNoteHandler::install,
            BombHandler::install,
            ArrowHandler::install,
            WreckingBallMotion::install,
            HorsePieceMotion::install,
            LiftableRockHandler::install,
            HeartContainerHandler::install,
            MadamMeowmeowHandler::install,
            RichardHandler::install,
            SwordShieldPickupHandler::install,
            SleepyToadstoolHandler::install,
            OwlEventHandler::install,
            Type0X35Handler::install,
            CrowHandler::install,
            WarpHandler::install,
            Type0X42Handler::install,
            KidHandler::install,
            Type0X39Handler::install,
            InstrumentOfTheSirensHandler::install,
            ChestWithItemHandler::install,
            ZombieHandler::install,
            DroppableSecretSeashellHandler::install,
            HidingSlimeKeyHandler::install,
            KeyDropPointHandler::install,
            WizrobeHandler::install,
            PolsVoiceHandler::install,
            MiniMoldormHandler::install,
            MimicHandler::install,
            MaskedMimicGoriyaHandler::install,
            CrystalSwitchHandler::install,
            RotoswitchHandler::install,
            KanaletCastleGateSwitchHandler::install,
            LeeverHandler::install,
            BomberHandler::install,
            MadBomberHandler::install,
            RoosterHandler::install,
            WeatherVaneHandler::install,
            ColorShellTypeHandler::install,
            MoblinKingHandler::install,
            RollingBonesHandler::install,
            MoblinHandler::install,
            MoblinSwordHandler::install,
            SparkTypeHandler::install,
            ZolGelTypeHandler::install,
            WizrobeProjectileHandler::install,
            GhiniTypeHandler::install,
            BombiteTypeHandler::install,
            FollowingNpcTypeHandler::install,
            SideViewPlatformHandler::install,
            SideViewWeightHandler::install,
            ThwompHandler::install,
            CommonDroppableTypeHandler::install,
            RollingBonesBarHandler::install,
            IronMaskHandler::install,
            HidingZolHandler::install,
            linksawakening.world.entity.TractorDevice::install,
            SpikeTrapHandler::install,
            PairoddHandler::install,
            StarHandler::install,
            BlooperHandler::install,
            PincerHandler::install,
            WingedOctorokHandler::install,
            BushCrawlerHandler::install,
            PairoddProjectileHandler::install,
            GopongaFlowerProjectileHandler::install,
            WaterTektiteHandler::install,
            FishHandler::install,
            CuccoHandler::install,
            DroppableFairyHandler::install,
            StalfosAggressiveHandler::install,
            StalfosEvasiveHandler::install,
            ThreeOfAKindHandler::install,
            LikeLikeHandler::install,
            GoombaHandler::install,
            SnakeHandler::install,
            PeahatHandler::install,
            ArmosStatueHandler::install,
            RoamingEnemyTypeHandler::install,
            EnemyProjectileTypeHandler::install,
            ArmosKnightHandler::install,
            HinoxHandler::install,
            GopongaFlowerHandler::install,
            GiantGopongaFlowerHandler::install,
            PokeyHandler::install,
            PiranhaPlantHandler::install,
            JumpingCheepCheepHandler::install,
            ZoraHandler::install,
            BuzzBlobHandler::install,
            SandCrabHandler::install,
            WitchHandler::install,
            UrchinHandler::install,
            WitchRatHandler::install,
            HardhatBeetleHandler::install,
            SpikedBeetleHandler::install,
            KeeseHandler::install,
            TektiteHandler::install,
            AntiFairyHandler::install,
            GibdoHandler::install,
            ButterflyHandler::install,
            TradingItemHandler::install,
            PapahlHandler::install,
            BookHandler::install,
            PapahlsWifeHandler::install,
            GrandmaUlriraHandler::install,
            MrWriteHandler::install,
            BearHandler::install,
            MermaidStatueHandler::install,
            FireballShooterHandler::install,
            ThwimpHandler::install,
            BeetleSpawnerHandler::install);

    public static void installOcarinaTeachers(EntityHandlerRegistry registry, Rom rom, OcarinaLessons lesson) {
        MamuHandler.install(registry, rom, lesson);
        MarinBalladHandler.install(registry, rom, lesson);
        ManboHandler.install(registry, rom, lesson);
    }

    public static void installSeashellMansion(EntityHandlerRegistry registry, Rom rom, PlayerRewards rewards) {
        SeashellMansionHandler.install(registry, rom, rewards);
    }

    public static void installMadBatter(EntityHandlerRegistry registry, Rom rom, PlayerRewards rewards) {
        MadBatterHandler.install(registry, rom, rewards);
    }

    public static void installShop(EntityHandlerRegistry registry, Rom rom, ShopPurchases purchases) {
        ShopOwnerHandler.install(registry, rom, purchases);
        TrendyGameHandler.install(registry, rom, purchases);
        GoriyaHandler.install(registry, rom, purchases);
        CrazyTracyHandler.install(registry, rom, purchases);
    }

    public static void installRomHandlers(EntityHandlerRegistry registry, Rom rom, MinigameRoom minigame) {
        if (minigame != null) MinigameRoutine.install(registry, rom, minigame);
        DreamShrineBed.install(registry);
        ColorGuardianHandler.install(registry);
        FairyQueenPresentation.install(registry);
        ColorGhoulHandler.install(registry, rom);
        HopperHandler.install(registry, rom);
        MarinJourney.install(registry, rom);
        KanaletKnight.install(registry, rom);
        registry.registerTick(RammableThwomp.TYPE, EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES, f -> registry.motion(
                        RammableThwomp.class, () -> new RammableThwomp(rom))
                .advance(f));
        registry.registerTick(
                EntityRomConstants.ENTITY_DODONGO_SNAKE,
                EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES,
                f -> registry.motion(DodongoSnakeController.class, () -> new DodongoSnakeController(rom))
                        .advance(f));
        registry.registerTick(0xDC, EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES, f -> {
            if (f.roomInspection().entityMapId() != 0x1F || f.roomInspection().entityRoomId() != 0xE4) {
                return HenhouseKeeperHandler.tick(registry, rom, f);
            }
            return registry.motion(RoosterRevival.class, () -> new RoosterRevival(rom))
                    .advance(f);
        });
        registry.registerTick(
                EntityRomConstants.ENTITY_TURTLE_ROCK_HEAD,
                EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES,
                f -> registry.motion(TurtleRockHeadController.class, () -> new TurtleRockHeadController(rom))
                        .advance(f));
        HoleFillerHandler.install(registry);
        GhostQuestHandler.install(registry, rom);
        DivableWaterHandler.install(registry, rom);
        FishermanUnderBridgeHandler.install(registry, rom);
        KikiHandler.install(registry, rom);
        TarinBeekeeperHandler.install(registry, rom);
        MermaidHandler.install(registry, rom);
        YipYipHandler.install(registry, rom);
        SaleHandler.install(registry, rom);
        registry.registerTick(
                EntityRomConstants.ENTITY_VIRE, EntityTickStage.PHASE_1_BEFORE_STATUS_TIMERS, f -> registry.motion(
                                linksawakening.world.entity.Vire.class, () -> new linksawakening.world.entity.Vire(rom))
                        .advance(f));
        FlameShooter.install(registry, rom);
        BouldersHandler.install(registry, rom);
        MovingBlockHandler.install(registry, rom);
    }

    public static void installRomBosses(EntityHandlerRegistry registry, Rom rom) {
        for (int type : new int[] {
            EntityRomConstants.ENTITY_AVALAUNCH,
            EntityRomConstants.ENTITY_GIANT_BUZZ_BLOB,
            EntityRomConstants.ENTITY_HARDHIT_BEETLE,
            EntityRomConstants.ENTITY_BOUNCING_BOULDER,
            FloatingItemMotion.ENTITY_FLOATING_ITEM
        }) {
            registry.registerTick(type, EntityTickStage.PHASE_1_BEFORE_STATUS_TIMERS, f -> {
                int room = f.roomInspection().entityRoomId();
                int boss = ColorDungeonBoss.bossForRoom(f.roomInspection().entityMapId(), room);
                if (boss < 0
                        || (type != boss
                                && type != EntityRomConstants.ENTITY_BOUNCING_BOULDER
                                && !(boss == EntityRomConstants.ENTITY_GIANT_BUZZ_BLOB
                                        && type == FloatingItemMotion.ENTITY_FLOATING_ITEM))) return true;
                return registry.motion(ColorDungeonBoss.class, () -> new ColorDungeonBoss(rom, boss))
                        .advance(f);
            });
        }
        DesertLanmola.install(registry, rom);
        registry.registerTick(
                EntityRomConstants.ENTITY_EVIL_EAGLE,
                EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES,
                f -> registry.motion(EvilEagleController.class, () -> new EvilEagleController(rom))
                        .advance(f));
        registry.registerTick(
                EntityRomConstants.ENTITY_GRIM_CREEPER,
                EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES,
                f -> registry.motion(GrimCreeperController.class, () -> new GrimCreeperController(rom))
                        .advance(f));
        registry.registerTick(
                EntityRomConstants.ENTITY_FINAL_NIGHTMARE,
                EntityTickStage.PHASE_1_BEFORE_STATUS_TIMERS,
                f -> registry.motion(
                                linksawakening.world.entity.FinalNightmare.class,
                                () -> new linksawakening.world.entity.FinalNightmare(rom))
                        .advance(f));
        registry.registerTick(
                EntityRomConstants.ENTITY_FLYING_TILES,
                EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES,
                f -> registry.motion(FacadeController.class, () -> new FacadeController(rom))
                        .advanceSpawner(f));
        registry.registerTick(
                EntityRomConstants.ENTITY_FACADE,
                EntityTickStage.PHASE_1_BOSS_DOORWAY,
                f -> f.slotFrame().entity().sourceLoadOrder() < 0 || MoldormHandler.moveLinkInsideArena(f));
        registry.registerTick(
                EntityRomConstants.ENTITY_FACADE, EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES, f -> registry.motion(
                                FacadeController.class, () -> new FacadeController(rom))
                        .advance(f));
        registry.registerTick(
                EntityRomConstants.ENTITY_SMASHER, EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES, f -> registry.motion(
                                SmasherController.class, () -> new SmasherController(rom))
                        .advance(f));
        registry.registerTick(
                EntityRomConstants.ENTITY_HOT_HEAD,
                EntityTickStage.PHASE_1_BOSS_DOORWAY,
                f -> f.slotFrame().entity().sourceLoadOrder() < 0 || MoldormHandler.moveLinkInsideArena(f));
        registry.registerTick(
                EntityRomConstants.ENTITY_HOT_HEAD,
                EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES,
                f -> registry.motion(HotHeadController.class, () -> new HotHeadController(rom))
                        .advance(f));
        registry.registerTick(
                EntityRomConstants.ENTITY_BLAINO, EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES, f -> registry.motion(
                                BlainoController.class, () -> new BlainoController(rom))
                        .advance(f));
        registry.registerTick(
                EntityRomConstants.ENTITY_SLIME_EEL,
                EntityTickStage.PHASE_1_BOSS_DOORWAY,
                MoldormHandler::moveLinkInsideArena);
        registry.registerTick(
                EntityRomConstants.ENTITY_SLIME_EEL,
                EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES,
                f -> registry.motion(SlimeEelController.class, () -> new SlimeEelController(rom))
                        .advance(f));
        registry.registerTick(
                EntityRomConstants.ENTITY_MASTER_STALFOS,
                EntityTickStage.PHASE_1_BOSS_DOORWAY,
                MoldormHandler::moveLinkInsideArena);
        registry.registerTick(
                EntityRomConstants.ENTITY_MASTER_STALFOS,
                EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES,
                f -> registry.motion(MasterStalfosController.class, () -> new MasterStalfosController(rom))
                        .advance(f));
        registry.registerTick(
                EntityRomConstants.ENTITY_GHOMA, EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES, f -> registry.motion(
                                GhomaController.class, () -> new GhomaController(rom))
                        .advance(f));
        registry.registerTick(
                EntityRomConstants.ENTITY_ANGLER_FISH,
                EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES,
                f -> registry.motion(AnglerFishController.class, () -> new AnglerFishController(rom))
                        .advance(f));
        registry.registerTick(
                ENTITY_CUE_BALL,
                EntityTickStage.PHASE_1_BOSS_DOORWAY,
                f -> f.slotFrame().entity().sourceLoadOrder() < 0 || MoldormHandler.moveLinkInsideArena(f));
        registry.registerTick(ENTITY_CUE_BALL, EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES, f -> registry.motion(
                        CueBallController.class, () -> new CueBallController(rom))
                .advance(f));
    }

    public static void install(
            EntityHandlerRegistry registry, GenieEntityController genie, SlimeEyeController slimeEye) {
        for (var installer : INSTALLERS) installer.accept(registry);
        SlimeEyeHandler.install(registry, slimeEye);
        GenieHandler.install(registry, genie);
    }
}
