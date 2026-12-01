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

/**
 * Room-owned execution of the Egg shadow's ROM handlers. Bank 15 shares position histories,
 * transformation counters and OAM scratch between the body, projectiles, explosions and stairs.
 * Java owns the actual entity slots, player, room geometry, presentation and frame clock.
 */
public final class FinalNightmare implements RomRoutineCpu.Bus {
    private static final int TYPE = EntityRomConstants.ENTITY_FINAL_NIGHTMARE;
    private static final int X = 0xC200,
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
    private static final int hActiveEntityStatus = 0xFFEA;
    private static final int hActiveEntityType = 0xFFEB;
    private static final int hActiveEntityPosX = 0xFFEE;
    private static final int hActiveEntityPosY = 0xFFEF;
    private static final int hActiveEntityVisualPosY = 0xFFEC;
    private static final int hActiveEntityState = 0xFFF0;
    private static final int hActiveEntitySpriteVariant = 0xFFF1;
    private static final int hIsGBC = 0xFFFE;
    private static final int wTransitionSequenceCounter = 0xC16B;
    private static final int wIsIndoor = 0xDBA5;
    private static final int hMapRoom = 0xFFF6;
    private static final int hMapId = 0xFFF7;
    private static final int hFrameCounter = 0xFFE7;
    private static final int hLinkPositionX = 0xFF98;
    private static final int hLinkPositionY = 0xFF99;
    private static final int hLinkPositionZ = 0xFFA2;
    private static final int hLinkDirection = 0xFF9E;
    private static final int wIsLinkInTheAir = 0xC146;
    private static final int wLinkMotionState = 0xC11C;
    private static final int wInvincibilityCounter = 0xDBC7;
    private static final int wIsLinkImmuneToCollisionDamage = 0xC1C6;
    private static final int wIgnoreLinkCollisionsCountdown = 0xC13E;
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
    private static final int swordOriginY = 0xC145;
    private static final int wSwordCollisionEnabled = 0xC5B0;
    private static final int wSwordHitTarget = 0xC1AC;
    private static final int wSubtractHealthBuffer = 0xDB94;
    private static final int hLinkInteractiveMotionBlocked = 0xFFA1;
    private static final int wFinalNightmareForm = 0xD219;
    private static final int sheet2 = 0xC195;
    private static final int sheet3 = 0xC196;
    private static final int arenaStatus = 0xDA74;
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
    private final RomSlice program;
    private final byte[] ram = new byte[65536];
    private final RomRoutineCpu cpu = new RomRoutineCpu(this);
    private int bank, sheets = -1;
    private EntityFrameExecution frame;

    public FinalNightmare(Rom rom) {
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

    private void run(RomAddress entry, int slot) {
        bank = entry.bank();
        write8(wCurrentBank, bank);
        cpu.runFrom(entry.address(), -1, slot);
    }

    public boolean advance(EntityFrameExecution f) {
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
            write8(hActiveEntityStatus, 5);
            write8(hActiveEntityType, TYPE);
            write8(hActiveEntityPosX, read8(X + s));
            write8(hActiveEntityPosY, read8(Y + s));
            write8(hActiveEntityVisualPosY, read8(Y + s) - read8(Z + s));
            write8(hActiveEntityState, read8(STATE + s));
            write8(hActiveEntitySpriteVariant, read8(VARIANT + s));
            run(RomSymbols.UpdateEntityTimers, s);
            run(RomSymbols.FinalNightmareEntityHandler, s);
            publishSlots(f, s);
            publishEffects(f, s);
        } finally {
            frame = null;
        }
        return false;
    }

    private void initialize(RoomEntity e) {
        int s = e.slot();
        write8(ENTITY_TYPE + s, TYPE);
        run(RomSymbols.ConfigureNewEntity, s);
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
        run(RomSymbols.EntityInitFinalNightmare, s);
        publishProperties(frame, s);
    }

    private void importSlots(EntityFrameExecution f) {
        for (RoomEntity e : f.entities()) {
            int i = e.slot();
            write8(STATUS + i, e.type() == TYPE && e.loaded() ? 5 : e.status().value());
            write8(ENTITY_TYPE + i, e.type());
            if (!e.loaded()) continue;
            if (e.type() == TYPE) {
                // Player projectiles run in the native Java slot pass.
                write8(HEALTH + i, f.slot().health(i));
                write8(FLASH + i, f.slot().flashCountdown(i));
                write8(IGNORE + i, f.slot().ignoreHits(i));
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
        write8(wLinkPlayingOcarinaCountdown, f.link().linkPlayingOcarinaCountdown());
        write8(wHasToadstool, f.story().playerHasToadstool() ? 1 : 0);
        write8(wInventoryB, f.linkState().readLinkItemB());
        write8(wInventoryA, f.linkState().readLinkItemA());
        write8(
                hJoypadState,
                (f.linkState().readActionButtonAHeld() ? 0x10 : 0)
                        | (f.linkState().readActionButtonBHeld() ? 0x20 : 0));
        write8(wSwordLevel, attack.swordLevel());
        write8(wTunicType, attack.redTunic() ? 1 : 0);
        write8(wActivePowerUp, attack.pieceOfPower() ? 1 : 0);
        write8(wIsUsingSpinAttack, attack.spinAttack() ? 1 : 0);
        write8(wIsRunningWithPegasusBoots, attack.pegasusBoots() ? 1 : 0);
        write8(swordX, in.swordCollisionActive() ? in.swordX() : 0);
        write8(swordWidth, in.swordWidth());
        write8(swordY, in.swordY());
        write8(swordHeight, in.swordHeight());
        write8(wSwordCollisionEnabled, in.swordCollisionActive() ? 1 : 0);
        if (!in.swordCollisionActive()) ram[wSwordHitTarget] = 0;
        if (read8(wFinalNightmareForm) == 2 && f.linkState().shovelActive()) {
            // Bank 02:4B55 enables the directional shovel rectangle only against Agahnim.
            write8(swordOriginY, in.linkEntityY() - read8(hLinkPositionZ));
            run(RomSymbols.func_020_4B4A, 0);
            write8(wSwordCollisionEnabled, 1);
        }
        ram[wSubtractHealthBuffer] = ram[hLinkInteractiveMotionBlocked] = 0;
    }

    private void publishSlots(EntityFrameExecution f, int active) {
        for (int i = 0; i < RoomEntity.SLOT_COUNT; i++) {
            if (read8(ENTITY_TYPE + i) != TYPE) continue;
            RoomEntity e = f.entityAt(i);
            if (read8(STATUS + i) == 0) {
                if (e.loaded()) f.lifecycle().disableEntityWithoutPersistence(i);
                continue;
            }
            if (!e.loaded()) {
                f.lifecycle().disableEntityWithoutPersistence(i);
                e = new RoomEntity(
                        i,
                        -1,
                        TYPE,
                        read8(X + i),
                        read8(Y + i),
                        EntityStatus.ACTIVE,
                        EntitySpriteDefinition.unsupported(TYPE),
                        -1,
                        0,
                        0,
                        0,
                        -1,
                        false);
            }
            e = EntitySnapshots.withStatus(e, EntityStatus.ACTIVE).withPosition(read8(X + i), read8(Y + i));
            e = EntitySnapshots.withZ(e, read8(Z + i));
            if (active == i) e = withOam(e);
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

    private RoomEntity withOam(RoomEntity e) {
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
                TYPE, 0x15, RomSymbols.FinalNightmareEntityHandler.address(), 0, List.of(entries));
        return EntitySnapshots.withDefinition(e, def, 0);
    }

    private void publishEffects(EntityFrameExecution f, int s) {
        f.roomVariables().setDethlForm(read8(wFinalNightmareForm) == 5);
        int selectors = read8(sheet2) * 256 + read8(sheet3);
        if (selectors != sheets && f.roomInspection().spriteTiles() != null) {
            f.roomInspection()
                    .setSpriteTiles(f.roomInspection()
                            .spriteTiles()
                            .withNightmareSheets(rom, selectors >>> 8, selectors & 255));
            sheets = selectors;
        }
        if (read8(arenaStatus) != 0) {
            f.lifecycle().requestRoomStatusMask(read8(arenaStatus));
            ram[arenaStatus] = 0;
        }
        if (read8(wMusicTrackToPlay) != 0) {
            f.requestMusic(read8(wMusicTrackToPlay));
            ram[wMusicTrackToPlay] = 0;
        }
        sound(s, hJingle, EntityCombatEvent.SoundChannel.JINGLE);
        sound(s, hWaveSfx, EntityCombatEvent.SoundChannel.WAVE);
        sound(s, hNoiseSfx, EntityCombatEvent.SoundChannel.NOISE);
        if (read8(wSubtractHealthBuffer) != 0 || read8(wIgnoreLinkCollisionsCountdown) != 0) {
            f.inputs()
                    .projectileEvents()
                    .add(EntityProjectileEvent.builder(s, TYPE, EntityProjectileEvent.Kind.LINK_DAMAGE)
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
        if (read8(GAMEPLAY) == 1) f.roomInspection().reachEnding();
    }

    private void sound(int slot, int address, EntityCombatEvent.SoundChannel channel) {
        if (ram[address] == 0) return;
        frame.events().sound(slot, TYPE, channel, read8(address));
        ram[address] = 0;
    }
}
