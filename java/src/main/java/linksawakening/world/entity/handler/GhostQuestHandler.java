package linksawakening.world.entity.handler;

import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntityRomConstants;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.GhostQuestEvent;
import linksawakening.world.entity.event.LinkMotionBlockRequest;
import linksawakening.world.entity.motion.EnemyRecoilMotion;

/** The room-local states of GhostEntityHandler ($19:5E18). Ordinary pursuit is in FollowingNpcMotion. */
final class GhostQuestHandler {
    private final int[] duration, speedX, speedY, facing, heights;
    private int state, leg, fractionX, fractionY, direction, reminder;
    private boolean spoke;

    GhostQuestHandler(Rom rom) {
        duration = rom.u8Table(RomSymbols.Data_019_5FEF, 4);
        speedX = rom.u8Table(RomSymbols.Data_019_5FF3, 4);
        speedY = rom.u8Table(RomSymbols.Data_019_5FF7, 4);
        facing = rom.u8Table(RomSymbols.Data_019_5FFB, 4);
        heights = rom.u8Table(RomSymbols.GhostZPositionTable, 8);
    }

    static void install(EntityHandlerRegistry registry, Rom rom) {
        registry.registerTick(
                EntityRomConstants.ENTITY_GHOST, EntityTickStage.PHASE_4_BEFORE_FOLLOWER, f -> registry.motion(
                                GhostQuestHandler.class, () -> new GhostQuestHandler(rom))
                        .tick(f));
    }

    private boolean tick(EntityFrameExecution f) {
        var room = f.roomInspection();
        var e = f.slotFrame().entity();
        if (e.status() != EntityStatus.ACTIVE) return true;
        if (!f.gates().handlerInteractive() || f.link().dialogActive()) return state == 0;
        var quest = f.story().followingNpcState();
        if (quest.ghostFollowingState() != 1) return true;
        if (room.indoorRoom()) {
            if (room.entityMapId() == 0x1E && room.entityRoomId() == 0xE3 && (room.entityRoomStatus() & 0x20) == 0) {
                house(f, e);
                return false;
            }
            return true;
        }
        int x = f.inputs().linkEntityX(), y = f.inputs().linkEntityY();
        if (quest.ghostSeeksGrave() && room.entityRoomId() == 0x64) {
            if (state == 0 && (x >= 0x3C || y >= 0x7A)) return true;
            grave(f, e);
            return false;
        }
        if (!spoke) {
            if (!quest.ghostSeeksGrave() && room.entityRoomId() == 0xF6) {
                if (x < 0x78 && y >= 0x40) speak(f, e, 0x213);
            } else if (f.lifecycle().transitionSequenceCounter() == 4
                    && (f.inputs().frameCounter() & 1) == 0
                    && (++reminder & 255) == 0
                    && (f.inputs().randomByteSupplier().getAsInt() & 3) == 0) {
                speak(f, e, quest.ghostSeeksGrave() ? 0x210 : 0x211);
            }
        }
        return true;
    }

    private void speak(EntityFrameExecution f, RoomEntity e, int dialog) {
        spoke = true;
        TradeNpcSupport.jingle(f, e, 0x2D);
        TradeNpcSupport.dialog(f, dialog);
    }

    private void house(EntityFrameExecution f, RoomEntity e) {
        int slot = e.slot(), timer = f.slot().transitionCountdown(slot);
        f.emit(new LinkMotionBlockRequest(slot));
        f.story().setScriptedInteractionLocked(true);
        int dx = 0, dy = 0;
        switch (state) {
            case 0 -> {
                f.slot().setTransitionCountdown(slot, 0x40);
                state++;
            }
            case 1 -> {
                if (timer == 0) {
                    f.slot().setTransitionCountdown(slot, duration[leg]);
                    direction = facing[leg];
                    state++;
                }
            }
            case 2 -> {
                dx = (byte) speedX[leg];
                dy = (byte) speedY[leg];
                if (timer == 0) {
                    f.slot().setTransitionCountdown(slot, 0x50);
                    state = ++leg == duration.length ? 3 : 0;
                }
            }
            case 3 -> {
                if (timer == 0) {
                    f.slot().setTransitionCountdown(slot, 0x50);
                    TradeNpcSupport.dialog(f, 0x214);
                    state++;
                }
            }
            case 4 -> {
                direction = 2;
                dx = -4;
                dy = 10;
                if (timer == 0) {
                    TradeNpcSupport.dialog(f, 0x215);
                    state++;
                }
            }
            case 5 -> {
                finish(f, e, GhostQuestEvent.HOUSE_VISITED);
                return;
            }
        }
        move(f, e, dx, dy, bob(f));
    }

    private void grave(EntityFrameExecution f, RoomEntity e) {
        f.emit(new LinkMotionBlockRequest(e.slot()));
        f.story().setScriptedInteractionLocked(true);
        int z = bob(f);
        if (state == 2) {
            if (e.z() <= 1) finish(f, e, GhostQuestEvent.LAID_TO_REST);
            else move(f, e, 0, 0, e.z() - 1);
        } else {
            state = 1;
            int targetY = 0x60 - z;
            direction = e.x() > 0x28 ? 2 : 0;
            if (((0x28 - e.x() + 3) & 255) < 6 && ((targetY - e.y() + 12) & 255) < 24) {
                speak(f, e, 0x216);
                state++;
                move(f, e, 0, 0, z);
            } else {
                var v = EnemyRecoilMotion.vectorTowardsLink(e.x(), e.y(), z, 0x28, targetY, 8);
                move(f, e, v.x(), v.y(), z);
            }
        }
    }

    private int bob(EntityFrameExecution f) {
        int index = (f.inputs().frameCounter() >>> 3) & 7;
        return heights[index] - 4;
    }

    private void move(EntityFrameExecution f, RoomEntity e, int dx, int dy, int z) {
        fractionX += dx;
        fractionY += dy;
        int variant = direction + ((f.inputs().frameCounter() >>> 4) & 1);
        f.replaceEntity(EntitySnapshots.withMotion(
                e,
                (e.x() + (fractionX >> 4)) & 255,
                (e.y() + (fractionY >> 4)) & 255,
                variant,
                e.entityFlipAttribute(),
                z,
                -1,
                false));
        fractionX &= 15;
        fractionY &= 15;
    }

    private static void finish(EntityFrameExecution f, RoomEntity e, GhostQuestEvent event) {
        f.story().setScriptedInteractionLocked(false);
        f.emit(event);
        f.lifecycle().disableEntityWithoutPersistence(e.slot());
    }
}
