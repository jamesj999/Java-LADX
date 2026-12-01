package linksawakening.world.entity;

import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.LinkMotionBlockRequest;

/** Bank $19:4D9B. The skeleton, moving spirit and fading trail share entity $DC. */
public final class RoosterRevival {
    private static final int TYPE = 0xDC;
    private final Rom rom;
    private final EntitySpriteDefinition skeleton, spirit, revived, rooster;
    private final DungeonBossFrame.Motion flight = new DungeonBossFrame.Motion();
    private int parentSlot, spiritSlot, flightFrame, phase;

    public RoosterRevival(Rom rom) {
        this.rom = rom;
        var catalog = new EntitySpriteHandlerCatalog(rom);
        var pair = RomSymbols.Unknown064SpriteVariants;
        skeleton = catalog.decodePair(TYPE, pair.bank(), pair.address(), 1, 0);
        var single = RomSymbols.Data_019_4EAA;
        spirit = catalog.decodeSingle(TYPE, single.bank(), single.address(), 3, 0);
        var rect = RomSymbols.Data_019_4E37;
        revived = catalog.decodeRectangle(TYPE, rect.bank(), rect.address(), 1, 3, 0);
        rooster = catalog.forFollowerEntityType(EntityRomConstants.ENTITY_ROOSTER);
    }

    public boolean advance(EntityFrameExecution f) {
        var e = f.slotFrame().entity();
        int slot = e.slot();
        if ((f.roomInspection().entityRoomStatus() & 0x20) != 0) {
            f.lifecycle().disableEntityWithoutPersistence(slot);
            return false;
        }
        if (e.sourceLoadOrder() < 0) {
            advanceSpirit(f, e);
            return false;
        }
        parentSlot = slot;
        e = EntitySnapshots.withStatus(e.withPosition(0x50, e.y()), EntityStatus.ACTIVE);
        f.replaceEntity(EntitySnapshots.withFlipAttribute(
                EntitySnapshots.withDefinition(e, phase >= 3 ? revived : skeleton, 0),
                (f.slot().flashCountdown(slot) << 2) & 0x10));
        if (phase < 3
                && RoomEntityCombatRules.overlapsLink(
                        e, f.inputs().linkEntityX(), f.inputs().linkEntityY())) {
            f.background().requestLinkPush(e, EntityLinkCollisionRules.STANDARD_PUSH);
        }
        int timer = f.slot().transitionCountdown(slot);
        if (phase >= 2) f.emit(new LinkMotionBlockRequest(slot));
        switch (phase) {
            case 0 -> {
                if (f.link().linkPlayingOcarinaCountdown() == 1
                        && f.linkState().readSelectedSongIndex() == 2
                        && (f.linkState().readOcarinaSongFlags() & 1) != 0) {
                    spiritSlot = spawnSpirit(f, 0x94, 0xD8);
                    if (spiritSlot >= 0) {
                        f.requestMusic(0x55);
                        phase = 1;
                    }
                }
            }
            case 2 -> {
                if (timer == 0) {
                    f.enemySpawns().spawnEnemyBomb(e.x(), e.y(), 0, 0x20);
                    f.slot().setTransitionCountdown(slot, 0xA0);
                    phase = 3;
                }
            }
            case 3 -> {
                if (timer == 0x70) f.requestMusic(0x10);
                if (timer == 0) {
                    f.emit(DialogRequest.atLinkY(1, 0x6D, 0x10));
                    phase = 4;
                }
            }
            case 4 -> {
                if (!f.link().dialogActive()) {
                    int bird = f.enemySpawns().spawnPuzzleActor(EntityRomConstants.ENTITY_ROOSTER, e.x(), e.y(), 0);
                    if (bird < 0) return false;
                    f.replaceEntityInSlot(EntitySnapshots.withDefinition(f.entityAt(bird), rooster, 0));
                    f.lifecycle().requestRoomStatusMask(0x20);
                    f.lifecycle().disableEntityWithoutPersistence(slot);
                }
            }
        }
        return false;
    }

    private int spawnSpirit(EntityFrameExecution f, int x, int y) {
        int slot = f.enemySpawns().spawnPuzzleActor(TYPE, x, y, 0);
        if (slot >= 0) {
            f.slot().setPhysicsFlags(slot, 0xC1);
            f.slot().setTransitionCountdown(slot, 0);
            f.replaceEntityInSlot(EntitySnapshots.withDefinition(f.entityAt(slot), spirit, 0));
        }
        return slot;
    }

    private void advanceSpirit(EntityFrameExecution f, RoomEntity e) {
        e = EntitySnapshots.withFlipAttribute(e, (f.inputs().frame() << 2) & 0x10);
        f.replaceEntity(e);
        if (!f.gates().handlerInteractive()) return;
        if (e.slot() != spiritSlot) {
            int remaining = f.slot().transitionCountdown(e.slot());
            if (remaining <= 1) f.lifecycle().disableEntityWithoutPersistence(e.slot());
            else
                f.replaceEntity(
                        EntitySnapshots.withVariant(e, rom.u8(RomSymbols.Data_019_4EB0.plus((remaining >> 3) & 3))));
            return;
        }
        f.emit(new LinkMotionBlockRequest(e.slot()));
        int step = ++flightFrame / 8;
        if (step == 0x49) {
            phase = 2;
            f.slot().setFlashCountdown(parentSlot, 0x40);
            f.slot().setTransitionCountdown(parentSlot, 0x80);
            f.lifecycle().disableEntityWithoutPersistence(e.slot());
            return;
        }
        int direction = rom.u8(RomSymbols.Data_019_4EB4.plus(step));
        flight.setSpeed((byte) rom.u8(RomSymbols.Data_019_4F20.plus(direction)), (byte)
                rom.u8(RomSymbols.Data_019_4F1C.plus(direction)));
        var moved = flight.move(e);
        f.replaceEntity(moved);
        if ((flightFrame & 7) == 0) {
            int trail = spawnSpirit(f, moved.x(), moved.y());
            if (trail >= 0) f.slot().setTransitionCountdown(trail, 0x1F);
        }
    }
}
