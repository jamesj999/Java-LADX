package linksawakening.world.entity;

import static linksawakening.world.entity.EntityMotionMath.addFallingSpeedToPosition;
import static linksawakening.world.entity.EntityMotionMath.sourceGenieSteerStep;
import static linksawakening.world.entity.EntitySnapshots.withPositionAndVariant;
import static linksawakening.world.entity.EntitySnapshots.withStatus;
import static linksawakening.world.entity.EntitySnapshots.withZ;

import java.util.Arrays;
import java.util.Objects;
import java.util.function.IntSupplier;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.vfx.TransientVfxType;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.entity.event.TransientVfxRequest;
import linksawakening.world.entity.motion.BossIntroMotion;
import linksawakening.world.entity.motion.EnemyRecoilMotion;
import linksawakening.world.entity.motion.GenieMotion;
import linksawakening.world.entity.motion.ThrownEntityMotion;

/** Bank-$04 GenieEntityHandler jar, body, projectile and destruction sequences.
 *
 * Jar, body, thrown rocks and destruction are phases of one Genie encounter whose shared slot arrays and lifecycle must advance together.
 */
public final class GenieEntityController {
    private final State encounter;
    private final EntitySpriteViews sprites;
    private final EntityLinkView link;
    private final EntityPresentationState presentation;
    private final EntityRoomInspection roomInspection;
    private final EntityBossRewards bossRewards;
    private final EntityCombatTables combatTables;
    private final EntityEventChannels events;
    private final EntityLiftState liftThrow;
    private final EntityMotionRegistry motions;
    private final EntityPhysicsTables physicsTables;
    private final EntityPlayerSpawns entityPlayerSpawns;
    private final EntitySlotLifecycle lifecycle;
    private final EntitySlotProperties slotProperties;
    private final EntitySlots slots;

    GenieEntityController(
            State encounter,
            EntitySpriteViews sprites,
            EntityLinkView link,
            EntityPresentationState presentation,
            EntityRoomInspection roomInspection,
            EntityBossRewards bossRewards,
            EntityEventChannels events,
            EntityLiftState liftThrow,
            EntityMotionRegistry motions,
            EntityPlayerSpawns entityPlayerSpawns,
            EntitySlotLifecycle lifecycle,
            EntitySlotProperties slotProperties,
            EntitySlots slots) {
        EntityCombatTables combatTables = slots.combat();
        EntityPhysicsTables physicsTables = slots.physics();
        this.sprites = Objects.requireNonNull(sprites);
        this.encounter = Objects.requireNonNull(encounter, "encounter");
        this.link = Objects.requireNonNull(link, "link");
        this.presentation = Objects.requireNonNull(presentation, "presentation");
        this.roomInspection = Objects.requireNonNull(roomInspection, "roomInspection");
        this.bossRewards = Objects.requireNonNull(bossRewards, "bossRewards");
        this.combatTables = Objects.requireNonNull(combatTables, "combatTables");
        this.events = Objects.requireNonNull(events, "events");
        this.liftThrow = Objects.requireNonNull(liftThrow, "liftThrow");
        this.motions = Objects.requireNonNull(motions, "motions");
        this.physicsTables = Objects.requireNonNull(physicsTables, "physicsTables");
        this.entityPlayerSpawns = Objects.requireNonNull(entityPlayerSpawns, "entityPlayerSpawns");
        this.lifecycle = Objects.requireNonNull(lifecycle, "lifecycle");
        this.slotProperties = Objects.requireNonNull(slotProperties, "slotProperties");
        this.slots = Objects.requireNonNull(slots, "slots");
    }

    public boolean advanceActiveSlot(EntityFrameExecution frame) {
        var slotState = frame.slotFrame();
        var frameInput = frame.inputs();
        var timerGates = frame.gates();
        if (slotState.status() != EntityStatus.ACTIVE || slotState.wasInitializing()) return true;
        RoomEntity entity = slotState.entity();
        int slot = entity.slot();

        boolean introCanAdvance = !link.inventoryAppearing() && !roomInspection.roomTransitionActive();
        BossIntroMotion.Update bossIntro = introCanAdvance
                ? motions.get(BossIntroMotion.class, BossIntroMotion::new)
                        .advance(
                                slotProperties.options1(slot),
                                entity.type(),
                                roomInspection.entityMapId(),
                                lifecycle.transitionSequenceCounter())
                : BossIntroMotion.Update.none();
        if (bossIntro.musicTrack() >= 0) {
            presentation.writePendingMusicTrack(bossIntro.musicTrack());
        }
        if (bossIntro.dialogLowId() >= 0) {
            events.dialog(new DialogRequest(bossIntro.dialogTableId(), bossIntro.dialogLowId()));
        }
        boolean genieThresholdReached = jarDamageCounter(slot) >= GenieMotion.JAR_HEALTH_THRESHOLD;
        if (phase(slot) == 0 && !genieThresholdReached) {
            setGenieControllerSlot(slot);
        }
        if (phase(slot) == 0
                && (genieThresholdReached || roomInspection.genieState0Interactive(frameInput.creditsGameplay()))) {
            advanceGenieJar(entity, frameInput.linkEntityY());
            if (!slots.get(slot).loaded()) {
                return false;
            }
            if (genieActiveState(slot) == 3) pursueLink(frame, slots.get(slot));
            else if (genieActiveState(slot) == 2 && advanceStunnedJar(frame, slots.get(slot))) return false;
            slotState.updated(slots.get(slot));
        }
        if (phase(slot) == 2 && roomInspection.genieState0Interactive(frameInput.creditsGameplay())) {
            advanceGenieAppearance(entity);
            if (!slots.get(slot).loaded()) {
                return false;
            }
            slotState.updated(slots.get(slot));
        }
        if (phase(slot) == 3 && roomInspection.genieState0Interactive(frameInput.creditsGameplay())) {
            advanceGenieSideProjectile(entity, frameInput.frameCounter());
            if (!slots.get(slot).loaded()) {
                return false;
            }
            slotState.updated(slots.get(slot));
        }
        if (phase(slot) == 4 && roomInspection.genieState0Interactive(frameInput.creditsGameplay())) {
            if (timerGates.handlerLinkCollisionEnabled()) applyGenieContact(entity, frameInput);
            advanceGenieFireball(entity, frameInput.frameCounter());
            if (!slots.get(slot).loaded()) {
                return false;
            }
            slotState.updated(slots.get(slot));
        }
        if (phase(slot) == 1 && roomInspection.genieState0Interactive(frameInput.creditsGameplay())) {
            setGenieSharedBodySpeedX(genieSpeedX(slot) & 0xFF);
            setGenieSharedBodySpeedY(genieSpeedY(slot) & 0xFF);
            if (genieActiveState(slot) == 4 && strikeReleasedGenie(frame, entity)) return false;
            if (genieActiveState(slot) != 5 && timerGates.handlerLinkCollisionEnabled()) {
                applyGenieContact(entity, frameInput);
            }
            advanceGenieBody(
                    entity,
                    frameInput.frameCounter(),
                    frameInput.linkEntityX(),
                    frameInput.linkEntityY(),
                    frameInput.randomByteSupplier());
            if (!slots.get(slot).loaded()) {
                return false;
            }
            slotState.updated(slots.get(slot));
        }
        if (sprites.supportsPresentation()) {
            RoomEntity current = slots.get(slot);
            int phase = phase(slot);
            int animation =
                    switch (phase) {
                        case 0 -> genieActiveState(slot) == 1 || genieActiveState(slot) == 3
                                ? (frameInput.frameCounter() >>> 3) & 3
                                : 0;
                        case 1 -> (frameInput.frameCounter() >>> 3) & 1;
                        case 2 -> physicsTables.readEnemyTransitionCountdown(slot) >>> 3;
                        default -> 0;
                    };
            var definition = sprites.forGeniePhase(phase, animation, phase == 0 ? current.z() : 0);
            slotState.updated(
                    sprites.present(current, definition, phase == 0 || phase == 2 ? 0 : current.spriteVariant()));
        }
        return true;
    }

    public void advanceGenieJar(RoomEntity jarEntity, int linkEntityY) {
        this.genieJarStep.run(jarEntity, linkEntityY);
    }

    RoomEntity advanceGenieJarAttract(RoomEntity jar) {
        int slot = jar.slot();
        if (encounter.romPrivateState3[slot] != 0) return jar;
        EnemyRecoilMotion.Vector towardCenter =
                EnemyRecoilMotion.vectorTowardsLinkForLinkCollision(jar.x(), jar.y(), jar.z(), 0x50, 0x48, 0x08);
        encounter.genieSpeedX[slot] = towardCenter.x() & 0xFF;
        encounter.genieSpeedY[slot] = towardCenter.y() & 0xFF;
        if ((((jar.x() - 0x50 + 0x02) & 0xFF) < 0x04) && (((jar.y() - 0x48 + 0x02) & 0xFF) < 0x04)) {
            encounter.romPrivateState3[slot] = (encounter.romPrivateState3[slot] + 1) & 0xFF;
        }
        int x = addFallingSpeedToPosition(jar.x(), encounter.genieSpeedX[slot], encounter.genieSpeedXAccumulator, slot);
        int y = addFallingSpeedToPosition(jar.y(), encounter.genieSpeedY[slot], encounter.genieSpeedYAccumulator, slot);
        return withPositionAndVariant(jar, x, y, jar.spriteVariant());
    }

    private void pursueLink(EntityFrameExecution frame, RoomEntity jar) {
        int slot = jar.slot();
        var input = frame.inputs();
        var toward = EnemyRecoilMotion.vectorTowardsLinkForLinkCollision(
                jar.x(), jar.y(), jar.z(), input.linkEntityX(), input.linkEntityY(), 0x0C);
        if (combatTables.readEnemyFlashCountdown(slot) != 0) {
            combatTables.writeEnemyFlashCountdown(slot, 0);
            encounter.genieActiveState[slot] = 2;
            encounter.genieSpeedZ[slot] = 0x20;
            var recoil = EnemyRecoilMotion.vectorTowardsLinkForLinkCollision(
                    jar.x(), jar.y(), jar.z(), input.linkEntityX(), input.linkEntityY(), 8);
            encounter.genieSpeedX[slot] = -recoil.x();
            encounter.genieSpeedY[slot] = -recoil.y();
            physicsTables.writeEnemyTransitionCountdown(slot, 0xC0);
            return;
        }
        physicsTables.writeEnemyPhysicsFlags(slot, 1);
        combatTables.writeEnemyHitboxFlags(slot, 0);
        if (input.swordCollisionActive()
                && RoomEntityCombatRules.overlapsDefaultSwordHitbox(
                        jar, input.swordX(), input.swordWidth(), input.swordY(), input.swordHeight())) {
            combatTables.writeEnemyFlashCountdown(slot, 0x10);
        }
        if (genieJarStep.landed) {
            encounter.genieSpeedZ[slot] = 0x10;
            encounter.genieSpeedX[slot] = toward.x();
            encounter.genieSpeedY[slot] = toward.y();
            events.sound(slot, EntityRomConstants.ENTITY_GENIE, EntityCombatEvent.SoundChannel.JINGLE, 0x20);
        }
        moveJar(jar, input.backgroundCollision());
    }

    private boolean advanceStunnedJar(EntityFrameExecution frame, RoomEntity jar) {
        int slot = jar.slot();
        int countdown = physicsTables.readEnemyTransitionCountdown(slot);
        if (countdown == 1) {
            encounter.genieActiveState[slot] = 3;
            return false;
        }
        if (countdown != 0) {
            if (jar.z() == 0) {
                if (countdown >= 0x28
                        && !encounter.jarHintShown
                        && (encounter.genieSpeedX[slot] | encounter.genieSpeedY[slot]) != 0) {
                    encounter.jarHintShown = true;
                    events.dialog(new DialogRequest(1, 0x7F));
                }
                encounter.genieSpeedX[slot] =
                        countdown >= 0x28 ? 0 : (frame.inputs().frameCounter() & 4) == 0 ? 8 : -8;
                encounter.genieSpeedY[slot] = 0;
            }
            jar = moveJar(jar, frame.inputs().backgroundCollision());
        }
        if (frame.linkState().braceletPressed()
                && ((jar.x() - frame.inputs().linkEntityX() + 16) & 255) < 32
                && ((jar.y() - jar.z() - frame.inputs().linkEntityY() + 16) & 255) < 32
                && frame.playerCommands().beginLift(slot, frame.inputs().romLinkDirection())) {
            physicsTables.writeEnemyTransitionCountdown(slot, 8);
            events.sound(slot, EntityRomConstants.ENTITY_GENIE, EntityCombatEvent.SoundChannel.WAVE, 2);
            return true;
        }
        return false;
    }

    private RoomEntity moveJar(RoomEntity jar, RoomEntityBackgroundCollision collision) {
        int slot = jar.slot();
        int vx = (byte) encounter.genieSpeedX[slot];
        int vy = (byte) encounter.genieSpeedY[slot];
        int x = addFallingSpeedToPosition(jar.x(), vx, encounter.genieSpeedXAccumulator, slot);
        int y = addFallingSpeedToPosition(jar.y(), vy, encounter.genieSpeedYAccumulator, slot);
        if (x != jar.x() && collision.blocks(jar, vx < 0 ? 1 : 0, x, jar.y())) x = jar.x();
        if (y != jar.y() && collision.blocks(jar, vy < 0 ? 2 : 3, x, y)) y = jar.y();
        var moved = withPositionAndVariant(jar, x, y, jar.spriteVariant());
        slots.replace(slot, moved);
        return moved;
    }

    public void advanceGenieAppearance(RoomEntity appearance) {
        int slot = appearance.slot();
        int countdown = this.physicsTables.readEnemyTransitionCountdown(slot);
        if ((countdown & 0x80) != 0) {
            if ((countdown & 0x7F) == 0) {
                if (this.encounter.genieControllerSlot >= 0
                        && this.encounter.genieControllerSlot < this.slots.size()
                        && this.slots.get(this.encounter.genieControllerSlot).loaded()
                        && this.slots.get(this.encounter.genieControllerSlot).type()
                                == EntityRomConstants.ENTITY_GENIE) {
                    this.encounter.genieActiveState[this.encounter.genieControllerSlot] = 3;
                }
                this.lifecycle.disableEntityWithoutPersistence(slot);
            }
            return;
        }
        if (countdown == 0) {
            this.lifecycle.disableEntityWithoutPersistence(slot);
            return;
        }
        if (countdown == 0x06) {
            this.spawnGenieEntity(
                    appearance.x(), Math.max(appearance.y(), 0x14), 1, 0x40, GenieMotion.INITIAL_HEALTH, 0x01, 0x8C);
        }
    }

    public void advanceGenieBody(
            RoomEntity body, int frameCounter, int linkEntityX, int linkEntityY, IntSupplier randomByteSupplier) {
        this.genieBodyStep.run(body, frameCounter, linkEntityX, linkEntityY, randomByteSupplier);
    }

    int spawnGenieAimedFireball(RoomEntity body, int bodySlot, int linkEntityX, int linkEntityY) {
        int xOffset = (this.physicsTables.readEntityInertia(bodySlot) & 1) == 0 ? -0x0C : 0x0C;
        int fireballSlot = this.spawnGenieEntity(
                body.x() + xOffset, body.y(), 4, 0, GenieMotion.INITIAL_HEALTH, 0x12, GenieMotion.INITIAL_HITBOX_FLAGS);
        if (fireballSlot < 0) {
            return -1;
        }
        this.physicsTables.writeEntityInertia(bodySlot, (this.physicsTables.readEntityInertia(bodySlot) + 1) & 0xFF);
        this.encounter.genieSpeedZ[fireballSlot] = 0x24;
        EnemyRecoilMotion.Vector towardLink = EnemyRecoilMotion.vectorTowardsLinkForLinkCollision(
                body.x() + xOffset, body.y(), 0, linkEntityX, linkEntityY, 0x1F);
        this.encounter.genieSpeedX[fireballSlot] = towardLink.x() & 0xFF;
        this.encounter.genieSpeedY[fireballSlot] = towardLink.y() & 0xFF;
        this.events.sound(bodySlot, EntityRomConstants.ENTITY_GENIE, EntityCombatEvent.SoundChannel.NOISE, 0x28);
        return fireballSlot;
    }

    public void advanceGenieDestruction(RoomEntity genie, int frameCounter, IntSupplier randomByteSupplier) {
        int slot = genie.slot();
        if (!this.encounter.genieDeathInitialized[slot]) {
            this.encounter.genieDeathInitialized[slot] = true;
            this.encounter.genieActiveState[slot] = 0;
            this.bossRewards.writeBossAgonySfxCountdown(0x03);
            this.bossRewards.writeBossAgonySourceSlot(slot);
        }
        this.combatTables.writeEnemyFlashCountdown(slot, frameCounter & 0xFF);
        switch (this.encounter.genieActiveState[slot]) {
            case 0 -> {
                this.physicsTables.writeEnemyTransitionCountdown(slot, 0x40);
                this.encounter.genieActiveState[slot] = 1;
            }
            case 1 -> {
                if (this.physicsTables.readEnemyTransitionCountdown(slot) == 0) {
                    this.physicsTables.writeEnemyTransitionCountdown(slot, 0xA0);
                    this.encounter.genieActiveState[slot] = 2;
                }
            }
            default -> {
                int countdown = this.physicsTables.readEnemyTransitionCountdown(slot);
                if (countdown == 0) {
                    this.bossRewards.spawnMoldormHeartContainer(genie);
                    this.lifecycle.disableEntityWithoutPersistence(slot);
                    this.events.sound(
                            slot, EntityRomConstants.ENTITY_GENIE, EntityCombatEvent.SoundChannel.NOISE, 0x1A);
                    return;
                }
                if ((countdown & 0x07) == 0) {
                    int x = (genie.x() + ((randomByteSupplier.getAsInt() & 0x1F) - 0x10)) & 0xFF;
                    int y = ((genie.y() - genie.z()) + ((randomByteSupplier.getAsInt() & 0x1F) - 0x10)) & 0xFF;
                    this.events.vfx(new TransientVfxRequest(TransientVfxType.POOF, x, y));
                    this.events.sound(
                            slot, EntityRomConstants.ENTITY_GENIE, EntityCombatEvent.SoundChannel.NOISE, 0x13);
                }
            }
        }
    }

    public void advanceGenieSideProjectile(RoomEntity projectile, int frameCounter) {
        int slot = projectile.slot();
        int combinedSpeedX = (this.encounter.genieSpeedX[slot] + this.encounter.genieSharedBodySpeedX) & 0xFF;
        int combinedSpeedY = (this.encounter.genieSpeedY[slot] + this.encounter.genieSharedBodySpeedY) & 0xFF;
        int x = addFallingSpeedToPosition(projectile.x(), combinedSpeedX, this.encounter.genieSpeedXAccumulator, slot);
        int y = addFallingSpeedToPosition(projectile.y(), combinedSpeedY, this.encounter.genieSpeedYAccumulator, slot);
        RoomEntity moved = withPositionAndVariant(projectile, x, y, (frameCounter >>> 3) & 1);
        if (this.encounter.genieActiveState[slot] == 0) {
            int z = addFallingSpeedToPosition(
                    moved.z(), this.encounter.genieSpeedZ[slot], this.encounter.genieSpeedZAccumulator, slot);
            this.encounter.genieSpeedZ[slot] = (this.encounter.genieSpeedZ[slot] - 2) & 0xFF;
            if ((z & 0x80) != 0) {
                z = 0;
                this.encounter.genieActiveState[slot] = 1;
                this.physicsTables.writeEnemyTransitionCountdown(slot, 0x08);
                this.encounter.genieSpeedX[slot] = 0xE0;
            }
            this.slots.replace(slot, withZ(moved, z));
            return;
        }
        this.slots.replace(slot, moved);
        if (this.physicsTables.readEnemyTransitionCountdown(slot) == 0) {
            this.lifecycle.disableEntityWithoutPersistence(slot);
        }
    }

    private static boolean overlapsBody(RoomEntity entity, int x, int width, int y, int height) {
        return width > 0
                && height > 0
                && Math.abs((byte) (entity.x() + 16 - x)) < 16 + width
                && Math.abs((byte) (entity.y() - entity.z() + 4 - y)) < 10 + height;
    }

    private boolean strikeReleasedGenie(EntityFrameExecution frame, RoomEntity body) {
        var input = frame.inputs();
        int slot = body.slot();
        if (!input.swordCollisionActive()
                || combatTables.readEnemyIgnoreHitsCountdown(slot) != 0
                || combatTables.readEnemyFlashCountdown(slot) != 0
                || !overlapsBody(body, input.swordX(), input.swordWidth(), input.swordY(), input.swordHeight()))
            return false;
        var attack = frame.linkState().attackContext();
        int damage = frame.enemyCombatTables()
                .resolveSwordDamage(body.type(), combatTables.readEnemyHealthGroup(slot), attack)
                .numericDamage();
        if (damage == 0) return false;
        int health = Math.max(0, combatTables.readEnemyHealth(slot) - damage);
        combatTables.writeEnemyHealth(slot, health);
        combatTables.writeEnemyIgnoreHitsCountdown(slot, attack.powerRecoil() ? 0x20 : 0x0A);
        combatTables.writeEnemyFlashCountdown(slot, 0x18);
        events.combat(EntityCombatEvent.builder(slot, body.type())
                .swordHit(true)
                .enemyDamage(damage)
                .soundChannel(EntityCombatEvent.SoundChannel.WAVE)
                .soundId(health == 0 ? 0x10 : 7)
                .build());
        if (health > 0) return false;
        slots.replace(slot, withStatus(body, EntityStatus.DYING));
        return true;
    }

    private void applyGenieContact(RoomEntity entity, EntityFrameInputLatch input) {
        var target = input.projectileLinkState();
        if (!RoomEntityCombatRules.collisionCadenceMatches(input.frameCounter(), entity.slot())
                || target.motionState() >= EnemyProjectileCollision.LINK_MOTION_NON_INTERACTIVE
                || target.z() != 0
                || target.ignoringContactCollisions()
                || target.invincibilityCounter() != 0
                || target.animationState() == 0x4E
                || target.animationState() == 0x4F) return;
        // HitboxPositions._0C, selected by Genie's initial flags ($8C).
        if (!overlapsBody(entity, target.x() + 8, 4, target.y() + 8, 4)) return;
        var recoil = EnemyRecoilMotion.vectorTowardsLinkForLinkCollision(
                entity.x(), entity.y(), entity.z(), target.x(), target.y(), 0x14);
        events.combat(EntityCombatEvent.builder(entity.slot(), entity.type())
                .linkDamage(slotProperties.contactDamage(entity.slot()))
                .soundChannel(EntityCombatEvent.SoundChannel.WAVE)
                .soundId(EnemyProjectileCollision.WAVE_LINK_HURT)
                .linkCollisionResponse(
                        new EntityCombatEvent.LinkCollisionResponse(recoil.x() & 255, recoil.y() & 255, 0x10))
                .build());
    }

    public void advanceGenieFireball(RoomEntity fireball, int frameCounter) {
        int slot = fireball.slot();
        int x = addFallingSpeedToPosition(
                fireball.x(), encounter.genieSpeedX[slot], encounter.genieSpeedXAccumulator, slot);
        int y = addFallingSpeedToPosition(
                fireball.y(), encounter.genieSpeedY[slot], encounter.genieSpeedYAccumulator, slot);
        int z = addFallingSpeedToPosition(
                fireball.z(), encounter.genieSpeedZ[slot], encounter.genieSpeedZAccumulator, slot);
        encounter.genieSpeedZ[slot] = (encounter.genieSpeedZ[slot] - 2) & 0xFF;
        if ((z & 0x80) != 0) {
            this.lifecycle.disableEntityWithoutPersistence(slot);
            return;
        }
        this.slots.replace(slot, withZ(withPositionAndVariant(fireball, x, y, (frameCounter >>> 3) & 1), z));
    }

    int spawnGenieBody(GenieMotion.BodySpawnRequest request) {
        return spawnGenieEntity(
                request.x(),
                request.y(),
                request.privateState1(),
                request.transitionCountdown(),
                request.health(),
                GenieMotion.INITIAL_PHYSICS_FLAGS,
                GenieMotion.INITIAL_HITBOX_FLAGS);
    }

    int spawnGenieEntity(
            int x, int y, int privateState1, int transitionCountdown, int health, int physicsFlags, int hitboxFlags) {
        int freeSlot = this.slots.findFree(this.slots.size() - 1);
        if (freeSlot < 0) {
            return -1;
        }
        EntitySpriteDefinition definition = sprites.forGeniePhase(privateState1, 0, 0);
        int variant = definition.supported() ? definition.initialVariant() : -1;
        this.slots.replace(
                freeSlot,
                new RoomEntity(
                        freeSlot,
                        -1,
                        EntityRomConstants.ENTITY_GENIE,
                        x & 0xFF,
                        y & 0xFF,
                        EntityStatus.ACTIVE,
                        definition,
                        variant,
                        0,
                        0,
                        0,
                        -1,
                        false));
        this.lifecycle.initializeHealthGroup(freeSlot);
        this.encounter.genieActiveState[freeSlot] = 0;
        this.encounter.handlerState[freeSlot] = privateState1 & 0xFF;
        this.encounter.romPrivateState2[freeSlot] = 0;
        this.encounter.romPrivateState3[freeSlot] = 0;
        this.encounter.romPrivateState4[freeSlot] = 0;
        this.encounter.geniePrivateCountdown1[freeSlot] = 0;
        this.encounter.geniePrivateCountdown2[freeSlot] = 0;
        this.encounter.genieDirection[freeSlot] = 0;
        this.encounter.genieDeathInitialized[freeSlot] = false;
        this.encounter.genieSpeedX[freeSlot] = 0;
        this.encounter.genieSpeedY[freeSlot] = 0;
        this.encounter.genieSpeedZ[freeSlot] = 0;
        this.encounter.genieSpeedXAccumulator[freeSlot] = 0;
        this.encounter.genieSpeedYAccumulator[freeSlot] = 0;
        this.encounter.genieSpeedZAccumulator[freeSlot] = 0;
        var genieMotion = this.motions.get(GenieMotion.class, GenieMotion::new);
        genieMotion.clear(freeSlot);
        this.physicsTables.writeEnemyTransitionCountdown(freeSlot, transitionCountdown & 0xFF);
        this.combatTables.writeEnemyHealth(freeSlot, health & 0xFF);
        this.physicsTables.writeEnemyPhysicsFlags(freeSlot, physicsFlags & 0xFF);
        this.combatTables.writeEnemyHitboxFlags(freeSlot, hitboxFlags & 0xFF);
        this.combatTables.writeEnemyStunnedCountdown(freeSlot, 0);
        this.combatTables.writeEnemyFlashCountdown(freeSlot, 0);
        this.combatTables.writeEnemyIgnoreHitsCountdown(freeSlot, 1);
        this.physicsTables.writeEntityOptions1Override(freeSlot, EntityRomConstants.GENIE_OPTIONS1);
        this.physicsTables.writeDynamicEntitySpawnedThisFrame(freeSlot, true);
        return freeSlot;
    }

    RoomEntity registerGenieJarImpact(RoomEntity jar) {
        int slot = jar.slot();
        if (this.encounter.genieImpactRegisteredThisFrame[slot]) {
            return jar;
        }
        this.encounter.genieImpactRegisteredThisFrame[slot] = true;
        this.encounter.romPrivateState4[slot] = (this.encounter.romPrivateState4[slot] + 1) & 0xFF;
        this.combatTables.writeEnemyFlashCountdown(slot, 0x20);
        this.events.sound(slot, EntityRomConstants.ENTITY_GENIE, EntityCombatEvent.SoundChannel.WAVE, 0x07);
        if (this.encounter.romPrivateState4[slot] != GenieMotion.JAR_HEALTH_THRESHOLD) {
            return jar;
        }
        return resumeThrownJar(jar);
    }

    RoomEntity resumeThrownJar(RoomEntity jar) {
        int slot = jar.slot();
        this.encounter.genieActiveState[slot] = 1;
        this.encounter.romPrivateState3[slot] = 0;
        this.physicsTables.writeEnemyTransitionCountdown(slot, 0x80);
        var thrownEntityMotion = this.motions.get(ThrownEntityMotion.class, ThrownEntityMotion::new);
        thrownEntityMotion.clear(slot);
        this.liftThrow.writeThrownMotionInitialized(slot, false);
        return withStatus(jar, EntityStatus.ACTIVE);
    }

    /** wEntitiesPrivateCountdown1Table times the current jar/body attack phase. */
    public int phaseCountdown(int slot) {
        return encounter.geniePrivateCountdown1[slot];
    }

    public void decrementPhaseCountdown(int slot) {
        encounter.geniePrivateCountdown1[slot]--;
    }

    /** wEntitiesPrivateCountdown2Table holds the firing sprite after a body attack. */
    public int attackFlashCountdown(int slot) {
        return encounter.geniePrivateCountdown2[slot];
    }

    public void decrementAttackFlashCountdown(int slot) {
        encounter.geniePrivateCountdown2[slot]--;
    }

    /** wEntitiesPrivateState1Table selects the Genie jar/body/projectile handler. */
    public int phase(int slot) {
        return encounter.handlerState[slot];
    }

    /** wEntitiesPrivateState4Table accumulates damage to the jar. */
    public int jarDamageCounter(int slot) {
        return encounter.romPrivateState4[slot];
    }

    public int geniePrivateCountdown1(int slot) {
        return encounter.geniePrivateCountdown1[slot];
    }

    public void decrementGeniePrivateCountdown1(int slot) {
        encounter.geniePrivateCountdown1[slot]--;
    }

    public int geniePrivateCountdown2(int slot) {
        return encounter.geniePrivateCountdown2[slot];
    }

    public void decrementGeniePrivateCountdown2(int slot) {
        encounter.geniePrivateCountdown2[slot]--;
    }

    public int geniePrivateState1(int slot) {
        return encounter.handlerState[slot];
    }

    public int geniePrivateState4(int slot) {
        return encounter.romPrivateState4[slot];
    }

    public void setGenieControllerSlot(int value) {
        encounter.genieControllerSlot = value;
    }

    public void setGenieSharedBodySpeedX(int value) {
        encounter.genieSharedBodySpeedX = value;
    }

    public int genieSpeedX(int slot) {
        return encounter.genieSpeedX[slot];
    }

    public void setGenieSharedBodySpeedY(int value) {
        encounter.genieSharedBodySpeedY = value;
    }

    public int genieSpeedY(int slot) {
        return encounter.genieSpeedY[slot];
    }

    public int genieActiveState(int slot) {
        return encounter.genieActiveState[slot];
    }

    void setGenieActiveState(int slot, int value) {
        encounter.genieActiveState[slot] = value;
    }

    void setGeniePrivateState1(int slot, int value) {
        encounter.handlerState[slot] = value;
    }

    void setGeniePrivateState2(int slot, int value) {
        encounter.romPrivateState2[slot] = value;
    }

    int geniePrivateState3(int slot) {
        return encounter.romPrivateState3[slot];
    }

    void setGeniePrivateState3(int slot, int value) {
        encounter.romPrivateState3[slot] = value;
    }

    void setGeniePrivateState4(int slot, int value) {
        encounter.romPrivateState4[slot] = value;
    }

    void setGeniePrivateCountdown1(int slot, int value) {
        encounter.geniePrivateCountdown1[slot] = value;
    }

    void setGeniePrivateCountdown2(int slot, int value) {
        encounter.geniePrivateCountdown2[slot] = value;
    }

    void setGenieDirection(int slot, int value) {
        encounter.genieDirection[slot] = value;
    }

    void setGenieDeathInitialized(int slot, boolean value) {
        encounter.genieDeathInitialized[slot] = value;
    }

    void setGenieSpeedX(int slot, int value) {
        encounter.genieSpeedX[slot] = value;
    }

    void setGenieSpeedY(int slot, int value) {
        encounter.genieSpeedY[slot] = value;
    }

    int genieSpeedZ(int slot) {
        return encounter.genieSpeedZ[slot];
    }

    void setGenieSpeedZ(int slot, int value) {
        encounter.genieSpeedZ[slot] = value;
    }

    void setGenieSpeedXAccumulator(int slot, int value) {
        encounter.genieSpeedXAccumulator[slot] = value;
    }

    void setGenieSpeedYAccumulator(int slot, int value) {
        encounter.genieSpeedYAccumulator[slot] = value;
    }

    void setGenieSpeedZAccumulator(int slot, int value) {
        encounter.genieSpeedZAccumulator[slot] = value;
    }

    int genieControllerSlot() {
        return encounter.genieControllerSlot;
    }

    private final GenieJarStep genieJarStep = new GenieJarStep(this);
    private final GenieBodyStep genieBodyStep = new GenieBodyStep(this);
    /** Encounter slot state shared with slot clearing, independent of behavior dispatch. */
    static final class State {
        private final int[] genieActiveState = new int[EntityRoomLoader.MAX_ENTITIES];
        // ROM wEntitiesPrivateState1Table; selects GenieState0Handler through GenieState4Handler.
        private final int[] handlerState = new int[EntityRoomLoader.MAX_ENTITIES];
        // ROM wEntitiesPrivateState2Table; interpretation follows the selected Genie handler.
        // ROM wEntitiesPrivateState2Table: handler-dependent register; a narrower meaning has not been established.
        private final int[] romPrivateState2 = new int[EntityRoomLoader.MAX_ENTITIES];
        // ROM wEntitiesPrivateState3Table; interpretation follows the selected Genie handler.
        // ROM wEntitiesPrivateState3Table: handler-dependent register; a narrower meaning has not been established.
        private final int[] romPrivateState3 = new int[EntityRoomLoader.MAX_ENTITIES];
        // ROM wEntitiesPrivateState4Table; interpretation follows the selected Genie handler.
        // ROM wEntitiesPrivateState4Table: handler-dependent register; a narrower meaning has not been established.
        private final int[] romPrivateState4 = new int[EntityRoomLoader.MAX_ENTITIES];
        // ROM wEntitiesPrivateCountdown1Table: handler-dependent register; a narrower meaning has not been established.
        private final int[] geniePrivateCountdown1 = new int[EntityRoomLoader.MAX_ENTITIES];
        // ROM wEntitiesPrivateCountdown2Table: handler-dependent register; a narrower meaning has not been established.
        private final int[] geniePrivateCountdown2 = new int[EntityRoomLoader.MAX_ENTITIES];
        private final int[] genieDirection = new int[EntityRoomLoader.MAX_ENTITIES];
        private final boolean[] genieDeathInitialized = new boolean[EntityRoomLoader.MAX_ENTITIES];
        private final int[] genieSpeedX = new int[EntityRoomLoader.MAX_ENTITIES];
        private final int[] genieSpeedY = new int[EntityRoomLoader.MAX_ENTITIES];
        private final int[] genieSpeedZ = new int[EntityRoomLoader.MAX_ENTITIES];
        private final int[] genieSpeedXAccumulator = new int[EntityRoomLoader.MAX_ENTITIES];
        private final int[] genieSpeedYAccumulator = new int[EntityRoomLoader.MAX_ENTITIES];
        private final int[] genieSpeedZAccumulator = new int[EntityRoomLoader.MAX_ENTITIES];
        private final boolean[] genieImpactRegisteredThisFrame = new boolean[EntityRoomLoader.MAX_ENTITIES];
        private boolean jarHintShown;
        private int genieControllerSlot = -1;
        private int genieSharedBodySpeedX;
        private int genieSharedBodySpeedY;

        public int geniePrivateCountdown1(int slot) {
            return geniePrivateCountdown1[slot];
        }

        public void decrementGeniePrivateCountdown1(int slot) {
            geniePrivateCountdown1[slot]--;
        }

        public int geniePrivateCountdown2(int slot) {
            return geniePrivateCountdown2[slot];
        }

        public void decrementGeniePrivateCountdown2(int slot) {
            geniePrivateCountdown2[slot]--;
        }

        public int geniePrivateState1(int slot) {
            return handlerState[slot];
        }

        public int geniePrivateState4(int slot) {
            return romPrivateState4[slot];
        }

        public void setGenieControllerSlot(int value) {
            genieControllerSlot = value;
        }

        public void setGenieSharedBodySpeedX(int value) {
            genieSharedBodySpeedX = value;
        }

        public int genieSpeedX(int slot) {
            return genieSpeedX[slot];
        }

        public void setGenieSharedBodySpeedY(int value) {
            genieSharedBodySpeedY = value;
        }

        public int genieSpeedY(int slot) {
            return genieSpeedY[slot];
        }

        public int genieActiveState(int slot) {
            return genieActiveState[slot];
        }

        void setGenieActiveState(int slot, int value) {
            genieActiveState[slot] = value;
        }

        void setGeniePrivateState1(int slot, int value) {
            handlerState[slot] = value;
        }

        void setGeniePrivateState2(int slot, int value) {
            romPrivateState2[slot] = value;
        }

        int geniePrivateState3(int slot) {
            return romPrivateState3[slot];
        }

        void setGeniePrivateState3(int slot, int value) {
            romPrivateState3[slot] = value;
        }

        void setGeniePrivateState4(int slot, int value) {
            romPrivateState4[slot] = value;
        }

        void setGeniePrivateCountdown1(int slot, int value) {
            geniePrivateCountdown1[slot] = value;
        }

        void setGeniePrivateCountdown2(int slot, int value) {
            geniePrivateCountdown2[slot] = value;
        }

        void setGenieDirection(int slot, int value) {
            genieDirection[slot] = value;
        }

        void setGenieDeathInitialized(int slot, boolean value) {
            genieDeathInitialized[slot] = value;
        }

        void setGenieSpeedX(int slot, int value) {
            genieSpeedX[slot] = value;
        }

        void setGenieSpeedY(int slot, int value) {
            genieSpeedY[slot] = value;
        }

        int genieSpeedZ(int slot) {
            return genieSpeedZ[slot];
        }

        void setGenieSpeedZ(int slot, int value) {
            genieSpeedZ[slot] = value;
        }

        void setGenieSpeedXAccumulator(int slot, int value) {
            genieSpeedXAccumulator[slot] = value;
        }

        void setGenieSpeedYAccumulator(int slot, int value) {
            genieSpeedYAccumulator[slot] = value;
        }

        void setGenieSpeedZAccumulator(int slot, int value) {
            genieSpeedZAccumulator[slot] = value;
        }

        int genieControllerSlot() {
            return genieControllerSlot;
        }

        void beginFrame() {
            Arrays.fill(genieImpactRegisteredThisFrame, false);
        }
    }

    static final class GenieBodyStep {
        private final linksawakening.world.entity.GenieEntityController owner;
        // Absent before initialization or while this reusable execution scratch is inactive.
        private linksawakening.world.entity.RoomEntity body;
        private int frameCounter;
        private int linkEntityX;
        private int linkEntityY;
        // Absent before initialization or while this reusable execution scratch is inactive.
        private IntSupplier randomByteSupplier;
        private int slot;
        // Absent before initialization or while this reusable execution scratch is inactive.
        private linksawakening.world.entity.RoomEntity moved;
        private int direction;
        private int boundary;

        GenieBodyStep(linksawakening.world.entity.GenieEntityController owner) {
            this.owner = Objects.requireNonNull(owner, "owner");
        }

        void run() {
            if (!prepareBody()) return;
            if (!advanceDeathState()) return;
            if (!advanceAppearanceState()) return;
            if (!advanceBodyAnimation()) return;
            if (!advanceAttackClock()) return;
            if (!spawnAttackEffects()) return;
        }

        private boolean prepareBody() {

            slot = body.slot();
            if (owner.encounter.genieActiveState[slot] == 0) {
                if (owner.physicsTables.readEnemyTransitionCountdown(slot) != 0) {
                    return false;
                }
                owner.encounter.genieActiveState[slot] = 1;
                owner.encounter.geniePrivateCountdown1[slot] = 0xFF;
                boolean jarExists = owner.encounter.genieControllerSlot >= 0
                        && owner.encounter.genieControllerSlot < owner.slots.size()
                        && owner.slots.get(owner.encounter.genieControllerSlot).loaded()
                        && owner.slots.get(owner.encounter.genieControllerSlot).type()
                                == EntityRomConstants.ENTITY_GENIE;
                if (jarExists) {
                    owner.events.dialog(0, 0x52);
                    return false;
                }
                owner.encounter.genieActiveState[slot] = 4;
                owner.combatTables.writeEnemyHealth(slot, 0x08);
                owner.events.dialog(0, 0x53);
                return false;
            }
            if (owner.encounter.genieActiveState[slot] == 4) {
                owner.combatTables.writeEnemyHitboxFlags(slot, 0x0C);
                owner.physicsTables.writeEntityOptions1Override(slot, 0x81);
                if (owner.combatTables.readEnemyFlashCountdown(slot) == 0x02) {
                    owner.encounter.genieActiveState[slot] = 5;
                    owner.physicsTables.writeEnemyTransitionCountdown(slot, 0x80);
                    return false;
                }
                int x = addFallingSpeedToPosition(
                        body.x(), owner.encounter.genieSpeedX[slot], owner.encounter.genieSpeedXAccumulator, slot);
                int y = addFallingSpeedToPosition(
                        body.y(), owner.encounter.genieSpeedY[slot], owner.encounter.genieSpeedYAccumulator, slot);
                RoomEntity moved = withPositionAndVariant(body, x, y, 2 + ((frameCounter >>> 4) & 1));
                owner.slots.replace(slot, moved);
                if ((frameCounter & 0x03) == 0) {
                    EnemyRecoilMotion.Vector desired = EnemyRecoilMotion.vectorTowardsLinkForLinkCollision(
                            moved.x(), moved.y(), moved.z(), linkEntityX, linkEntityY, 0x10);
                    owner.encounter.genieSpeedX[slot] =
                            sourceGenieSteerStep(owner.encounter.genieSpeedX[slot], desired.x());
                    owner.encounter.genieSpeedY[slot] =
                            sourceGenieSteerStep(owner.encounter.genieSpeedY[slot], desired.y());
                }
                return false;
            }
            return true;
        }

        private boolean advanceDeathState() {

            if (owner.encounter.genieActiveState[slot] == 5) {
                owner.physicsTables.writeEnemyPhysicsFlags(slot, 0x41);
                if (owner.physicsTables.readEnemyTransitionCountdown(slot) == 0) {
                    owner.encounter.genieActiveState[slot] = 4;
                    owner.physicsTables.writeEnemyPhysicsFlags(slot, 0x01);
                    RoomEntity resetBody = body;
                    if ((randomByteSupplier.getAsInt() & 1) == 0) {
                        resetBody = withPositionAndVariant(
                                body,
                                owner.encounter.romPrivateState4[slot],
                                owner.encounter.romPrivateState3[slot],
                                body.spriteVariant());
                        owner.slots.replace(slot, resetBody);
                    }
                    owner.encounter.genieSpeedX[slot] = 0;
                    owner.encounter.genieSpeedY[slot] = 0;
                    owner.combatTables.writeEnemyIgnoreHitsCountdown(slot, 0);
                    owner.spawnGenieAimedFireball(resetBody, slot, linkEntityX, linkEntityY);
                    return false;
                }
                EnemyRecoilMotion.Vector centerVector = EnemyRecoilMotion.vectorTowardsLinkForLinkCollision(
                        body.x(), body.y(), body.z(), 0x50, 0x48, 0x20);
                EnemyRecoilMotion.Vector linkVector = EnemyRecoilMotion.vectorTowardsLinkForLinkCollision(
                        body.x(), body.y(), body.z(), linkEntityX, linkEntityY, 0x04);
                owner.encounter.genieSpeedX[slot] = (-centerVector.x() + linkVector.x()) & 0xFF;
                owner.encounter.genieSpeedY[slot] = (centerVector.y() + linkVector.y()) & 0xFF;
                int x = addFallingSpeedToPosition(
                        body.x(), owner.encounter.genieSpeedX[slot], owner.encounter.genieSpeedXAccumulator, slot);
                int y = addFallingSpeedToPosition(
                        body.y(), owner.encounter.genieSpeedY[slot], owner.encounter.genieSpeedYAccumulator, slot);
                RoomEntity moved = withPositionAndVariant(body, x, y, 2 + ((frameCounter >>> 4) & 1));
                owner.slots.replace(slot, moved);
                owner.encounter.romPrivateState3[slot] = (0x90 - moved.y()) & 0xFF;
                owner.encounter.romPrivateState4[slot] = (0xA0 - moved.x()) & 0xFF;
                return false;
            }
            return true;
        }

        private boolean advanceAppearanceState() {

            if (owner.encounter.genieActiveState[slot] == 2) {
                if (owner.encounter.genieControllerSlot < 0
                        || owner.encounter.genieControllerSlot >= owner.slots.size()
                        || !owner.slots.get(owner.encounter.genieControllerSlot).loaded()) {
                    return false;
                }
                RoomEntity jar = owner.slots.get(owner.encounter.genieControllerSlot);
                int targetY = (jar.y() - 0x20) & 0xFF;
                EnemyRecoilMotion.Vector towardJar = EnemyRecoilMotion.vectorTowardsLinkForLinkCollision(
                        body.x(), body.y(), body.z(), jar.x(), targetY, 0x10);
                owner.encounter.genieSpeedX[slot] = towardJar.x() & 0xFF;
                owner.encounter.genieSpeedY[slot] = towardJar.y() & 0xFF;
                int x = addFallingSpeedToPosition(
                        body.x(), owner.encounter.genieSpeedX[slot], owner.encounter.genieSpeedXAccumulator, slot);
                int y = addFallingSpeedToPosition(
                        body.y(), owner.encounter.genieSpeedY[slot], owner.encounter.genieSpeedYAccumulator, slot);
                RoomEntity moved = withPositionAndVariant(body, x, y, body.spriteVariant());
                owner.slots.replace(slot, moved);
                int visualY = (moved.y() - moved.z()) & 0xFF;
                if ((((moved.x() - jar.x() + 3) & 0xFF) < 6) && (((visualY - targetY + 3) & 0xFF) < 6)) {
                    owner.physicsTables.writeEnemyTransitionCountdown(slot, 0x10);
                    owner.encounter.genieActiveState[slot] = 3;
                }
                return false;
            }
            return true;
        }

        private boolean advanceBodyAnimation() {

            if (owner.encounter.genieActiveState[slot] == 3) {
                int countdown = owner.physicsTables.readEnemyTransitionCountdown(slot);
                if (countdown == 0) {
                    owner.lifecycle.disableEntityWithoutPersistence(slot);
                    return false;
                }
                if (countdown == 0x04) {
                    owner.spawnGenieEntity(
                            body.x(),
                            body.y(),
                            2,
                            0xC7,
                            GenieMotion.INITIAL_HEALTH,
                            GenieMotion.INITIAL_PHYSICS_FLAGS,
                            GenieMotion.INITIAL_HITBOX_FLAGS);
                    owner.events.sound(
                            slot, EntityRomConstants.ENTITY_GENIE, EntityCombatEvent.SoundChannel.JINGLE, 0x1F);
                }
                return false;
            }
            if (owner.encounter.genieActiveState[slot] != 1) {
                return false;
            }
            moved = withPositionAndVariant(
                    body,
                    addFallingSpeedToPosition(
                            body.x(), owner.encounter.genieSpeedX[slot], owner.encounter.genieSpeedXAccumulator, slot),
                    addFallingSpeedToPosition(
                            body.y(), owner.encounter.genieSpeedY[slot], owner.encounter.genieSpeedYAccumulator, slot),
                    (frameCounter >>> 4) & 1);
            owner.slots.replace(slot, moved);

            direction = owner.encounter.genieDirection[slot] & 1;
            if ((frameCounter & 0x07) == 0) {
                int target = direction == 0 ? 0x08 : 0xF8;
                if (owner.encounter.genieSpeedX[slot] != target) {
                    owner.encounter.genieSpeedX[slot] =
                            (owner.encounter.genieSpeedX[slot] + (direction == 0 ? 1 : -1)) & 0xFF;
                }
            }
            boundary = direction == 0 ? 0x60 : 0x40;
            if (moved.x() == boundary) {
                owner.encounter.genieDirection[slot] ^= 1;
            }
            return true;
        }

        private boolean advanceAttackClock() {

            if ((frameCounter & 1) == 0) {
                int verticalDirection = owner.encounter.romPrivateState2[slot] & 1;
                int target = verticalDirection == 0 ? 0x08 : 0xF8;
                owner.encounter.genieSpeedY[slot] =
                        (owner.encounter.genieSpeedY[slot] + (verticalDirection == 0 ? 1 : -1)) & 0xFF;
                if (owner.encounter.genieSpeedY[slot] == target) {
                    owner.encounter.romPrivateState2[slot] ^= 1;
                }
            }

            if (owner.physicsTables.readEnemyTransitionCountdown(slot) == 0) {
                int inertia = owner.physicsTables.readEntityInertia(slot) & 0xFF;
                if (inertia >= 0x08) {
                    owner.encounter.genieActiveState[slot] = 2;
                    owner.physicsTables.writeEnemyTransitionCountdown(slot, 0x30);
                    return false;
                }
                int[] delays = {0x10, 0x14, 0x18, 0x20, 0x28, 0x30, 0x38, 0x40};
                owner.physicsTables.writeEnemyTransitionCountdown(slot, delays[inertia]);
                int projectileSlot = owner.spawnGenieEntity(
                        moved.x() - 0x0C,
                        moved.y() - 0x14,
                        3,
                        0,
                        GenieMotion.INITIAL_HEALTH,
                        0x42,
                        GenieMotion.INITIAL_HITBOX_FLAGS);
                if (projectileSlot >= 0) {
                    owner.encounter.genieSpeedZ[projectileSlot] = 0x20;
                    owner.encounter.genieSpeedX[projectileSlot] = 0x0C;
                }
            }
            return true;
        }

        private boolean spawnAttackEffects() {

            if (owner.encounter.geniePrivateCountdown1[slot] == 0) {
                owner.encounter.geniePrivateCountdown1[slot] = 0x30;
                int xOffset = (owner.physicsTables.readEntityInertia(slot) & 1) == 0 ? -0x0C : 0x0C;
                int fireballSlot = owner.spawnGenieEntity(
                        moved.x() + xOffset,
                        moved.y(),
                        4,
                        0,
                        GenieMotion.INITIAL_HEALTH,
                        0x12,
                        GenieMotion.INITIAL_HITBOX_FLAGS);
                if (fireballSlot >= 0) {
                    owner.physicsTables.writeEntityInertia(
                            slot, (owner.physicsTables.readEntityInertia(slot) + 1) & 0xFF);
                    owner.encounter.genieSpeedZ[fireballSlot] = 0x24;
                    EnemyRecoilMotion.Vector towardLink = EnemyRecoilMotion.vectorTowardsLinkForLinkCollision(
                            moved.x() + xOffset, moved.y(), 0, linkEntityX, linkEntityY, 0x1F);
                    owner.encounter.genieSpeedX[fireballSlot] = towardLink.x() & 0xFF;
                    owner.encounter.genieSpeedY[fireballSlot] = towardLink.y() & 0xFF;
                    owner.encounter.geniePrivateCountdown2[slot] = 0x10;
                    owner.events.sound(
                            slot, EntityRomConstants.ENTITY_GENIE, EntityCombatEvent.SoundChannel.NOISE, 0x28);
                }
            }
            if (owner.encounter.geniePrivateCountdown2[slot] != 0) {
                owner.slots.replace(
                        slot,
                        withPositionAndVariant(
                                owner.slots.get(slot),
                                owner.slots.get(slot).x(),
                                owner.slots.get(slot).y(),
                                2 + (owner.physicsTables.readEntityInertia(slot) & 1)));
            }
            return true;
        }

        private boolean inUse;

        void run(
                linksawakening.world.entity.RoomEntity body,
                int frameCounter,
                int linkEntityX,
                int linkEntityY,
                IntSupplier randomByteSupplier) {
            if (inUse) {
                new GenieBodyStep(owner).run(body, frameCounter, linkEntityX, linkEntityY, randomByteSupplier);
                return;
            }
            inUse = true;

            slot = 0;
            moved = null;
            direction = 0;
            boundary = 0;

            this.body = body;
            this.frameCounter = frameCounter;
            this.linkEntityX = linkEntityX;
            this.linkEntityY = linkEntityY;
            this.randomByteSupplier = randomByteSupplier;
            try {
                run();
            } finally {
                inUse = false;

                this.body = null;
                this.randomByteSupplier = null;

                this.moved = null;
            }
        }
    }

    static final class GenieJarStep {
        private final linksawakening.world.entity.GenieEntityController owner;
        // Absent before initialization or while this reusable execution scratch is inactive.
        private linksawakening.world.entity.RoomEntity jarEntity;
        private int linkEntityY;
        private int slot;
        private int freeSlots;
        private boolean bodySpawnSucceeded;
        private boolean rockSpawnSucceeded;
        // Absent before initialization or while this reusable execution scratch is inactive.
        private linksawakening.world.entity.motion.GenieMotion.Update update;
        // Absent before initialization or while this reusable execution scratch is inactive.
        private linksawakening.world.entity.motion.GenieMotion.JarState jar;
        // Absent before initialization or while this reusable execution scratch is inactive.
        private linksawakening.world.entity.RoomEntity fallingJar;
        private int z;
        private boolean landed;
        private boolean activatedThisTick;

        GenieJarStep(linksawakening.world.entity.GenieEntityController owner) {
            this.owner = Objects.requireNonNull(owner, "owner");
        }

        void run() {
            if (!advanceJarPhysics()) return;
            if (!advanceJarAttract()) return;
            if (!emitSpawnEffects()) return;
        }

        private boolean advanceJarPhysics() {

            slot = jarEntity.slot();
            freeSlots = 0;
            for (int candidateSlotIndex = 0; candidateSlotIndex < owner.slots.size(); candidateSlotIndex++) {
                RoomEntity candidate = owner.slots.get(candidateSlotIndex);

                if (!candidate.loaded()) {
                    freeSlots++;
                }
            }
            bodySpawnSucceeded = freeSlots >= 1;
            rockSpawnSucceeded = freeSlots >= 2;
            var genieMotion = owner.motions.get(GenieMotion.class, GenieMotion::new);
            update = genieMotion.advanceState0(
                    slot,
                    jarEntity.x(),
                    jarEntity.y(),
                    jarEntity.z(),
                    owner.encounter.romPrivateState4[slot],
                    bodySpawnSucceeded,
                    rockSpawnSucceeded);
            jar = update.jar();
            owner.encounter.handlerState[slot] = jar.privateState1();
            owner.combatTables.writeEnemyHealth(slot, jar.health());
            owner.physicsTables.writeEnemyPhysicsFlags(slot, jar.physicsFlags());
            owner.combatTables.writeEnemyHitboxFlags(slot, jar.hitboxFlags());

            fallingJar = owner.slots.get(slot);
            z = addFallingSpeedToPosition(
                    fallingJar.z(), owner.encounter.genieSpeedZ[slot], owner.encounter.genieSpeedZAccumulator, slot);
            owner.encounter.genieSpeedZ[slot] = (owner.encounter.genieSpeedZ[slot] - 2) & 0xFF;
            landed = (z & 0x80) != 0;
            if (landed) {
                z = 0;
                owner.encounter.genieSpeedZ[slot] = 0;
            }
            owner.slots.replace(slot, withZ(fallingJar, z));

            activatedThisTick = false;
            if (update.bodySpawn() == null
                    && owner.encounter.romPrivateState4[slot] < GenieMotion.JAR_HEALTH_THRESHOLD
                    && owner.encounter.genieActiveState[slot] == 0
                    && (linkEntityY & 0xFF) < 0x70) {
                owner.encounter.genieActiveState[slot] = 1;
                owner.physicsTables.writeEnemyTransitionCountdown(slot, 0xFF);
                activatedThisTick = true;
            }
            return true;
        }

        private boolean advanceJarAttract() {

            if (update.bodySpawn() == null
                    && owner.encounter.romPrivateState4[slot] < GenieMotion.JAR_HEALTH_THRESHOLD
                    && owner.encounter.genieActiveState[slot] == 1
                    && !activatedThisTick) {
                if (landed && owner.encounter.romPrivateState3[slot] == 0) {
                    owner.encounter.genieSpeedZ[slot] = 0x10;
                    owner.events.sound(
                            slot, EntityRomConstants.ENTITY_GENIE, EntityCombatEvent.SoundChannel.JINGLE, 0x20);
                }
                RoomEntity movedJar = owner.advanceGenieJarAttract(owner.slots.get(slot));
                owner.slots.replace(slot, movedJar);
                if (owner.physicsTables.readEnemyTransitionCountdown(slot) == 1) {
                    owner.spawnGenieEntity(
                            movedJar.x(),
                            movedJar.y() - 0x26,
                            2,
                            0x47,
                            GenieMotion.INITIAL_HEALTH,
                            GenieMotion.INITIAL_PHYSICS_FLAGS,
                            GenieMotion.INITIAL_HITBOX_FLAGS);
                    owner.events.sound(
                            slot, EntityRomConstants.ENTITY_GENIE, EntityCombatEvent.SoundChannel.JINGLE, 0x06);
                }
            }

            if (update.bodySpawn() != null) {
                owner.spawnGenieBody(update.bodySpawn());
            }
            return true;
        }

        private boolean emitSpawnEffects() {

            if (update.rockSpawn() != null && update.rockSpawnSucceeded()) {
                GenieMotion.RockSpawnRequest rock = update.rockSpawn();
                owner.entityPlayerSpawns.spawnLiftableRockAnimation(
                        rock.x(), rock.y(), rock.spriteVariant(), rock.privateCountdown1(), rock.physicsFlags(), -1);
            }
            if (update.noiseSfx() >= 0) {
                owner.events.sound(
                        slot, EntityRomConstants.ENTITY_GENIE, EntityCombatEvent.SoundChannel.NOISE, update.noiseSfx());
            }
            if (update.sourceUnloaded()) {
                owner.lifecycle.disableEntityWithoutPersistence(slot);
            }
            return true;
        }

        private boolean inUse;

        void run(linksawakening.world.entity.RoomEntity jarEntity, int linkEntityY) {
            if (inUse) {
                new GenieJarStep(owner).run(jarEntity, linkEntityY);
                return;
            }
            inUse = true;

            slot = 0;
            freeSlots = 0;
            bodySpawnSucceeded = false;
            rockSpawnSucceeded = false;
            update = null;
            jar = null;
            fallingJar = null;
            z = 0;
            landed = false;
            activatedThisTick = false;

            this.jarEntity = jarEntity;
            this.linkEntityY = linkEntityY;
            try {
                run();
            } finally {
                inUse = false;

                this.jarEntity = null;

                this.update = null;
                this.jar = null;
                this.fallingJar = null;
            }
        }
    }
}
