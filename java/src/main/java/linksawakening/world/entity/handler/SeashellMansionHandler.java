package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_BOMB;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_DROPPABLE_SECRET_SEASHELL;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_PHYSICS_HARMLESS;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_PHYSICS_PROJECTILE_NOCLIP;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_PHYSICS_SHADOW;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_SEASHELL_MANSION;

import java.util.ArrayList;
import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteDefinition.RectangleSprite;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;
import linksawakening.state.PlayerRewards;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.RoomEntityCombatRules;
import linksawakening.world.entity.event.BackgroundDrawCommand;
import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.entity.event.LinkAttackClearRequest;
import linksawakening.world.entity.event.LinkMotionBlockRequest;
import linksawakening.world.entity.event.LinkSwordFinalPoseRequest;
import linksawakening.world.entity.event.RoomObjectChange;

/** The counter and its separately spawned reward entity (19:71BC–794D). */
final class SeashellMansionHandler {
    private static final int TYPE = ENTITY_SEASHELL_MANSION;
    private static final int MAP = 0x10;
    private static final int ROOM = 0xE9;
    private static final int SWORD_CLAIMED = 0x10;
    private static final int FIVE_CLAIMED = 0x20;
    private static final int TEN_CLAIMED = 0x40;
    private static final int REWARD_X = 0x50;
    private static final int REWARD_START_Y = 0x48;
    private static final int REWARD_FLOOR_Y = 0x70;

    private enum CountPhase {
        WAITING,
        LANDING,
        COUNTING,
        NO_REWARD,
        SHELL_DELAY,
        SWORD_DIALOG,
        SWORD_DELAY,
        FINISHED
    }

    private enum SwordPhase {
        ARRIVING,
        BUILD_UP,
        SPARKS,
        FORMING,
        FALLING,
        READY,
        HOLDING,
        AWARDED
    }

    private final Rom rom;
    private final PlayerRewards rewards;
    private final EntitySpriteDefinition meter, star, shell, sword, heldSword, sparks, forming, swordLight, orb;
    private final List<List<RectangleSprite>> awardSparks;
    private final int[] lightOff;
    private CountPhase countPhase = CountPhase.WAITING;
    private SwordPhase swordPhase = SwordPhase.ARRIVING;
    private boolean introduced;
    private int countTimer, meterHeight, milestoneFlag, meterFlash, sparkVariant;
    private int rewardTimer, rewardY16, rewardSpeedY;
    private boolean lightCleared;

    private SeashellMansionHandler(Rom rom, PlayerRewards rewards) {
        this.rom = rom;
        this.rewards = rewards;
        var catalog = new EntitySpriteHandlerCatalog(rom);
        meter = pair(catalog, RomSymbols.Unknown070SpriteVariants, 1);
        star = pair(catalog, RomSymbols.Unknown071SpriteVariants, 4);
        orb = pair(catalog, RomSymbols.Unknown072SpriteVariants, 1);
        shell = pair(catalog, RomSymbols.Unknown073SpriteVariants, 1);
        sword = rect(catalog, RomSymbols.Data_019_78CC, 1, 4);
        heldSword = rect(catalog, RomSymbols.Data_019_78DC, 1, 4);
        sparks = rect(catalog, RomSymbols.Data_019_7418, 4, 12);
        forming = rect(catalog, RomSymbols.Data_019_75A0, 5, 8);
        swordLight = rect(catalog, RomSymbols.Data_019_7620, 1, 8);
        awardSparks = new ArrayList<>(4);
        for (int i = 0; i < 4; i++) {
            var address = rom.pointer(RomSymbols.Data_019_7843.plus(i * 2), RomSymbols.Data_019_7843.bank());
            awardSparks.add(rect(catalog, address, 1, rom.u8(RomSymbols.Data_019_784B.plus(i)))
                    .rectangleVariant(0));
        }
        lightOff = rom.u8Table(RomSymbols.Data_019_78FE, 0x23);
    }

    static void install(EntityHandlerRegistry registry, Rom rom, PlayerRewards rewards) {
        registry.registerTick(TYPE, EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES, frame -> {
            var room = frame.roomInspection();
            if (!room.indoorRoom() || room.entityMapId() != MAP || room.entityRoomId() != ROOM) return true;
            return registry.motion(SeashellMansionHandler.class, () -> new SeashellMansionHandler(rom, rewards))
                    .tick(frame);
        });
    }

    private boolean tick(EntityFrameExecution frame) {
        var entity = frame.slotFrame().entity();
        if (frame.slotFrame().wasInitializing()) entity = EntitySnapshots.withStatus(entity, EntityStatus.ACTIVE);
        boolean interactive = !frame.link().dialogActive() && !frame.link().inventoryAppearing();
        if (entity.sourceLoadOrder() >= 0) {
            if (interactive) count(frame, entity);
            displayCounter(frame, entity);
        } else if (milestoneFlag != SWORD_CLAIMED) {
            tickShell(frame, entity, interactive);
        } else {
            tickSword(frame, entity, interactive);
        }
        return false;
    }

    private void count(EntityFrameExecution frame, RoomEntity counter) {
        if (rewards.hasLevelTwoSword() || (savedStatus(frame) & SWORD_CLAIMED) != 0) return;
        int shells = rewards.seashellCount();
        int slot = counter.slot();
        if (meterFlash != 0) meterFlash--;
        switch (countPhase) {
            case WAITING -> {
                int linkX = frame.inputs().linkEntityX();
                if (shells < 5 && !introduced && linkX >= 0x18) {
                    introduced = true;
                    TradeNpcSupport.dialog(frame, 0x179);
                } else if (shells != 0 && linkX >= 0x3C) {
                    frame.emit(new LinkAttackClearRequest(slot));
                    countTimer = 0x58;
                    countPhase = CountPhase.LANDING;
                }
            }
            case LANDING -> {
                frame.story().setScriptedInteractionLocked(true); // wC167 also gates Save and Select.
                if (countTimer > 0) countTimer--;
                if (!frame.inputs().linkAirborne()) {
                    blockMotion(frame, slot);
                    countPhase = CountPhase.COUNTING;
                }
            }
            case COUNTING -> {
                blockMotion(frame, slot);
                if (countTimer > 0) {
                    countTimer--;
                    return;
                }
                int remaining = meterTarget(shells) - meterHeight;
                if (remaining < 0) {
                    meterHeight = meterTarget(shells);
                    finishCount(frame, counter, shells);
                } else if ((frame.inputs().frameCounter() & 3) == 0
                        && (frame.inputs().randomByteSupplier().getAsInt() & 1) == 0) {
                    meterHeight += Math.max(1, remaining >> 4);
                    wave(frame, counter, 0x06);
                }
            }
            case NO_REWARD -> {
                if (meterFlash == 0) {
                    TradeNpcSupport.dialog(frame, 0x17A);
                    countPhase = CountPhase.FINISHED;
                }
            }
            case SHELL_DELAY -> {
                if (meterFlash == 0 && spawnReward(frame, counter, 0x14)) {
                    int bombSlot = frame.enemySpawns()
                            .spawnInRange(
                                    counter.withPosition(REWARD_X, REWARD_START_Y),
                                    ENTITY_BOMB,
                                    15,
                                    2
                                            | ENTITY_PHYSICS_HARMLESS
                                            | ENTITY_PHYSICS_PROJECTILE_NOCLIP
                                            | ENTITY_PHYSICS_SHADOW,
                                    0x20);
                    if (bombSlot >= 0) frame.bombInteractions().setBombCollisionGraceCountdown(bombSlot, 0x20);
                    countPhase = CountPhase.FINISHED;
                }
            }
            case SWORD_DIALOG -> {
                blockMotion(frame, slot);
                if (--countTimer == 0x3E) TradeNpcSupport.jingle(frame, counter, 0x23);
                if (countTimer == 0) {
                    TradeNpcSupport.dialog(frame, 0x17B);
                    countTimer = 0x20;
                    countPhase = CountPhase.SWORD_DELAY;
                }
            }
            case SWORD_DELAY -> {
                blockMotion(frame, slot);
                if (countTimer > 0) countTimer--;
                if (countTimer == 0 && spawnReward(frame, counter, 0x4F)) countPhase = CountPhase.FINISHED;
            }
            case FINISHED -> {}
        }
    }

    private void finishCount(EntityFrameExecution frame, RoomEntity counter, int shells) {
        meterFlash = 0x3F;
        // wSeashellsCount is BCD. The bonus branches compare exact $05 and $10.
        milestoneFlag = shells >= 20 ? SWORD_CLAIMED : shells == 5 ? FIVE_CLAIMED : shells == 10 ? TEN_CLAIMED : 0;
        if (milestoneFlag == SWORD_CLAIMED) {
            lightCleared = true;
            for (int row = 1; row <= 7; row++) frame.emit(new RoomObjectChange((row << 4) | 8, 0x89));
            frame.emit(new BackgroundDrawCommand(counter.slot(), lightOff));
            frame.requestMusic(0x56);
            countTimer = 0x40;
            countPhase = CountPhase.SWORD_DIALOG;
        } else {
            frame.story().setScriptedInteractionLocked(false);
            boolean bonusAvailable = milestoneFlag != 0 && (savedStatus(frame) & milestoneFlag) == 0;
            TradeNpcSupport.jingle(frame, counter, bonusAvailable ? 0x23 : 0x1D);
            countPhase = bonusAvailable ? CountPhase.SHELL_DELAY : CountPhase.NO_REWARD;
        }
    }

    private boolean spawnReward(EntityFrameExecution frame, RoomEntity counter, int delay) {
        int slot = frame.enemySpawns()
                .spawnInRange(
                        counter.withPosition(REWARD_X, REWARD_START_Y),
                        TYPE,
                        15,
                        2 | ENTITY_PHYSICS_HARMLESS | ENTITY_PHYSICS_PROJECTILE_NOCLIP,
                        0);
        if (slot < 0) return false;
        rewardY16 = REWARD_START_Y << 4;
        rewardSpeedY = 0;
        rewardTimer = delay;
        return true;
    }

    private void tickShell(EntityFrameExecution frame, RoomEntity drop, boolean interactive) {
        if (rewardTimer > 0) {
            if (interactive) rewardTimer--;
            frame.replaceEntity(drop.withSpriteVariant(-1));
            return;
        }
        if (interactive && advanceFall()) rewardSpeedY = 0;
        drop = atRewardHeight(drop);
        frame.replaceEntity(EntitySnapshots.withDefinition(drop, shell, 0));
        if (interactive && drop.y() == REWARD_FLOOR_Y && touching(frame, drop)) {
            wave(frame, drop, 0x01);
            frame.story().orCurrentRoomTable(drop.slot(), milestoneFlag);
            rewards.applyEntityPickup(ENTITY_DROPPABLE_SECRET_SEASHELL);
            TradeNpcSupport.dialog(frame, 0x0EF);
            frame.lifecycle().disableEntityWithoutPersistence(drop.slot());
        }
    }

    private void tickSword(EntityFrameExecution frame, RoomEntity drop, boolean interactive) {
        int slot = drop.slot();
        drop = atRewardHeight(drop);
        if (swordPhase == SwordPhase.AWARDED) {
            if (interactive) frame.lifecycle().disableEntityWithoutPersistence(slot);
            else frame.replaceEntity(EntitySnapshots.withDefinition(holdSword(frame, drop), heldSword, 0));
            return;
        }
        if (swordPhase != SwordPhase.READY) blockMotion(frame, slot);
        if (!interactive) return;
        int clock = frame.inputs().frameCounter();
        if (rewardTimer > 0 && (swordPhase != SwordPhase.FORMING || (clock & 3) == 0)) rewardTimer--;
        switch (swordPhase) {
            case ARRIVING -> {
                if (rewardTimer >= 0x30) {
                    frame.replaceEntity(EntitySnapshots.withDefinition(drop, star, (rewardTimer - 0x30) >>> 3));
                } else {
                    frame.replaceEntity(drop.withSpriteVariant(-1));
                }
                if (rewardTimer == 0) startSwordPhase(SwordPhase.BUILD_UP, 0xA0);
            }
            case BUILD_UP, SPARKS -> {
                int remaining = rewardTimer;
                if ((clock & 7) == 0) {
                    sparkVariant = frame.inputs().randomByteSupplier().getAsInt() & 3;
                    TradeNpcSupport.noiseSfx(frame, drop, 0x33);
                }
                frame.slot().setFlashCountdown(slot, clock & 0xFF);
                var sprites = new ArrayList<>(sparks.rectangleVariant(sparkVariant));
                if (swordPhase == SwordPhase.SPARKS) {
                    if (remaining < 0x50) sprites.addAll(swordLight.rectangleVariant(0));
                    else addPair(sprites, orb, 0, 0, 0);
                }
                frame.replaceEntity(EntitySnapshots.withDefinition(drop, displayList(sprites), 0));
                if (remaining == 0) {
                    if (swordPhase == SwordPhase.BUILD_UP) {
                        wave(frame, drop, 0x1E);
                        startSwordPhase(SwordPhase.SPARKS, 0xFF);
                    } else startSwordPhase(SwordPhase.FORMING, 0x28);
                }
            }
            case FORMING -> {
                frame.slot().setFlashCountdown(slot, (clock & 0x0F) | 0x20);
                int variant = Math.min(4, rewardTimer >>> 2);
                frame.replaceEntity(EntitySnapshots.withDefinition(drop, forming, variant));
                if (rewardTimer == 0) startSwordPhase(SwordPhase.FALLING, 0);
            }
            case FALLING -> {
                if (advanceFall()) {
                    TradeNpcSupport.noiseSfx(frame, drop, 0x17);
                    if (rewardSpeedY < 4) {
                        startSwordPhase(SwordPhase.READY, 0);
                        frame.story().setScriptedInteractionLocked(false);
                    } else {
                        rewardSpeedY = -rewardSpeedY >> 1;
                    }
                }
                frame.replaceEntity(EntitySnapshots.withDefinition(atRewardHeight(drop), sword, 0));
            }
            case READY -> {
                frame.replaceEntity(EntitySnapshots.withDefinition(drop, sword, 0));
                if (touching(frame, drop)) {
                    frame.requestMusic(0x0F);
                    frame.story().setScriptedInteractionLocked(true);
                    frame.emit(new LinkAttackClearRequest(slot));
                    blockMotion(frame, slot);
                    startSwordPhase(SwordPhase.HOLDING, 0xFF);
                }
            }
            case HOLDING -> {
                frame.emit(new LinkSwordFinalPoseRequest(slot));
                frame.emit(new LinkAttackClearRequest(slot));
                var sprites = new ArrayList<>(heldSword.rectangleVariant(0));
                sprites.addAll(awardSparks.get((clock >>> 2) & 3));
                frame.replaceEntity(EntitySnapshots.withDefinition(holdSword(frame, drop), displayList(sprites), 0));
                if (rewardTimer == 0) {
                    frame.story().orCurrentRoomStatus(slot, SWORD_CLAIMED);
                    frame.story().setScriptedInteractionLocked(false);
                    rewards.applyMansionSwordReward();
                    frame.requestMusic(0x10);
                    TradeNpcSupport.dialog(frame, 0x09F);
                    startSwordPhase(SwordPhase.AWARDED, 0);
                }
            }
            case AWARDED -> throw new IllegalStateException("Completed sword award already handled");
        }
    }

    private void startSwordPhase(SwordPhase phase, int timer) {
        swordPhase = phase;
        rewardTimer = timer;
    }

    private void displayCounter(EntityFrameExecution frame, RoomEntity counter) {
        if (rewards.seashellCount() == 0 || (savedStatus(frame) & SWORD_CLAIMED) != 0) {
            frame.replaceEntity(counter.withSpriteVariant(-1));
            return;
        }
        var sprites = new ArrayList<RectangleSprite>();
        if (!lightCleared) {
            addPair(sprites, meter, 0, 8, 0);
            for (int y = 0x80 - meterHeight; y < 0x80; y += 0x10) {
                addPair(sprites, meter, 0, 8, y - 0x80);
            }
        }
        if (meterFlash != 0) {
            int variant = (meterFlash >>> 3) & 3;
            addPair(sprites, star, variant, -8, -meterHeight);
            addPair(sprites, star, variant, 0x18, -meterHeight);
        }
        frame.replaceEntity(
                sprites.isEmpty()
                        ? counter.withSpriteVariant(-1)
                        : EntitySnapshots.withDefinition(counter.withPosition(0x80, 0x80), displayList(sprites), 0));
    }

    private int meterTarget(int shells) {
        int count = Math.min(shells, 20);
        return rom.u8(RomSymbols.Data_019_7193.plus(((count / 10) << 4) | (count % 10)));
    }

    private static int savedStatus(EntityFrameExecution frame) {
        return frame.story().savedRoomStatus().indoorB(ROOM);
    }

    private boolean advanceFall() {
        rewardY16 += rewardSpeedY++;
        if (rewardSpeedY < 0 || (rewardY16 >>> 4) < REWARD_FLOOR_Y) return false;
        rewardY16 = REWARD_FLOOR_Y << 4;
        return true;
    }

    private RoomEntity atRewardHeight(RoomEntity drop) {
        return drop.withPosition(REWARD_X, rewardY16 >>> 4);
    }

    private static RoomEntity holdSword(EntityFrameExecution frame, RoomEntity drop) {
        return EntitySnapshots.withZ(
                drop.withPosition(
                        frame.inputs().linkEntityX() - 4, frame.inputs().linkEntityY() - 0x13),
                frame.inputs().linkZ());
    }

    private static boolean touching(EntityFrameExecution frame, RoomEntity drop) {
        var link = frame.inputs().projectileLinkState();
        // HitboxPositions._00, and the same interactive and Z gates as CheckLinkCollisionWithEnemy.
        return link.z() == 0
                && link.motionState() < 2
                && RoomEntityCombatRules.overlapsLink(drop, link.x(), link.y(), 8, 5, 8, 5);
    }

    private static void blockMotion(EntityFrameExecution frame, int slot) {
        frame.emit(new LinkMotionBlockRequest(slot));
    }

    private static void wave(EntityFrameExecution frame, RoomEntity entity, int sound) {
        frame.emit(new EntityCombatEvent(
                entity.slot(), entity.type(), 0, false, EntityCombatEvent.SoundChannel.WAVE, sound));
    }

    private static EntitySpriteDefinition pair(EntitySpriteHandlerCatalog catalog, RomAddress rom, int variants) {
        return catalog.decodePair(TYPE, rom.bank(), rom.address(), variants, 0);
    }

    private static EntitySpriteDefinition rect(
            EntitySpriteHandlerCatalog catalog, RomAddress rom, int variants, int count) {
        return catalog.decodeRectangle(TYPE, rom.bank(), rom.address(), variants, count, 0);
    }

    private static void addPair(List<RectangleSprite> out, EntitySpriteDefinition sprites, int variant, int x, int y) {
        var pair = sprites.variant(variant);
        out.add(new RectangleSprite(y, x, pair.first()));
        out.add(new RectangleSprite(y, x + 8, pair.second()));
    }

    private static EntitySpriteDefinition displayList(List<RectangleSprite> sprites) {
        var address = RomSymbols.SeashellMansionEntityHandler;
        return new EntitySpriteDefinition(
                TYPE,
                address.bank(),
                address.address(),
                EntitySpriteDefinition.Shape.RECTANGLE,
                0,
                List.of(),
                List.of(sprites));
    }
}
