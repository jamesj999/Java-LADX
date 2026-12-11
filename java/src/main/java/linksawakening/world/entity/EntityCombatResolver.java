package linksawakening.world.entity;

import static linksawakening.world.entity.EntityMotionMath.byteValue;
import static linksawakening.world.entity.EntitySnapshots.withDeathPresentation;
import static linksawakening.world.entity.EntitySnapshots.withStatus;
import static linksawakening.world.entity.EntityTypeRules.isGhiniType;
import static linksawakening.world.entity.EntityTypeRules.isZolGelType;
import static linksawakening.world.entity.EntityTypeRules.usesSharedRecoil;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import linksawakening.world.entity.SlimeEyeController.SlimeEyeCombatFrame;
import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.entity.motion.AntiFairyMotion;
import linksawakening.world.entity.motion.ArmosMotion;
import linksawakening.world.entity.motion.BeetleSpawnerMotion;
import linksawakening.world.entity.motion.BombiteMotion;
import linksawakening.world.entity.motion.BooBuddyMotion;
import linksawakening.world.entity.motion.CrowMotion;
import linksawakening.world.entity.motion.EnemyRecoilMotion;
import linksawakening.world.entity.motion.FishMotion;
import linksawakening.world.entity.motion.GhiniMotion;
import linksawakening.world.entity.motion.GoombaMotion;
import linksawakening.world.entity.motion.HidingZolMotion;
import linksawakening.world.entity.motion.HinoxMotion;
import linksawakening.world.entity.motion.JumpingCheepCheepMotion;
import linksawakening.world.entity.motion.LeeverMotion;
import linksawakening.world.entity.motion.LikeLikeMotion;
import linksawakening.world.entity.motion.MadBomberMotion;
import linksawakening.world.entity.motion.MoblinKingMotion;
import linksawakening.world.entity.motion.MoblinSwordMotion;
import linksawakening.world.entity.motion.MoldormMotion;
import linksawakening.world.entity.motion.PairoddMotion;
import linksawakening.world.entity.motion.PeaHatMotion;
import linksawakening.world.entity.motion.PiranhaMotion;
import linksawakening.world.entity.motion.PokeyMotion;
import linksawakening.world.entity.motion.RoamingEnemyMotion;
import linksawakening.world.entity.motion.RollingBonesMotion;
import linksawakening.world.entity.motion.RotoswitchMotion;
import linksawakening.world.entity.motion.SpikedBeetleMotion;
import linksawakening.world.entity.motion.StalfosEvasiveMotion;
import linksawakening.world.entity.motion.ThreeOfAKindMotion;
import linksawakening.world.entity.motion.UnmaskedIronMaskMotion;
import linksawakening.world.entity.motion.WingedOctorokMotion;
import linksawakening.world.entity.motion.WizrobeMotion;
import linksawakening.world.entity.motion.ZolGelMotion;
import linksawakening.world.entity.motion.ZombieMotion;

/** DefaultEnemyDamageCollisionHandler and ApplySwordDamagesToEnemy, in ROM collision order.
 *
 * Sword and contact resolution form one ordered collision pass over shared slot scratch and deferred Link-contact registers, so separating damage branches would divide the same transaction.
 */
public final class EntityCombatResolver {
    // Optional ROM-backed input or caller override; absent values retain the established fallback.
    private final linksawakening.world.entity.EntitySpriteViews spriteHandlers;
    private final EntityBackgroundMechanics backgroundMechanics;
    private final EntityBombInteractions bombInteractions;
    private final EntityBossRewards bossRewards;
    private final EntityCombatTables combatTables;
    private final EntityEventChannels events;
    private final EntityLinkState linkState;
    private final EntityMotionRegistry motions;
    private final EntityRoomVariables roomVariables;
    private final EntityPhysicsTables physicsTables;
    private final EntitySlotProperties slotProperties;
    // Optional ROM-backed input or caller override; absent values retain the established fallback.
    private final RomEnemyCombatTables enemyCombatTables;
    private final EntitySlots slots;
    private final SlimeEyeController slimeEye;
    private final EntityFrameRandom frameRandom;
    // $07:7A85/$7A8D, indexed by the cached sword Moblin sprite variant.
    private static final int[] MOBLIN_BLADE_X = {12, 12, 4, 4, -4, -4, 20, 20};
    private static final int[] MOBLIN_BLADE_Y = {20, 20, -4, -4, 12, 12, 12, 12};
    // $03:74E4/$74E8, indexed by Link's ROM direction.
    private static final int[] BLADE_POKE_X = {0, -16, -8, -4};
    private static final int[] BLADE_POKE_Y = {-4, -4, -16, 0};
    private final EntityCombatSlot slotScratch;
    private boolean slotScratchInUse;
    private boolean shieldOrBladeRecoilThisPass;
    private boolean bodyRecoilThisPass;
    private int lastLinkRecoilSlot = -1;
    private boolean linkCanTakeContactDamage;
    private int swordHitTarget;
    private final boolean[] deferredLeeverContact = new boolean[RoomEntity.SLOT_COUNT];
    private final int[] deferredWeaponRecoil = new int[RoomEntity.SLOT_COUNT];
    private final int[] deferredSwordRecoilCountdown = new int[RoomEntity.SLOT_COUNT];
    private final int[] contactLinkX = new int[RoomEntity.SLOT_COUNT];
    private final int[] contactLinkY = new int[RoomEntity.SLOT_COUNT];

    EntityCombatResolver(
            linksawakening.world.entity.EntitySpriteViews spriteHandlers,
            EntityBackgroundMechanics backgroundMechanics,
            EntityBombInteractions bombInteractions,
            EntityBossRewards bossRewards,
            EntityEventChannels events,
            EntityLinkState linkState,
            EntityMotionRegistry motions,
            EntitySlotProperties slotProperties,
            RomEnemyCombatTables enemyCombatTables,
            EntitySlots slots,
            SlimeEyeController slimeEye,
            EntityFrameRandom frameRandom,
            EntityRoomVariables roomVariables) {
        EntityCombatTables combatTables = slots.combat();
        EntityPhysicsTables physicsTables = slots.physics();
        this.spriteHandlers = Objects.requireNonNull(spriteHandlers, "sprite source");
        this.backgroundMechanics = Objects.requireNonNull(backgroundMechanics, "backgroundMechanics");
        this.bombInteractions = Objects.requireNonNull(bombInteractions, "bombInteractions");
        this.bossRewards = Objects.requireNonNull(bossRewards, "bossRewards");
        this.combatTables = Objects.requireNonNull(combatTables, "combatTables");
        this.events = Objects.requireNonNull(events, "events");
        this.linkState = Objects.requireNonNull(linkState, "linkState");
        this.motions = Objects.requireNonNull(motions, "motions");
        this.physicsTables = Objects.requireNonNull(physicsTables, "physicsTables");
        this.slotProperties = Objects.requireNonNull(slotProperties, "slotProperties");
        this.enemyCombatTables = Objects.requireNonNull(enemyCombatTables, "combat rules");
        this.slots = Objects.requireNonNull(slots, "slots");
        this.slimeEye = Objects.requireNonNull(slimeEye, "slimeEye");
        this.frameRandom = Objects.requireNonNull(frameRandom, "frameRandom");
        this.roomVariables = Objects.requireNonNull(roomVariables, "roomVariables");
        slotScratch = new EntityCombatSlot(this);
    }

    EntityCombatSlot acquireSlot() {
        if (slotScratchInUse) return new EntityCombatSlot(this);
        slotScratchInUse = true;
        return slotScratch;
    }

    void releaseSlot(EntityCombatSlot slot) {
        slot.reset(null, null, null);
        if (slot == slotScratch) slotScratchInUse = false;
    }

    public boolean deferContactRecoil(int slot, int linkX, int linkY) {
        EntitySlotValidation.validateEntitySlot(slot);
        EntitySlotValidation.validateByte(linkX, "Link X");
        EntitySlotValidation.validateByte(linkY, "Link Y");
        RoomEntity entity = this.slots.get(slot);
        if (entity.type() != EntityRomConstants.ENTITY_LEEVER
                || (entity.status() != EntityStatus.ACTIVE && !finishingLethalSwordHit(entity))) return false;
        deferredLeeverContact[slot] = true;
        contactLinkX[slot] = linkX;
        contactLinkY[slot] = linkY;
        return true;
    }

    boolean finishingLethalSwordHit(RoomEntity entity) {
        return entity.status() == EntityStatus.DYING && deferredSwordRecoilCountdown[entity.slot()] != 0;
    }

    void clearDeferredContactRecoil() {
        Arrays.fill(deferredLeeverContact, false);
        Arrays.fill(deferredWeaponRecoil, 0);
        Arrays.fill(deferredSwordRecoilCountdown, 0);
        shieldOrBladeRecoilThisPass = false;
        lastLinkRecoilSlot = -1;
    }

    void applyWeaponRecoil(RoomEntity entity) {
        int slot = entity.slot();
        int length = deferredWeaponRecoil[slot];
        if (length == 0) return;
        deferredWeaponRecoil[slot] = 0;
        int swordCountdown = deferredSwordRecoilCountdown[slot];
        deferredSwordRecoilCountdown[slot] = 0;
        motions.get(EnemyRecoilMotion.class, EnemyRecoilMotion::new)
                .configure(slot, entity.x(), entity.y(), entity.z(), contactLinkX[slot], contactLinkY[slot], length);
        boolean bladeClash = entity.type() == EntityRomConstants.ENTITY_BLAINO
                || entity.type() == EntityRomConstants.ENTITY_MOBLIN_SWORD
                || entity.type() == EntityRomConstants.ENTITY_MASTER_STALFOS;
        combatTables.writeEnemyIgnoreHitsCountdown(
                slot, swordCountdown != 0 ? swordCountdown : bladeClash ? 0x08 : 0x0A);
        if (swordCountdown != 0) combatTables.writeEnemyFlashCountdown(slot, 0x18);
        if (entity.type() == EntityRomConstants.ENTITY_MOBLIN_SWORD) {
            motions.get(MoblinSwordMotion.class, MoblinSwordMotion::new).writeSwordMoblinAlertingSoundCounter(0x04);
        }
    }

    private void deferSwordRecoil(int slot, int linkX, int linkY, int ignoreHits) {
        deferredWeaponRecoil[slot] = 0x30;
        deferredSwordRecoilCountdown[slot] = ignoreHits;
        contactLinkX[slot] = linkX;
        contactLinkY[slot] = linkY;
    }

    void finishLeeverContactRecoil(RoomEntity moved) {
        int slot = moved.slot();
        boolean weaponRecoil = deferredWeaponRecoil[slot] != 0;
        boolean shieldBump = weaponRecoil && deferredSwordRecoilCountdown[slot] == 0;
        boolean linkContact = deferredLeeverContact[slot] || shieldBump;
        if (!linkContact && !weaponRecoil) return;
        deferredLeeverContact[slot] = false;
        // $04:7F01 moves before $7F49 checks the cached hitbox. Both the
        // Link response and ConfigureEntityRecoil then read the moved position.
        if (weaponRecoil) applyWeaponRecoil(moved);
        // Descending slot order gives a later shield or body response the last write to Link.
        if (!linkContact || lastLinkRecoilSlot != slot) return;
        var vector = EnemyRecoilMotion.vectorTowardsLinkForLinkCollision(
                moved.x(), moved.y(), moved.z(), contactLinkX[slot], contactLinkY[slot], shieldBump ? 0x12 : 0x14);
        events.combat(EntityCombatEvent.builder(slot, moved.type())
                .linkCollisionResponse(new EntityCombatEvent.LinkCollisionResponse(
                        vector.x() & 255, vector.y() & 255, shieldBump ? 0x0C : 0x10))
                .build());
    }

    public List<EntityCombatEvent> resolveCombat(EnemyCombatInputs inputs) {

        int linkVerticalVelocity = inputs.linkVerticalVelocity();

        EnemyAttackContext attackContext = inputs.attackContext();
        EntitySlotValidation.validateByte(linkVerticalVelocity, "Link vertical velocity");
        this.clearDeferredContactRecoil();
        if (attackContext == null) {
            throw new IllegalArgumentException("Enemy attack context cannot be null");
        }
        bodyRecoilThisPass = false;
        linkCanTakeContactDamage = inputs.linkCanTakeContactDamage();
        swordHitTarget = inputs.swordHitTarget();
        this.linkState.setSwordAnimationState(inputs.swordAnimationState());
        this.linkState.setAttackContext(attackContext);
        this.linkState.writeRunningWithPegasusBoots(attackContext.pegasusBoots());
        List<EntityCombatEvent> events = this.events.channel(EntityCombatEvent.class, "resolvedCombat");
        events.clear();
        EntityCombatSlot slot = this.acquireSlot();
        try {
            for (int index = this.slots.size() - 1; index >= 0; index--) {
                slot.reset(inputs, events, this.slots.get(index));
                resolveSlotCombat(slot);
            }
        } finally {
            this.releaseSlot(slot);
        }
        return this.events.drainChannel(EntityCombatEvent.class, "resolvedCombat");
    }

    static boolean entityCombatGatesAcceptInitialStatus(EntityCombatSlot slot) {
        var runtime = slot.runtime;
        var frame = slot.inputs;

        // Bank 15 invokes bank 3 at each form-specific hitbox, including the moving tail.
        if (slot.entity.type() == EntityRomConstants.ENTITY_FINAL_NIGHTMARE
                || ColorDungeonBoss.usesRomCombat(slot.entity.type())) return false;
        if (slot.entity.loaded() && slot.entity.type() == EntityRomConstants.ENTITY_SLIME_EYE) {
            runtime.slimeEye.resolveCombat(new SlimeEyeCombatFrame(
                    slot.entity,
                    frame.frameCounter(),
                    frame.linkEntityX(),
                    frame.linkEntityY(),
                    frame.linkAirborne(),
                    frame.linkInteractive(),
                    frame.swordCollisionActive(),
                    frame.swordX(),
                    frame.swordWidth(),
                    frame.swordY(),
                    frame.swordHeight(),
                    frame.attackContext(),
                    slot.events));
            return false;
        }
        if (!slot.entity.loaded()
                || slot.entity.status() != EntityStatus.ACTIVE
                || !RoomEntityCombatRules.supportsEnemyCollision(slot.entity.type())) {
            return false;
        }
        // Only the room-authored pillar uses the solid pillar collision handler.
        if (slot.entity.type() == 0xA7 && slot.entity.sourceLoadOrder() < 0) return false;
        if (slot.entity.type() == EntityRomConstants.ENTITY_DESERT_LANMOLA
                && (slot.entity.sourceLoadOrder() < 0
                        || (runtime.physicsTables.readEnemyPhysicsFlags(slot.entity.slot()) & 0xC0) != 0)) return false;
        if (slot.entity.type() == EntityRomConstants.ENTITY_TURTLE_ROCK_HEAD && slot.entity.sourceLoadOrder() < 0)
            return false;
        if ((slot.entity.type() == EntityRomConstants.ENTITY_GRIM_CREEPER
                        || slot.entity.type() == EntityRomConstants.ENTITY_EVIL_EAGLE)
                && (runtime.physicsTables.readEnemyPhysicsFlags(slot.entity.slot()) & 0xC0) != 0) return false;
        if (slot.entity.type() == EntityRomConstants.ENTITY_FACADE
                && (slot.entity.sourceLoadOrder() >= 0
                        || runtime.physicsTables.readEnemyPhysicsFlags(slot.entity.slot()) == 0xC2
                        || (slot.entity.z() == 0
                                && runtime.physicsTables.readEnemyTransitionCountdown(slot.entity.slot()) == 0)))
            return false;
        if (slot.entity.type() == EntityRomConstants.ENTITY_SMASHER
                && slot.entity.sourceLoadOrder() < 0
                && runtime.physicsTables.readEnemyPhysicsFlags(slot.entity.slot()) != 0x12) return false;
        if (slot.entity.type() == EntityRomConstants.ENTITY_BOULDERS && slot.entity.sourceLoadOrder() >= 0) {
            return false;
        }
        if (EntityRomConstants.isRotoswitch(slot.entity.type())
                && (runtime.roomVariables.roomEventResolved()
                        || runtime.motions
                                        .get(RotoswitchMotion.class, RotoswitchMotion::new)
                                        .state(slot.entity.slot())
                                != 0)) {
            return false;
        }
        if (slot.entity.type() == EntityRomConstants.ENTITY_SLIME_EEL
                && !runtime.motions.get(SlimeEelArena.class, SlimeEelArena::new).extended(slot.entity.slot()))
            return false;
        if (slot.entity.type() == EntityRomConstants.ENTITY_ANGLER_FISH
                && slot.entity.sourceLoadOrder() < 0
                && runtime.physicsTables.readEnemyPhysicsFlags(slot.entity.slot()) == 0x41) return false;
        if (slot.entity.type() == EntityRomConstants.ENTITY_CUE_BALL) {
            if (slot.entity.sourceLoadOrder() < 0) return false;
            var guard = runtime.motions.get(CueBallController.Guard.class, CueBallController.Guard::new);
            runtime.physicsTables.writeEntityOptions1Override(
                    slot.entity.slot(), guard.options(slot.entity, frame.linkEntityX(), frame.linkEntityY()));
        }
        if (slot.entity.type() == EntityRomConstants.ENTITY_BEETLE_SPAWNER
                && !runtime.motions
                        .get(BeetleSpawnerMotion.class, BeetleSpawnerMotion::new)
                        .isBeetle(slot.entity.slot())) {
            // Only the $15:757F beetle branch calls DefaultEnemyDamageCollisionHandler.
            return false;
        }
        var hinoxMotion = runtime.motions.get(HinoxMotion.class, HinoxMotion::new);
        if (slot.entity.type() == EntityRomConstants.ENTITY_HINOX
                && hinoxMotion.state(slot.entity.slot()) == HinoxMotion.STATE_GRAB) {
            // HinoxState4Handler does not call DefaultEnemyDamageCollisionHandler.
            return false;
        }
        var threeOfAKindMotion = runtime.motions.get(ThreeOfAKindMotion.class, ThreeOfAKindMotion::new);
        if (slot.entity.type() == EntityRomConstants.ENTITY_THREE_OF_A_KIND
                && threeOfAKindMotion.state(slot.entity.slot()) == 2) {
            return false;
        }
        if (slot.entity.type() == EntityRomConstants.ENTITY_ROLLING_BONES_BAR && frame.linkAirborne()) {
            // RollingBonesBarEntityHandler returns before the default
            // collision handler whenever hLinkPositionZ is non-zero.
            return false;
        }
        var piranhaMotion = runtime.motions.get(PiranhaMotion.class, PiranhaMotion::new);
        if (slot.entity.type() == EntityRomConstants.ENTITY_PIRANHA_PLANT
                && piranhaMotion.state(slot.entity.slot()) == 0) {
            // PiranhaPlantState0Handler keeps the plant hidden and does
            // not call DefaultEnemyDamageCollisionHandler.
            return false;
        }
        return true;
    }

    static boolean entityCombatGatesAcceptOrdinaryCollision(EntityCombatSlot slot) {
        var runtime = slot.runtime;
        var frame = slot.inputs;

        var zombieMotion = runtime.motions.get(ZombieMotion.class, ZombieMotion::new);
        if (slot.entity.type() == EntityRomConstants.ENTITY_ZOMBIE
                && !zombieMotion.allowsEnemyCollision(slot.entity.slot())) {
            // ZombieState2Handler is the only Zombie branch that calls
            // DefaultEnemyDamageCollisionHandler.
            return false;
        }
        if (slot.entity.type() == EntityRomConstants.ENTITY_BUZZ_BLOB && !frame.linkInteractive()) {
            // BuzzBlobEntityHandler returns before its default enemy
            // collision call when Link is non-interactive.
            return false;
        }
        if (slot.entity.type() == EntityRomConstants.ENTITY_SAND_CRAB && !frame.linkInteractive()) {
            // SandCrabEntityHandler returns before its default enemy
            // collision call when Link is non-interactive.
            return false;
        }
        var fishMotion = runtime.motions.get(FishMotion.class, FishMotion::new);
        if (slot.entity.type() == EntityRomConstants.ENTITY_FISH
                && !fishMotion.allowsEnemyCollision(slot.entity.slot())) {
            return false;
        }
        if (slot.entity.type() == EntityRomConstants.ENTITY_MAD_BOMBER
                && !runtime.motions
                        .get(MadBomberMotion.class, MadBomberMotion::new)
                        .exposed(slot.entity.slot())) {
            return false;
        }
        var crowMotion = runtime.motions.get(CrowMotion.class, CrowMotion::new);
        if (slot.entity.type() == EntityRomConstants.ENTITY_CROW
                && !crowMotion.allowsEnemyCollision(slot.entity.slot())) {
            return false;
        }
        return true;
    }

    static boolean entityCombatGatesAcceptHandlerCollision(EntityCombatSlot slot) {
        var runtime = slot.runtime;
        var frame = slot.inputs;

        var booBuddyMotion = runtime.motions.get(BooBuddyMotion.class, BooBuddyMotion::new);
        slot.booBuddyAllowsLinkCollision = slot.entity.type() != EntityRomConstants.ENTITY_BOO_BUDDY
                || booBuddyMotion.allowsEnemyCollision(
                        slot.entity.slot(),
                        booBuddyMotion.readBooBuddyTriggerCount(),
                        runtime.physicsTables.readEnemyTransitionCountdown(slot.entity.slot()),
                        frame.swordCollisionActive());
        slot.booBuddyAllowsSwordCollision = slot.entity.type() != EntityRomConstants.ENTITY_BOO_BUDDY
                || booBuddyMotion.allowsSwordCollision(slot.entity.slot(), booBuddyMotion.readBooBuddyTriggerCount());
        if (!slot.booBuddyAllowsLinkCollision && !slot.booBuddyAllowsSwordCollision) {
            return false;
        }
        var ghiniMotion = runtime.motions.get(GhiniMotion.class, GhiniMotion::new);
        if (isGhiniType(slot.entity.type())
                && (ghiniMotion.hidden(slot.entity.slot()) || slot.entity.spriteVariant() < 0)) {
            return false;
        }
        var spikedBeetleMotion = runtime.motions.get(SpikedBeetleMotion.class, SpikedBeetleMotion::new);
        if (slot.entity.type() == EntityRomConstants.ENTITY_SPIKED_BEETLE
                && !spikedBeetleMotion.allowsCombat(slot.entity.slot())) {
            return false;
        }
        var armosMotion = runtime.motions.get(ArmosMotion.class, ArmosMotion::new);
        if (slot.entity.type() == EntityRomConstants.ENTITY_ARMOS_STATUE && !armosMotion.isActive(slot.entity.slot())) {
            return false;
        }
        // $15:4EFA skips DefaultEnemyDamageCollisionHandler only for
        // the jump's initial $08 transition countdown, not all airtime.
        var stalfosEvasiveMotion = runtime.motions.get(StalfosEvasiveMotion.class, StalfosEvasiveMotion::new);
        if (slot.entity.type() == EntityRomConstants.ENTITY_STALFOS_EVASIVE
                && stalfosEvasiveMotion.cloneMode(slot.entity.slot()) == 0
                && runtime.physicsTables.readEnemyTransitionCountdown(slot.entity.slot()) != 0) {
            return false;
        }
        var leeverMotion = runtime.motions.get(LeeverMotion.class, LeeverMotion::new);
        if (slot.entity.type() == EntityRomConstants.ENTITY_LEEVER && !leeverMotion.isChasing(slot.entity.slot())) {
            return false;
        }
        return true;
    }

    static boolean entityCombatGatesAcceptMovementState(EntityCombatSlot slot) {
        var runtime = slot.runtime;

        if (slot.entity.type() == EntityRomConstants.ENTITY_GOOMBA
                && runtime.motions.get(GoombaMotion.class, GoombaMotion::new).state(slot.entity.slot()) == 2) {
            return false;
        }
        if (slot.entity.type() == EntityRomConstants.ENTITY_CHEEP_CHEEP_JUMPING) {
            var fish = runtime.motions
                    .get(JumpingCheepCheepMotion.class, JumpingCheepCheepMotion::new)
                    .fish(slot.entity.slot());
            if (fish == null || fish.isStomped()) return false;
        }
        var peaHatMotion = runtime.motions.get(PeaHatMotion.class, PeaHatMotion::new);
        slot.peaHatGrounded =
                slot.entity.type() != EntityRomConstants.ENTITY_PEAHAT || peaHatMotion.isGrounded(slot.entity);
        var pairoddMotion = runtime.motions.get(PairoddMotion.class, PairoddMotion::new);
        if (slot.entity.type() == EntityRomConstants.ENTITY_PAIRODD
                && !pairoddMotion.allowsEnemyCollision(slot.entity.slot())) {
            return false;
        }
        var wizrobeMotion = runtime.motions.get(WizrobeMotion.class, WizrobeMotion::new);
        if (slot.entity.type() == EntityRomConstants.ENTITY_WIZROBE && wizrobeMotion.state(slot.entity.slot()) != 3) {
            return false;
        }
        var pokeyMotion = runtime.motions.get(PokeyMotion.class, PokeyMotion::new);
        if (slot.entity.type() == EntityRomConstants.ENTITY_POKEY
                && pokeyMotion.isSegment(slot.entity.slot())
                && runtime.physicsTables.readEnemyTransitionCountdown(slot.entity.slot()) != 0) {
            // The detached branch calls DefaultEnemyDamageCollisionHandler
            // only after its transition countdown reaches zero.
            return false;
        }
        var wingedOctorokMotion = runtime.motions.get(WingedOctorokMotion.class, WingedOctorokMotion::new);
        if (slot.entity.type() == EntityRomConstants.ENTITY_WINGED_OCTOROK
                && (wingedOctorokMotion.state(slot.entity.slot()) == 2
                        || runtime.slotProperties.readWingedStateTwoThisFrame(slot.entity.slot()))) {
            // WingedOctorokEntityHandler returns directly from its jump
            // state instead of calling DefaultEnemyDamageCollisionHandler.
            return false;
        }
        var zolGelMotion = runtime.motions.get(ZolGelMotion.class, ZolGelMotion::new);
        if (isZolGelType(slot.entity.type()) && zolGelMotion.skipsEnemyCollision(slot.entity.slot())) {
            return false;
        }
        return true;
    }

    static boolean entityCombatGatesAcceptDamageCountdowns(EntityCombatSlot slot) {
        var runtime = slot.runtime;

        int type = slot.entity.type();
        if (type >= EntityRomConstants.ENTITY_COLOR_GHOUL_RED
                && type <= EntityRomConstants.ENTITY_COLOR_GHOUL_BLUE
                && (slot.entity.spriteVariant() & 3) == 0) return false;
        var hidingZolMotion = runtime.motions.get(HidingZolMotion.class, HidingZolMotion::new);
        slot.hidingZolSwordCollision = slot.entity.type() != EntityRomConstants.ENTITY_HIDING_ZOL
                || hidingZolMotion.allowsSwordCollision(slot.entity.slot());
        slot.hidingZolLinkCollision = slot.entity.type() != EntityRomConstants.ENTITY_HIDING_ZOL
                || hidingZolMotion.allowsLinkCollision(slot.entity.slot());
        if (!slot.hidingZolSwordCollision && !slot.hidingZolLinkCollision) {
            return false;
        }
        // Main's combat pass precedes AnimateEntities. Sample the flash value
        // that the ROM's current enemy handler sees after its common clock.
        boolean moldorm = slot.entity.type() == EntityRomConstants.ENTITY_MOLDORM;
        boolean flashTicksBeforeCollision = slot.entity.type() == EntityRomConstants.ENTITY_KNIGHT
                || slot.entity.type() == EntityRomConstants.ENTITY_ROLLING_BONES
                || (moldorm && runtime.backgroundMechanics.gameplayEntityTimersInteractive(false));
        slot.collisionFlashCountdown = Math.max(
                0,
                runtime.combatTables.readEnemyFlashCountdown(slot.entity.slot()) - (flashTicksBeforeCollision ? 1 : 0));
        if (!moldorm
                && (slot.collisionFlashCountdown > 0
                        || runtime.combatTables.readEnemyIgnoreHitsCountdown(slot.entity.slot()) > 0)) {
            return false;
        }
        var bombiteMotion = runtime.motions.get(BombiteMotion.class, BombiteMotion::new);
        if ((slot.entity.type() == EntityRomConstants.ENTITY_TIMER_BOMBITE
                        && bombiteMotion.state(slot.entity.slot()) == 1)
                || (slot.entity.type() == EntityRomConstants.ENTITY_BOUNCING_BOMBITE
                        && runtime.bombInteractions.readBombCollisionGraceCountdown(slot.entity.slot()) > 0)) {
            return false;
        }
        return true;
    }

    static boolean entityCombatOverlapProbeBodyAndSword(EntityCombatSlot slot) {
        var runtime = slot.runtime;
        var frame = slot.inputs;

        boolean moldorm = slot.entity.type() == EntityRomConstants.ENTITY_MOLDORM;
        if (slot.entity.type() == EntityRomConstants.ENTITY_GOOMBA) {
            // $07:66F2/$66FE call the collision entry past the alternating-slot gate.
            boolean sideView = runtime.physicsTables.readGroundInteractionSideScrolling();
            slot.linkCollision = frame.linkInteractive()
                    && (sideView || frame.attackContext().linkZ() < 8)
                    && RoomEntityCombatRules.overlapsLink(slot.entity, frame.linkEntityX(), frame.linkEntityY());
            slot.goombaStomp = slot.linkCollision
                    && GoombaMotion.canStomp(
                            sideView, frame.linkAirborne(), frame.linkVerticalVelocity(), frame.goombaBounceActive());
        } else {
            slot.linkCollision = !slot.bladeBodyContact
                    && slot.entity.type() != EntityRomConstants.ENTITY_LIKE_LIKE
                    && ((moldorm || slot.entity.type() == EntityRomConstants.ENTITY_CHEEP_CHEEP_JUMPING)
                            ? frame.attackContext().linkZ() == 0
                            : !frame.linkAirborne())
                    && frame.linkInteractive()
                    && slot.booBuddyAllowsLinkCollision
                    && RoomEntityCombatRules.collisionCadenceMatches(frame.frameCounter(), slot.entity.slot())
                    && slot.peaHatGrounded
                    && slot.hidingZolLinkCollision
                    && RoomEntityCombatRules.overlapsLink(slot.entity, frame.linkEntityX(), frame.linkEntityY());
        }
        // $04:5569 checks weapons as the tile rises. Body contact starts in flight ($5586).
        if (slot.entity.type() == EntityRomConstants.ENTITY_FACADE
                && runtime.physicsTables.readEnemyTransitionCountdown(slot.entity.slot()) != 0)
            slot.linkCollision = false;
        // $05:5590 marks Link immune during the Angler Fish destruction sequence.
        if (slot.linkCollision
                && slot.entity.type() == EntityRomConstants.ENTITY_ANGLER_FISH
                && slot.entity.sourceLoadOrder() < 0) {
            for (int i = 0; i < runtime.slots.size(); i++) {
                RoomEntity other = runtime.slots.get(i);
                if (other.type() == EntityRomConstants.ENTITY_ANGLER_FISH
                        && other.sourceLoadOrder() >= 0
                        && other.status() == EntityStatus.DYING) {
                    slot.linkCollision = false;
                    break;
                }
            }
        }
        if (slot.entity.type() == EntityRomConstants.ENTITY_SLIME_EEL) {
            var arena = runtime.motions.get(SlimeEelArena.class, SlimeEelArena::new);
            slot.linkCollision = false; // $79A7 probes each exposed segment at its own position.
            boolean core = arena.coreOverlaps(
                    slot.entity, frame.swordX(), frame.swordWidth(), frame.swordY(), frame.swordHeight());
            runtime.physicsTables.writeEntityOptions1Override(slot.entity.slot(), core ? 0x80 : 0xC0);
            slot.swordHit = frame.swordCollisionActive()
                    && runtime.swordHitTarget != slot.entity.slot() + 1
                    && (core
                            || RoomEntityCombatRules.overlapsSword(
                                    slot.entity,
                                    frame.swordX(),
                                    frame.swordWidth(),
                                    frame.swordY(),
                                    frame.swordHeight()));
            return true;
        }
        var likeLikeMotion = runtime.motions.get(LikeLikeMotion.class, LikeLikeMotion::new);
        // Moldorm checks Link contact ($03:6C72) before checking weapon immunity ($03:6E4B).
        slot.swordHit = frame.swordCollisionActive()
                && (!moldorm || runtime.combatTables.readEnemyIgnoreHitsCountdown(slot.entity.slot()) == 0)
                && !(slot.entity.type() == EntityRomConstants.ENTITY_SMASHER && slot.entity.sourceLoadOrder() < 0)
                && !(slot.entity.type() == EntityRomConstants.ENTITY_CUE_BALL && frame.linkAirborne())
                && runtime.swordHitTarget != slot.entity.slot() + 1
                && slot.booBuddyAllowsSwordCollision
                && !runtime.slotProperties.readWingedSwordAttackThisFrame(slot.entity.slot())
                && (slot.entity.type() != EntityRomConstants.ENTITY_LIKE_LIKE
                        || likeLikeMotion.state(slot.entity.slot()) == 0)
                && slot.hidingZolSwordCollision
                && runtime.backgroundMechanics.moldormOrHeadOverlapsSword(
                        slot.entity,
                        frame.swordX(),
                        frame.swordWidth(),
                        frame.swordY(),
                        frame.swordHeight(),
                        slot.collisionFlashCountdown);
        return true;
    }

    private static boolean applySwordMoblinBladeContact(EntityCombatSlot slot) {
        var runtime = slot.runtime;
        int variant = slot.entity.spriteVariant();
        if (variant < 0 || variant >= MOBLIN_BLADE_X.length) return false;
        int direction = runtime.motions
                .get(MoblinSwordMotion.class, MoblinSwordMotion::new)
                .direction(slot.entity.slot());
        return applyWeaponClash(slot, MOBLIN_BLADE_X[variant], MOBLIN_BLADE_Y[variant], 2, 2, direction);
    }

    /** Shared $03:73EB weapon and shield rectangle, written by the active handler. */
    private static boolean applyWeaponClash(
            EntityCombatSlot slot, int offsetX, int offsetY, int halfWidth, int halfHeight, int enemyDirection) {
        var runtime = slot.runtime;
        var frame = slot.inputs;
        var attack = frame.attackContext();
        int index = slot.entity.slot();
        int bladeX = slot.entity.x() + offsetX;
        int bladeY = slot.entity.y() - slot.entity.z() + offsetY;
        boolean linkIgnoresContact =
                frame.linkIgnoresContact() || runtime.shieldOrBladeRecoilThisPass || runtime.bodyRecoilThisPass;
        // A blade clash uses either the sword rectangle or the shield rectangle.
        boolean sword = frame.swordCollisionActive();
        if (!linkIgnoresContact
                && !frame.linkBladeClashCoolingDown()
                && runtime.swordHitTarget == 0
                && !attack.spinAttack()
                && (sword || attack.usingShield())
                && attack.romDirection() != enemyDirection) {
            int x = sword ? frame.swordX() : attack.shieldX(frame.linkEntityX());
            int y = sword ? frame.swordY() : attack.shieldY(frame.linkEntityY());
            int width = sword ? frame.swordWidth() : attack.shieldWidth();
            int height = sword ? frame.swordHeight() : attack.shieldHeight();
            if ((x & 0xFF) != 0
                    && Math.abs((byte) (bladeX - x)) < width + halfWidth
                    && Math.abs((byte) (bladeY - y)) < height + halfHeight) {
                runtime.shieldOrBladeRecoilThisPass = true;
                runtime.lastLinkRecoilSlot = index;
                runtime.contactLinkX[index] = frame.linkEntityX();
                runtime.contactLinkY[index] = frame.linkEntityY();
                runtime.deferredWeaponRecoil[index] = 0x18;
                int direction = attack.romDirection();
                boolean boxing = slot.entity.type() == EntityRomConstants.ENTITY_BLAINO;
                int force = 0x12, ignore = 8;
                if (boxing) {
                    var glove = runtime.motions.get(BlainoController.Glove.class, BlainoController.Glove::new);
                    if (glove.action() == 1 || glove.action() == 2 || glove.action() == 4) {
                        force = 0x20;
                        ignore = glove.action() == 2 ? 0x20 : 0x10;
                    }
                }
                var vector = EnemyRecoilMotion.vectorTowardsLinkForLinkCollision(
                        slot.entity.x(),
                        slot.entity.y(),
                        slot.entity.z(),
                        frame.linkEntityX(),
                        frame.linkEntityY(),
                        force);
                slot.events.add(EntityCombatEvent.builder(index, slot.entity.type())
                        .soundChannel(EntityCombatEvent.SoundChannel.JINGLE)
                        .soundId(boxing ? 0x09 : 0x07)
                        .swordPokeVfx(
                                boxing
                                        ? null
                                        : new EntityCombatEvent.SwordPokeVfx(
                                                (x + BLADE_POKE_X[direction]) & 0xFF,
                                                (y + BLADE_POKE_Y[direction]) & 0xFF))
                        .linkAction(EntityCombatEvent.LinkAction.SWORD_MOBLIN_BLADE_CLASH)
                        .linkCollisionResponse(new EntityCombatEvent.LinkCollisionResponse(
                                vector.x() & 0xFF, vector.y() & 0xFF, ignore))
                        .build());
                // The writes to both ignore-hit timers suppress the ordinary pass.
                return true;
            }
        }

        if (!linkIgnoresContact
                && runtime.linkCanTakeContactDamage
                && RoomEntityCombatRules.collisionCadenceMatches(frame.frameCounter(), index)
                && Math.abs((byte) (bladeX - frame.linkEntityX() - 8)) < halfWidth + 4
                && Math.abs((byte) (bladeY - frame.linkEntityY() - 8)) < halfHeight + 5) {
            // $03:74EC uses the blade rectangle for body contact when it did
            // not clash, then the handler proceeds with ordinary sword checks.
            slot.bladeBodyContact = true;
            slot.linkCollision = true;
            prepareLinkContact(slot);
            applyLinkContactRecoil(slot);
            if (slot.entity.type() == EntityRomConstants.ENTITY_BLAINO
                    && runtime.motions
                                    .get(BlainoController.Glove.class, BlainoController.Glove::new)
                                    .action()
                            == 2) {
                var v = EnemyRecoilMotion.vectorTowardsLinkForLinkCollision(
                        slot.entity.x(),
                        slot.entity.y(),
                        slot.entity.z(),
                        frame.linkEntityX(),
                        frame.linkEntityY(),
                        0x30);
                slot.linkCollisionResponse =
                        new EntityCombatEvent.LinkCollisionResponse(v.x() & 255, v.y() & 255, 0x20);
            }
            slot.events.add(EntityCombatEvent.builder(index, slot.entity.type())
                    .linkDamage(slot.linkDamage)
                    .linkCollisionResponse(slot.linkCollisionResponse)
                    .build());
            slot.linkCollision = false;
        }
        return false;
    }

    static boolean entityCombatOverlapApplyShieldContact(EntityCombatSlot slot) {
        var runtime = slot.runtime;
        var frame = slot.inputs;
        var attack = frame.attackContext();
        int type = slot.entity.type();
        if ((type != EntityRomConstants.ENTITY_MOBLIN
                        && type != EntityRomConstants.ENTITY_KNIGHT
                        && type != EntityRomConstants.ENTITY_OCTOROK
                        && type != EntityRomConstants.ENTITY_LEEVER
                        && type != EntityRomConstants.ENTITY_HARDHAT_BEETLE
                        && type != EntityRomConstants.ENTITY_FACADE
                        && type != EntityRomConstants.ENTITY_ANTI_FAIRY
                        && type != EntityRomConstants.ENTITY_SPIKED_BEETLE)
                || runtime.swordHitTarget == slot.entity.slot() + 1
                || !frame.linkInteractive()
                || !attack.usingShield()
                || frame.swordCollisionActive()) {
            return true;
        }
        if (type == EntityRomConstants.ENTITY_SPIKED_BEETLE) {
            int flash = runtime.combatTables.readEnemyFlashCountdown(slot.entity.slot());
            if (runtime.combatTables.readEnemyIgnoreHitsCountdown(slot.entity.slot()) != 0
                    || (flash != 0 && flash < 0x18)) return true;
        }

        // $20:4B4A populates the shared weapon rectangle. $03:6EA5 selects
        // the shield branch only when the sword collision flag is clear.
        int shieldX = attack.shieldX(frame.linkEntityX());
        if (shieldX == 0
                || !RoomEntityCombatRules.overlapsSword(
                        slot.entity,
                        shieldX,
                        attack.shieldWidth(),
                        attack.shieldY(frame.linkEntityY()),
                        attack.shieldHeight())) {
            return true;
        }

        int index = slot.entity.slot();
        if (type != EntityRomConstants.ENTITY_SPIKED_BEETLE && slot.linkCollision) {
            // The shared handler checks body contact before the shield rectangle.
            prepareLinkContact(slot);
            applyLinkContactRecoil(slot);
            slot.events.add(EntityCombatEvent.builder(index, type)
                    .linkDamage(slot.linkDamage)
                    .linkCollisionResponse(slot.linkCollisionResponse)
                    .build());
        }
        if (type == EntityRomConstants.ENTITY_FACADE) {
            // $03:6F8E sets the collision byte. Only the flight state tests it after contact.
            if (runtime.physicsTables.readEnemyTransitionCountdown(index) == 0)
                runtime.combatTables.writeEnemyFlashCountdown(index, 2);
        } else if (type == EntityRomConstants.ENTITY_ANTI_FAIRY) {
            // $03:6F71 reverses the axis facing the shield without starting enemy recoil.
            runtime.motions
                    .get(AntiFairyMotion.class, AntiFairyMotion::new)
                    .reverseForShield(index, attack.romDirection());
        } else if (type != EntityRomConstants.ENTITY_SPIKED_BEETLE) {
            runtime.contactLinkX[index] = frame.linkEntityX();
            runtime.contactLinkY[index] = frame.linkEntityY();
            // $03:6FC5 loads $08 immediately before OR [HL], so JR Z never takes the short recoil path.
            runtime.deferredWeaponRecoil[index] = 0x20;
        } else {
            var motion = runtime.motions.get(SpikedBeetleMotion.class, SpikedBeetleMotion::new);
            if (motion.state(index) != 3) {
                motion.flipFromShield(index, attack.romDirection());
                runtime.physicsTables.writeEnemyTransitionCountdown(index, 0xFF);
            }
            // $03:6F5C clears the ignore-hits countdown after the shared bump.
            runtime.combatTables.writeEnemyIgnoreHitsCountdown(index, 0);
            runtime.motions.get(EnemyRecoilMotion.class, EnemyRecoilMotion::new).clear(index);
        }

        runtime.shieldOrBladeRecoilThisPass = true;
        runtime.lastLinkRecoilSlot = index;
        var vector = EnemyRecoilMotion.vectorTowardsLinkForLinkCollision(
                slot.entity.x(), slot.entity.y(), slot.entity.z(), frame.linkEntityX(), frame.linkEntityY(), 0x12);
        slot.events.add(EntityCombatEvent.builder(index, type)
                .soundChannel(EntityCombatEvent.SoundChannel.JINGLE)
                .soundId(0x09)
                .linkCollisionResponse(
                        new EntityCombatEvent.LinkCollisionResponse(vector.x() & 0xFF, vector.y() & 0xFF, 0x0C))
                .build());
        return false;
    }

    static boolean entityCombatOverlapAcceptContactOrStomp(EntityCombatSlot slot) {
        var runtime = slot.runtime;
        var frame = slot.inputs;

        slot.moldormTailSwordHit = slot.swordHit
                && slot.entity.type() == EntityRomConstants.ENTITY_MOLDORM
                && !RoomEntityCombatRules.overlapsSword(
                        slot.entity, frame.swordX(), frame.swordWidth(), frame.swordY(), frame.swordHeight());
        if (!slot.linkCollision && !slot.swordHit) return false;

        boolean cheepCheepStomp = slot.linkCollision
                && slot.entity.type() == EntityRomConstants.ENTITY_CHEEP_CHEEP_JUMPING
                && (byte) (frame.linkEntityY() - slot.entity.y() + slot.entity.z()) < 0;
        if (slot.goombaStomp || cheepCheepStomp) {
            if (cheepCheepStomp) {
                runtime.motions
                        .get(JumpingCheepCheepMotion.class, JumpingCheepCheepMotion::new)
                        .fish(slot.entity.slot())
                        .stomp();
            } else {
                runtime.motions.get(GoombaMotion.class, GoombaMotion::new).enterStomp(slot.entity.slot());
                runtime.physicsTables.writeEnemyTransitionCountdown(slot.entity.slot(), 0x30);
            }
            EntityCombatEvent.LinkAction linkAction = runtime.physicsTables.readGroundInteractionSideScrolling()
                    ? EntityCombatEvent.LinkAction.GOOMBA_BOUNCE_SIDE_SCROLLING
                    : EntityCombatEvent.LinkAction.GOOMBA_BOUNCE_TOP_DOWN;
            slot.events.add(
                    linksawakening.world.entity.event.EntityCombatEvent.builder(slot.entity.slot(), slot.entity.type())
                            .linkDamage(0)
                            .swordHit(false)
                            .enemyDamage(0)
                            .enemySpecialAction(-1)
                            .soundChannel(EntityCombatEvent.SoundChannel.WAVE)
                            .soundId(0x0E)
                            .secondarySoundChannel(EntityCombatEvent.SoundChannel.NONE)
                            .secondarySoundId(-1)
                            .swordPokeVfx(null)
                            .linkAction(linkAction)
                            .build());
            return false;
        }
        return true;
    }

    static void entitySwordDamageApply(EntityCombatSlot slot) {
        var runtime = slot.runtime;
        var frame = slot.inputs;

        recordSwordHitTarget(slot);
        slot.swordResult = runtime.enemyCombatTables.resolveSwordDamage(
                slot.entity.type(),
                runtime.combatTables.readEnemyHealthGroup(slot.entity.slot()),
                frame.attackContext());
        slot.swordDamage = slot.swordResult.numericDamage();
        slot.enemyDamage = slot.swordDamage;
        {
            slot.enemySpecialAction = slot.swordResult.specialAction();
        }
        slot.swordResultApplied = !slot.swordResult.ignored();
        int index = slot.entity.slot();
        int type = slot.entity.type();
        int ignoreHits = frame.attackContext().powerRecoil() ? 0x20 : 0x0A;
        boolean deferSwordRecoil = slot.swordDamage > 0
                && (type == EntityRomConstants.ENTITY_LEEVER
                        || type == EntityRomConstants.ENTITY_HARDHAT_BEETLE
                        || type == EntityRomConstants.ENTITY_KNIGHT
                        || type == EntityRomConstants.ENTITY_OCTOROK
                        || type == EntityRomConstants.ENTITY_MOBLIN);
        if (deferSwordRecoil) {
            // The handlers at $03:585B, $04:7F49 and $06:4F51 resolve the
            // sword after checking incoming recoil. Leever has already moved.
            runtime.deferSwordRecoil(index, frame.linkEntityX(), frame.linkEntityY(), ignoreHits);
        } else if (usesSharedRecoil(type)
                || type == EntityRomConstants.ENTITY_MASTER_STALFOS
                || type == EntityRomConstants.ENTITY_MOBLIN_KING) {
            // EnemyCollidedWithSword applies the default `$30` recoil
            // before ApplySwordDamagesToEnemy changes health.
            var enemyRecoilMotion = runtime.motions.get(EnemyRecoilMotion.class, EnemyRecoilMotion::new);
            enemyRecoilMotion.configure(
                    slot.entity.slot(),
                    slot.entity.x(),
                    slot.entity.y(),
                    slot.entity.z(),
                    frame.linkEntityX(),
                    frame.linkEntityY(),
                    0x30);
        }
        // ConfigureEntityRecoil reaches StartIgnoringHitsForEntity
        // before ApplySwordDamagesToEnemy, including lethal hits.
        if (!deferSwordRecoil) runtime.combatTables.writeEnemyIgnoreHitsCountdown(index, ignoreHits);
        if (slot.swordDamage > 0) {
            // $06:6CEB checks existing recoil before $6CEE applies a new hit.
            // Main resolves combat before ticking handlers, so preserve that phase.
            var rollingBonesMotion = runtime.motions.get(RollingBonesMotion.class, RollingBonesMotion::new);
            if (slot.entity.type() == EntityRomConstants.ENTITY_ROLLING_BONES)
                rollingBonesMotion.setSwordHitFrame(slot.entity.slot(), (frame.frameCounter() & 0xFF) + 1);
            runtime.combatTables.writeEnemyHealth(
                    slot.entity.slot(),
                    Math.max(0, runtime.combatTables.readEnemyHealth(slot.entity.slot()) - slot.swordDamage));
            if (slot.entity.type() == EntityRomConstants.ENTITY_MOLDORM) {
                var moldormMotion = runtime.motions.get(MoldormMotion.class, MoldormMotion::new);
                moldormMotion.onSwordHit(slot.entity.slot());
                runtime.combatTables.writeEnemyFlashCountdown(slot.entity.slot(), 0x28);
                runtime.combatTables.writeEnemyIgnoreHitsCountdown(slot.entity.slot(), 0);
            }
        }
        slot.soundChannel = EntityCombatEvent.SoundChannel.JINGLE;
        slot.soundId = slot.swordResultApplied ? 0x03 : 0x09;
        EntityCombatResolver.entitySwordStatusApply(slot);
        if (frame.attackContext().powerRecoil() && slot.secondarySoundChannel == EntityCombatEvent.SoundChannel.NONE) {
            // EnemyCollidedWithSword writes the power impact to the independent wave channel.
            slot.secondarySoundChannel = EntityCombatEvent.SoundChannel.WAVE;
            slot.secondarySoundId = 0x11;
        }
    }

    static boolean entitySwordImpactPrepare(EntityCombatSlot slot) {
        var runtime = slot.runtime;

        slot.soundChannel = EntityCombatEvent.SoundChannel.NONE;
        slot.soundId = -1;
        slot.secondarySoundChannel = EntityCombatEvent.SoundChannel.NONE;
        slot.secondarySoundId = -1;
        slot.enemyDamage = 0;
        slot.enemySpecialAction = -1;
        slot.swordPokeVfx = null;
        slot.peaHatSwordClink = slot.entity.type() == EntityRomConstants.ENTITY_PEAHAT && !slot.peaHatGrounded;
        slot.spikedBeetleSwordClink = slot.entity.type() == EntityRomConstants.ENTITY_SPIKED_BEETLE
                && (runtime.slotProperties.options1(slot.entity.slot()) & 0x40) != 0;
        slot.maskedMimicSwordClink = slot.entity.type() == EntityRomConstants.ENTITY_MASKED_MIMIC_GORIYA
                && (runtime.slotProperties.options1(slot.entity.slot()) & 0x40) != 0;
        slot.rollingBonesBarSwordClink = slot.entity.type() == EntityRomConstants.ENTITY_ROLLING_BONES_BAR;
        var moblinKingMotion = runtime.motions.get(MoblinKingMotion.class, MoblinKingMotion::new);
        slot.moblinKingSwordClink = slot.entity.type() == EntityRomConstants.ENTITY_MOBLIN_KING
                && moblinKingMotion.state(slot.entity.slot()) != 5;
        return true;
    }

    static boolean entitySwordImpactApply(EntityCombatSlot slot) {
        var runtime = slot.runtime;

        var roamingEnemyMotion = runtime.motions.get(RoamingEnemyMotion.class, RoamingEnemyMotion::new);
        var unmaskedIronMaskMotion = runtime.motions.get(UnmaskedIronMaskMotion.class, UnmaskedIronMaskMotion::new);
        if (slot.entity.type() == EntityRomConstants.ENTITY_CRYSTAL_SWITCH) {
            entitySwordImpactApplyCrystalSwitch(slot);
        } else if (slot.swordHit
                && slot.entity.type() == EntityRomConstants.ENTITY_IRON_MASK
                && unmaskedIronMaskMotion.maskRemovalState(slot.entity.slot()) == 0
                && runtime.linkState.readLastRomLinkDirection() != roamingEnemyMotion.direction(slot.entity.slot())) {
            entitySwordImpactApplyMaskedIronMask(slot);
        } else if (slot.swordHit
                && RoomEntityCombatRules.swordPokeForSwordCollision(
                        slot.entity.type(),
                        ((slot.entity.type() == EntityRomConstants.ENTITY_ANGLER_FISH
                                                || slot.entity.type() == EntityRomConstants.ENTITY_SLIME_EEL
                                                || slot.entity.type() == EntityRomConstants.ENTITY_TURTLE_ROCK_HEAD)
                                        && (runtime.slotProperties.options1(slot.entity.slot()) & 0x40) != 0)
                                || slot.entity.type() == EntityRomConstants.ENTITY_SMASHER
                                || slot.peaHatSwordClink
                                || slot.entity.type() == EntityRomConstants.ENTITY_GHOMA
                                || slot.spikedBeetleSwordClink
                                || slot.maskedMimicSwordClink
                                || slot.rollingBonesBarSwordClink
                                || slot.moblinKingSwordClink
                                || (slot.entity.type() == EntityRomConstants.ENTITY_CUE_BALL
                                        && (runtime.slotProperties.options1(slot.entity.slot()) & 0x40) != 0))
                && !slot.moldormTailSwordHit) {
            entitySwordImpactApplySwordClink(slot);
        } else if (slot.swordHit && slot.entity.type() == EntityRomConstants.ENTITY_BOUNCING_BOMBITE) {
            entitySwordImpactLightBombite(slot);
        } else if (slot.swordHit) {
            EntityCombatResolver.entitySwordDamageApply(slot);
        }
        return true;
    }

    private static void entitySwordImpactApplyCrystalSwitch(EntityCombatSlot slot) {
        var runtime = slot.runtime;
        var frame = slot.inputs;

        if (slot.swordHit) {
            recordSwordHitTarget(slot);
            // The crystal handler uses the normal enemy-hit path for
            // the flash/ignore timers, but its preceding health write
            // prevents the generic damage path from killing it.
            runtime.combatTables.writeEnemyIgnoreHitsCountdown(
                    slot.entity.slot(), frame.attackContext().powerRecoil() ? 0x20 : 0x0A);
            runtime.combatTables.writeEnemyFlashCountdown(slot.entity.slot(), 0x18);
            var enemyRecoilMotion = runtime.motions.get(EnemyRecoilMotion.class, EnemyRecoilMotion::new);
            enemyRecoilMotion.clear(slot.entity.slot());
            slot.soundChannel = EntityCombatEvent.SoundChannel.JINGLE;
            slot.soundId = 0x03;
        }
    }

    private static void entitySwordImpactApplyMaskedIronMask(EntityCombatSlot slot) {
        var runtime = slot.runtime;
        var frame = slot.inputs;

        // DefaultEnemyDamageCollisionHandler's masked Iron Mask branch
        // only accepts a sword hit from the direction the mask faces.
        // A rear hit pushes Link and the mask apart, then uses the
        // shared sword-poke presentation without applying damage.
        slot.swordPokeVfx =
                new EntityCombatEvent.SwordPokeVfx(byteValue(frame.swordX() - 0x08), byteValue(frame.swordY() - 0x08));
        runtime.combatTables.writeEnemyIgnoreHitsCountdown(slot.entity.slot(), 0x10);
        var enemyRecoilMotion = runtime.motions.get(EnemyRecoilMotion.class, EnemyRecoilMotion::new);
        enemyRecoilMotion.configure(
                slot.entity.slot(),
                slot.entity.x(),
                slot.entity.y(),
                slot.entity.z(),
                frame.linkEntityX(),
                frame.linkEntityY(),
                0x10);
        slot.soundChannel = EntityCombatEvent.SoundChannel.JINGLE;
        slot.soundId = 0x07;
    }

    private static void entitySwordImpactApplySwordClink(EntityCombatSlot slot) {
        var runtime = slot.runtime;
        var frame = slot.inputs;

        // EnemyCollidedWithSword's ENTITY_OPT1_SWORD_CLINK_OFF path
        // calls label_D07/label_D15: no damage or normal recoil,
        // sixteen ignored-hit frames, then the sword-poke VFX and
        // jingle writes.
        if ((runtime.slotProperties.options1(slot.entity.slot()) & 0x40) != 0
                && slot.entity.type() != EntityRomConstants.ENTITY_KNIGHT) recordSwordHitTarget(slot);
        slot.swordPokeVfx =
                new EntityCombatEvent.SwordPokeVfx(byteValue(frame.swordX() - 0x08), byteValue(frame.swordY() - 0x08));
        runtime.combatTables.writeEnemyIgnoreHitsCountdown(slot.entity.slot(), 0x10);
        var enemyRecoilMotion = runtime.motions.get(EnemyRecoilMotion.class, EnemyRecoilMotion::new);
        enemyRecoilMotion.clear(slot.entity.slot());
        slot.soundChannel = EntityCombatEvent.SoundChannel.JINGLE;
        slot.soundId = 0x07;
    }

    private static void entitySwordImpactLightBombite(EntityCombatSlot slot) {
        var runtime = slot.runtime;
        var frame = slot.inputs;

        // EnemyCollidedWithSword's Bombite branch is not a damage hit:
        // it enters state-$02, reverses the vector returned by
        // GetVectorTowardsLink, and starts the private lit window.
        var bombiteMotion = runtime.motions.get(BombiteMotion.class, BombiteMotion::new);
        bombiteMotion.enterBouncingLitFromSword(
                slot.entity.slot(), slot.entity, frame.linkEntityX(), frame.linkEntityY());
        runtime.physicsTables.writeEnemyTransitionCountdown(slot.entity.slot(), 0x40);
        runtime.bombInteractions.writeBombCollisionGraceCountdown(slot.entity.slot(), 0x08);
        var enemyRecoilMotion = runtime.motions.get(EnemyRecoilMotion.class, EnemyRecoilMotion::new);
        enemyRecoilMotion.clear(slot.entity.slot());
    }

    private static void recordSwordHitTarget(EntityCombatSlot slot) {
        // $03:719F (ordinary sword damage) and $03:70E9 (shared clink)
        // publish the target immediately for lower-numbered slots.
        slot.runtime.swordHitTarget = slot.entity.slot() + 1;
        slot.writesSwordHitTarget = true;
    }

    static void entitySwordStatusApply(EntityCombatSlot slot) {
        var runtime = slot.runtime;

        if (slot.enemySpecialAction == 0xFE) {
            entitySwordStatusBurn(slot);
        } else if (slot.enemySpecialAction == 0xFF) {
            entitySwordStatusStun(slot);
        } else if (slot.swordDamage > 0 && runtime.combatTables.readEnemyHealth(slot.entity.slot()) == 0) {
            entitySwordStatusDie(slot);
        } else if (slot.swordDamage > 0) {
            entitySwordStatusFlashSurvivor(slot);
        }
    }

    private static void entitySwordStatusBurn(EntityCombatSlot slot) {
        var runtime = slot.runtime;

        // ApplySwordDamagesToEnemy's burning branch starts the
        // shared $60 transition and emits NOISE_SFX_BURSTING_FLAME.
        runtime.physicsTables.writeEnemyTransitionCountdown(slot.entity.slot(), 0x60);
        runtime.combatTables.writeEnemyStunnedCountdown(slot.entity.slot(), 0);
        runtime.combatTables.writeEnemyFlashCountdown(slot.entity.slot(), 0);
        runtime.combatTables.writeEnemyIgnoreHitsCountdown(slot.entity.slot(), 0x0A);
        var enemyRecoilMotion = runtime.motions.get(EnemyRecoilMotion.class, EnemyRecoilMotion::new);
        enemyRecoilMotion.clear(slot.entity.slot());
        runtime.slots.replace(slot.entity.slot(), withStatus(slot.entity, EntityStatus.BURNING));
        slot.secondarySoundChannel = EntityCombatEvent.SoundChannel.NOISE;
        slot.secondarySoundId = 0x12;
    }

    private static void entitySwordStatusStun(EntityCombatSlot slot) {
        var runtime = slot.runtime;

        // EntityBecomeStunned uses private countdown 2 and clears
        // vertical speed; the runtime has no separate Z velocity
        // for this status, so the countdown is the authoritative
        // entitySwordStatusStun state here.
        runtime.physicsTables.writeEnemyTransitionCountdown(slot.entity.slot(), 0);
        runtime.combatTables.writeEnemyStunnedCountdown(slot.entity.slot(), 0xFF);
        runtime.combatTables.writeEnemyFlashCountdown(slot.entity.slot(), 0);
        runtime.combatTables.writeEnemyIgnoreHitsCountdown(slot.entity.slot(), 0x0A);
        var enemyRecoilMotion = runtime.motions.get(EnemyRecoilMotion.class, EnemyRecoilMotion::new);
        enemyRecoilMotion.clear(slot.entity.slot());
        runtime.slots.replace(slot.entity.slot(), withStatus(slot.entity, EntityStatus.STUNNED));
    }

    private static void entitySwordStatusDie(EntityCombatSlot slot) {
        var runtime = slot.runtime;
        var frame = slot.inputs;

        runtime.slotProperties.scheduleDungeonBossDeathCry(slot.entity);
        // ApplySwordDamagesToEnemy falls through on death to
        // $03:73B6-73E4. Moldorm already received $28/$C8 above;
        // ordinary lethal hits also flash for $18. The recoil
        // caller retains its $20 ignore/$40 death override.
        // Final Nightmare ($E6), form 3, also uses $28/$C8
        // ($03:73BF-73C8); wire this when its form handler exists.
        if (slot.entity.type() != EntityRomConstants.ENTITY_MOLDORM) {
            runtime.combatTables.writeEnemyFlashCountdown(slot.entity.slot(), 0x18);
        }
        runtime.combatTables.writeDyingCountdown(
                slot.entity.slot(),
                slot.entity.type() == EntityRomConstants.ENTITY_MOLDORM
                        ? 0
                        : (frame.attackContext().powerRecoil() ? 0x40 : 0x2F));
        if (slot.entity.type() == EntityRomConstants.ENTITY_MOBLIN_KING) {
            runtime.bossRewards.writeBossDeathProducerState(slot.entity.slot(), 0);
            var moblinKingMotion = runtime.motions.get(MoblinKingMotion.class, MoblinKingMotion::new);
            moblinKingMotion.setLethalHitFrame(slot.entity.slot(), (frame.frameCounter() & 255) + 1);
        }
        if (slot.entity.type() == EntityRomConstants.ENTITY_MOLDORM) {
            runtime.bossRewards.writeBossDeathProducerState(slot.entity.slot(), 0);
            var moldormMotion = runtime.motions.get(MoldormMotion.class, MoldormMotion::new);
            moldormMotion.setDestructionTailState(slot.entity.slot(), 0);
        }
        if (slot.entity.type() == 0x12) {
            runtime.bossRewards.cascadeGhiniDeath(slot.entity, runtime.frameRandom.forFrame(frame.frameCounter()));
        }
        runtime.combatTables.writePowerRecoilDeath(
                slot.entity.slot(), frame.attackContext().powerRecoil());
        runtime.slots.replace(
                slot.entity.slot(),
                withDeathPresentation(
                        withStatus(slot.entity, EntityStatus.DYING),
                        -1,
                        runtime.combatTables.readPowerRecoilDeath(slot.entity.slot())));
    }

    private static void entitySwordStatusFlashSurvivor(EntityCombatSlot slot) {
        var runtime = slot.runtime;
        var frame = slot.inputs;
        if (runtime.deferredSwordRecoilCountdown[slot.entity.slot()] != 0) return;

        // jr_003_73B6 and StartIgnoringHitsForEntity: a normal
        // sword hit flashes for $18 frames and suppresses the
        // next $0A collision passes.
        if (slot.entity.type() != EntityRomConstants.ENTITY_MOLDORM) {
            runtime.combatTables.writeEnemyFlashCountdown(slot.entity.slot(), 0x18);
        }
        runtime.combatTables.writeEnemyIgnoreHitsCountdown(
                slot.entity.slot(),
                slot.entity.type() == EntityRomConstants.ENTITY_MOLDORM
                        ? 0
                        : frame.attackContext().powerRecoil() ? 0x20 : 0x0A);
        if (isZolGelType(slot.entity.type())) {
            var zolGelMotion = runtime.motions.get(ZolGelMotion.class, ZolGelMotion::new);
            zolGelMotion.onSwordHit(slot.entity.slot());
        }
        if (slot.entity.type() == EntityRomConstants.ENTITY_ZOL) {
            slot.entity = runtime.spriteHandlers.present(
                    slot.entity, runtime.slotProperties.spriteViews().forZolSlimeEye(), slot.entity.spriteVariant());
            runtime.slots.replace(slot.entity.slot(), slot.entity);
        }
    }

    static final class EntityCombatSlot {
        private final EntityCombatResolver runtime;
        // Absent before initialization or while this reusable execution scratch is inactive.
        private EnemyCombatInputs inputs;
        private List<linksawakening.world.entity.event.EntityCombatEvent> events;
        // Absent before initialization or while this reusable execution scratch is inactive.
        private linksawakening.world.entity.RoomEntity entity;
        private boolean booBuddyAllowsLinkCollision;
        private boolean booBuddyAllowsSwordCollision;
        private boolean peaHatGrounded;
        private boolean hidingZolSwordCollision;
        private boolean hidingZolLinkCollision;
        private int collisionFlashCountdown;
        private boolean goombaStomp;
        private boolean linkCollision;
        private boolean bladeBodyContact;
        private boolean swordHit;
        private boolean writesSwordHitTarget;
        private boolean moldormTailSwordHit;
        // Absent before initialization or while this reusable execution scratch is inactive.
        private linksawakening.world.entity.event.EntityCombatEvent.SoundChannel soundChannel;
        private int soundId;
        // Absent before initialization or while this reusable execution scratch is inactive.
        private linksawakening.world.entity.event.EntityCombatEvent.SoundChannel secondarySoundChannel;
        private int secondarySoundId;
        private int enemyDamage;
        private int enemySpecialAction;
        // Absent before initialization or while this reusable execution scratch is inactive.
        private linksawakening.world.entity.event.EntityCombatEvent.SwordPokeVfx swordPokeVfx;
        private boolean peaHatSwordClink;
        private boolean spikedBeetleSwordClink;
        private boolean maskedMimicSwordClink;
        private boolean rollingBonesBarSwordClink;
        private boolean moblinKingSwordClink;
        private int linkDamage;
        // Absent before initialization or while this reusable execution scratch is inactive.
        private linksawakening.world.entity.event.EntityCombatEvent.LinkCollisionResponse linkCollisionResponse;
        private boolean bodyRecoilBeforeSword;
        // Absent before initialization or while this reusable execution scratch is inactive.
        private linksawakening.world.entity.RomEnemyCombatTables.SwordDamageResult swordResult;
        private int swordDamage;
        private boolean swordResultApplied;

        EntityCombatSlot(EntityCombatResolver runtime) {
            this.runtime = Objects.requireNonNull(runtime, "runtime");
        }

        void reset(
                EnemyCombatInputs inputs,
                List<linksawakening.world.entity.event.EntityCombatEvent> events,
                RoomEntity entity) {
            this.inputs = inputs;
            this.events = events;
            this.entity = entity;
            this.booBuddyAllowsLinkCollision = false;
            this.booBuddyAllowsSwordCollision = false;
            this.peaHatGrounded = false;
            this.hidingZolSwordCollision = false;
            this.hidingZolLinkCollision = false;
            this.collisionFlashCountdown = 0;
            this.goombaStomp = false;
            this.linkCollision = false;
            this.bladeBodyContact = false;
            this.swordHit = false;
            this.writesSwordHitTarget = false;
            this.moldormTailSwordHit = false;
            this.soundChannel = null;
            this.soundId = 0;
            this.secondarySoundChannel = null;
            this.secondarySoundId = 0;
            this.enemyDamage = 0;
            this.enemySpecialAction = 0;
            this.swordPokeVfx = null;
            this.peaHatSwordClink = false;
            this.spikedBeetleSwordClink = false;
            this.maskedMimicSwordClink = false;
            this.rollingBonesBarSwordClink = false;
            this.moblinKingSwordClink = false;
            this.linkDamage = 0;
            this.linkCollisionResponse = null;
            this.bodyRecoilBeforeSword = false;
            this.swordResult = null;
            this.swordDamage = 0;
            this.swordResultApplied = false;
        }
    }

    private static boolean resolveSlotCombat(EntityCombatSlot slot) {
        if (!entityCombatGatesAcceptInitialStatus(slot)) return false;
        if (!entityCombatGatesAcceptOrdinaryCollision(slot)) return false;
        if (slot.entity.type() == EntityRomConstants.ENTITY_TURTLE_ROCK_HEAD
                && slot.entity.sourceLoadOrder() >= 0
                && slot.inputs.linkInteractive()
                && slot.runtime.linkCanTakeContactDamage) {
            int recoil = slot.runtime
                    .motions
                    .get(TurtleRockHeadController.Neck.class, TurtleRockHeadController.Neck::new)
                    .recoilX(slot.inputs.linkEntityX(), slot.inputs.linkEntityY());
            if (recoil != 0) {
                slot.runtime.linkCanTakeContactDamage = false;
                slot.events.add(EntityCombatEvent.builder(slot.entity.slot(), slot.entity.type())
                        .linkDamage(8)
                        .soundChannel(EntityCombatEvent.SoundChannel.WAVE)
                        .soundId(3)
                        .linkCollisionResponse(new EntityCombatEvent.LinkCollisionResponse(recoil & 255, 0, 24))
                        .build());
            }
        }
        if (!entityCombatGatesAcceptHandlerCollision(slot)) return false;
        if (!entityCombatGatesAcceptMovementState(slot)) return false;
        if (slot.entity.type() == EntityRomConstants.ENTITY_MOBLIN_SWORD) {
            if (slot.runtime.combatTables.readEnemyIgnoreHitsCountdown(slot.entity.slot()) != 0) return false;
            if (slot.inputs.linkInteractive() && applySwordMoblinBladeContact(slot)) return false;
        }
        if (slot.entity.type() == EntityRomConstants.ENTITY_MASTER_STALFOS) {
            var shield =
                    slot.runtime.motions.get(MasterStalfosController.Shield.class, MasterStalfosController.Shield::new);
            if (!shield.upright()
                    || !slot.inputs.linkInteractive()
                    || slot.runtime.combatTables.readEnemyIgnoreHitsCountdown(slot.entity.slot()) != 0) return false;
            if (applyWeaponClash(slot, shield.x(), shield.y(), 8, 6, shield.direction())) return false;
        }
        if (slot.entity.type() == EntityRomConstants.ENTITY_HOT_HEAD) {
            if (slot.entity.sourceLoadOrder() >= 0) {
                if (!slot.runtime
                        .motions
                        .get(HotHeadController.Contact.class, HotHeadController.Contact::new)
                        .active()) return false;
            } else if ((slot.runtime.physicsTables.readEnemyPhysicsFlags(slot.entity.slot())
                            & EntityRomConstants.ENTITY_PHYSICS_HARMLESS)
                    != 0) {
                return false;
            }
        }
        if (slot.entity.type() == EntityRomConstants.ENTITY_BLAINO) {
            var glove = slot.runtime.motions.get(BlainoController.Glove.class, BlainoController.Glove::new);
            if (glove.launched() || !slot.inputs.linkInteractive()) return false;
            boolean clash = applyWeaponClash(slot, glove.x(), glove.y(), 8, 4, glove.direction());
            if (clash || slot.bladeBodyContact) {
                glove.onContact(clash);
                return false;
            }
            // $18:6510 skips the ordinary body and sword pass during Link's recoil.
            if (slot.inputs.linkIgnoresContact()
                    || slot.runtime.shieldOrBladeRecoilThisPass
                    || slot.runtime.bodyRecoilThisPass) return false;
        }
        if (slot.entity.type() == EntityRomConstants.ENTITY_KNIGHT) resolveKnightBall(slot);
        if (!entityCombatGatesAcceptDamageCountdowns(slot)) return false;
        if (!entityCombatOverlapProbeBodyAndSword(slot)) return false;
        if (!entityCombatOverlapApplyShieldContact(slot)) return false;
        if (!entityCombatOverlapAcceptContactOrStomp(slot)) return false;
        if (!entitySwordImpactPrepare(slot)) return false;
        if (!entitySwordImpactApply(slot)) return false;
        if (!prepareLinkContact(slot)) return false;
        if (!applyLinkContactRecoil(slot)) return false;
        if (!emitLinkContactOutcome(slot)) return false;
        return true;
    }

    /** $04:6B76 calls bank 3 with the ball's active coordinates before restoring the body. */
    private static void resolveKnightBall(EntityCombatSlot slot) {
        var runtime = slot.runtime;
        var frame = slot.inputs;
        var ball = runtime.motions.get(KanaletKnight.Ball.class, KanaletKnight.Ball::new);
        if (!ball.collidable() || !frame.linkInteractive()) return;
        RoomEntity body = slot.entity;
        RoomEntity weapon = ball.positionFrom(body);
        if (!frame.linkAirborne()
                && !frame.linkIgnoresContact()
                && runtime.linkCanTakeContactDamage
                && RoomEntityCombatRules.collisionCadenceMatches(frame.frameCounter(), body.slot())
                && RoomEntityCombatRules.overlapsLink(weapon, frame.linkEntityX(), frame.linkEntityY())) {
            var v = EnemyRecoilMotion.vectorTowardsLinkForLinkCollision(
                    body.x(), body.y(), 0, frame.linkEntityX(), frame.linkEntityY(), 0x14);
            slot.events.add(EntityCombatEvent.builder(body.slot(), body.type())
                    .linkDamage(runtime.slotProperties.contactDamage(body.slot()))
                    .linkCollisionResponse(new EntityCombatEvent.LinkCollisionResponse(v.x() & 255, v.y() & 255, 0x10))
                    .build());
            runtime.linkCanTakeContactDamage = false;
            runtime.bodyRecoilThisPass = true;
        }
        if (runtime.swordHitTarget == body.slot() + 1
                || runtime.combatTables.readEnemyIgnoreHitsCountdown(body.slot()) != 0
                || runtime.combatTables.readEnemyFlashCountdown(body.slot()) > 1) return;
        var attack = frame.attackContext();
        boolean clash = frame.swordCollisionActive()
                ? RoomEntityCombatRules.overlapsSword(
                        weapon, frame.swordX(), frame.swordWidth(), frame.swordY(), frame.swordHeight())
                : attack.usingShield()
                        && attack.shieldX(frame.linkEntityX()) != 0
                        && RoomEntityCombatRules.overlapsSword(
                                weapon,
                                attack.shieldX(frame.linkEntityX()),
                                attack.shieldWidth(),
                                attack.shieldY(frame.linkEntityY()),
                                attack.shieldHeight());
        if (!clash) return;
        ball.deflect();
        var vector = EnemyRecoilMotion.vectorTowardsLinkForLinkCollision(
                body.x(), body.y(), 0, frame.linkEntityX(), frame.linkEntityY(), 0x12);
        slot.events.add(EntityCombatEvent.builder(body.slot(), body.type())
                .soundChannel(EntityCombatEvent.SoundChannel.JINGLE)
                .soundId(7)
                .swordPokeVfx(new EntityCombatEvent.SwordPokeVfx(weapon.x(), weapon.y()))
                .linkCollisionResponse(
                        new EntityCombatEvent.LinkCollisionResponse(vector.x() & 255, vector.y() & 255, 12))
                .linkAction(EntityCombatEvent.LinkAction.KNIGHT_BALL_DEFLECTION)
                .build());
        runtime.shieldOrBladeRecoilThisPass = true;
    }

    private static boolean prepareLinkContact(EntityCombatSlot slot) {
        var runtime = slot.runtime;

        if (slot.linkCollision && slot.entity.type() == EntityRomConstants.ENTITY_GEL) {
            var zolGelMotion = runtime.motions.get(ZolGelMotion.class, ZolGelMotion::new);
            zolGelMotion.onLinkCollision(slot.entity.slot());
        }
        // ApplyLinkCollisionWithEnemy's Gel branch ($03:6D3D) returns
        // immediately after starting the cling, before damage/recoil.
        slot.linkDamage = slot.linkCollision && slot.entity.type() != EntityRomConstants.ENTITY_GEL
                ? runtime.slotProperties.contactDamage(slot.entity.slot())
                : 0;
        if ((slot.entity.type() == EntityRomConstants.ENTITY_GOOMBA
                        || slot.entity.type() == EntityRomConstants.ENTITY_KNIGHT
                        || slot.entity.type() == EntityRomConstants.ENTITY_MOBLIN
                        || slot.entity.type() == EntityRomConstants.ENTITY_OCTOROK
                        || slot.entity.type() == EntityRomConstants.ENTITY_LEEVER
                        || slot.entity.type() == EntityRomConstants.ENTITY_MOBLIN_SWORD)
                && (slot.inputs.linkIgnoresContact()
                        || runtime.shieldOrBladeRecoilThisPass
                        || runtime.bodyRecoilThisPass)) slot.linkDamage = 0;
        if ((runtime.physicsTables.readEnemyPhysicsFlags(slot.entity.slot())
                        & EntityRomConstants.ENTITY_PHYSICS_HARMLESS)
                != 0) {
            // func_003_6CC0 keeps CheckLinkCollisionWithEnemy's carry
            // result for harmless entities but suppresses Link damage.
            slot.linkDamage = 0;
        }
        slot.linkCollisionResponse = EntityCombatEvent.LinkCollisionResponse.NONE;
        // The roaming and chasing Leever handlers call $03:6E28, which tests body before weapon.
        slot.bodyRecoilBeforeSword = slot.entity.type() == EntityRomConstants.ENTITY_KNIGHT
                || slot.entity.type() == EntityRomConstants.ENTITY_OCTOROK
                || slot.entity.type() == EntityRomConstants.ENTITY_LEEVER
                || slot.entity.type() == EntityRomConstants.ENTITY_MOBLIN
                || slot.entity.type() == EntityRomConstants.ENTITY_MOBLIN_SWORD;
        return true;
    }

    private static boolean applyLinkContactRecoil(EntityCombatSlot slot) {
        var runtime = slot.runtime;
        var frame = slot.inputs;

        if (slot.entity.type() == EntityRomConstants.ENTITY_ANGLER_FISH && slot.swordHit) {
            int offset = slot.entity.sourceLoadOrder() >= 0 ? 16 : 0;
            var v = EnemyRecoilMotion.vectorTowardsLinkForLinkCollision(
                    slot.entity.x() - offset,
                    slot.entity.y() - offset,
                    slot.entity.z(),
                    frame.linkEntityX(),
                    frame.linkEntityY(),
                    0x14);
            slot.linkCollisionResponse = new EntityCombatEvent.LinkCollisionResponse(v.x() & 255, v.y() & 255, 8);
        }
        if ((slot.entity.type() == EntityRomConstants.ENTITY_MOLDORM
                        || slot.entity.type() == EntityRomConstants.ENTITY_TURTLE_ROCK_HEAD)
                && slot.swordPokeVfx != null) {
            // The head clink ($03:70FF) uses the same Link recoil as body contact
            // without adding damage. It can occur during a Feather jump.
            EnemyRecoilMotion.Vector vector = EnemyRecoilMotion.vectorTowardsLinkForLinkCollision(
                    slot.entity.x(),
                    slot.entity.y(),
                    slot.entity.z(),
                    frame.linkEntityX(),
                    frame.linkEntityY(),
                    slot.entity.type() == EntityRomConstants.ENTITY_MOLDORM ? 0x18 : 0x14);
            slot.linkCollisionResponse =
                    new EntityCombatEvent.LinkCollisionResponse(vector.x() & 0xFF, vector.y() & 0xFF, 0x10);
            runtime.shieldOrBladeRecoilThisPass = true;
            runtime.lastLinkRecoilSlot = slot.entity.slot();
        }

        if (slot.linkDamage > 0
                && (!slot.swordHit || slot.bodyRecoilBeforeSword)
                && RoomEntityCombatRules.usesStandardLinkContactResponse(slot.entity.type())) {
            if (slot.entity.type() == EntityRomConstants.ENTITY_ROLLING_BONES_BAR) {
                // $03:6DE9-6DED / $03:6FA7-6FB8: horizontal only.
                int speedX = ((frame.linkEntityX() - slot.entity.x()) & 0xFF) < 0x80 ? 0x18 : 0xE8;
                slot.linkCollisionResponse = new EntityCombatEvent.LinkCollisionResponse(speedX, 0, 0x10);
            } else {
                // $03:6DFA-6E02 selects the magnitude of Link's recoil.
                int speed = slot.entity.type() == EntityRomConstants.ENTITY_MOLDORM ? 0x18 : 0x14;
                EnemyRecoilMotion.Vector vector = EnemyRecoilMotion.vectorTowardsLinkForLinkCollision(
                        slot.entity.x(),
                        slot.entity.y(),
                        slot.entity.z(),
                        frame.linkEntityX(),
                        frame.linkEntityY(),
                        speed);
                slot.linkCollisionResponse =
                        new EntityCombatEvent.LinkCollisionResponse(vector.x() & 0xFF, vector.y() & 0xFF, 0x10);
            }
        }
        var moblinKingMotion = runtime.motions.get(MoblinKingMotion.class, MoblinKingMotion::new);
        if (slot.linkDamage > 0
                && !slot.swordHit
                && slot.entity.type() == EntityRomConstants.ENTITY_MOBLIN_KING
                && moblinKingMotion.state(slot.entity.slot()) == 9
                && runtime.physicsTables.readEnemyTransitionCountdown(slot.entity.slot()) == 0x60) {
            slot.linkCollisionResponse = new EntityCombatEvent.LinkCollisionResponse(
                    moblinKingMotion.speedX(slot.entity.slot()), 0, 0x28, 0x40);
        }
        if (slot.linkDamage > 0 && runtime.linkCanTakeContactDamage) {
            // $03:6DF4 marks Facade's flying tile or pot for smashing on body contact.
            if (slot.entity.type() == EntityRomConstants.ENTITY_FACADE) {
                runtime.combatTables.writeEnemyFlashCountdown(slot.entity.slot(), 2);
            }
            runtime.linkCanTakeContactDamage = false;
            if (slot.linkCollisionResponse.active()) {
                runtime.bodyRecoilThisPass = true;
                runtime.lastLinkRecoilSlot = slot.entity.slot();
            }
        }
        return true;
    }

    private static boolean emitLinkContactOutcome(EntityCombatSlot slot) {
        slot.events.add(
                linksawakening.world.entity.event.EntityCombatEvent.builder(slot.entity.slot(), slot.entity.type())
                        .linkDamage(slot.linkDamage)
                        .swordHit(slot.swordHit)
                        .enemyDamage(slot.enemyDamage)
                        .enemySpecialAction(slot.enemySpecialAction)
                        .soundChannel(slot.soundChannel)
                        .soundId(slot.soundId)
                        .secondarySoundChannel(slot.secondarySoundChannel)
                        .secondarySoundId(slot.secondarySoundId)
                        .swordPokeVfx(slot.swordPokeVfx)
                        .linkAction(
                                slot.writesSwordHitTarget
                                        ? EntityCombatEvent.LinkAction.RECORD_SWORD_HIT_TARGET
                                        : EntityCombatEvent.LinkAction.NONE)
                        .linkCollisionResponse(slot.linkCollisionResponse)
                        .build());
        return true;
    }

    public List<EntityCombatEvent> resolveCombat(EntityAttackContactFrame inputs) {
        int frameCounter = inputs.frameCounter();
        int linkEntityX = inputs.linkEntityX();
        int linkEntityY = inputs.linkEntityY();
        boolean linkAirborne = inputs.linkAirborne();
        int linkVerticalVelocity = inputs.linkVerticalVelocity();
        boolean linkInteractive = inputs.linkInteractive();
        boolean swordCollisionActive = inputs.swordCollisionActive();
        int swordX = inputs.swordX();
        int swordWidth = inputs.swordWidth();
        int swordY = inputs.swordY();
        int swordHeight = inputs.swordHeight();
        return resolveCombat(new EnemyCombatFrame(
                frameCounter,
                linkEntityX,
                linkEntityY,
                linkAirborne,
                linkVerticalVelocity,
                linkInteractive,
                swordCollisionActive,
                swordX,
                swordWidth,
                swordY,
                swordHeight,
                EnemyAttackContext.standard()));
    }

    public List<EntityCombatEvent> resolveCombat(EntitySwordContactFrame inputs) {
        int frameCounter = inputs.frameCounter();
        int linkEntityX = inputs.linkEntityX();
        int linkEntityY = inputs.linkEntityY();
        boolean linkAirborne = inputs.linkAirborne();
        boolean linkInteractive = inputs.linkInteractive();
        boolean swordCollisionActive = inputs.swordCollisionActive();
        int swordX = inputs.swordX();
        int swordWidth = inputs.swordWidth();
        int swordY = inputs.swordY();
        int swordHeight = inputs.swordHeight();
        return resolveCombat(new EnemyCombatFrame(
                frameCounter,
                linkEntityX,
                linkEntityY,
                linkAirborne,
                0,
                linkInteractive,
                swordCollisionActive,
                swordX,
                swordWidth,
                swordY,
                swordHeight,
                EnemyAttackContext.standard()));
    }

    public List<EntityCombatEvent> resolveCombat(EntityVerticalContactFrame inputs) {
        int frameCounter = inputs.frameCounter();
        int linkEntityX = inputs.linkEntityX();
        int linkEntityY = inputs.linkEntityY();
        boolean linkAirborne = inputs.linkAirborne();
        boolean linkInteractive = inputs.linkInteractive();
        boolean swordCollisionActive = inputs.swordCollisionActive();
        int swordX = inputs.swordX();
        int swordWidth = inputs.swordWidth();
        int swordY = inputs.swordY();
        int swordHeight = inputs.swordHeight();
        EnemyAttackContext attackContext = inputs.attackContext();
        return resolveCombat(new EnemyCombatFrame(
                frameCounter,
                linkEntityX,
                linkEntityY,
                linkAirborne,
                0,
                linkInteractive,
                swordCollisionActive,
                swordX,
                swordWidth,
                swordY,
                swordHeight,
                attackContext));
    }
}
