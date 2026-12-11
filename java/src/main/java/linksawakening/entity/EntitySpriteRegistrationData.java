package linksawakening.entity;

import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_ANTI_FAIRY;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_ARMOS_KNIGHT;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_ARMOS_STATUE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_ARROW;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_BEETLE_SPAWNER;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_BIG_FAIRY;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_BLOOPER;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_BOMB;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_BOMBER;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_BOOMERANG;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_BOO_BUDDY;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_BOULDERS;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_BOUNCING_BOMBITE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_BOW_WOW;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_BUSH_CRAWLER;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_BUTTERFLY;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_BUZZ_BLOB;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_CHEEP_CHEEP_JUMPING;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_CHEST_WITH_ITEM;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_COLOR_GHOUL_BLUE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_COLOR_GHOUL_RED;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_COLOR_GUARDIAN_BLUE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_COLOR_GUARDIAN_RED;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_CROW;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_CRYSTAL_SWITCH;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_CUCCO;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_DOG;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_DROPPABLE_ARROWS;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_DROPPABLE_BOMBS;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_DROPPABLE_FAIRY;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_DROPPABLE_HEART;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_DROPPABLE_MAGIC_POWDER;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_DROPPABLE_RUPEE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_DROPPABLE_SECRET_SEASHELL;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_FISH;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_FLOATING_ITEM;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_FLOATING_ITEM_2;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_FLYING_HOPPER_BOMBS;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_GEL;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_GHINI;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_GIANT_GHINI;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_GIANT_GOPONGA_FLOWER;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_GIBDO;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_GOOMBA;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_GOPONGA_FLOWER;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_GOPONGA_FLOWER_PROJECTILE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_GRANDPA_ULRIRA;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_GUARDIAN_ACORN;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_HARDHAT_BEETLE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_HEART_CONTAINER;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_HEART_PIECE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_HIDING_GHINI;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_HIDING_SLIME_KEY;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_HIDING_ZOL;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_HINOX;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_HOOKSHOT_CHAIN;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_HOPPER;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_INSTRUMENT_OF_THE_SIRENS;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_IRON_MASK;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_IRON_MASKS_MASK;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_KEESE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_KEY_DROP_POINT;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_KID_70;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_KID_71;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_KID_72;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_KID_73;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_KNIGHT;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_LASER;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_LASER_BEAM;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_LEEVER;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_LIFTABLE_ROCK;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_LIKE_LIKE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_MADAM_MEOWMEOW;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_MAD_BOMBER;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_MAGIC_POWDER_SPRINKLE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_MAGIC_ROD_FIREBALL;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_MARIN;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_MARIN_AT_TAL_TAL_HEIGHTS;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_MARIN_AT_THE_SHORE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_MASKED_MIMIC_GORIYA;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_MIMIC;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_MINI_MOLDORM;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_MOBLIN;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_MOBLIN_ARROW;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_MOBLIN_SWORD;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_MOLDORM;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_MOVING_BLOCK_BOTTOM_RIGHT;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_MOVING_BLOCK_LEFT_TOP;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_MOVING_BLOCK_MOVER;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_MUSICAL_NOTE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_OCTOROK;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_OCTOROK_ROCK;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_PAIRODD;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_PAIRODD_PROJECTILE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_PEAHAT;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_PIECE_OF_POWER;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_PINCER;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_PIRANHA_PLANT;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_POKEY;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_POLS_VOICE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_RICHARD;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_RICHARD_FROG;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_ROLLING_BONES;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_ROLLING_BONES_BAR;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_ROTOSWITCH_BLUE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_ROTOSWITCH_RED;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_SAND_CRAB;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_SIDE_VIEW_PLATFORM_HORIZONTAL;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_SIDE_VIEW_PLATFORM_VERTICAL;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_SLEEPY_TOADSTOOL;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_SNAKE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_SPARK_CLOCKWISE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_SPARK_COUNTER_CLOCKWISE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_SPIKED_BEETLE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_SPIKE_TRAP;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_STALFOS_AGGRESSIVE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_STALFOS_EVASIVE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_STAR;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_SWORD_BEAM;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_SWORD_SHIELD_PICKUP;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_TARIN;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_TEKTITE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_TELEPHONE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_THREE_OF_A_KIND;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_THWIMP;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_TIMER_BOMBITE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_URCHIN;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_WATER_TEKTITE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_WINGED_OCTOROK;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_WITCH;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_WITCH_RAT;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_WIZROBE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_WIZROBE_PROJECTILE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_YIP_YIP;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_ZOL;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_ZOMBIE;
import static linksawakening.entity.EntitySpriteHandlerCatalog.ENTITY_ZORA;

import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.EntityRoomLoader;

/** Immutable family registration recipes. Lookup preserves contextual priority and all map selector branches. */
final class EntitySpriteRegistrationData {
    /** ZoraSpriteVariants at $18:$49C0. */
    private static final RomAddress AQUATIC_ZORA_SPRITE_VARIANTS = RomSymbols.ZoraSpriteVariants;
    /** SandCrabSpriteVariants at $15:$7320. */
    private static final RomAddress AQUATIC_SAND_CRAB_SPRITE_VARIANTS = RomSymbols.SandCrabSpriteVariants;
    /** BlooperSpriteVariants at $07:$5BF1. */
    private static final RomAddress AQUATIC_BLOOPER_SPRITE_VARIANTS = RomSymbols.BlooperSpriteVariants;
    /** WaterTektiteSpriteVariants at $07:$752D. */
    private static final RomAddress AQUATIC_WATER_TEKTITE_SPRITE_VARIANTS = RomSymbols.WaterTektiteSpriteVariants;

    /** HardHatBeetleCaveBSpriteVariants from azle.sym. */
    private static final RomAddress ARMOREDENEMY_HARD_HAT_BEETLE_CAVE_BSPRITE_VARIANTS =
            RomSymbols.HardHatBeetleCaveBSpriteVariants;
    /** HardHatBeetleSpriteVariants from azle.sym. */
    private static final RomAddress ARMOREDENEMY_HARD_HAT_BEETLE_SPRITE_VARIANTS =
            RomSymbols.HardHatBeetleSpriteVariants;
    /** SpikedBeetle2SpriteVariants from azle.sym. */
    private static final RomAddress ARMOREDENEMY_SPIKED_BEETLE2_SPRITE_VARIANTS =
            RomSymbols.SpikedBeetle2SpriteVariants;
    /** SpikedBeetle1SpriteVariants from azle.sym. */
    private static final RomAddress ARMOREDENEMY_SPIKED_BEETLE1_SPRITE_VARIANTS =
            RomSymbols.SpikedBeetle1SpriteVariants;

    /** MoblinSpriteVariants at $03:$5917. */
    private static final RomAddress ARMOREDENEMY_MOBLIN_SPRITE_VARIANTS = RomSymbols.MoblinSpriteVariants;
    /** Data_018_77ED at $18:$77ED. */
    private static final RomAddress ARMOREDENEMY_DATA_018_77ED = RomSymbols.Data_018_77ED;
    /** MadBomberSpriteVariants at $06:$4126. */
    private static final RomAddress ARMOREDENEMY_MAD_BOMBER_SPRITE_VARIANTS = RomSymbols.MadBomberSpriteVariants;
    /** EntityArrowSpriteVariants at $03:$6BC6. */
    private static final RomAddress ARMOREDENEMY_ENTITY_ARROW_SPRITE_VARIANTS = RomSymbols.EntityArrowSpriteVariants;
    /** ArmosStatueSpriteVariants at $06:$7446. */
    private static final RomAddress ARMOREDENEMY_ARMOS_STATUE_SPRITE_VARIANTS = RomSymbols.ArmosStatueSpriteVariants;
    /** IronMasksMaskSpriteVariants at $03:$5B80. */
    private static final RomAddress ARMOREDENEMY_IRON_MASKS_MASK_SPRITE_VARIANTS =
            RomSymbols.IronMasksMaskSpriteVariants;

    private static final int BOSS_MAP_TURTLE_ROCK = 0x07;
    private static final int BOSS_MAP_EAGLES_TOWER = 0x06;
    /** Data_006_527A, Data_006_523A and Data_006_51FA select the dungeon Hinox palette lists. */
    private static final RomAddress BOSS_TURTLE_ROCK_HINOX = RomSymbols.Data_006_527A;

    private static final RomAddress BOSS_EAGLES_TOWER_HINOX = RomSymbols.Data_006_523A;
    private static final RomAddress BOSS_DEFAULT_HINOX = RomSymbols.Data_006_51FA;

    /** Data_006_6E1E at $06:$6E1E. */
    private static final RomAddress BOSS_DATA_006_6E1E = RomSymbols.Data_006_6E1E;
    /** ThreeOfAKindSpriteVariants at $06:$4911. */
    private static final RomAddress BOSS_THREE_OF_AKIND_SPRITE_VARIANTS = RomSymbols.ThreeOfAKindSpriteVariants;
    /** Data_006_5523 at $06:$5523. */
    private static final RomAddress BOSS_DATA_006_5523 = RomSymbols.Data_006_5523;

    /** CuccoSpriteVariants at $05:$4514. */
    private static final RomAddress COMPANION_CUCCO_SPRITE_VARIANTS = RomSymbols.CuccoSpriteVariants;
    /** BowWowAtHomeSpriteVariants at $05:$4000. */
    private static final RomAddress COMPANION_BOW_WOW_AT_HOME_SPRITE_VARIANTS = RomSymbols.BowWowAtHomeSpriteVariants;
    /** DogSpriteVariants at $19:$48CA. */
    private static final RomAddress COMPANION_DOG_SPRITE_VARIANTS = RomSymbols.DogSpriteVariants;
    /** ButterflyOAMAttributes at $06:$6BBD. */
    private static final RomAddress COMPANION_BUTTERFLY_OAMATTRIBUTES = RomSymbols.ButterflyOAMAttributes;

    /** LiftableStatueSpriteRect_BottleGrotto from azle.sym. */
    private static final RomAddress CONTEXTUALOBJECT_LIFTABLE_STATUE_SPRITE_RECT_BOTTLE_GROTTO =
            RomSymbols.LiftableStatueSpriteRect_BottleGrotto;
    /** LiftableStatueSpriteRect from azle.sym. */
    private static final RomAddress CONTEXTUALOBJECT_LIFTABLE_STATUE_SPRITE_RECT = RomSymbols.LiftableStatueSpriteRect;

    /** KeeseCaveBSpriteVariants from azle.sym. */
    private static final RomAddress DUNGEONCREATURE_KEESE_CAVE_BSPRITE_VARIANTS = RomSymbols.KeeseCaveBSpriteVariants;
    /** KeeseSpriteVariants from azle.sym. */
    private static final RomAddress DUNGEONCREATURE_KEESE_SPRITE_VARIANTS = RomSymbols.KeeseSpriteVariants;
    /** BouncingBombiteEntityHandler from azle.sym. */
    private static final RomAddress DUNGEONCREATURE_BOUNCING_BOMBITE_ENTITY_HANDLER =
            RomSymbols.BouncingBombiteEntityHandler;
    /** BouncingBombite1SpriteVariants from azle.sym. */
    private static final RomAddress DUNGEONCREATURE_BOUNCING_BOMBITE1_SPRITE_VARIANTS =
            RomSymbols.BouncingBombite1SpriteVariants;
    /** Bombite2SpriteVariants from azle.sym. */
    private static final RomAddress DUNGEONCREATURE_BOMBITE2_SPRITE_VARIANTS = RomSymbols.Bombite2SpriteVariants;
    /** Bombite1SpriteVariants from azle.sym. */
    private static final RomAddress DUNGEONCREATURE_BOMBITE1_SPRITE_VARIANTS = RomSymbols.Bombite1SpriteVariants;

    /** SnakeSpriteVariants at $07:$683E. */
    private static final RomAddress DUNGEONCREATURE_SNAKE_SPRITE_VARIANTS = RomSymbols.SnakeSpriteVariants;
    /** WizrobeSpriteVariants at $06:$7604. */
    private static final RomAddress DUNGEONCREATURE_WIZROBE_SPRITE_VARIANTS = RomSymbols.WizrobeSpriteVariants;
    /** WizrobeProjectileSpriteVariants at $06:$65E1. */
    private static final RomAddress DUNGEONCREATURE_WIZROBE_PROJECTILE_SPRITE_VARIANTS =
            RomSymbols.WizrobeProjectileSpriteVariants;
    /** MimicSpriteVariants at $19:$6A8D. */
    private static final RomAddress DUNGEONCREATURE_MIMIC_SPRITE_VARIANTS = RomSymbols.MimicSpriteVariants;
    /** MiniMoldormSpriteVariants at $04:$5A49. */
    private static final RomAddress DUNGEONCREATURE_MINI_MOLDORM_SPRITE_VARIANTS = RomSymbols.MiniMoldormSpriteVariants;
    /** LikeLikeSpriteVariants at $06:$7DD4. */
    private static final RomAddress DUNGEONCREATURE_LIKE_LIKE_SPRITE_VARIANTS = RomSymbols.LikeLikeSpriteVariants;
    /** PolsVoiceSpriteVariants at $06:$7373. */
    private static final RomAddress DUNGEONCREATURE_POLS_VOICE_SPRITE_VARIANTS = RomSymbols.PolsVoiceSpriteVariants;
    /** PairoddSpriteVariants at $04:$5DD1. */
    private static final RomAddress DUNGEONCREATURE_PAIRODD_SPRITE_VARIANTS = RomSymbols.PairoddSpriteVariants;
    /** PairoddProjectileSpriteVariants at $04:$5EF4. */
    private static final RomAddress DUNGEONCREATURE_PAIRODD_PROJECTILE_SPRITE_VARIANTS =
            RomSymbols.PairoddProjectileSpriteVariants;

    /** Data_015_4A15 at $15:$4A15. */
    private static final RomAddress HAZARD_DATA_015_4A15 = RomSymbols.Data_015_4A15;
    /** MaskedMimicGoriyaSpriteVariants at $19:$4796. */
    private static final RomAddress HAZARD_MASKED_MIMIC_GORIYA_SPRITE_VARIANTS =
            RomSymbols.MaskedMimicGoriyaSpriteVariants;
    /** AntiFairySpriteVariants at $06:$786E. */
    private static final RomAddress HAZARD_ANTI_FAIRY_SPRITE_VARIANTS = RomSymbols.AntiFairySpriteVariants;
    /** SparkSpriteVariants at $06:$6615. */
    private static final RomAddress HAZARD_SPARK_SPRITE_VARIANTS = RomSymbols.SparkSpriteVariants;
    /** LaserSpriteVariants at $04:$6C2D. */
    private static final RomAddress HAZARD_LASER_SPRITE_VARIANTS = RomSymbols.LaserSpriteVariants;
    /** SpikeTrapSpriteVariants at $06:$74FA. */
    private static final RomAddress HAZARD_SPIKE_TRAP_SPRITE_VARIANTS = RomSymbols.SpikeTrapSpriteVariants;
    // Thwomp body rectangle Data_019_5768 at $19:5768.
    private static final RomAddress THWOMP_BODY = RomSymbols.Data_019_5768;
    // ThwimpSpriteVariants, azle.sym 19:56BD.
    private static final RomAddress HAZARD_THWIMP_SPRITE_VARIANTS = RomSymbols.ThwimpSpriteVariants;

    /** CrowSpriteVariants at $06:$5C89. */
    private static final RomAddress OVERWORLDCREATURE_CROW_SPRITE_VARIANTS = RomSymbols.CrowSpriteVariants;
    /** BuzzBlobSpriteVariants at $18:$7729. */
    private static final RomAddress OVERWORLDCREATURE_BUZZ_BLOB_SPRITE_VARIANTS = RomSymbols.BuzzBlobSpriteVariants;
    /** OctorokSpriteVariants at $03:$57FB. */
    private static final RomAddress OVERWORLDCREATURE_OCTOROK_SPRITE_VARIANTS = RomSymbols.OctorokSpriteVariants;
    /** OctorokRockSpriteVariants at $03:$6A1E. */
    private static final RomAddress OVERWORLDCREATURE_OCTOROK_ROCK_SPRITE_VARIANTS =
            RomSymbols.OctorokRockSpriteVariants;
    /** TektiteSpriteVariants at $06:$78B7. */
    private static final RomAddress OVERWORLDCREATURE_TEKTITE_SPRITE_VARIANTS = RomSymbols.TektiteSpriteVariants;
    /** LeeverSpriteVariants at $04:$7EE5. */
    private static final RomAddress OVERWORLDCREATURE_LEEVER_SPRITE_VARIANTS = RomSymbols.LeeverSpriteVariants;
    /** WingedOctorokSpriteVariants at $07:$562D. */
    private static final RomAddress OVERWORLDCREATURE_WINGED_OCTOROK_SPRITE_VARIANTS =
            RomSymbols.WingedOctorokSpriteVariants;
    /** PincerSpriteVariants at $07:$542B. */
    private static final RomAddress OVERWORLDCREATURE_PINCER_SPRITE_VARIANTS = RomSymbols.PincerSpriteVariants;
    /** PeaHatSpriteVariants at $07:$6701. */
    private static final RomAddress OVERWORLDCREATURE_PEA_HAT_SPRITE_VARIANTS = RomSymbols.PeaHatSpriteVariants;

    /** SirensInstrument2SpriteVariants at $03:$5D83. */
    private static final RomAddress PICKUP_SIRENS_INSTRUMENT2_SPRITE_VARIANTS =
            RomSymbols.SirensInstrument2SpriteVariants;
    /** DroppableHeartSprite at $03:$5D36. */
    private static final RomAddress PICKUP_DROPPABLE_HEART_SPRITE = RomSymbols.DroppableHeartSprite;
    /** DroppableRupeeSprite at $03:$609C. */
    private static final RomAddress PICKUP_DROPPABLE_RUPEE_SPRITE = RomSymbols.DroppableRupeeSprite;
    /** data_003_6157 at $03:$6157. */
    private static final RomAddress PICKUP_DATA_003_6157 = RomSymbols.data_003_6157;
    /** KeyDropSpriteTable at $03:$5C78. */
    private static final RomAddress PICKUP_KEY_DROP_SPRITE_TABLE = RomSymbols.KeyDropSpriteTable;
    /** Data_003_5B95 at $03:$5B95. */
    private static final RomAddress PICKUP_DATA_003_5B95 = RomSymbols.Data_003_5B95;
    /** PieceOfPowerSpriteVariants at $03:$5B65. */
    private static final RomAddress PICKUP_PIECE_OF_POWER_SPRITE_VARIANTS = RomSymbols.PieceOfPowerSpriteVariants;
    /** Data_003_5B5B at $03:$5B5B. */
    private static final RomAddress PICKUP_DATA_003_5B5B = RomSymbols.Data_003_5B5B;
    /** HeartPieceEntitySprite at $03:$5A4D. */
    private static final RomAddress PICKUP_HEART_PIECE_ENTITY_SPRITE = RomSymbols.HeartPieceEntitySprite;
    /** Entity13Handler at $03:$59D8. */
    private static final RomAddress PICKUP_ENTITY13_HANDLER = RomSymbols.Entity13Handler;
    /** DroppableArrowSprite at $03:$6079. */
    private static final RomAddress PICKUP_DROPPABLE_ARROW_SPRITE = RomSymbols.DroppableArrowSprite;
    /** DroppableBombsSprite at $03:$5FC0. */
    private static final RomAddress PICKUP_DROPPABLE_BOMBS_SPRITE = RomSymbols.DroppableBombsSprite;
    /** SleepyToadstoolSprite at $03:$5D47. */
    private static final RomAddress PICKUP_SLEEPY_TOADSTOOL_SPRITE = RomSymbols.SleepyToadstoolSprite;
    /** DroppableMagicPowderSprite at $03:$6055. */
    private static final RomAddress PICKUP_DROPPABLE_MAGIC_POWDER_SPRITE = RomSymbols.DroppableMagicPowderSprite;
    /** HidingSlimeKeySprite at $03:$5FFB. */
    private static final RomAddress PICKUP_HIDING_SLIME_KEY_SPRITE = RomSymbols.HidingSlimeKeySprite;
    /** DroppableSeashellSprite at $03:$5FD1. */
    private static final RomAddress PICKUP_DROPPABLE_SEASHELL_SPRITE = RomSymbols.DroppableSeashellSprite;

    /** BushcrawlerIndoorSpriteVariants from azle.sym. */
    private static final RomAddress PLANT_BUSHCRAWLER_INDOOR_SPRITE_VARIANTS =
            RomSymbols.BushcrawlerIndoorSpriteVariants;
    /** BushcrawlerOutdoorSpriteVariants from azle.sym. */
    private static final RomAddress PLANT_BUSHCRAWLER_OUTDOOR_SPRITE_VARIANTS =
            RomSymbols.BushcrawlerOutdoorSpriteVariants;

    /** GopongaFlowerSpriteVariants at $06:$63F4. */
    private static final RomAddress PLANT_GOPONGA_FLOWER_SPRITE_VARIANTS = RomSymbols.GopongaFlowerSpriteVariants;
    /** Data_006_6316 at $06:$6316. */
    private static final RomAddress PLANT_DATA_006_6316 = RomSymbols.Data_006_6316;
    /** GopongaFlowerProjectileSpriteList at $06:$638F. */
    private static final RomAddress PLANT_GOPONGA_FLOWER_PROJECTILE_SPRITE_LIST =
            RomSymbols.GopongaFlowerProjectileSpriteList;
    /** Data_036_6FC2 at $36:$6FC2. */
    private static final RomAddress PLANT_DATA_036_6FC2 = RomSymbols.Data_036_6FC2;

    /** EntityArrowSpriteVariants at $03:$6BC6. */
    private static final RomAddress PLAYERPROJECTILE_ENTITY_ARROW_SPRITE_VARIANTS =
            RomSymbols.EntityArrowSpriteVariants;
    /** BoomerangSpriteVariants at $19:$4451. */
    private static final RomAddress PLAYERPROJECTILE_BOOMERANG_SPRITE_VARIANTS = RomSymbols.BoomerangSpriteVariants;
    /** MagicRodFireballSpriteVariants at $03:$69AA. */
    private static final RomAddress PLAYERPROJECTILE_MAGIC_ROD_FIREBALL_SPRITE_VARIANTS =
            RomSymbols.MagicRodFireballSpriteVariants;
    /** Data_018_7ABA at $18:$7ABA. */
    private static final RomAddress PLAYERPROJECTILE_DATA_018_7ABA = RomSymbols.Data_018_7ABA;
    /** MusicalNoteEntityHandler at $05:$7EF8. */
    private static final RomAddress PLAYERPROJECTILE_MUSICAL_NOTE_ENTITY_HANDLER = RomSymbols.MusicalNoteEntityHandler;
    /** Data_019_44FC at $19:$44FC. */
    private static final RomAddress PLAYERPROJECTILE_DATA_019_44FC = RomSymbols.Data_019_44FC;

    /** OwlStatueSpriteVariants at $18:$5DF7. */
    private static final RomAddress ROOMOBJECT_OWL_STATUE_SPRITE_VARIANTS = RomSymbols.OwlStatueSpriteVariants;
    /** ChestItemSpriteTable at $07:$7B57. */
    private static final RomAddress ROOMOBJECT_CHEST_ITEM_SPRITE_TABLE = RomSymbols.ChestItemSpriteTable;
    /** Unknown011SpriteVariants at $03:$5235. */
    private static final RomAddress ROOMOBJECT_UNKNOWN011_SPRITE_VARIANTS = RomSymbols.Unknown011SpriteVariants;
    /** CrystalSwitchSpriteVariants at $15:$4320. */
    private static final RomAddress ROOMOBJECT_CRYSTAL_SWITCH_SPRITE_VARIANTS = RomSymbols.CrystalSwitchSpriteVariants;

    /** GoombaSpriteVariants at $07:$65CE. */
    private static final RomAddress SIDEVIEW_GOOMBA_SPRITE_VARIANTS = RomSymbols.GoombaSpriteVariants;
    /** Data_007_6348 used by both autonomous side-view platforms. */
    private static final RomAddress SIDEVIEW_AUTOMATIC_PLATFORM_OAM = RomSymbols.Data_007_6348;

    /** ZolSpriteVariants at $06:$7C09. */
    private static final RomAddress SLIMEENEMY_ZOL_SPRITE_VARIANTS = RomSymbols.ZolSpriteVariants;
    /** GelSpriteVariants at $06:$7BFA. */
    private static final RomAddress SLIMEENEMY_GEL_SPRITE_VARIANTS = RomSymbols.GelSpriteVariants;
    /** StarSpriteVariants at $07:$7247. */
    private static final RomAddress SLIMEENEMY_STAR_SPRITE_VARIANTS = RomSymbols.StarSpriteVariants;

    /** GibdoTurtleRockSpriteVariants from azle.sym. */
    private static final RomAddress UNDEADENEMY_GIBDO_TURTLE_ROCK_SPRITE_VARIANTS =
            RomSymbols.GibdoTurtleRockSpriteVariants;
    /** GibdoSpriteVariants from azle.sym. */
    private static final RomAddress UNDEADENEMY_GIBDO_SPRITE_VARIANTS = RomSymbols.GibdoSpriteVariants;

    /** ZombieSpriteVariants at $18:$63F8. */
    private static final RomAddress UNDEADENEMY_ZOMBIE_SPRITE_VARIANTS = RomSymbols.ZombieSpriteVariants;
    /** BooBuddyEntityHandler at $06:$79A9. */
    private static final RomAddress UNDEADENEMY_BOO_BUDDY_ENTITY_HANDLER = RomSymbols.BooBuddyEntityHandler;
    /** StalfosAggressiveSpriteVariants at $06:$4AA8. */
    private static final RomAddress UNDEADENEMY_STALFOS_AGGRESSIVE_SPRITE_VARIANTS =
            RomSymbols.StalfosAggressiveSpriteVariants;
    /** StalfosEvasive2SpriteVariants at $15:$4E7D. */
    private static final RomAddress UNDEADENEMY_STALFOS_EVASIVE2_SPRITE_VARIANTS =
            RomSymbols.StalfosEvasive2SpriteVariants;
    /** GhiniSpriteVariants at $04:$5BFC. */
    private static final RomAddress UNDEADENEMY_GHINI_SPRITE_VARIANTS = RomSymbols.GhiniSpriteVariants;
    /** GiantGhiniSpriteRectVariants at $04:$5D26. */
    private static final RomAddress UNDEADENEMY_GIANT_GHINI_SPRITE_RECT_VARIANTS =
            RomSymbols.GiantGhiniSpriteRectVariants;

    /** Kid72SpriteVariants from azle.sym. */
    private static final RomAddress VILLAGENPC_KID72_SPRITE_VARIANTS = RomSymbols.Kid72SpriteVariants;

    /** WitchRatSpriteVariants at $15:$788D. */
    private static final RomAddress VILLAGENPC_WITCH_RAT_SPRITE_VARIANTS = RomSymbols.WitchRatSpriteVariants;
    /** Data_005_4780 at $05:$4780. */
    private static final RomAddress VILLAGENPC_DATA_005_4780 = RomSymbols.Data_005_4780;
    /** MarinIndoorSpriteVariants at $05:$4E0A. */
    private static final RomAddress VILLAGENPC_MARIN_INDOOR_SPRITE_VARIANTS = RomSymbols.MarinIndoorSpriteVariants;
    /** MarinCreditsSpriteVariants at $05:$4E2A. */
    private static final RomAddress VILLAGENPC_MARIN_CREDITS_SPRITE_VARIANTS = RomSymbols.MarinCreditsSpriteVariants;
    /** Tarin3SpriteVariants at $05:$4932. */
    private static final RomAddress VILLAGENPC_TARIN3_SPRITE_VARIANTS = RomSymbols.Tarin3SpriteVariants;
    /** Tarin1SpriteVariants at $05:$4912. */
    private static final RomAddress VILLAGENPC_TARIN1_SPRITE_VARIANTS = RomSymbols.Tarin1SpriteVariants;
    /** MarinAtTalTalAndInStoreSpriteVariants at $18:$5EB7. */
    private static final RomAddress VILLAGENPC_MARIN_AT_TAL_TAL_AND_IN_STORE_SPRITE_VARIANTS =
            RomSymbols.MarinAtTalTalAndInStoreSpriteVariants;
    /** Kid71SpriteVariants at $06:$604D. */
    private static final RomAddress VILLAGENPC_KID71_SPRITE_VARIANTS = RomSymbols.Kid71SpriteVariants;
    /** MadamMeowMeowSpriteVariants at $06:$5B56. */
    private static final RomAddress VILLAGENPC_MADAM_MEOW_MEOW_SPRITE_VARIANTS = RomSymbols.MadamMeowMeowSpriteVariants;
    /** Data_006_5C51 at $06:$5C51. */
    private static final RomAddress VILLAGENPC_DATA_006_5C51 = RomSymbols.Data_006_5C51;

    private static final int[] MAPS = {-1, 1, 3, 6, 7, 10, 22, 31, 128, 129, 130, 131};
    private static final EntitySpriteRegistrationData INSTANCE = new EntitySpriteRegistrationData();
    private final EntitySpriteRecipe[][][] recipes;

    // Indexes private tables built from the same enum; ordinals are never persisted or used as ROM bytes.
    @SuppressWarnings("EnumOrdinal")
    private EntitySpriteRegistrationData() {
        var rooms = EntityRoomLoader.RoomTable.values();
        recipes = new EntitySpriteRecipe[rooms.length][MAPS.length][256];
        for (var room : rooms)
            for (int map = 0; map < MAPS.length; map++)
                for (int entity = 0; entity < 256; entity++)
                    recipes[room.ordinal()][map][entity] = select(entity, room, MAPS[map]);
    }

    static EntitySpriteRegistrationData instance() {
        return INSTANCE;
    }

    // Indexes private tables built from the same enum; ordinals are never persisted or used as ROM bytes.
    @SuppressWarnings("EnumOrdinal")
    EntitySpriteRecipe lookup(int entityType, EntityRoomLoader.RoomTable roomTable, int mapId) {
        if ((entityType & ~255) != 0)
            throw new IllegalArgumentException("Entity type must be an unsigned byte: " + entityType);
        if (roomTable == null) throw new IllegalArgumentException("Room entity table cannot be null");
        int map =
                switch (mapId) {
                    case 1 -> 1;
                    case 3 -> 2;
                    case 6 -> 3;
                    case 7 -> 4;
                    case 10 -> 5;
                    case 22 -> 6;
                    case 31 -> 7;
                    default -> mapId < 0 ? 0 : 8 + (mapId & 3);
                };
        return recipes[roomTable.ordinal()][map][entityType];
    }

    private static EntitySpriteRecipe aquaticLookup(int entityType) {
        if (entityType == ENTITY_CHEEP_CHEEP_JUMPING) {
            var table = RomSymbols.CheepCheepSpriteVariants;
            return EntitySpriteRecipe.pair(entityType, table.bank(), table.address(), 4, 0);
        }
        if (entityType == ENTITY_ZORA) {
            return EntitySpriteRecipe.pair(
                    entityType, AQUATIC_ZORA_SPRITE_VARIANTS.bank(), AQUATIC_ZORA_SPRITE_VARIANTS.address(), 5, 0);
        }
        if (entityType == ENTITY_SAND_CRAB) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    AQUATIC_SAND_CRAB_SPRITE_VARIANTS.bank(),
                    AQUATIC_SAND_CRAB_SPRITE_VARIANTS.address(),
                    2,
                    0);
        }
        if (entityType == ENTITY_URCHIN) {
            return EntitySpriteRecipe.special(EntitySpriteRecipe.Kind.URCHIN, entityType);
        }
        if (entityType == ENTITY_BLOOPER) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    AQUATIC_BLOOPER_SPRITE_VARIANTS.bank(),
                    AQUATIC_BLOOPER_SPRITE_VARIANTS.address(),
                    2,
                    0);
        }
        if (entityType == ENTITY_WATER_TEKTITE) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    AQUATIC_WATER_TEKTITE_SPRITE_VARIANTS.bank(),
                    AQUATIC_WATER_TEKTITE_SPRITE_VARIANTS.address(),
                    2,
                    0);
        }
        if (entityType == ENTITY_FISH) {
            return EntitySpriteRecipe.special(EntitySpriteRecipe.Kind.FISH, entityType);
        }
        return EntitySpriteRecipe.NO_MATCH;
    }

    private static EntitySpriteRecipe armoredEnemyLookup(int entityType, int mapId) {
        if (entityType == ENTITY_MOBLIN) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    ARMOREDENEMY_MOBLIN_SPRITE_VARIANTS.bank(),
                    ARMOREDENEMY_MOBLIN_SPRITE_VARIANTS.address(),
                    8,
                    0);
        }
        if (entityType == ENTITY_IRON_MASK) {
            return EntitySpriteRecipe.special(EntitySpriteRecipe.Kind.IRON_MASK, entityType);
        }
        if (entityType == ENTITY_BOMBER) {
            return EntitySpriteRecipe.rectangle(
                    entityType, ARMOREDENEMY_DATA_018_77ED.bank(), ARMOREDENEMY_DATA_018_77ED.address(), 4, 3, 0);
        }
        if (entityType == ENTITY_KNIGHT) {
            // KnightSpriteVariants, bank $04.
            var table = RomSymbols.KnightSpriteVariants;
            return EntitySpriteRecipe.pair(entityType, table.bank(), table.address(), 3, 0);
        }
        if (entityType == ENTITY_MAD_BOMBER) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    ARMOREDENEMY_MAD_BOMBER_SPRITE_VARIANTS.bank(),
                    ARMOREDENEMY_MAD_BOMBER_SPRITE_VARIANTS.address(),
                    5,
                    0);
        }
        if (entityType == ENTITY_MOBLIN_SWORD) {
            return EntitySpriteRecipe.special(EntitySpriteRecipe.Kind.MOBLIN_SWORD, entityType);
        }
        if (entityType == ENTITY_MOBLIN_ARROW) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    ARMOREDENEMY_ENTITY_ARROW_SPRITE_VARIANTS.bank(),
                    ARMOREDENEMY_ENTITY_ARROW_SPRITE_VARIANTS.address(),
                    4,
                    0);
        }
        if (entityType == ENTITY_ARMOS_STATUE) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    ARMOREDENEMY_ARMOS_STATUE_SPRITE_VARIANTS.bank(),
                    ARMOREDENEMY_ARMOS_STATUE_SPRITE_VARIANTS.address(),
                    2,
                    0);
        }
        if (entityType == ENTITY_HARDHAT_BEETLE) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    ARMOREDENEMY_HARD_HAT_BEETLE_CAVE_BSPRITE_VARIANTS.bank(),
                    mapId == 0x0A
                            ? ARMOREDENEMY_HARD_HAT_BEETLE_CAVE_BSPRITE_VARIANTS.address()
                            : ARMOREDENEMY_HARD_HAT_BEETLE_SPRITE_VARIANTS.address(),
                    2,
                    0);
        }
        if (entityType == ENTITY_SPIKED_BEETLE) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    ARMOREDENEMY_SPIKED_BEETLE2_SPRITE_VARIANTS.bank(),
                    mapId == 0x03
                            ? ARMOREDENEMY_SPIKED_BEETLE2_SPRITE_VARIANTS.address()
                            : ARMOREDENEMY_SPIKED_BEETLE1_SPRITE_VARIANTS.address(),
                    4,
                    0);
        }
        if (entityType == ENTITY_IRON_MASKS_MASK) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    ARMOREDENEMY_IRON_MASKS_MASK_SPRITE_VARIANTS.bank(),
                    ARMOREDENEMY_IRON_MASKS_MASK_SPRITE_VARIANTS.address(),
                    2,
                    0);
        }
        return EntitySpriteRecipe.NO_MATCH;
    }

    private static EntitySpriteRecipe bossLookup(int entityType, int mapId) {
        if (entityType == 0x5C) {
            var table = RomSymbols.Data_004_4281;
            return EntitySpriteRecipe.rectangle(entityType, table.bank(), table.address(), 3, 4, 0);
        }
        if (entityType == 0x5B) return EntitySpriteRecipe.special(EntitySpriteRecipe.Kind.SLIME_EYE, entityType);
        if (entityType == ENTITY_MOLDORM) {
            return EntitySpriteRecipe.special(EntitySpriteRecipe.Kind.MOLDORM, entityType);
        }
        if (entityType == ENTITY_ROLLING_BONES) {
            return EntitySpriteRecipe.rectangle(
                    entityType, BOSS_DATA_006_6E1E.bank(), BOSS_DATA_006_6E1E.address(), 6, 4, 0);
        }
        if (entityType == ENTITY_ROLLING_BONES_BAR) {
            return EntitySpriteRecipe.special(EntitySpriteRecipe.Kind.ROLLING_BAR, entityType);
        }
        if (entityType == ENTITY_THREE_OF_A_KIND) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    BOSS_THREE_OF_AKIND_SPRITE_VARIANTS.bank(),
                    BOSS_THREE_OF_AKIND_SPRITE_VARIANTS.address(),
                    8,
                    0);
        }
        if (entityType == ENTITY_ARMOS_KNIGHT) {
            return EntitySpriteRecipe.rectangle(
                    entityType, BOSS_DATA_006_5523.bank(), BOSS_DATA_006_5523.address(), 4, 8, 0);
        }
        if (entityType == 0x5E) {
            var table = RomSymbols.Data_005_7B55;
            return EntitySpriteRecipe.rectangle(entityType, table.bank(), table.address(), 6, 6, 0);
        }
        if (entityType == 0x65) {
            var table = RomSymbols.Data_005_579C;
            return EntitySpriteRecipe.rectangle(entityType, table.bank(), table.address(), 1, 19, 0);
        }
        if (entityType == 0x63) {
            var table = RomSymbols.EvilEagle1SpriteVariants;
            return EntitySpriteRecipe.pair(entityType, table.bank(), table.address(), 2, 0);
        }
        if (entityType == 0xBC) {
            var table = RomSymbols.Data_018_715D;
            return EntitySpriteRecipe.rectangle(entityType, table.bank(), table.address(), 3, 3, 0);
        }
        if (entityType == 0x5A) {
            var table = RomSymbols.Data_004_538F;
            return EntitySpriteRecipe.rectangle(entityType, table.bank(), table.address(), 5, 8, 0);
        }
        if (entityType == 0x92) {
            var table = RomSymbols.Data_006_4727;
            return EntitySpriteRecipe.rectangle(entityType, table.bank(), table.address(), 4, 4, 0);
        }
        if (entityType == 0x8E) {
            var table = RomSymbols.Data_006_4D64;
            return EntitySpriteRecipe.rectangle(entityType, table.bank(), table.address(), 8, 8, 0);
        }
        if (entityType == ENTITY_HINOX) {
            int address = mapId == BOSS_MAP_TURTLE_ROCK
                    ? BOSS_TURTLE_ROCK_HINOX.address()
                    : mapId == BOSS_MAP_EAGLES_TOWER ? BOSS_EAGLES_TOWER_HINOX.address() : BOSS_DEFAULT_HINOX.address();
            return EntitySpriteRecipe.rectangle(entityType, 0x06, address, 4, 8, 0);
        }
        return EntitySpriteRecipe.NO_MATCH;
    }

    private static EntitySpriteRecipe companionLookup(int entityType) {
        if (entityType == ENTITY_CUCCO) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    COMPANION_CUCCO_SPRITE_VARIANTS.bank(),
                    COMPANION_CUCCO_SPRITE_VARIANTS.address(),
                    4,
                    0);
        }
        if (entityType == ENTITY_BOW_WOW) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    COMPANION_BOW_WOW_AT_HOME_SPRITE_VARIANTS.bank(),
                    COMPANION_BOW_WOW_AT_HOME_SPRITE_VARIANTS.address(),
                    7,
                    0);
        }
        if (entityType == ENTITY_DOG) {
            return EntitySpriteRecipe.pair(
                    entityType, COMPANION_DOG_SPRITE_VARIANTS.bank(), COMPANION_DOG_SPRITE_VARIANTS.address(), 4, 2);
        }
        if (entityType == ENTITY_BUTTERFLY) {
            return EntitySpriteRecipe.single(
                    entityType,
                    COMPANION_BUTTERFLY_OAMATTRIBUTES.bank(),
                    COMPANION_BUTTERFLY_OAMATTRIBUTES.address(),
                    2,
                    0);
        }
        return EntitySpriteRecipe.NO_MATCH;
    }

    private static EntitySpriteRecipe contextualObjectLookupFloatingItem(
            int entityType, EntityRoomLoader.RoomTable roomTable, int mapId) {
        if ((entityType & ~0xFF) != 0) {
            throw new IllegalArgumentException("Entity type must be an unsigned byte: " + entityType);
        }

        // Color Dungeon's $86 handler is bank-$36 func_036_4F9B, not the
        // ordinary bank-$06 floating-item display path. That branch remains
        // intentionally deferred until its dedicated renderer is modeled.
        if ((entityType == ENTITY_FLOATING_ITEM || entityType == ENTITY_FLOATING_ITEM_2)
                && !(roomTable == EntityRoomLoader.RoomTable.COLOR_DUNGEON && entityType == ENTITY_FLOATING_ITEM)) {
            return EntitySpriteRecipe.special(EntitySpriteRecipe.Kind.FLOATING_ITEM, entityType);
        }

        if (roomTable == EntityRoomLoader.RoomTable.COLOR_DUNGEON) {
            if (entityType == ENTITY_COLOR_GUARDIAN_BLUE || entityType == ENTITY_COLOR_GUARDIAN_RED) {
                RomAddress variants = entityType == ENTITY_COLOR_GUARDIAN_BLUE
                        ? RomSymbols.Unknown077SpriteVariantsPartE
                        : RomSymbols.Unknown077SpriteVariantsPartD;
                return EntitySpriteRecipe.pair(entityType, variants.bank(), variants.address(), 6, 0);
            }
            if (entityType >= ENTITY_COLOR_GHOUL_RED && entityType <= ENTITY_COLOR_GHOUL_BLUE) {
                return EntitySpriteRecipe.special(EntitySpriteRecipe.Kind.COLOR_GHOUL, entityType);
            }
            if (entityType == ENTITY_HOPPER || entityType == ENTITY_FLYING_HOPPER_BOMBS) {
                RomAddress variants = RomSymbols.Data_020_6838;
                return EntitySpriteRecipe.rectangle(
                        entityType, variants.bank(), variants.address(), 8, 4, entityType == ENTITY_HOPPER ? 0 : 4);
            }
        }
        if (EntitySpriteGeometry.isColorShellType(entityType)) {
            // Room streams begin in INIT. The bank-$36 renderer uses its
            // inactive four-variant list until the first active handler tick.
            return EntitySpriteRecipe.special(EntitySpriteRecipe.Kind.COLOR_SHELL, entityType);
        }

        if (entityType == 0x52 || entityType == 0x53) {
            var variants = mapId == 1
                    ? RomSymbols.TractorDeviceBottleGrottoSpriteVariants
                    : RomSymbols.TractorDeviceSpriteVariants;
            return EntitySpriteRecipe.pair(entityType, variants.bank(), variants.address(), 2, 0);
        }
        if (entityType == 0x8A || entityType == 0x8B) {
            var variants = RomSymbols.TileGlintSpriteVariants;
            return EntitySpriteRecipe.pair(entityType, variants.bank(), variants.address(), 4, 0);
        }
        if (entityType == 0xB1) {
            RomAddress variants = RomSymbols.HoleFillerSpriteVariants;
            return EntitySpriteRecipe.pair(entityType, variants.bank(), variants.address(), 2, 0);
        }
        if (entityType >= ENTITY_ROTOSWITCH_RED && entityType <= ENTITY_ROTOSWITCH_BLUE) {
            RomAddress variants = RomSymbols.RotoswitchSpriteVariants;
            return EntitySpriteRecipe.pair(entityType, variants.bank(), variants.address(), 12, 0);
        }
        if (entityType >= ENTITY_MOVING_BLOCK_LEFT_TOP && entityType <= ENTITY_MOVING_BLOCK_BOTTOM_RIGHT) {
            RomAddress variants = RomSymbols.MovingBlockSpriteVariants;
            return EntitySpriteRecipe.pair(entityType, variants.bank(), variants.address(), 1, 0);
        }
        if (entityType == ENTITY_MOVING_BLOCK_MOVER) {
            RomAddress variants = RomSymbols.MovingBlockMoverHandleSpriteVariants;
            return EntitySpriteRecipe.pair(entityType, variants.bank(), variants.address(), 2, mapId == 1 ? 1 : 0);
        }
        if (entityType == ENTITY_BOULDERS) {
            RomAddress variants = RomSymbols.Unknown043SpriteVariants;
            return EntitySpriteRecipe.pair(entityType, variants.bank(), variants.address(), 4, 0);
        }
        if (entityType == 0xA7 && roomTable == EntityRoomLoader.RoomTable.OVERWORLD) {
            var variants = RomSymbols.SmashablePillarDustSpriteVariants;
            return EntitySpriteRecipe.pair(entityType, variants.bank(), variants.address(), 2, 0);
        }
        if (entityType == 0xA7)
            return EntitySpriteRecipe.rectangle(
                    entityType,
                    RomSymbols.SmashablePillarSpriteVariants.bank(),
                    RomSymbols.SmashablePillarSpriteVariants.address(),
                    5,
                    10,
                    0);
        if (entityType == 0xA8)
            return EntitySpriteRecipe.pair(
                    entityType, RomSymbols.WreckingBallSprite.bank(), RomSymbols.WreckingBallSprite.address(), 1, 0);
        if (entityType == 0x98) {
            RomAddress variants = RomSymbols.HorsePieceSpriteVariants;
            return EntitySpriteRecipe.pair(entityType, variants.bank(), variants.address(), 5, 0);
        }
        if (entityType == 0x9D) {
            return EntitySpriteRecipe.rectangle(
                    entityType,
                    CONTEXTUALOBJECT_LIFTABLE_STATUE_SPRITE_RECT_BOTTLE_GROTTO.bank(),
                    mapId == 1
                            ? CONTEXTUALOBJECT_LIFTABLE_STATUE_SPRITE_RECT_BOTTLE_GROTTO.address()
                            : CONTEXTUALOBJECT_LIFTABLE_STATUE_SPRITE_RECT.address(),
                    1,
                    4,
                    0);
        }
        if (entityType == ENTITY_LIFTABLE_ROCK) {
            return EntitySpriteRecipe.special(EntitySpriteRecipe.Kind.ROCK, entityType);
        }
        if (entityType == 0x41) {
            return EntitySpriteRecipe.special(EntitySpriteRecipe.Kind.OWL, entityType);
        }
        return EntitySpriteRecipe.NO_MATCH;
    }

    private static EntitySpriteRecipe dungeonCreatureLookup(int entityType, int mapId) {
        if (entityType == ENTITY_KEESE) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    DUNGEONCREATURE_KEESE_CAVE_BSPRITE_VARIANTS.bank(),
                    mapId == 0x0A
                            ? DUNGEONCREATURE_KEESE_CAVE_BSPRITE_VARIANTS.address()
                            : DUNGEONCREATURE_KEESE_SPRITE_VARIANTS.address(),
                    2,
                    0);
        }
        if (entityType == ENTITY_SNAKE) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    DUNGEONCREATURE_SNAKE_SPRITE_VARIANTS.bank(),
                    DUNGEONCREATURE_SNAKE_SPRITE_VARIANTS.address(),
                    4,
                    0);
        }
        if (entityType == ENTITY_WIZROBE) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    DUNGEONCREATURE_WIZROBE_SPRITE_VARIANTS.bank(),
                    DUNGEONCREATURE_WIZROBE_SPRITE_VARIANTS.address(),
                    5,
                    0);
        }
        if (entityType == ENTITY_WIZROBE_PROJECTILE) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    DUNGEONCREATURE_WIZROBE_PROJECTILE_SPRITE_VARIANTS.bank(),
                    DUNGEONCREATURE_WIZROBE_PROJECTILE_SPRITE_VARIANTS.address(),
                    4,
                    0);
        }
        if (entityType == ENTITY_BOUNCING_BOMBITE) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    DUNGEONCREATURE_BOUNCING_BOMBITE_ENTITY_HANDLER.bank(),
                    mapId == 0x07
                            ? DUNGEONCREATURE_BOUNCING_BOMBITE_ENTITY_HANDLER.address()
                            : DUNGEONCREATURE_BOUNCING_BOMBITE1_SPRITE_VARIANTS.address(),
                    2,
                    0);
        }
        if (entityType == ENTITY_TIMER_BOMBITE) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    DUNGEONCREATURE_BOMBITE2_SPRITE_VARIANTS.bank(),
                    mapId == 0x07
                            ? DUNGEONCREATURE_BOMBITE2_SPRITE_VARIANTS.address()
                            : DUNGEONCREATURE_BOMBITE1_SPRITE_VARIANTS.address(),
                    6,
                    0);
        }
        if (entityType == ENTITY_MIMIC) {
            // The eighth pair consumes the $21 byte at Data_019_6AAC,
            // immediately following the source's final commented attribute.
            return EntitySpriteRecipe.pair(
                    entityType,
                    DUNGEONCREATURE_MIMIC_SPRITE_VARIANTS.bank(),
                    DUNGEONCREATURE_MIMIC_SPRITE_VARIANTS.address(),
                    8,
                    0);
        }
        if (entityType == ENTITY_MINI_MOLDORM) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    DUNGEONCREATURE_MINI_MOLDORM_SPRITE_VARIANTS.bank(),
                    DUNGEONCREATURE_MINI_MOLDORM_SPRITE_VARIANTS.address(),
                    10,
                    0);
        }
        if (entityType == ENTITY_LIKE_LIKE) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    DUNGEONCREATURE_LIKE_LIKE_SPRITE_VARIANTS.bank(),
                    DUNGEONCREATURE_LIKE_LIKE_SPRITE_VARIANTS.address(),
                    2,
                    0);
        }
        if (entityType == ENTITY_POLS_VOICE) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    DUNGEONCREATURE_POLS_VOICE_SPRITE_VARIANTS.bank(),
                    DUNGEONCREATURE_POLS_VOICE_SPRITE_VARIANTS.address(),
                    2,
                    0);
        }
        if (entityType == ENTITY_PAIRODD) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    DUNGEONCREATURE_PAIRODD_SPRITE_VARIANTS.bank(),
                    DUNGEONCREATURE_PAIRODD_SPRITE_VARIANTS.address(),
                    8,
                    0);
        }
        if (entityType == ENTITY_PAIRODD_PROJECTILE) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    DUNGEONCREATURE_PAIRODD_PROJECTILE_SPRITE_VARIANTS.bank(),
                    DUNGEONCREATURE_PAIRODD_PROJECTILE_SPRITE_VARIANTS.address(),
                    2,
                    0);
        }
        return EntitySpriteRecipe.NO_MATCH;
    }

    private static EntitySpriteRecipe hazardLookup(int entityType, int mapId) {
        if (entityType == 0xE4) {
            // func_015_4AC9 indexes fourteen three-sprite body variants at
            // Data_015_4A15. Its separate weapon layer is handler-generated.
            return EntitySpriteRecipe.rectangle(
                    entityType, HAZARD_DATA_015_4A15.bank(), HAZARD_DATA_015_4A15.address(), 14, 3, 0);
        }
        if (entityType == ENTITY_MASKED_MIMIC_GORIYA && mapId != 0x1F) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    HAZARD_MASKED_MIMIC_GORIYA_SPRITE_VARIANTS.bank(),
                    HAZARD_MASKED_MIMIC_GORIYA_SPRITE_VARIANTS.address(),
                    8,
                    0);
        }
        if (entityType == ENTITY_ANTI_FAIRY) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    HAZARD_ANTI_FAIRY_SPRITE_VARIANTS.bank(),
                    HAZARD_ANTI_FAIRY_SPRITE_VARIANTS.address(),
                    2,
                    0);
        }
        if (entityType == ENTITY_SPARK_COUNTER_CLOCKWISE || entityType == ENTITY_SPARK_CLOCKWISE) {
            return EntitySpriteRecipe.pair(
                    entityType, HAZARD_SPARK_SPRITE_VARIANTS.bank(), HAZARD_SPARK_SPRITE_VARIANTS.address(), 2, 0);
        }
        if (entityType == ENTITY_LASER) {
            return EntitySpriteRecipe.pair(
                    entityType, HAZARD_LASER_SPRITE_VARIANTS.bank(), HAZARD_LASER_SPRITE_VARIANTS.address(), 8, 0);
        }
        if (entityType == ENTITY_LASER_BEAM) {
            // LaserBeamEntityHandler never renders a normal entity sprite;
            // its visible pixels are transient VFX $06 from bank $02.
            return EntitySpriteRecipe.special(EntitySpriteRecipe.Kind.UNSUPPORTED, entityType);
        }
        if (entityType == EntitySpriteHandlerCatalog.ENTITY_THWOMP) {
            return EntitySpriteRecipe.rectangle(entityType, THWOMP_BODY.bank(), THWOMP_BODY.address(), 1, 8, 0);
        }
        if (entityType == ENTITY_THWIMP) {
            return EntitySpriteRecipe.pair(
                    entityType, HAZARD_THWIMP_SPRITE_VARIANTS.bank(), HAZARD_THWIMP_SPRITE_VARIANTS.address(), 2, 0);
        }
        if (entityType == ENTITY_SPIKE_TRAP) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    HAZARD_SPIKE_TRAP_SPRITE_VARIANTS.bank(),
                    HAZARD_SPIKE_TRAP_SPRITE_VARIANTS.address(),
                    1,
                    0);
        }
        return EntitySpriteRecipe.NO_MATCH;
    }

    private static EntitySpriteRecipe overworldCreatureLookup(int entityType) {
        if (entityType == ENTITY_BEETLE_SPAWNER) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    RomSymbols.BeetleSpriteVariants.bank(),
                    RomSymbols.BeetleSpriteVariants.address(),
                    2,
                    0);
        }
        if (entityType == ENTITY_CROW) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    OVERWORLDCREATURE_CROW_SPRITE_VARIANTS.bank(),
                    OVERWORLDCREATURE_CROW_SPRITE_VARIANTS.address(),
                    4,
                    2);
        }
        if (entityType == ENTITY_BUZZ_BLOB) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    OVERWORLDCREATURE_BUZZ_BLOB_SPRITE_VARIANTS.bank(),
                    OVERWORLDCREATURE_BUZZ_BLOB_SPRITE_VARIANTS.address(),
                    9,
                    0);
        }
        if (entityType == ENTITY_OCTOROK) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    OVERWORLDCREATURE_OCTOROK_SPRITE_VARIANTS.bank(),
                    OVERWORLDCREATURE_OCTOROK_SPRITE_VARIANTS.address(),
                    8,
                    0);
        }
        if (entityType == ENTITY_OCTOROK_ROCK) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    OVERWORLDCREATURE_OCTOROK_ROCK_SPRITE_VARIANTS.bank(),
                    OVERWORLDCREATURE_OCTOROK_ROCK_SPRITE_VARIANTS.address(),
                    2,
                    0);
        }
        if (entityType == ENTITY_TEKTITE) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    OVERWORLDCREATURE_TEKTITE_SPRITE_VARIANTS.bank(),
                    OVERWORLDCREATURE_TEKTITE_SPRITE_VARIANTS.address(),
                    2,
                    0);
        }
        if (entityType == ENTITY_LEEVER) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    OVERWORLDCREATURE_LEEVER_SPRITE_VARIANTS.bank(),
                    OVERWORLDCREATURE_LEEVER_SPRITE_VARIANTS.address(),
                    4,
                    0);
        }
        if (entityType == ENTITY_WINGED_OCTOROK) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    OVERWORLDCREATURE_WINGED_OCTOROK_SPRITE_VARIANTS.bank(),
                    OVERWORLDCREATURE_WINGED_OCTOROK_SPRITE_VARIANTS.address(),
                    8,
                    0);
        }
        if (entityType == ENTITY_PINCER) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    OVERWORLDCREATURE_PINCER_SPRITE_VARIANTS.bank(),
                    OVERWORLDCREATURE_PINCER_SPRITE_VARIANTS.address(),
                    10,
                    0);
        }
        if (entityType == ENTITY_PEAHAT) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    OVERWORLDCREATURE_PEA_HAT_SPRITE_VARIANTS.bank(),
                    OVERWORLDCREATURE_PEA_HAT_SPRITE_VARIANTS.address(),
                    2,
                    0);
        }
        return EntitySpriteRecipe.NO_MATCH;
    }

    private static EntitySpriteRecipe pickupLookup(int entityType, int mapId) {
        if (entityType == ENTITY_INSTRUMENT_OF_THE_SIRENS) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    PICKUP_SIRENS_INSTRUMENT2_SPRITE_VARIANTS.bank(),
                    PICKUP_SIRENS_INSTRUMENT2_SPRITE_VARIANTS.address(),
                    4,
                    mapId < 0 ? 0 : mapId & 0x03);
        }
        if (entityType == ENTITY_DROPPABLE_HEART) {
            return EntitySpriteRecipe.single(
                    entityType, PICKUP_DROPPABLE_HEART_SPRITE.bank(), PICKUP_DROPPABLE_HEART_SPRITE.address(), 1, 0);
        }
        if (entityType == ENTITY_DROPPABLE_RUPEE) {
            return EntitySpriteRecipe.single(
                    entityType, PICKUP_DROPPABLE_RUPEE_SPRITE.bank(), PICKUP_DROPPABLE_RUPEE_SPRITE.address(), 1, 0);
        }
        if (entityType == ENTITY_DROPPABLE_FAIRY) {
            return EntitySpriteRecipe.pair(
                    entityType, PICKUP_DATA_003_6157.bank(), PICKUP_DATA_003_6157.address(), 2, 0);
        }
        if (entityType == ENTITY_KEY_DROP_POINT) {
            return EntitySpriteRecipe.single(
                    entityType, PICKUP_KEY_DROP_SPRITE_TABLE.bank(), PICKUP_KEY_DROP_SPRITE_TABLE.address(), 6, 0);
        }
        if (entityType == ENTITY_SWORD_SHIELD_PICKUP) {
            return EntitySpriteRecipe.single(
                    entityType, PICKUP_DATA_003_5B95.bank(), PICKUP_DATA_003_5B95.address(), 1, 0);
        }
        if (entityType == ENTITY_PIECE_OF_POWER) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    PICKUP_PIECE_OF_POWER_SPRITE_VARIANTS.bank(),
                    PICKUP_PIECE_OF_POWER_SPRITE_VARIANTS.address(),
                    2,
                    0);
        }
        if (entityType == ENTITY_GUARDIAN_ACORN) {
            return EntitySpriteRecipe.single(
                    entityType, PICKUP_DATA_003_5B5B.bank(), PICKUP_DATA_003_5B5B.address(), 1, 0);
        }
        if (entityType == ENTITY_HEART_PIECE) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    PICKUP_HEART_PIECE_ENTITY_SPRITE.bank(),
                    PICKUP_HEART_PIECE_ENTITY_SPRITE.address(),
                    1,
                    0);
        }
        if (entityType == ENTITY_HEART_CONTAINER) {
            return EntitySpriteRecipe.pair(
                    entityType, PICKUP_ENTITY13_HANDLER.bank(), PICKUP_ENTITY13_HANDLER.address(), 1, 0);
        }
        if (entityType == ENTITY_DROPPABLE_ARROWS) {
            return EntitySpriteRecipe.pair(
                    entityType, PICKUP_DROPPABLE_ARROW_SPRITE.bank(), PICKUP_DROPPABLE_ARROW_SPRITE.address(), 1, 0);
        }
        if (entityType == ENTITY_DROPPABLE_BOMBS) {
            return EntitySpriteRecipe.single(
                    entityType, PICKUP_DROPPABLE_BOMBS_SPRITE.bank(), PICKUP_DROPPABLE_BOMBS_SPRITE.address(), 1, 0);
        }
        if (entityType == ENTITY_SLEEPY_TOADSTOOL) {
            return EntitySpriteRecipe.pair(
                    entityType, PICKUP_SLEEPY_TOADSTOOL_SPRITE.bank(), PICKUP_SLEEPY_TOADSTOOL_SPRITE.address(), 1, 0);
        }
        if (entityType == ENTITY_DROPPABLE_MAGIC_POWDER) {
            return EntitySpriteRecipe.single(
                    entityType,
                    PICKUP_DROPPABLE_MAGIC_POWDER_SPRITE.bank(),
                    PICKUP_DROPPABLE_MAGIC_POWDER_SPRITE.address(),
                    1,
                    0);
        }
        if (entityType == ENTITY_HIDING_SLIME_KEY) {
            return EntitySpriteRecipe.single(
                    entityType, PICKUP_HIDING_SLIME_KEY_SPRITE.bank(), PICKUP_HIDING_SLIME_KEY_SPRITE.address(), 1, 0);
        }
        if (entityType == ENTITY_DROPPABLE_SECRET_SEASHELL) {
            return EntitySpriteRecipe.single(
                    entityType,
                    PICKUP_DROPPABLE_SEASHELL_SPRITE.bank(),
                    PICKUP_DROPPABLE_SEASHELL_SPRITE.address(),
                    1,
                    0);
        }
        return EntitySpriteRecipe.NO_MATCH;
    }

    private static EntitySpriteRecipe plantLookup(int entityType, EntityRoomLoader.RoomTable roomTable) {
        if (entityType == ENTITY_GOPONGA_FLOWER) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    PLANT_GOPONGA_FLOWER_SPRITE_VARIANTS.bank(),
                    PLANT_GOPONGA_FLOWER_SPRITE_VARIANTS.address(),
                    2,
                    0);
        }
        if (entityType == ENTITY_GIANT_GOPONGA_FLOWER) {
            return EntitySpriteRecipe.rectangle(
                    entityType, PLANT_DATA_006_6316.bank(), PLANT_DATA_006_6316.address(), 3, 8, 0);
        }
        if (entityType == ENTITY_GOPONGA_FLOWER_PROJECTILE) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    PLANT_GOPONGA_FLOWER_PROJECTILE_SPRITE_LIST.bank(),
                    PLANT_GOPONGA_FLOWER_PROJECTILE_SPRITE_LIST.address(),
                    4,
                    0);
        }
        if (entityType == ENTITY_POKEY) {
            return EntitySpriteRecipe.special(EntitySpriteRecipe.Kind.POKEY, entityType);
        }
        if (entityType == ENTITY_PIRANHA_PLANT) {
            return EntitySpriteRecipe.rectangle(
                    entityType, PLANT_DATA_036_6FC2.bank(), PLANT_DATA_036_6FC2.address(), 6, 4, 0);
        }
        if (entityType == ENTITY_BUSH_CRAWLER) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    PLANT_BUSHCRAWLER_INDOOR_SPRITE_VARIANTS.bank(),
                    EntitySpriteGeometry.isIndoorRoomTable(roomTable)
                            ? PLANT_BUSHCRAWLER_INDOOR_SPRITE_VARIANTS.address()
                            : PLANT_BUSHCRAWLER_OUTDOOR_SPRITE_VARIANTS.address(),
                    2,
                    0,
                    EntitySpriteDefinition.DynamicSprite.TileSource.GPU);
        }
        return EntitySpriteRecipe.NO_MATCH;
    }

    private static EntitySpriteRecipe playerProjectileLookup(int entityType) {
        if (entityType == ENTITY_ARROW) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    PLAYERPROJECTILE_ENTITY_ARROW_SPRITE_VARIANTS.bank(),
                    PLAYERPROJECTILE_ENTITY_ARROW_SPRITE_VARIANTS.address(),
                    4,
                    0);
        }
        if (entityType == ENTITY_BOOMERANG) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    PLAYERPROJECTILE_BOOMERANG_SPRITE_VARIANTS.bank(),
                    PLAYERPROJECTILE_BOOMERANG_SPRITE_VARIANTS.address(),
                    4,
                    0);
        }
        if (entityType == ENTITY_MAGIC_ROD_FIREBALL) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    PLAYERPROJECTILE_MAGIC_ROD_FIREBALL_SPRITE_VARIANTS.bank(),
                    PLAYERPROJECTILE_MAGIC_ROD_FIREBALL_SPRITE_VARIANTS.address(),
                    2,
                    0);
        }
        if (entityType == ENTITY_MAGIC_POWDER_SPRINKLE) {
            return EntitySpriteRecipe.rectangle(
                    entityType,
                    PLAYERPROJECTILE_DATA_018_7ABA.bank(),
                    PLAYERPROJECTILE_DATA_018_7ABA.address(),
                    8,
                    3,
                    0);
        }
        if (entityType == ENTITY_MUSICAL_NOTE) {
            return EntitySpriteRecipe.single(
                    entityType,
                    PLAYERPROJECTILE_MUSICAL_NOTE_ENTITY_HANDLER.bank(),
                    PLAYERPROJECTILE_MUSICAL_NOTE_ENTITY_HANDLER.address(),
                    1,
                    0);
        }
        if (entityType == ENTITY_SWORD_BEAM) {
            return EntitySpriteRecipe.rectangle(
                    entityType,
                    PLAYERPROJECTILE_DATA_019_44FC.bank(),
                    PLAYERPROJECTILE_DATA_019_44FC.address(),
                    4,
                    2,
                    0);
        }
        if (entityType == ENTITY_BOMB) {
            return EntitySpriteRecipe.single(
                    entityType, RomSymbols.BombSprite.bank(), RomSymbols.BombSprite.address(), 1, 0);
        }
        if (entityType == ENTITY_HOOKSHOT_CHAIN) {
            return EntitySpriteRecipe.special(EntitySpriteRecipe.Kind.HOOKSHOT_CHAIN, entityType);
        }
        return EntitySpriteRecipe.NO_MATCH;
    }

    private static EntitySpriteRecipe roomObjectLookup(
            int entityType, EntityRoomLoader.RoomTable roomTable, int mapId) {
        if (entityType == 0x42 && mapId == 0x16) {
            return EntitySpriteRecipe.rectangle(entityType, 0x18, 0x5DFB, 2, 4, 0);
        }
        if (entityType == 0x42) {
            return EntitySpriteRecipe.owlStatue(
                    entityType,
                    ROOMOBJECT_OWL_STATUE_SPRITE_VARIANTS.bank(),
                    ROOMOBJECT_OWL_STATUE_SPRITE_VARIANTS.address());
        }
        if (entityType == ENTITY_CHEST_WITH_ITEM) {
            return EntitySpriteRecipe.single(
                    entityType,
                    ROOMOBJECT_CHEST_ITEM_SPRITE_TABLE.bank(),
                    ROOMOBJECT_CHEST_ITEM_SPRITE_TABLE.address(),
                    0x21,
                    0);
        }
        if (entityType == 0x06) {
            // Unknown011SpriteVariants, used by the transient pushed block.
            return EntitySpriteRecipe.pair(
                    entityType,
                    ROOMOBJECT_UNKNOWN011_SPRITE_VARIANTS.bank(),
                    ROOMOBJECT_UNKNOWN011_SPRITE_VARIANTS.address(),
                    2,
                    1);
        }
        if (entityType == 0x61 && EntitySpriteGeometry.isIndoorRoomTable(roomTable)) {
            return EntitySpriteRecipe.special(EntitySpriteRecipe.Kind.DUNGEON_WARP, entityType);
        }
        if (entityType == ENTITY_CRYSTAL_SWITCH) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    ROOMOBJECT_CRYSTAL_SWITCH_SPRITE_VARIANTS.bank(),
                    ROOMOBJECT_CRYSTAL_SWITCH_SPRITE_VARIANTS.address(),
                    1,
                    0);
        }
        return EntitySpriteRecipe.NO_MATCH;
    }

    private static EntitySpriteRecipe sideViewLookup(int entityType) {
        if (entityType == 0xA6) {
            var table = RomSymbols.SideViewWeightsSpriteVariants;
            return EntitySpriteRecipe.pair(entityType, table.bank(), table.address(), 1, 0);
        }
        if (entityType == 0xA5) {
            var table = RomSymbols.Data_007_6422;
            return EntitySpriteRecipe.rectangle(entityType, table.bank(), table.address(), 1, 4, 0);
        }
        if (entityType == 0xD6) {
            var table = RomSymbols.SideViewPotSpriteVariants;
            return EntitySpriteRecipe.pair(entityType, table.bank(), table.address(), 1, 0);
        }
        if (entityType == ENTITY_SIDE_VIEW_PLATFORM_HORIZONTAL || entityType == ENTITY_SIDE_VIEW_PLATFORM_VERTICAL) {
            return EntitySpriteRecipe.rectangle(
                    entityType,
                    SIDEVIEW_AUTOMATIC_PLATFORM_OAM.bank(),
                    SIDEVIEW_AUTOMATIC_PLATFORM_OAM.address(),
                    1,
                    4,
                    0);
        }
        if (entityType == ENTITY_GOOMBA) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    SIDEVIEW_GOOMBA_SPRITE_VARIANTS.bank(),
                    SIDEVIEW_GOOMBA_SPRITE_VARIANTS.address(),
                    3,
                    0);
        }
        return EntitySpriteRecipe.NO_MATCH;
    }

    private static EntitySpriteRecipe slimeEnemyLookup(int entityType) {
        if (entityType == ENTITY_ZOL) {
            return EntitySpriteRecipe.pair(
                    entityType, SLIMEENEMY_ZOL_SPRITE_VARIANTS.bank(), SLIMEENEMY_ZOL_SPRITE_VARIANTS.address(), 2, 0);
        }
        if (entityType == ENTITY_GEL) {
            return EntitySpriteRecipe.single(
                    entityType, SLIMEENEMY_GEL_SPRITE_VARIANTS.bank(), SLIMEENEMY_GEL_SPRITE_VARIANTS.address(), 2, 0);
        }
        if (entityType == ENTITY_HIDING_ZOL) {
            return EntitySpriteRecipe.special(EntitySpriteRecipe.Kind.HIDING_ZOL, entityType);
        }
        if (entityType == ENTITY_STAR) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    SLIMEENEMY_STAR_SPRITE_VARIANTS.bank(),
                    SLIMEENEMY_STAR_SPRITE_VARIANTS.address(),
                    5,
                    0);
        }
        return EntitySpriteRecipe.NO_MATCH;
    }

    private static EntitySpriteRecipe undeadEnemyLookup(int entityType, int mapId) {
        if (entityType == ENTITY_ZOMBIE) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    UNDEADENEMY_ZOMBIE_SPRITE_VARIANTS.bank(),
                    UNDEADENEMY_ZOMBIE_SPRITE_VARIANTS.address(),
                    5,
                    0);
        }
        if (entityType == ENTITY_BOO_BUDDY) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    UNDEADENEMY_BOO_BUDDY_ENTITY_HANDLER.bank(),
                    UNDEADENEMY_BOO_BUDDY_ENTITY_HANDLER.address(),
                    8,
                    0);
        }
        if (entityType == ENTITY_STALFOS_AGGRESSIVE) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    UNDEADENEMY_STALFOS_AGGRESSIVE_SPRITE_VARIANTS.bank(),
                    UNDEADENEMY_STALFOS_AGGRESSIVE_SPRITE_VARIANTS.address(),
                    3,
                    0);
        }
        if (entityType == ENTITY_STALFOS_EVASIVE) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    UNDEADENEMY_STALFOS_EVASIVE2_SPRITE_VARIANTS.bank(),
                    UNDEADENEMY_STALFOS_EVASIVE2_SPRITE_VARIANTS.address(),
                    3,
                    0);
        }
        if (entityType == ENTITY_GIBDO) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    UNDEADENEMY_GIBDO_TURTLE_ROCK_SPRITE_VARIANTS.bank(),
                    mapId == 0x07
                            ? UNDEADENEMY_GIBDO_TURTLE_ROCK_SPRITE_VARIANTS.address()
                            : UNDEADENEMY_GIBDO_SPRITE_VARIANTS.address(),
                    2,
                    0);
        }
        if (entityType == ENTITY_HIDING_GHINI || entityType == ENTITY_GHINI) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    UNDEADENEMY_GHINI_SPRITE_VARIANTS.bank(),
                    UNDEADENEMY_GHINI_SPRITE_VARIANTS.address(),
                    2,
                    0);
        }
        if (entityType == ENTITY_GIANT_GHINI) {
            return EntitySpriteRecipe.rectangle(
                    entityType,
                    UNDEADENEMY_GIANT_GHINI_SPRITE_RECT_VARIANTS.bank(),
                    UNDEADENEMY_GIANT_GHINI_SPRITE_RECT_VARIANTS.address(),
                    4,
                    8,
                    0);
        }
        return EntitySpriteRecipe.NO_MATCH;
    }

    private static EntitySpriteRecipe villageNpcLookup(int entityType, EntityRoomLoader.RoomTable roomTable) {
        if (entityType == ENTITY_WITCH_RAT) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    VILLAGENPC_WITCH_RAT_SPRITE_VARIANTS.bank(),
                    VILLAGENPC_WITCH_RAT_SPRITE_VARIANTS.address(),
                    4,
                    0);
        }
        if (entityType == ENTITY_WITCH) {
            return EntitySpriteRecipe.rectangle(
                    entityType, VILLAGENPC_DATA_005_4780.bank(), VILLAGENPC_DATA_005_4780.address(), 4, 4, 0);
        }
        if (entityType == ENTITY_MARIN) {
            return roomTable == EntityRoomLoader.RoomTable.INDOORS_A
                            || roomTable == EntityRoomLoader.RoomTable.INDOORS_B
                    ? EntitySpriteRecipe.pair(
                            entityType,
                            VILLAGENPC_MARIN_INDOOR_SPRITE_VARIANTS.bank(),
                            VILLAGENPC_MARIN_INDOOR_SPRITE_VARIANTS.address(),
                            8,
                            6)
                    : EntitySpriteRecipe.pair(
                            entityType,
                            VILLAGENPC_MARIN_CREDITS_SPRITE_VARIANTS.bank(),
                            VILLAGENPC_MARIN_CREDITS_SPRITE_VARIANTS.address(),
                            11,
                            6);
        }
        if (entityType == ENTITY_TARIN) {
            return roomTable == EntityRoomLoader.RoomTable.INDOORS_A
                            || roomTable == EntityRoomLoader.RoomTable.INDOORS_B
                    ? EntitySpriteRecipe.pair(
                            entityType,
                            VILLAGENPC_TARIN3_SPRITE_VARIANTS.bank(),
                            VILLAGENPC_TARIN3_SPRITE_VARIANTS.address(),
                            4,
                            0)
                    : EntitySpriteRecipe.pair(
                            entityType,
                            VILLAGENPC_TARIN1_SPRITE_VARIANTS.bank(),
                            VILLAGENPC_TARIN1_SPRITE_VARIANTS.address(),
                            12,
                            0);
        }
        if (entityType == ENTITY_MARIN_AT_TAL_TAL_HEIGHTS) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    VILLAGENPC_MARIN_AT_TAL_TAL_AND_IN_STORE_SPRITE_VARIANTS.bank(),
                    VILLAGENPC_MARIN_AT_TAL_TAL_AND_IN_STORE_SPRITE_VARIANTS.address(),
                    8,
                    0);
        }
        if (entityType == ENTITY_KID_70 || entityType == ENTITY_KID_73) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    VILLAGENPC_KID71_SPRITE_VARIANTS.bank(),
                    VILLAGENPC_KID71_SPRITE_VARIANTS.address(),
                    4,
                    0);
        }
        if (entityType == ENTITY_KID_71 || entityType == ENTITY_KID_72) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    VILLAGENPC_KID71_SPRITE_VARIANTS.bank(),
                    entityType == ENTITY_KID_71
                            ? VILLAGENPC_KID71_SPRITE_VARIANTS.address()
                            : VILLAGENPC_KID72_SPRITE_VARIANTS.address(),
                    4,
                    0);
        }
        if (entityType == ENTITY_YIP_YIP) {
            var table = RomSymbols.YipYipSpriteVariants;
            return EntitySpriteRecipe.pair(entityType, table.bank(), table.address(), 8, 2);
        }
        if (entityType == ENTITY_MADAM_MEOWMEOW) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    VILLAGENPC_MADAM_MEOW_MEOW_SPRITE_VARIANTS.bank(),
                    VILLAGENPC_MADAM_MEOW_MEOW_SPRITE_VARIANTS.address(),
                    8,
                    0);
        }
        if (entityType == 0x75) {
            // GrandmaUlriraEntityHandler $18:4D36/4D58 supplies this pair
            // list before PushLinkOutOfEntity_18 ($18:4D69).
            var variants = linksawakening.rom.RomSymbols.GrandmaUlrira1SpriteVariants;
            return EntitySpriteRecipe.pair(entityType, variants.bank(), variants.address(), 3, 0);
        }
        if (entityType == ENTITY_RICHARD) {
            return EntitySpriteRecipe.pair(entityType, 0x06, 0x4000, 8, 0);
        }
        if (entityType == 0xAF) {
            // TradingItem3SpriteVariants ($07:54D8): the GBC path indexes one pair per trade item.
            // Tiles $9A/$9C are the inventory trade-item tiles written by ReplaceTradingItemTiles.
            return EntitySpriteRecipe.pair(
                    entityType, 0x07, 0x54D8, 14, 0, EntitySpriteDefinition.DynamicSprite.TileSource.GPU);
        }
        if (entityType == ENTITY_RICHARD_FROG) {
            return EntitySpriteRecipe.pair(entityType, 0x19, 0x5BA0, 8, 0);
        }
        if (entityType == ENTITY_TELEPHONE) {
            return EntitySpriteRecipe.pair(entityType, 0x06, 0x6A78, 1, 0);
        }
        if (entityType == ENTITY_GRANDPA_ULRIRA) {
            return EntitySpriteRecipe.rectangle(
                    entityType, VILLAGENPC_DATA_006_5C51.bank(), VILLAGENPC_DATA_006_5C51.address(), 2, 4, 0);
        }
        if (entityType == ENTITY_MARIN_AT_THE_SHORE) {
            return EntitySpriteRecipe.pair(
                    entityType,
                    VILLAGENPC_MARIN_AT_TAL_TAL_AND_IN_STORE_SPRITE_VARIANTS.bank(),
                    VILLAGENPC_MARIN_AT_TAL_TAL_AND_IN_STORE_SPRITE_VARIANTS.address(),
                    8,
                    0);
        }
        return EntitySpriteRecipe.NO_MATCH;
    }

    private static EntitySpriteRecipe select(int entityType, EntityRoomLoader.RoomTable roomTable, int mapId) {

        if (entityType == ENTITY_BIG_FAIRY && roomTable == EntityRoomLoader.RoomTable.COLOR_DUNGEON) {
            var sprites = RomSymbols.Data_020_69E0;
            return EntitySpriteRecipe.rectangle(entityType, sprites.bank(), sprites.address(), 2, 6, 0);
        }
        EntitySpriteRecipe result;
        result = contextualObjectLookupFloatingItem(entityType, roomTable, mapId);
        if (result.matched()) return result;
        result = roomObjectLookup(entityType, roomTable, mapId);
        if (result.matched()) return result;
        result = pickupLookup(entityType, mapId);
        if (result.matched()) return result;
        result = bossLookup(entityType, mapId);
        if (result.matched()) return result;
        result = playerProjectileLookup(entityType);
        if (result.matched()) return result;
        result = overworldCreatureLookup(entityType);
        if (result.matched()) return result;
        result = companionLookup(entityType);
        if (result.matched()) return result;
        result = plantLookup(entityType, roomTable);
        if (result.matched()) return result;
        result = aquaticLookup(entityType);
        if (result.matched()) return result;
        result = undeadEnemyLookup(entityType, mapId);
        if (result.matched()) return result;
        result = villageNpcLookup(entityType, roomTable);
        if (result.matched()) return result;
        result = dungeonCreatureLookup(entityType, mapId);
        if (result.matched()) return result;
        result = sideViewLookup(entityType);
        if (result.matched()) return result;
        result = armoredEnemyLookup(entityType, mapId);
        if (result.matched()) return result;
        result = hazardLookup(entityType, mapId);
        if (result.matched()) return result;
        result = slimeEnemyLookup(entityType);
        if (result.matched()) return result;

        return EntitySpriteRecipe.special(EntitySpriteRecipe.Kind.UNSUPPORTED, entityType);
    }
}
