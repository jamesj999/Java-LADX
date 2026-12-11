package linksawakening.world.entity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteDefinition.DynamicSprite;
import linksawakening.entity.EntitySpriteDefinition.OamAttribute;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomRoutineCpu;
import linksawakening.rom.RomSlice;
import linksawakening.rom.RomSymbols;
import linksawakening.vfx.TransientVfxType;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.entity.event.EntityProjectileEvent;
import linksawakening.world.entity.event.LinkAttackClearRequest;
import linksawakening.world.entity.event.LinkFacingRequest;
import linksawakening.world.entity.event.LinkMotionBlockRequest;
import linksawakening.world.entity.event.TransientVfxRequest;

/** Runs one room's ROM entity family against the Java session and entity slots. */
abstract sealed class RomEntityRoutine implements RomRoutineCpu.Bus
        permits ColorDungeonBoss, FinalNightmare, MinigameRoutine, Vire {
    private final int type;
    private final RomAddress handler, initializer;
    // Local labels .takeHalfDamages and .damageModifiersEnd within the bank-$03 routine.
    private static final RomAddress CONTACT_DAMAGE_HALVING = RomSymbols.ApplyLinkCollisionWithEnemy.plus(0xD4);
    private static final RomAddress CONTACT_DAMAGE_ACCUMULATE = CONTACT_DAMAGE_HALVING.plus(2);
    private static final int ROOM_CLEAR_MASKS = 0xCF00, SPAWN_ROOM = 0xC3E0, LOAD_ORDER = 0xC460;
    static final int X = 0xC200,
            Y = 0xC210,
            STATUS = 0xC280,
            STATE = 0xC290,
            TIMER = 0xC2E0,
            Z = 0xC310,
            PHYSICS = 0xC340,
            HITBOX = 0xC350,
            HEALTH = 0xC360,
            ENTITY_TYPE = 0xC3A0,
            VARIANT = 0xC3B0,
            IGNORE = 0xC410,
            FLASH = 0xC420,
            OPTIONS = 0xC430,
            GROUP = 0xC4D0;
    private static final int GAMEPLAY = 0xDB95, OAM = 0xC030;
    private static final int wCurrentBank = 0xDBAF;
    private static final int wOAMNextAvailableSlot = 0xC3C0;
    private static final int wOAMBytesUsed = 0xC3C1;
    private static final int wActiveEntityIndex = 0xC123;
    static final int hActiveEntityStatus = 0xFFEA;
    private static final int hActiveEntityType = 0xFFEB;
    private static final int hActiveEntityPosX = 0xFFEE;
    private static final int hActiveEntityPosY = 0xFFEF;
    private static final int hActiveEntityVisualPosY = 0xFFEC;
    static final int hActiveEntityState = 0xFFF0;
    private static final int hActiveEntitySpriteVariant = 0xFFF1;
    private static final int hIsGBC = 0xFFFE;
    private static final int wTransitionSequenceCounter = 0xC16B;
    private static final int wIsIndoor = 0xDBA5;
    private static final int hMapRoom = 0xFFF6;
    private static final int hMapId = 0xFFF7;
    private static final int hFrameCounter = 0xFFE7;
    static final int hLinkPositionX = 0xFF98;
    static final int hLinkPositionY = 0xFF99;
    private static final int hLinkPositionZ = 0xFFA2;
    private static final int hLinkDirection = 0xFF9E;
    private static final int wIsLinkInTheAir = 0xC146;
    static final int wLinkMotionState = 0xC11C;
    private static final int wInvincibilityCounter = 0xDBC7;
    private static final int wIsLinkImmuneToCollisionDamage = 0xC1C6;
    private static final int wIgnoreLinkCollisionsCountdown = 0xC13E;
    private static final int wSwordAnimationState = 0xC137;
    private static final int wSwordSwingPhase = 0xC16A;
    private static final int wLinkPlayingOcarinaCountdown = 0xC166;
    private static final int wHasToadstool = 0xDB4B;
    private static final int wInventoryB = 0xDB00;
    private static final int wInventoryA = 0xDB01;
    private static final int hJoypadState = 0xFFCC;
    private static final int wSwordLevel = 0xDB4E;
    private static final int wTunicType = 0xDC0F;
    private static final int wActivePowerUp = 0xD47C;
    private static final int wIsUsingSpinAttack = 0xC121;
    private static final int wIsRunningWithPegasusBoots = 0xC14A;
    private static final int swordX = 0xC140;
    private static final int swordWidth = 0xC141;
    private static final int swordY = 0xC142;
    private static final int swordHeight = 0xC143;
    static final int wSwordCollisionEnabled = 0xC5B0;
    private static final int wSwordHitTarget = 0xC1AC;
    private static final int wSubtractHealthBuffer = 0xDB94;
    private static final int hLinkInteractiveMotionBlocked = 0xFFA1;
    private static final int wMusicTrackToPlay = 0xD368;
    private static final int hJingle = 0xFFF2;
    private static final int hWaveSfx = 0xFFF3;
    private static final int hNoiseSfx = 0xFFF4;
    private static final int hLinkSpeedX = 0xFF9A;
    private static final int hLinkSpeedY = 0xFF9B;
    private static final int hMultiPurpose0 = 0xFFD7;
    private static final int hMultiPurpose1 = 0xFFD8;
    private static final int wRoomObjects = 0xD711;

    private final Rom rom;

    final Rom rom() {
        return rom;
    }

    private final RomSlice program;
    private final byte[] ram = new byte[65536];
    private final RomRoutineCpu cpu = new RomRoutineCpu(this);
    private int bank;
    private EntityFrameExecution frame;

    final EntityFrameExecution frame() {
        return frame;
    }

    RomEntityRoutine(Rom rom, int type, RomAddress handler, RomAddress initializer) {
        this.type = type;
        this.handler = handler;
        this.initializer = initializer;
        this.rom = rom;
        program = rom.view(RomAddress.fromOffset(0), rom.size());
    }

    @Override
    public int read8(int address) {
        if (address < 0x4000) return program.u8(address);
        if (address < 0x8000) return program.u8(bank * 0x4000 + address - 0x4000);
        return ram[address] & 255;
    }

    @Override
    public void write8(int address, int value) {
        if (address == 0x2100) bank = value;
        else if (address >= 0x8000) ram[address] = (byte) value;
    }

    @Override
    public boolean hostCall(int pc, RomRoutineCpu registers) {
        if (bank == CONTACT_DAMAGE_HALVING.bank() && pc == CONTACT_DAMAGE_HALVING.address()) {
            // The damage event carries the nominal amount. Vitals applies Blue Mail or the acorn.
            registers.setProgramCounter(CONTACT_DAMAGE_ACCUMULATE.address());
            return false;
        }
        // Global services owned by the Java session. Calls inside the entity, movement,
        // damage and OAM banks (including jump-table dispatch) execute from the ROM.
        switch (pc) {
            case 0x2385 -> frame.emit(new DialogRequest(0, registers.accumulator()));
            case 0x280D -> registers.setAccumulator(
                    frame.inputs().randomByteSupplier().getAsInt());
            case 0x0CC7 -> {
                for (var effect : TransientVfxType.values()) {
                    if (effect.id() == registers.accumulator()) {
                        frame.emit(new TransientVfxRequest(effect, read8(hMultiPurpose0), read8(hMultiPurpose1)));
                        break;
                    }
                }
            }
            case 0x27F2 -> frame.requestMusic(0xFF); // stop sound driver before a score change
            default -> {
                return false;
            }
        }
        return true;
    }

    final void run(RomAddress entry, int slot) {
        bank = entry.bank();
        write8(wCurrentBank, bank);
        cpu.runFrom(entry.address(), -1, slot);
    }

    public boolean advance(EntityFrameExecution f) {
        return advance(f, handler);
    }

    final boolean advance(EntityFrameExecution f, RomAddress entry) {
        if (!f.gates().handlerInteractive() || f.roomInspection().endingReached()) return false;
        frame = f;
        try {
            RoomEntity e = f.slotFrame().entity();
            int s = e.slot();
            if (e.status() == EntityStatus.INIT) initialize(e);
            importSlots(f);
            importLink(f);
            Arrays.fill(ram, OAM, OAM + 0x70, (byte) 0);
            ram[wOAMNextAvailableSlot] = ram[wOAMBytesUsed] = 0;
            write8(wActiveEntityIndex, s);
            write8(hActiveEntityStatus, read8(STATUS + s));
            write8(hActiveEntityType, e.type());
            write8(hActiveEntityPosX, read8(X + s));
            write8(hActiveEntityPosY, read8(Y + s));
            write8(hActiveEntityVisualPosY, read8(Y + s) - read8(Z + s));
            write8(hActiveEntityState, read8(STATE + s));
            write8(hActiveEntitySpriteVariant, read8(VARIANT + s));
            run(RomSymbols.UpdateEntityTimers, s);
            beforeHandler(f, e);
            run(entry, s);
            publishSlots(f, s, entry);
            publishEffects(f, s, e.type());
        } finally {
            frame = null;
        }
        return false;
    }

    private void initialize(RoomEntity e) {
        int s = e.slot();
        write8(ENTITY_TYPE + s, type);
        run(RomSymbols.ConfigureNewEntity, s);
        write8(SPAWN_ROOM + s, frame.roomInspection().entityRoomId());
        write8(LOAD_ORDER + s, e.sourceLoadOrder());
        write8(X + s, e.x());
        write8(Y + s, e.y());
        write8(STATUS + s, 5);
        write8(hIsGBC, 1);
        write8(GAMEPLAY, 0x0B);
        write8(wTransitionSequenceCounter, 4);
        write8(wIsIndoor, 1);
        write8(hMapRoom, frame.roomInspection().entityRoomId());
        write8(hMapId, frame.roomInspection().entityMapId());
        // The background interaction routines address the room through a padded 16-column buffer.
        Arrays.fill(ram, 0xD700, 0xD7D0, (byte) 0xFF);
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 10; x++) {
                var sample = frame.background().objectQuery().sampleOrAbsent(e.withPosition(x * 16 + 8, y * 16 + 8));
                write8(wRoomObjects + y * 16 + x, sample.objectId());
            }
        }
        run(initializer, s);
        publishProperties(frame, s);
        afterInitialize(e);
    }

    private void importSlots(EntityFrameExecution f) {
        for (RoomEntity e : f.entities()) {
            int i = e.slot();
            write8(
                    STATUS + i,
                    e.status() == EntityStatus.INIT && e.type() == type
                            ? 5
                            : e.status().value());
            write8(ENTITY_TYPE + i, e.type());
            if (!e.loaded()) continue;
            if (ownsType(e.type())) {
                // Player projectiles run in the native Java slot pass.
                write8(HEALTH + i, f.slot().health(i));
                write8(FLASH + i, f.slot().flashCountdown(i));
                write8(IGNORE + i, f.slot().ignoreHits(i));
                if (e.status() == EntityStatus.BURNING) {
                    // A Java projectile initiated the ROM burn at $03:723A.
                    write8(TIMER + i, f.slot().transitionCountdown(i));
                    write8(PHYSICS + i, f.slot().physicsFlags(i));
                    write8(OPTIONS + i, read8(OPTIONS + i) & 0xC2);
                }
            } else {
                write8(X + i, e.x());
                write8(Y + i, e.y());
                write8(Z + i, e.z());
                write8(TIMER + i, f.slot().transitionCountdown(i));
            }
        }
    }

    private void importLink(EntityFrameExecution f) {
        var in = f.inputs();
        var attack = f.linkState().attackContext();
        var link = in.projectileLinkState();
        write8(hFrameCounter, in.frame());
        write8(hLinkPositionX, in.linkEntityX());
        write8(hLinkPositionY, in.linkEntityY());
        write8(hLinkPositionZ, link == null ? in.linkZ() : link.z());
        write8(hLinkDirection, attack.romDirection());
        write8(wIsLinkInTheAir, in.linkAirborne() ? 1 : 0);
        write8(wLinkMotionState, link == null ? 0 : link.motionState());
        write8(wInvincibilityCounter, link == null ? 0 : link.invincibilityCounter());
        write8(wIsLinkImmuneToCollisionDamage, link != null && link.ignoringContactCollisions() ? 1 : 0);
        write8(wIgnoreLinkCollisionsCountdown, 0);
        write8(wSwordSwingPhase, f.linkState().swordAnimationState());
        write8(wSwordAnimationState, f.linkState().swordAnimationState());
        write8(wLinkPlayingOcarinaCountdown, f.link().linkPlayingOcarinaCountdown());
        write8(wHasToadstool, f.story().playerHasToadstool() ? 1 : 0);
        write8(wInventoryB, f.linkState().readLinkItemB());
        write8(wInventoryA, f.linkState().readLinkItemA());
        write8(
                hJoypadState,
                (f.linkState().readActionButtonAHeld() ? 0x10 : 0)
                        | (f.linkState().readActionButtonBHeld() ? 0x20 : 0));
        write8(wSwordLevel, attack.swordLevel());
        write8(wTunicType, attack.tunic().romValue());
        write8(wActivePowerUp, attack.pieceOfPower() ? 1 : 0);
        write8(wIsUsingSpinAttack, attack.spinAttack() ? 1 : 0);
        write8(wIsRunningWithPegasusBoots, attack.pegasusBoots() ? 1 : 0);
        write8(swordX, in.swordCollisionActive() ? in.swordX() : 0);
        write8(swordWidth, in.swordWidth());
        write8(swordY, in.swordY());
        write8(swordHeight, in.swordHeight());
        write8(wSwordCollisionEnabled, in.swordCollisionActive() ? 1 : 0);
        if (!in.swordCollisionActive()) ram[wSwordHitTarget] = 0;
        importSpecialInput(f);
        ram[wSubtractHealthBuffer] = ram[hLinkInteractiveMotionBlocked] = 0;
    }

    private void publishSlots(EntityFrameExecution f, int active, RomAddress entry) {
        for (int i = 0; i < RoomEntity.SLOT_COUNT; i++) {
            int slotType = read8(ENTITY_TYPE + i);
            RoomEntity e = f.entityAt(i);
            if (!ownsType(slotType)) {
                if (!e.loaded() && read8(STATUS + i) != 0) publishNativeSpawn(f, i, slotType);
                continue;
            }
            if (i != active && e.status() == EntityStatus.INIT) continue;
            if (read8(STATUS + i) == 0) {
                if (e.loaded()) f.lifecycle().disableEntityWithoutPersistence(i);
                continue;
            }
            if (!e.loaded()) {
                f.lifecycle().disableEntityWithoutPersistence(i);
                int order = read8(LOAD_ORDER + i);
                e = new RoomEntity(
                        i,
                        order == 0xFF ? -1 : order,
                        slotType,
                        read8(X + i),
                        read8(Y + i),
                        EntityStatus.ACTIVE,
                        EntitySpriteDefinition.unsupported(slotType),
                        -1,
                        0,
                        0,
                        0,
                        -1,
                        false);
            }
            EntityStatus status =
                    switch (read8(STATUS + i)) {
                        case 1 -> EntityStatus.DYING;
                        case 3 -> EntityStatus.BURNING;
                        default -> EntityStatus.ACTIVE;
                    };
            e = EntitySnapshots.withStatus(e, status).withPosition(read8(X + i), read8(Y + i));
            e = EntitySnapshots.withZ(e, heightForJava(i));
            if (active == i) e = withOam(e, slotType == type ? handler : entry);
            f.replaceEntityInSlot(e);
            publishProperties(f, i);
        }
    }

    private void publishProperties(EntityFrameExecution f, int s) {
        f.slot().setHealth(s, read8(HEALTH + s));
        f.slot().setHealthGroup(s, read8(GROUP + s));
        f.slot().setHitboxFlags(s, read8(HITBOX + s));
        f.slot().setPhysicsFlags(s, read8(PHYSICS + s));
        f.slot().setOptions1Override(s, read8(OPTIONS + s));
        f.slot().setIgnoreHits(s, read8(IGNORE + s));
        f.slot().setFlashCountdown(s, read8(FLASH + s));
        f.slot().setTransitionCountdown(s, read8(TIMER + s));
    }

    private RoomEntity withOam(RoomEntity e, RomAddress spriteHandler) {
        var entries = new ArrayList<DynamicSprite>();
        for (int p = OAM; p < OAM + 0x70; p += 4) {
            int x = read8(p + 1), y = read8(p);
            if (x == 0 || x >= 168 || y == 0 || y >= 160) continue;
            int tile = read8(p + 2);
            entries.add(new DynamicSprite(
                    (byte) (y - e.y() + e.z()),
                    (byte) (x - e.x()),
                    new OamAttribute(tile, read8(p + 3)),
                    tile >= 0x40 && tile < 0x80 ? DynamicSprite.TileSource.ENTITY_SHEETS : DynamicSprite.TileSource.GPU,
                    false));
        }
        if (entries.isEmpty()) return e.withSpriteVariant(-1);
        var def = EntitySpriteDefinition.dynamic(
                e.type(), spriteHandler.bank(), spriteHandler.address(), 0, List.of(entries));
        return EntitySnapshots.withDefinition(e, def, 0);
    }

    private void publishEffects(EntityFrameExecution f, int s, int activeType) {
        int clearedRoom = ROOM_CLEAR_MASKS + f.roomInspection().entityRoomId();
        if (read8(clearedRoom) != 0) {
            if (usesRecentRoomClearCache()) f.lifecycle().requestPersistentClearMask(read8(clearedRoom));
            write8(clearedRoom, 0);
        }
        publishSpecialEffects(f);
        if (read8(wMusicTrackToPlay) != 0) {
            f.requestMusic(read8(wMusicTrackToPlay));
            ram[wMusicTrackToPlay] = 0;
        }
        sound(s, activeType, hJingle, EntityCombatEvent.SoundChannel.JINGLE);
        sound(s, activeType, hWaveSfx, EntityCombatEvent.SoundChannel.WAVE);
        sound(s, activeType, hNoiseSfx, EntityCombatEvent.SoundChannel.NOISE);
        if (read8(wSubtractHealthBuffer) != 0 || read8(wIgnoreLinkCollisionsCountdown) != 0) {
            f.inputs()
                    .projectileEvents()
                    .add(EntityProjectileEvent.builder(s, activeType, EntityProjectileEvent.Kind.LINK_DAMAGE)
                            .linkDamage(read8(wSubtractHealthBuffer))
                            .linkSpeedX(read8(hLinkSpeedX))
                            .linkSpeedY(read8(hLinkSpeedY))
                            .linkIgnoreCollisionCountdown(read8(wIgnoreLinkCollisionsCountdown))
                            .build());
        }
        if (read8(hLinkInteractiveMotionBlocked) != 0) {
            f.emit(new LinkAttackClearRequest(s));
            f.emit(new LinkMotionBlockRequest(
                    s,
                    read8(hLinkPositionX) - f.inputs().linkEntityX(),
                    read8(hLinkPositionY) - f.inputs().linkEntityY(),
                    read8(hLinkInteractiveMotionBlocked)));
            f.emit(new LinkFacingRequest(s, read8(hLinkDirection), true));
        }
    }

    int heightForJava(int slot) {
        return read8(Z + slot);
    }

    boolean usesRecentRoomClearCache() {
        return true;
    }

    boolean ownsType(int entityType) {
        return entityType == type;
    }

    void afterInitialize(RoomEntity entity) {}

    void beforeHandler(EntityFrameExecution f, RoomEntity entity) {}

    void publishNativeSpawn(EntityFrameExecution f, int slot, int entityType) {}

    void importSpecialInput(EntityFrameExecution f) {}

    void publishSpecialEffects(EntityFrameExecution f) {}

    private void sound(int slot, int activeType, int address, EntityCombatEvent.SoundChannel channel) {
        if (ram[address] == 0) return;
        frame.events().sound(slot, activeType, channel, read8(address));
        ram[address] = 0;
    }
}
