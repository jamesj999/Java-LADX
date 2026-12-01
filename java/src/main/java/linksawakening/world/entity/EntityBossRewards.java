package linksawakening.world.entity;

import static linksawakening.world.entity.EntitySnapshots.withFlipAttribute;
import static linksawakening.world.entity.EntitySnapshots.withPositionAndVariant;
import static linksawakening.world.entity.EntitySnapshots.withStatus;
import static linksawakening.world.entity.EntitySnapshots.withZ;
import static linksawakening.world.entity.EntityTypeRules.persistentClearMask;

import java.util.Objects;
import java.util.function.IntSupplier;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.vfx.TransientVfxType;
import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.entity.event.HeartContainerRewardEvent;
import linksawakening.world.entity.event.LinkHeldItemPoseRequest;
import linksawakening.world.entity.event.MoldormSegmentPosition;
import linksawakening.world.entity.event.TransientVfxRequest;
import linksawakening.world.entity.motion.BowWowMotion;
import linksawakening.world.entity.motion.EnemyDropMotion;
import linksawakening.world.entity.motion.EnemyRecoilMotion;
import linksawakening.world.entity.motion.GhiniMotion;
import linksawakening.world.entity.motion.LikeLikeMotion;
import linksawakening.world.entity.motion.MoblinKingMotion;
import linksawakening.world.entity.motion.MoblinSwordMotion;
import linksawakening.world.entity.motion.MoldormMotion;
import linksawakening.world.entity.motion.RollingBonesMotion;

/** Boss destruction and source-shaped reward production. */
public final class EntityBossRewards {

    EnemyDropResolver.Result resolveDrop(EnemyDropResolver.Context context) {
        return state.readEnemyDropLowHealth() == null
                ? state.readEnemyDropResolver().resolve(context)
                : state.readEnemyDropResolver().resolve(context, state.readEnemyDropLowHealth());
    }

    private final EntityBossState state;
    private final linksawakening.world.entity.EntitySpriteViews spriteHandlers;
    private final EntityBackgroundMechanics backgroundMechanics;
    private final EntityCombatTables combatTables;
    private final EntityEventChannels events;
    private final EntityMotionRegistry motions;
    private final EntityPhysicsTables physicsTables;
    private final EntityPickupController pickups;
    private final EntityRoomInspection roomInspection;
    private final EntityRoomVariables roomVariables;
    private final EntitySlotLifecycle lifecycle;
    private final EntitySlotProperties slotProperties;
    private final EntitySlots slots;

    private final EntityLinkState linkState;

    EntityBossRewards(
            EntityBossState state,
            linksawakening.world.entity.EntitySpriteViews spriteHandlers,
            EntityBackgroundMechanics backgroundMechanics,
            EntityEventChannels events,
            EntityMotionRegistry motions,
            EntityPickupController pickups,
            EntityRoomInspection roomInspection,
            EntityRoomVariables roomVariables,
            EntitySlotLifecycle lifecycle,
            EntitySlotProperties slotProperties,
            EntitySlots slots,
            EntityLinkState linkState) {
        EntityCombatTables combatTables = slots.combat();
        EntityPhysicsTables physicsTables = slots.physics();
        this.linkState = Objects.requireNonNull(linkState, "linkState");

        this.state = Objects.requireNonNull(state, "state");
        this.spriteHandlers = Objects.requireNonNull(spriteHandlers, "sprite source");
        this.backgroundMechanics = Objects.requireNonNull(backgroundMechanics, "backgroundMechanics");
        this.combatTables = Objects.requireNonNull(combatTables, "combatTables");
        this.events = Objects.requireNonNull(events, "events");
        this.motions = Objects.requireNonNull(motions, "motions");
        this.physicsTables = Objects.requireNonNull(physicsTables, "physicsTables");
        this.pickups = Objects.requireNonNull(pickups, "pickups");
        this.roomInspection = Objects.requireNonNull(roomInspection, "roomInspection");
        this.roomVariables = Objects.requireNonNull(roomVariables, "roomVariables");
        this.lifecycle = Objects.requireNonNull(lifecycle, "lifecycle");
        this.slotProperties = Objects.requireNonNull(slotProperties, "slotProperties");
        this.slots = Objects.requireNonNull(slots, "slots");
    }

    /** ApplySwordDamagesToEnemy, $03:7361: preserve descending RNG order. */
    void cascadeGhiniDeath(RoomEntity killed, IntSupplier random) {
        if (killed.type() != 0x12) return;
        int[] drops = {0x2D, 0x2E, 0x38, 0x37};
        for (int slot = RoomEntity.SLOT_COUNT - 1; slot >= 0; slot--) {
            RoomEntity other = this.slots.get(slot);
            var ghiniMotion = this.motions.get(GhiniMotion.class, GhiniMotion::new);
            if (slot == killed.slot()
                    || (other.type() != 0x10 && other.type() != 0x11)
                    || ghiniMotion.state(slot) != 0
                    || other.status() == EntityStatus.DISABLED) continue;
            this.slots.replace(slot, withStatus(other, EntityStatus.DYING));
            this.combatTables.writeDyingCountdown(slot, 0x1F);
            state.writeDroppedItemBySlot(slot, drops[random.getAsInt() & 3]);
        }
        state.writeDroppedItemBySlot(killed.slot(), 0x2E);
    }

    void handleTerminalEnemyDeath(RoomEntity entity, IntSupplier randomByteSupplier) {
        var likeLikeMotion = this.motions.get(LikeLikeMotion.class, LikeLikeMotion::new);
        boolean swallowedShield = entity.type() == EntityRomConstants.ENTITY_LIKE_LIKE
                && likeLikeMotion.swallowedShieldLevel(entity.slot()) != 0;
        if (entity.type() == EntityRomConstants.ENTITY_MOBLIN_KING) {
            // The mini-boss option reaches DidKillEnemy's room-event branch,
            // permanently opening the east rescue-room path.
            this.roomVariables.writePendingRoomStatusMask(this.roomVariables.readPendingRoomStatusMask() | 0x20);
        }
        if (entity.sourceLoadOrder() < 0 || (!this.readEnemyDropResolver().recordsDefeats() && !swallowedShield)) {
            if (entity.type() == EntityRomConstants.ENTITY_MOBLIN_KING) {
                this.roomVariables.writePendingClearedEntityMask(
                        this.roomVariables.readPendingClearedEntityMask() | persistentClearMask(entity));
            }
            this.lifecycle.disableEntityWithoutPersistence(entity.slot());
            return;
        }

        EnemyDropResolver.Result result;
        if (swallowedShield) {
            result = new EnemyDropResolver.Result(
                    EntityRomConstants.ENTITY_SWORD_SHIELD_PICKUP, this.state.readEnemyDropCounters(), 0);
        } else {
            EnemyDropResolver.Context context = new EnemyDropResolver.Context(
                    entity.type(),
                    this.roomInspection.enemyDropHealthGroup(entity.slot()),
                    this.readDroppedItemBySlot(entity.slot()),
                    this.readEnemyDropMaxHearts(),
                    this.readEnemyDropHealth(),
                    this.readInBossBattle(),
                    this.readEnemyDropActivePowerUp(),
                    this.physicsTables.readGroundInteractionSideScrolling(),
                    this.state.readEnemyDropCounters(),
                    randomByteSupplier);
            result = this.resolveDrop(context);
            this.state.writeEnemyDropCounters(result.counters());
        }

        int killIndex = this.readKillCount() & 0xFF;
        this.writeKillOrder(killIndex, entity.sourceLoadOrder() & 0xFF);
        this.writeKillCount((this.readKillCount() + 1) & 0xFF);
        this.roomVariables.writePendingClearedEntityMask(
                this.roomVariables.readPendingClearedEntityMask() | persistentClearMask(entity));
        if (result.dropped()) {
            this.pickups.spawnEnemyDrop(entity, result.itemType());
        }
        this.lifecycle.disableEntityWithoutPersistence(entity.slot());
    }

    public void advanceRollingBonesDestruction(RoomEntity entity, IntSupplier randomByteSupplier) {
        int slot = entity.slot();
        var rollingBonesMotion = this.motions.get(RollingBonesMotion.class, RollingBonesMotion::new);
        if (!rollingBonesMotion.deathInitialized(slot)) {
            rollingBonesMotion.setDeathInitialized(slot, true);
            this.physicsTables.writeEnemyTransitionCountdown(slot, 0xFF);
            this.combatTables.writeEnemyFlashCountdown(slot, 0xFF);
            return;
        }
        int countdown = this.physicsTables.readEnemyTransitionCountdown(slot);
        this.combatTables.writeEnemyFlashCountdown(slot, countdown);
        if (countdown == 0) {
            // $06:6CC1 calls DidKillEnemy, including SpawnEnemyDrop. The
            // ROM health-group tables select the miniboss healing fairy.
            if (this.readEnemyDropResolver().recordsDefeats()) {
                EnemyDropResolver.Result drop = this.resolveDrop(new EnemyDropResolver.Context(
                        entity.type(),
                        this.roomInspection.enemyDropHealthGroup(entity.slot()),
                        this.readDroppedItemBySlot(slot),
                        this.readEnemyDropMaxHearts(),
                        this.readEnemyDropHealth(),
                        this.readInBossBattle(),
                        this.readEnemyDropActivePowerUp(),
                        this.physicsTables.readGroundInteractionSideScrolling(),
                        this.state.readEnemyDropCounters(),
                        randomByteSupplier));
                this.state.writeEnemyDropCounters(drop.counters());
                if (drop.dropped()) this.pickups.spawnEnemyDrop(entity, drop.itemType());
            }
            int killIndex = this.readKillCount() & 0xFF;
            this.writeKillOrder(killIndex, entity.sourceLoadOrder() & 0xFF);
            this.writeKillCount((this.readKillCount() + 1) & 0xFF);
            this.roomVariables.writePendingClearedEntityMask(
                    this.roomVariables.readPendingClearedEntityMask() | persistentClearMask(entity));
            if (this.roomVariables.readEntityMapId() != 0x07) {
                this.roomVariables.writePendingRoomStatusMask(this.roomVariables.readPendingRoomStatusMask() | 0x20);
            }
            this.lifecycle.disableEntityWithoutPersistence(slot);
            return;
        }
        if (countdown < 0x80 && (countdown & 0x07) == 0) {
            int x = (entity.x() + ((randomByteSupplier.getAsInt() & 0x1F) - 0x10)) & 0xFF;
            int y = (entity.y() - entity.z() + ((randomByteSupplier.getAsInt() & 0x1F) - 0x14)) & 0xFF;
            this.events.vfx(new TransientVfxRequest(TransientVfxType.POOF, x, y));
            this.events.sound(slot, entity.type(), EntityCombatEvent.SoundChannel.NOISE, 0x13);
        }
    }

    public void advanceMoblinKingDestruction(RoomEntity source, int frame, IntSupplier random) {
        int slot = source.slot();
        // Main resolves sword damage before dispatch; the ROM dispatches the
        // dying branch on the following frame, after this hit's active handler.
        var moblinKingMotion = this.motions.get(MoblinKingMotion.class, MoblinKingMotion::new);
        boolean hitThisFrame = moblinKingMotion.lethalHitFrame(slot) == frame + 1;
        moblinKingMotion.setLethalHitFrame(slot, 0);
        if (hitThisFrame) return;
        {
            source = this.spriteHandlers.present(
                    source, this.slotProperties.spriteViews().forMoblinKingState(12, -1, source.z() != 0), 0);
        }
        this.slots.replace(
                slot,
                withFlipAttribute(
                        source,
                        this.physicsTables.readBaseEntityFlipAttribute(slot)
                                ^ ((this.combatTables.readEnemyFlashCountdown(slot) << 2) & 0x10)));
        if (this.readBossDeathProducerState(slot) == 0) {
            this.physicsTables.writeEnemyTransitionCountdown(slot, 0xA0);
            this.combatTables.writeEnemyFlashCountdown(slot, 0xFF);
            this.writeBossDeathProducerState(slot, 1);
        } else if (this.readBossDeathProducerState(slot) == 1) {
            if (this.physicsTables.readEnemyTransitionCountdown(slot) == 0) {
                this.physicsTables.writeEnemyTransitionCountdown(slot, 0xC0);
                this.combatTables.writeEnemyFlashCountdown(slot, 0xFF);
                this.writeBossDeathProducerState(slot, 2);
            }
        } else if (this.physicsTables.readEnemyTransitionCountdown(slot) == 0) {
            this.events.sound(slot, source.type(), EntityCombatEvent.SoundChannel.NOISE, 0x0C);
            var moblinSwordMotion = this.motions.get(MoblinSwordMotion.class, MoblinSwordMotion::new);
            moblinSwordMotion.writeSwordMoblinAlertingSoundCounter(4);
            this.handleTerminalEnemyDeath(source, random);
        } else if ((this.physicsTables.readEnemyTransitionCountdown(slot) & 7) == 0
                && this.backgroundMechanics.entityHandlerInteractive(false)) {
            int x = (source.x() + (random.getAsInt() & 0x1F) - 0x10) & 255;
            int y = (source.y() - source.z() + (random.getAsInt() & 0x1F) - 0x14) & 255;
            this.events.vfx(new TransientVfxRequest(TransientVfxType.POOF, x, y));
            this.events.sound(slot, source.type(), EntityCombatEvent.SoundChannel.NOISE, 0x13);
        }
    }

    public void advanceMoldormDestruction(RoomEntity source, int frameCounter) {
        var resolvedMoldormMotion = this.motions.get(MoldormMotion.class, MoldormMotion::new);

        int slot = source.slot();
        int tailState = resolvedMoldormMotion.destructionTailState(slot);
        {
            RoomEntity rendered = this.spriteHandlers.present(
                    source,
                    this.spriteHandlers.forMoldormState(
                            resolvedMoldormMotion.headSpriteVariant(slot),
                            source.x(),
                            (source.y() - source.z()) & 0xFF,
                            resolvedMoldormMotion.currentTailSegments(slot),
                            tailState,
                            frameCounter),
                    0);
            this.slots.replace(
                    slot,
                    withFlipAttribute(
                            rendered,
                            this.physicsTables.readBaseEntityFlipAttribute(slot)
                                    ^ ((this.combatTables.readEnemyFlashCountdown(slot) << 2) & 0x10)));
        }

        switch (this.readBossDeathProducerState(slot)) {
            case 0 -> {
                this.physicsTables.writeEnemyTransitionCountdown(slot, 0x60);
                this.combatTables.writeEnemyFlashCountdown(slot, 0xFF);
                this.writeBossDeathProducerState(slot, 1);
            }
            case 1 -> {
                if (this.physicsTables.readEnemyTransitionCountdown(slot) == 0) {
                    this.physicsTables.writeEnemyTransitionCountdown(slot, 0xFF);
                    this.combatTables.writeEnemyFlashCountdown(slot, 0xFF);
                    this.writeBossDeathProducerState(slot, 2);
                }
            }
            case 2 -> {
                if ((this.physicsTables.readEnemyTransitionCountdown(slot) & 0x1F) != 0) {
                    return;
                }
                if (tailState == 4) {
                    this.physicsTables.writeEnemyTransitionCountdown(slot, 0x30);
                    this.writeBossDeathProducerState(slot, 3);
                    return;
                }

                MoldormSegmentPosition poofPosition =
                        resolvedMoldormMotion.currentTailSegments(slot).get(3 - tailState);
                this.createMoldormPoof(source, poofPosition.x(), poofPosition.y());
                resolvedMoldormMotion.setDestructionTailState(slot, tailState + 1);
            }
            default -> this.advanceMoldormBossExplosion(source);
        }
    }

    void advanceMoldormBossExplosion(RoomEntity source) {
        int slot = source.slot();
        int countdown = this.physicsTables.readEnemyTransitionCountdown(slot);
        if (countdown == 0) {
            this.spawnMoldormHeartContainer(source);
            this.lifecycle.disableEntityWithoutPersistence(slot);
            this.events.sound(slot, source.type(), EntityCombatEvent.SoundChannel.NOISE, 0x1A);
            return;
        }
        if ((countdown & 0x03) != 0) {
            return;
        }
        int index = (countdown >> 2) & 0x07;
        int[] xOffsets = {0, 6, 8, 6, 0, -6, -8, -6};
        int[] yOffsets = {-8, -6, 0, 6, 8, 6, 0, -6};
        this.createMoldormPoof(
                source, (source.x() + xOffsets[index]) & 0xFF, ((source.y() - source.z()) + yOffsets[index]) & 0xFF);
        if (countdown == 0x10) {
            var moldormMotion = this.motions.get(MoldormMotion.class, MoldormMotion::new);
            moldormMotion.setDestructionTailState(slot, 5);
        }
    }

    void spawnMoldormHeartContainer(RoomEntity source) {
        int x = Math.max(0x18, Math.min(0x88, source.x()));
        int y = Math.max(0x20, Math.min(0x70, source.y()));
        spawnHeartContainer(x, y, source.z(), false);
    }

    void dropSlimeEelHeart(RoomEntity source) {
        spawnHeartContainer(source.x(), source.y(), 8, false);
    }

    void dropHotHeadHeart(int linkX) {
        spawnHeartContainer(linkX, 0x70, 0x70, false);
    }

    void dropSideViewHeart(int x, int y) {
        spawnHeartContainer(x, y, 0, true);
    }

    private void spawnHeartContainer(int x, int y, int z, boolean sideViewBoss) {
        int freeSlot = this.slots.findFree(this.slots.size() - 1);
        if (freeSlot < 0) return;
        EntitySpriteDefinition definition =
                this.slotProperties.spriteDefinitionFor(EntityRomConstants.ENTITY_HEART_CONTAINER);
        int variant = definition.supported() ? definition.initialVariant() : -1;
        this.slots.replace(
                freeSlot,
                new RoomEntity(
                        freeSlot,
                        -1,
                        EntityRomConstants.ENTITY_HEART_CONTAINER,
                        x,
                        y,
                        EntityStatus.ACTIVE,
                        definition,
                        variant,
                        0,
                        0,
                        z,
                        -1,
                        false));
        this.lifecycle.initializeHealthGroup(freeSlot);
        this.pickups.resetEnemyDropState(freeSlot);
        var enemyDropMotion = this.motions.get(EnemyDropMotion.class, EnemyDropMotion::new);
        if (sideViewBoss) {
            // $05:75B2 writes speedY to BC (the dying boss), leaving the new heart at rest.
            enemyDropMotion.initialize(freeSlot, false, 0);
            state.writeDropPrivateCountdown3(freeSlot, 8);
        } else enemyDropMotion.initialize(freeSlot, this.physicsTables.readGroundInteractionSideScrolling(), 0x10);
        this.writeEnemyDropActive(freeSlot, true);
        this.physicsTables.writeSlowTransitionCountdown(freeSlot, 0);
        this.physicsTables.writeSlowTimerInitialized(freeSlot, false);
        this.physicsTables.writeEnemyTransitionCountdown(freeSlot, 0);
        this.combatTables.writeEnemyStunnedCountdown(freeSlot, 0);
        this.combatTables.writeDyingCountdown(freeSlot, 0);
        this.combatTables.writePowerRecoilDeath(freeSlot, false);
        this.physicsTables.initializeEnemyPhysicsFlags(freeSlot, EntityRomConstants.ENTITY_HEART_CONTAINER);
        this.combatTables.writeEnemyHealth(
                freeSlot, this.slotProperties.initialHealth(EntityRomConstants.ENTITY_HEART_CONTAINER));
        this.combatTables.writeEnemyFlashCountdown(freeSlot, 0);
        this.combatTables.writeEnemyIgnoreHitsCountdown(freeSlot, 1);
        this.physicsTables.writeEntityGroundStatus(freeSlot, 0);
        this.physicsTables.writeBaseEntityFlipAttribute(freeSlot, 0);
        this.physicsTables.writeEntityOptions1Override(freeSlot, -1);
        var enemyRecoilMotion = this.motions.get(EnemyRecoilMotion.class, EnemyRecoilMotion::new);
        enemyRecoilMotion.clear(freeSlot);
        this.physicsTables.writeDynamicEntitySpawnedThisFrame(freeSlot, true);
    }

    void createMoldormPoof(RoomEntity source, int x, int y) {
        this.events.vfx(new TransientVfxRequest(TransientVfxType.POOF, x, y));
        this.events.sound(source.slot(), source.type(), EntityCombatEvent.SoundChannel.NOISE, 0x13);
    }

    public void advanceCollectedHeartContainer(RoomEntity entity, int linkEntityX, int linkEntityY, int linkZ) {
        int slot = entity.slot();
        if (this.physicsTables.readEnemyTransitionCountdown(slot) == 1) {
            this.events.heartContainerReward(new HeartContainerRewardEvent(slot));
            this.lifecycle.disableEntityWithoutPersistence(slot);
            return;
        }
        this.events.linkHeldItemPose(new LinkHeldItemPoseRequest(slot));
        RoomEntity held =
                withPositionAndVariant(entity, linkEntityX, (linkEntityY - 0x0C) & 0xFF, entity.spriteVariant());
        this.slots.replace(slot, withZ(held, linkZ & 0xFF));
    }

    void advanceBossKeyDropProducer(RoomEntity source, IntSupplier randomByteSupplier) {
        this.bossKeyDropStep.run(source, randomByteSupplier);
    }

    private final BossKeyDropStep bossKeyDropStep = new BossKeyDropStep(this);

    void handleBowWowTargetContact(
            RoomEntity source, BowWowMotion.TargetContact contact, IntSupplier randomByteSupplier) {
        int targetSlot = contact.slot();
        if (targetSlot < 0 || targetSlot >= this.slots.size()) {
            return;
        }
        RoomEntity target = this.slots.get(targetSlot);
        if (!target.loaded()) {
            return;
        }

        if (target.type() == EntityRomConstants.ENTITY_DROPPABLE_SECRET_SEASHELL) {
            var bowWowMotion = this.motions.get(BowWowMotion.class, BowWowMotion::new);
            if (this.physicsTables.readEntityPrivateState4(targetSlot) == 0
                    || this.linkState.readDialogActive()
                    || bowWowMotion.biteCountdown(source.slot()) != 0) {
                return;
            }
            bowWowMotion.setTransitionCountdown(source.slot(), 0);
            bowWowMotion.setPrivateCountdown2(source.slot(), 0x80);
            this.events.dialog(1, EntityRomConstants.DIALOG_BOW_WOW);
            return;
        }

        if (this.combatTables.readEnemyFlashCountdown(targetSlot) != 0) {
            return;
        }
        this.events.sound(source.slot(), source.type(), EntityCombatEvent.SoundChannel.JINGLE, 0x03);
        if (target.type() == EntityRomConstants.ENTITY_KIKI_THE_MONKEY) {
            this.combatTables.writeEnemyFlashCountdown(targetSlot, 0x18);
            this.physicsTables.writeEntityInertia(
                    targetSlot, (this.physicsTables.readEntityInertia(targetSlot) + 1) & 0xFF);
            return;
        }
        this.handleTerminalEnemyDeath(target, randomByteSupplier);
    }

    static final class BossKeyDropStep {
        private final linksawakening.world.entity.EntityBossRewards owner;
        // Absent before initialization or while this reusable execution scratch is inactive.
        private linksawakening.world.entity.RoomEntity source;
        // Absent before initialization or while this reusable execution scratch is inactive.
        private IntSupplier randomByteSupplier;
        private int slot;
        private int state;

        BossKeyDropStep(linksawakening.world.entity.EntityBossRewards owner) {
            this.owner = Objects.requireNonNull(owner, "owner");
        }

        void run() {

            slot = source.slot();
            int timer = owner.physicsTables.readEnemyTransitionCountdown(slot);
            state = owner.readBossDeathProducerState(slot);
            boolean timedExplosion = source.type() == EntityRomConstants.ENTITY_SMASHER
                    || source.type() == EntityRomConstants.ENTITY_BLAINO
                    || source.type() == EntityRomConstants.ENTITY_CUE_BALL
                    || source.type() == EntityRomConstants.ENTITY_MASTER_STALFOS;
            if (timer != 0
                    && !((timedExplosion || source.type() == EntityRomConstants.ENTITY_DESERT_LANMOLA) && state == 0)) {
                if (timedExplosion && state == 2 && (timer & 7) == 0) {
                    int x = source.x() + (randomByteSupplier.getAsInt() & 31) - 16;
                    int y = source.y() - source.z() + (randomByteSupplier.getAsInt() & 31) - 20;
                    owner.createMoldormPoof(source, x & 255, y & 255);
                }
                return;
            }

            if (source.type() == EntityRomConstants.ENTITY_DESERT_LANMOLA) {
                switch (state) {
                    case 0 -> {
                        if (!advanceState0()) return;
                    }
                    case 1 -> {
                        if (!advanceState1()) return;
                    }
                    default -> {
                        if (!advanceDefault()) return;
                    }
                }
                return;
            }

            if (source.type() == EntityRomConstants.ENTITY_ARMOS_KNIGHT
                    || source.type() == EntityRomConstants.ENTITY_HINOX
                    || source.type() == EntityRomConstants.ENTITY_SMASHER
                    || source.type() == EntityRomConstants.ENTITY_BLAINO
                    || source.type() == EntityRomConstants.ENTITY_CUE_BALL) {
                switch (state) {
                    case 0 -> {
                        if (!advanceState02()) return;
                    }
                    case 1 -> {
                        if (!advanceState12()) return;
                    }
                    default -> {
                        if (!advanceDefault2()) return;
                    }
                }
                return;
            }

            switch (state) {
                case 0 -> {
                    if (!advanceState02()) return;
                }
                case 1 -> {
                    if (!advanceState12()) return;
                }
                default -> {
                    if (!advanceDefault3()) return;
                }
            }
        }

        private boolean advanceState0() {
            // func_006_5629: flash and start the first death countdown immediately.
            owner.combatTables.writeEnemyFlashCountdown(slot, 0xFF);
            owner.writeBossDeathProducerState(slot, 1);
            owner.physicsTables.writeEnemyTransitionCountdown(slot, 0x60);
            return false;
        }

        private boolean advanceState1() {
            // func_006_563A: transition $CF, then private state 2++.
            owner.writeBossDeathProducerState(slot, 2);
            owner.physicsTables.writeEnemyTransitionCountdown(slot, 0xCF);
            return false;
        }

        private boolean advanceDefault() {
            // func_006_564B: variant $02, z from hMultiPurpose3,
            // speedZ $10, and private countdown 1 $10.
            owner.pickups.spawnBossKeyDrop(source, 0x02, source.z(), 0x10, 0x10);
            owner.lifecycle.disableEntityWithoutPersistence(slot);
            owner.events.sound(slot, source.type(), EntityCombatEvent.SoundChannel.NOISE, 0x13);

            return true;
        }

        private boolean advanceState02() {
            // ArmosKnightPrivateState0Handler: transition $A0 and
            // the first full flash countdown.
            owner.writeBossDeathProducerState(slot, 1);
            owner.physicsTables.writeEnemyTransitionCountdown(slot, 0xA0);
            owner.combatTables.writeEnemyFlashCountdown(slot, 0xFF);
            return false;
        }

        private boolean advanceState12() {
            // ArmosKnightPreviousHealthHandler: the second flash
            // begins only after the first countdown reaches zero.
            owner.writeBossDeathProducerState(slot, 2);
            owner.physicsTables.writeEnemyTransitionCountdown(slot, 0xC0);
            owner.combatTables.writeEnemyFlashCountdown(slot, 0xFF);
            return false;
        }

        private boolean advanceDefault2() {
            // The shared inactive handler emits the boss explosion,
            // then calls DidKillEnemy. Armos has pre-forced the key;
            // Hinox uses the ordinary drop resolver here.
            if (source.type() == EntityRomConstants.ENTITY_ARMOS_KNIGHT) {
                int killIndex = owner.readKillCount() & 0xFF;
                owner.writeKillOrder(killIndex, source.sourceLoadOrder() & 0xFF);
                owner.writeKillCount((owner.readKillCount() + 1) & 0xFF);
                owner.roomVariables.writePendingClearedEntityMask(
                        owner.roomVariables.readPendingClearedEntityMask() | persistentClearMask(source));
                owner.pickups.spawnEnemyDrop(source, EntityRomConstants.ENTITY_KEY_DROP_POINT);
                owner.lifecycle.disableEntityWithoutPersistence(slot);
            } else {
                owner.handleTerminalEnemyDeath(source, randomByteSupplier);
                // label_006_5355 -> label_006_6CC9 opens the Hinox
                // room event except in Eagle's Tower and later maps.
                if (owner.roomVariables.readEntityMapId() >= 0 && owner.roomVariables.readEntityMapId() < 0x06) {
                    owner.roomVariables.writePendingRoomStatusMask(
                            owner.roomVariables.readPendingRoomStatusMask() | 0x20);
                }
            }
            owner.events.sound(slot, source.type(), EntityCombatEvent.SoundChannel.NOISE, 0x1A);

            return true;
        }

        private boolean advanceDefault3() {
            // func_007_7ED6: ConfigureNewEntity leaves z at zero;
            // the producer supplies speedZ $18 and countdown 1 $20.
            owner.pickups.spawnBossKeyDrop(source, 0x00, 0x00, 0x18, 0x20);
            owner.lifecycle.disableEntityWithoutPersistence(slot);
            owner.events.sound(slot, source.type(), EntityCombatEvent.SoundChannel.NOISE, 0x1A);

            return true;
        }

        private boolean inUse;

        void run(linksawakening.world.entity.RoomEntity source, IntSupplier randomByteSupplier) {
            if (inUse) {
                new BossKeyDropStep(owner).run(source, randomByteSupplier);
                return;
            }
            inUse = true;

            slot = 0;
            state = 0;

            this.source = source;
            this.randomByteSupplier = randomByteSupplier;
            try {
                run();
            } finally {
                inUse = false;

                this.source = null;
                this.randomByteSupplier = null;
            }
        }
    }

    void resetRoomVariables() {
        state.writeInBossBattle(false);
    }

    int postBossAgonySfxCountdown(int delta) {
        return state.postBossAgonySfxCountdown(delta);
    }

    int readBossAgonySfxCountdown() {
        return state.readBossAgonySfxCountdown();
    }

    int readBossAgonySourceSlot() {
        return state.readBossAgonySourceSlot();
    }

    int readBossDeathProducerState(int slot) {
        return state.readBossDeathProducerState(slot);
    }

    int readDroppedItemBySlot(int slot) {
        return state.readDroppedItemBySlot(slot);
    }

    boolean readEnemyDropActive(int slot) {
        return state.readEnemyDropActive(slot);
    }

    boolean readEnemyDropActivePowerUp() {
        return state.readEnemyDropActivePowerUp();
    }

    int readEnemyDropHealth() {
        return state.readEnemyDropHealth();
    }

    int readEnemyDropMaxHearts() {
        return state.readEnemyDropMaxHearts();
    }

    EnemyDropResolver readEnemyDropResolver() {
        return state.readEnemyDropResolver();
    }

    boolean readInBossBattle() {
        return state.readInBossBattle();
    }

    int readKillCount() {
        return state.readKillCount();
    }

    int writeBossAgonySfxCountdown(int value) {
        return state.writeBossAgonySfxCountdown(value);
    }

    int writeBossAgonySourceSlot(int value) {
        return state.writeBossAgonySourceSlot(value);
    }

    int writeBossDeathProducerState(int slot, int value) {
        return state.writeBossDeathProducerState(slot, value);
    }

    int writeDroppablePrivateState3(int slot, int value) {
        return state.writeDroppablePrivateState3(slot, value);
    }

    int writeDroppablePrivateState4(int slot, int value) {
        return state.writeDroppablePrivateState4(slot, value);
    }

    int writeDroppedItemBySlot(int slot, int value) {
        return state.writeDroppedItemBySlot(slot, value);
    }

    boolean writeEnemyDropActive(int slot, boolean value) {
        return state.writeEnemyDropActive(slot, value);
    }

    EnemyDropResolver writeEnemyDropResolver(EnemyDropResolver value) {
        return state.writeEnemyDropResolver(value);
    }

    boolean writeInBossBattle(boolean value) {
        return state.writeInBossBattle(value);
    }

    int writeKillCount(int value) {
        return state.writeKillCount(value);
    }

    int writeKillOrder(int slot, int value) {
        return state.writeKillOrder(slot, value);
    }

    void setEnemyDropCounters(EnemyDropResolver.CounterState counters) {
        state.writeEnemyDropCounters(counters);
    }
}
