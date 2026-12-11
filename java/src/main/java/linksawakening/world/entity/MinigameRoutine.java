package linksawakening.world.entity;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_FISHERMAN_FISHING_GAME;

import linksawakening.physics.PhysicsFlags;
import linksawakening.rom.Rom;
import linksawakening.rom.RomRoutineCpu;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.DungeonWarpRequest;
import linksawakening.world.entity.event.LinkMotionBlockRequest;
import linksawakening.world.entity.event.WarpDestination;

/** Runs the bank-$04 fishing family and bank-$05 raft family with live session inputs. */
public final class MinigameRoutine extends RomEntityRoutine {
    private static final int ACTOR_KIND = 0xC2B0, ACTOR_DIRECTION = 0xC380, INDOOR = 0xDBA5;
    private static final int LINK_FINAL_X = 0xFF9F, LINK_FINAL_Y = 0xFFA0;
    private static final int HELD_BUTTONS = 0xFFCB, PRESSED_BUTTONS = 0xFFCC, SIDE_VIEW = 0xFFF9, ROOM_STATUS = 0xFFF8;
    private static final int WINDOW_Y = 0xDB9A, DIALOG_CHOICE = 0xC177, DIALOG_COOLDOWN = 0xC134;
    private static final int DIALOG_STATE = 0xC19F;
    private static final int ITEM_CONTEXT = 0xC1AD, GROUND_STATUS = 0xC11F;
    private static final int RAFT_READY = 0xD477, RAFT_STATE = 0xC440, SLOW_WALK = 0xFFB2;
    private static final int RUPEES_HIGH = 0xDB5D, RUPEES_LOW = 0xDB5E;
    private static final int ADD_RUPEES_HIGH = 0xDB8F, ADD_RUPEES_LOW = 0xDB90, SUBTRACT_RUPEES_LOW = 0xDB92;
    private static final int HEART_PIECES = 0xDB5C, MAX_HEARTS = 0xDB5B;
    private static final int POND_SAVED_STATUS = 0xDAB1, WARP_TILE = 0xD416;
    private static final int LINK_MOTION_FADE = 3;

    private final MinigameRoom room;
    private int previousPondButtons;
    private boolean trackingRewardWrite;
    private boolean rewardWritten;

    private MinigameRoutine(Rom rom, MinigameRoom room, boolean fishing) {
        super(
                rom,
                fishing ? ENTITY_FISHERMAN_FISHING_GAME : MinigameRoom.RAFT,
                fishing ? RomSymbols.FishermanFishingGameEntityHandler : RomSymbols.EntityRaftOwnerHandler,
                RomSymbols.EntityInitNoop);
        this.room = room;
    }

    public static void install(EntityHandlerRegistry registry, Rom rom, MinigameRoom room) {
        boolean fishing = room.kind() == MinigameRoom.Kind.FISHERMAN || room.kind() == MinigameRoom.Kind.POND;
        int type = fishing ? ENTITY_FISHERMAN_FISHING_GAME : MinigameRoom.RAFT;
        registry.registerTick(type, EntityTickStage.PHASE_1_BEFORE_STATUS_TIMERS, frame -> registry.motion(
                        MinigameRoutine.class, () -> new MinigameRoutine(rom, room, fishing))
                .advance(frame));
    }

    @Override
    boolean usesRecentRoomClearCache() {
        return false;
    }

    @Override
    void importSpecialInput(EntityFrameExecution f) {
        var link = f.linkState();
        var wallet = room.player().wallet();
        int balance = wallet.rupees();
        write8(RUPEES_HIGH, balance / 100);
        write8(RUPEES_LOW, (balance / 10 % 10) * 16 + balance % 10);
        write8(ADD_RUPEES_HIGH, wallet.addRupeeBuffer() >> 8);
        write8(ADD_RUPEES_LOW, wallet.addRupeeBuffer());
        write8(SUBTRACT_RUPEES_LOW, 0);
        write8(DIALOG_CHOICE, f.dialogSelection());
        write8(DIALOG_COOLDOWN, link.readDialogCooldown());
        write8(WINDOW_Y, link.readWindowY());
        int held = link.readLinkPressedButtonsMask();
        write8(HELD_BUTTONS, held);
        write8(
                PRESSED_BUTTONS,
                room.kind() == MinigameRoom.Kind.POND
                        ? held & ~previousPondButtons
                        : link.readActionButtonAPressed() ? 0x10 : 0);
        write8(LINK_FINAL_X, f.inputs().linkEntityX());
        write8(LINK_FINAL_Y, f.inputs().linkEntityY());
        write8(ITEM_CONTEXT, 0);
        write8(SLOW_WALK, 0);
        write8(INDOOR, f.indoorRoom() ? 1 : 0);
        write8(SIDE_VIEW, room.kind() == MinigameRoom.Kind.POND ? 1 : 0);
        if (room.kind() == MinigameRoom.Kind.POND) {
            int status = f.roomInspection().entityRoomStatus();
            write8(ROOM_STATUS, status);
            write8(POND_SAVED_STATUS, status);
            write8(HEART_PIECES, room.player().progression().heartPieces());
            write8(MAX_HEARTS, room.player().vitals().maxHearts());
        }
        write8(RAFT_READY, room.raft().ready());
    }

    @Override
    void afterInitialize(RoomEntity entity) {
        if (room.kind() == MinigameRoom.Kind.RAFT_SHOP) write8(ACTOR_DIRECTION + entity.slot(), 1); // Face left.
        if (room.kind() == MinigameRoom.Kind.RAPIDS && !room.raft().mounted()) {
            write8(INDOOR, 0);
            write8(RAFT_READY, room.raft().ready());
            run(RomSymbols.EntityInitRaftRaftOwner, entity.slot());
        }
    }

    @Override
    void beforeHandler(EntityFrameExecution f, RoomEntity entity) {
        trackingRewardWrite = true;
        if (room.kind() != MinigameRoom.Kind.RAPIDS) return;
        int slot = entity.slot();
        var raft = room.raft();
        if (raft.mounted() && read8(RAFT_STATE + slot) == 0) {
            // The room loader recreated the retained raft in the incoming slot table.
            write8(RAFT_STATE + slot, 1);
            write8(STATE + slot, 2);
            write8(hActiveEntityState, 2);
        }
        boolean airborne = f.inputs().linkAirborne();
        int x = f.inputs().linkEntityX(), y = f.inputs().linkEntityY();
        // Convert Link's foot probe to the entity query's (-1, -7) origin.
        var sample = f.background().objectQuery().sampleOrAbsent(entity.withPosition(x + 1, y + 3));
        boolean water = sample.physicsFlag() == PhysicsFlags.DEEP_WATER;
        // At the dock the proximity check can board from the edge of the bank.
        boolean shore = raft.mounted()
                && !airborne
                && !water
                && sample.objectId() != 0xFF
                && !PhysicsFlags.blocksWalking(sample.physicsFlag());
        write8(GROUND_STATUS, shore ? 3 : 0);
    }

    @Override
    public void write8(int address, int value) {
        super.write8(address, value);
        // The ROM assigns the low reward byte even if the old buffer holds that same value.
        if (address == ADD_RUPEES_LOW && trackingRewardWrite) rewardWritten = true;
    }

    @Override
    public boolean hostCall(int pc, RomRoutineCpu registers) {
        if (pc == RomSymbols.OpenDialogInTable0.address() || pc == RomSymbols.OpenDialogInTable1.address()) {
            // Fish run before the controller. The ROM sees the dialog immediately, even
            // though the Java dialog outbox is drained after the whole entity pass.
            write8(DIALOG_STATE, 1);
            frame().emit(new DialogRequest(
                    pc == RomSymbols.OpenDialogInTable1.address() ? 1 : 0, registers.accumulator()));
            return true;
        }
        if (pc == RomSymbols.CopyLinkFinalPositionToPosition.address()) {
            var f = frame();
            f.background().requestLinkPush(f.slotFrame().entity(), EntityLinkCollisionRules.STANDARD_PUSH);
            return true;
        }
        return super.hostCall(pc, registers);
    }

    @Override
    void publishSpecialEffects(EntityFrameExecution f) {
        trackingRewardWrite = false;
        var player = room.player();
        if (rewardWritten) {
            player.wallet().setRupeeCredit((read8(ADD_RUPEES_HIGH) << 8) | read8(ADD_RUPEES_LOW));
            rewardWritten = false;
        }
        int debit = read8(SUBTRACT_RUPEES_LOW);
        if (debit != 0) player.wallet().queueRupeeDebit(debit);
        int slot = f.slotFrame().index();
        if (room.kind() != MinigameRoom.Kind.POND || read8(ACTOR_KIND + slot) == 0) {
            write8(DIALOG_STATE, 0);
            previousPondButtons = read8(HELD_BUTTONS);
        }
        if (room.kind() == MinigameRoom.Kind.POND
                && (read8(ROOM_STATUS) & 0x10) != 0
                && (f.roomInspection().entityRoomStatus() & 0x10) == 0) {
            player.progression().setHeartPieces(read8(HEART_PIECES));
            if (read8(MAX_HEARTS) != player.vitals().maxHearts()) {
                player.vitals().setMaxHearts(read8(MAX_HEARTS));
                player.vitals().requestFullHeal();
            }
            f.lifecycle().requestRoomStatusMask(0x10);
        }
        if (room.pondWarp() != null && read8(wLinkMotionState) == LINK_MOTION_FADE) {
            var target = room.pondWarp();
            f.emit(new DungeonWarpRequest(
                    slot,
                    new WarpDestination(
                            target.category(),
                            target.destMap(),
                            target.destRoom(),
                            target.destX(),
                            target.destY(),
                            read8(WARP_TILE))));
        }
        var raft = room.raft();
        if (room.kind() == MinigameRoom.Kind.RAFT_SHOP || room.kind() == MinigameRoom.Kind.RAPIDS) {
            raft.setReady(read8(RAFT_READY));
        }
        if (room.kind() == MinigameRoom.Kind.RAPIDS) {
            boolean grounded = read8(GROUND_STATUS) != 0;
            raft.updateMotion(read8(SLOW_WALK) != 0, read8(ITEM_CONTEXT) == 0x80 && !grounded);
            if (!raft.mounted() && grounded) {
                write8(RAFT_STATE + slot, 0);
                if (f.roomInspection().entityRoomId() != 0x3F) f.lifecycle().disableEntityWithoutPersistence(slot);
            }
        }
        int dx = (byte) (read8(hLinkPositionX) - f.inputs().linkEntityX());
        int dy = (byte) (read8(hLinkPositionY) - f.inputs().linkEntityY());
        if ((dx != 0 || dy != 0) && room.kind() == MinigameRoom.Kind.RAPIDS) {
            f.emit(LinkMotionBlockRequest.raftPosition(slot, dx, dy));
        }
        f.linkState().writeNpcTalkReservesA(read8(ITEM_CONTEXT) == 1);
    }
}
