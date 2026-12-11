package linksawakening.world.entity;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_AVALAUNCH;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_BOUNCING_BOULDER;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_DROPPABLE_FAIRY;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_GIANT_BUZZ_BLOB;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_HARDHIT_BEETLE;
import static linksawakening.world.entity.motion.FloatingItemMotion.ENTITY_FLOATING_ITEM;

import linksawakening.rom.Rom;
import linksawakening.rom.RomBank;
import linksawakening.rom.RomRoutineCpu;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.entity.event.LinkFallenPoseRequest;
import linksawakening.world.entity.event.ScreenShakeRequest;

/** Owns the bank-$36 encounter and the children sharing its WRAM. */
public final class ColorDungeonBoss extends RomEntityRoutine {
    public static final int MAP = 0xFF;
    private static final int wBossIntroDelay = 0xC165;
    private static final int wArenaEntered = 0xC190;
    private static final int wInBossBattle = 0xC1BE;
    private static final int wDialogState = 0xC19F;
    private static final int wAttackDamageType = 0xC19E;
    private static final int wMagicPowderCount = 0xDB4C;
    private static final int wIsLinkInTheAir = 0xC146;
    private static final int wActiveProjectileCount = 0xC14D;
    private static final int wScreenShakeCountdown = 0xC157;
    private static final int wScreenShakePhase = 0xC158;
    private static final int wBossAgonySfxCountdown = 0xC5A7;
    private static final int wColorDungeonRoomStatus = 0xDDE0;
    private static final int hRoomStatus = 0xFFF8;
    private static final int wObjPal7 = 0xDC80;
    private static final int wObjPal8 = 0xDC88;
    private static final int hLinkAnimationState = 0xFF9D;
    private static final int wPaletteDataFlags = 0xDDD1;
    private boolean loadArenaPalettes;

    private final int bossType;

    public ColorDungeonBoss(Rom rom, int type) {
        super(
                rom,
                type,
                switch (type) {
                    case ENTITY_AVALAUNCH -> RomSymbols.AvalaunchEntityHandler;
                    case ENTITY_GIANT_BUZZ_BLOB -> RomSymbols.GiantBuzzBlobEntityHandler;
                    case ENTITY_HARDHIT_BEETLE -> RomSymbols.HardhitBeetleEntityHandler;
                    default -> throw new IllegalArgumentException("Unsupported Color Dungeon boss " + type);
                },
                switch (type) {
                    case ENTITY_AVALAUNCH -> RomSymbols.EntityInitAvalaunch;
                    case ENTITY_GIANT_BUZZ_BLOB -> RomSymbols.EntityInitGiantBuzzBlob;
                    case ENTITY_HARDHIT_BEETLE -> RomSymbols.EntityInitHardHitBeetle;
                    default -> throw new IllegalArgumentException("Unsupported Color Dungeon boss " + type);
                });
        bossType = type;
    }

    public static int bossForRoom(int map, int room) {
        if (map != MAP) return -1;
        return switch (room) {
            case 0 -> ENTITY_HARDHIT_BEETLE;
            case 3 -> ENTITY_GIANT_BUZZ_BLOB;
            case 0x0C -> ENTITY_AVALAUNCH;
            default -> -1;
        };
    }

    static boolean usesRomCombat(int type) {
        return type == ENTITY_AVALAUNCH
                || type == ENTITY_GIANT_BUZZ_BLOB
                || type == ENTITY_HARDHIT_BEETLE
                || type == ENTITY_BOUNCING_BOULDER;
    }

    @Override
    public boolean advance(EntityFrameExecution f) {
        RoomEntity e = f.slotFrame().entity();
        return switch (e.type()) {
            case ENTITY_BOUNCING_BOULDER -> advance(f, RomSymbols.BouncingBoulderEntityHandler);
            case ENTITY_FLOATING_ITEM -> advance(f, RomSymbols.func_036_4F9B);
            default -> super.advance(f);
        };
    }

    @Override
    int heightForJava(int slot) {
        // Buzz Blob's landing can leave a negative Z in WRAM. The OAM offsets retain
        // the wrapped visual position, while Java's pickup and sprite layers use unsigned heights.
        return Math.max(0, (byte) read8(Z + slot));
    }

    @Override
    boolean usesRecentRoomClearCache() {
        return false;
    }

    @Override
    boolean ownsType(int entityType) {
        return entityType == bossType
                || entityType == ENTITY_BOUNCING_BOULDER
                || (bossType == ENTITY_GIANT_BUZZ_BLOB && entityType == ENTITY_FLOATING_ITEM);
    }

    @Override
    void afterInitialize(RoomEntity entity) {
        // InitEntityHandler ordinarily sets these before dispatching the boss initializer.
        frame().requestMusic(0xFF);
        write8(wBossIntroDelay, 0x20);
        write8(wInBossBattle, 1);
        run(RomSymbols.func_036_6D4D, entity.slot());
        loadArenaPalettes = true;
    }

    @Override
    public boolean hostCall(int pc, RomRoutineCpu registers) {
        if (pc == RomSymbols.OpenDialogInTable2.address()) {
            frame().emit(new DialogRequest(2, registers.accumulator()));
            write8(wDialogState, 1);
            return true;
        }
        return super.hostCall(pc, registers);
    }

    @Override
    void importSpecialInput(EntityFrameExecution f) {
        write8(wDialogState, f.link().dialogActive() ? 1 : 0);
        write8(hLinkAnimationState, 0);
        if (bossType == ENTITY_GIANT_BUZZ_BLOB) {
            write8(wMagicPowderCount, f.story().playerMagicPowderCount());
            write8(wActiveProjectileCount, f.roomInspection().activeProjectileCount());
        }
        int roomStatus = f.roomInspection().entityRoomStatus();
        write8(hRoomStatus, roomStatus);
        write8(wColorDungeonRoomStatus + f.roomInspection().entityRoomId(), roomStatus);

        // $02:5E7B latches wC190 when Link enters the shutter trigger rectangle.
        if (((read8(hLinkPositionX) - 0x11) & 255) < 0x7E && ((read8(hLinkPositionY) - 0x16) & 255) < 0x5E) {
            write8(wArenaEntered, 1);
        }
    }

    @Override
    void beforeHandler(EntityFrameExecution f, RoomEntity e) {
        if (e.type() == ENTITY_FLOATING_ITEM) {
            // The Java pickup pass owns inventory and ammunition. Keep the ROM's flight and rendering.
            write8(wIsLinkInTheAir, 0);
            return;
        }
        if (e.type() == bossType && read8(wBossAgonySfxCountdown) != 0) {
            int countdown = read8(wBossAgonySfxCountdown) - 1;
            write8(wBossAgonySfxCountdown, countdown);
            if (countdown == 0) f.events().sound(e.slot(), bossType, EntityCombatEvent.SoundChannel.WAVE, 0x10);
        }
        int damageType = f.roomVariables().takeColorDungeonItemHit(e.slot());
        if (damageType < 0 || e.status() != EntityStatus.ACTIVE) return;
        // The native projectile pass owns contact. The ROM's bank-$03 table still decides the effect.
        if (e.type() == ENTITY_GIANT_BUZZ_BLOB
                && switch (damageType) {
                    case EntityRomConstants.DAMAGE_TYPE_ARROW,
                            EntityRomConstants.DAMAGE_TYPE_BOOMERANG,
                            EntityRomConstants.DAMAGE_TYPE_MAGIC_ROD,
                            EntityRomConstants.DAMAGE_TYPE_SWORD_BEAM -> true;
                    default -> false;
                }) {
            // Those projectile handlers count their slot before impact, even if impact unloads it.
            write8(wActiveProjectileCount, Math.max(1, read8(wActiveProjectileCount)));
        }
        write8(wAttackDamageType, damageType);
        run(RomSymbols.label_003_71C0, e.slot());
        write8(hActiveEntityStatus, read8(STATUS + e.slot()));
        write8(hActiveEntityState, read8(STATE + e.slot()));
    }

    @Override
    void publishSpecialEffects(EntityFrameExecution f) {
        int roomStatus = read8(wColorDungeonRoomStatus + f.roomInspection().entityRoomId());
        int addedStatus = roomStatus & ~f.roomInspection().entityRoomStatus();
        if (addedStatus != 0) f.lifecycle().requestRoomStatusMask(addedStatus);
        if (read8(wScreenShakeCountdown) != 0) {
            f.emit(new ScreenShakeRequest(
                    f.slotFrame().index(), read8(wScreenShakeCountdown), read8(wScreenShakePhase)));
            write8(wScreenShakeCountdown, 0);
        }
        if (read8(hLinkAnimationState) == 0x6A)
            f.emit(new LinkFallenPoseRequest(f.slotFrame().index()));
        if ((read8(wPaletteDataFlags) & 2) != 0) {
            if (loadArenaPalettes) {
                if (bossType == ENTITY_HARDHIT_BEETLE) publishPalette(f, 6, wObjPal7);
                publishPalette(f, 7, wObjPal8);
            } else {
                f.setObjectPaletteColors(7, 2, paletteColor(wObjPal8 + 4));
            }
            write8(wPaletteDataFlags, 0);
        }
        loadArenaPalettes = false;
    }

    private void publishPalette(EntityFrameExecution f, int index, int address) {
        f.setObjectPaletteColors(
                index,
                0,
                paletteColor(address),
                paletteColor(address + 2),
                paletteColor(address + 4),
                paletteColor(address + 6));
    }

    private int paletteColor(int address) {
        return RomBank.decodeRgb555(read8(address) | read8(address + 1) << 8);
    }

    @Override
    void publishNativeSpawn(EntityFrameExecution f, int slot, int entityType) {
        if (entityType != ENTITY_DROPPABLE_FAIRY) return;
        RoomEntity source = f.slotFrame().entity().withPosition(read8(X + slot), read8(Y + slot));
        f.pickups().spawnEnemyDrop(EntitySnapshots.withZ(source, heightForJava(slot)), entityType, slot);
    }
}
