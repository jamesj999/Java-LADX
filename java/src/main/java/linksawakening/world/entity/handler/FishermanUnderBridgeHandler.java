package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_FISHERMAN_FISHING_GAME;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_FISHERMAN_UNDER_BRIDGE;

import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntityMotionMath;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.LinkMotionBlockRequest;
import linksawakening.world.entity.event.SideViewPlatformLinkRequest;
import linksawakening.world.entity.motion.RomVectorMath;

/** Trade branch and raft of FishermanUnderBridgeEntityHandler ($07:4284). */
final class FishermanUnderBridgeHandler {
    private final int[] bob;
    private final int[] xFraction = new int[RoomEntity.SLOT_COUNT];
    private final int[] yFraction = new int[RoomEntity.SLOT_COUNT];
    private final int[] zFraction = new int[RoomEntity.SLOT_COUNT];
    private int raft = -1, fisherman = -1, catchSlot = -1;
    private int raftTicks, raftY, state, variant, catchVector, catchSpeedZ;
    private EntitySpriteDefinition body, boat, flying;

    private FishermanUnderBridgeHandler(Rom rom) {
        bob = rom.u8Table(new RomAddress(7, 0x45EF), 8);
    }

    static void install(EntityHandlerRegistry registry, Rom rom) {
        registry.registerTick(ENTITY_FISHERMAN_UNDER_BRIDGE, EntityTickStage.PHASE_4_BEFORE_FOLLOWER, f -> f.motion(
                        FishermanUnderBridgeHandler.class, () -> new FishermanUnderBridgeHandler(rom))
                .advance(f));
        registry.registerTick(ENTITY_FISHERMAN_FISHING_GAME, EntityTickStage.PHASE_4_BEFORE_FOLLOWER, f -> {
            if (f.slotFrame().entity().sourceLoadOrder() >= 0) return true;
            return f.motion(FishermanUnderBridgeHandler.class, () -> new FishermanUnderBridgeHandler(rom))
                    .advanceCatch(f);
        });
    }

    private boolean advance(EntityFrameExecution f) {
        var sf = f.slotFrame();
        sf.applyGenericGroundInteraction(false);
        if (sf.wasInitializing() || sf.status() != EntityStatus.ACTIVE) return true;
        var e = sf.updated();
        int slot = e.slot();
        if (slot == raft) return advanceRaft(f, e);
        if (fisherman < 0) {
            fisherman = slot;
            raftY = e.y() + 0x10;
            raft = f.enemySpawns().spawnPuzzleActor(e.type(), e.x() + 6, raftY, 0);
            if (raft >= 0) f.slot().setHitboxFlags(raft, 0xAC);
            e = e.withPosition(e.x(), e.y() + 8);
            body = f.sprites().decodeRectangle(e.type(), 7, 0x4234, 5, 4);
            boat = f.sprites().decodeRectangle(e.type(), 7, 0x4667, 1, 5);
        }
        int shown = f.link().dialogActive() ? (variant == 3 ? 4 : 2) : variant;
        sf.updated(f.sprites().present(e, body, shown));
        if (!f.gates().handlerInteractive() || f.link().dialogActive()) return true;
        int timer = f.slot().transitionCountdown(slot);
        int trade = f.story().tradeSequenceItem();
        switch (state) {
            case 0 -> {
                variant = (f.inputs().frame() & 0x30) == 0 ? 0 : 1;
                int animation = f.inputs().projectileLinkState().animationState();
                if ((animation >= 0x58 && animation < 0x5E) || !TradeNpcSupport.talkRequested(f, e)) break;
                if (trade == 0x0B) {
                    TradeNpcSupport.dialog(f, 0x1E8);
                    state = 1;
                } else TradeNpcSupport.dialog(f, trade < 0x0C ? 0x1E7 : 0x1ED);
            }
            case 1 -> {
                if (f.dialogSelection() != 0) {
                    state = 0;
                    TradeNpcSupport.dialog(f, 0x1EA);
                } else {
                    f.story().writeTradeSequenceExchanging(slot, 1);
                    f.slot().setTransitionCountdown(slot, 0xD0);
                    TradeNpcSupport.dialog(f, 0x1E9);
                    state = 2;
                }
            }
            case 2 -> {
                f.emit(new LinkMotionBlockRequest(slot));
                variant = timer < 0x30 ? 3 : (f.inputs().frame() & (timer < 0x80 ? 0x18 : 0x30)) == 0 ? 0 : 1;
                if (timer == 0) {
                    TradeNpcSupport.dialog(f, 0x1EB);
                    f.slot().setTransitionCountdown(slot, 0x20);
                    state = 3;
                }
            }
            case 3 -> {
                f.emit(new LinkMotionBlockRequest(slot));
                if (timer != 0) break;
                int x = e.x() - 0x20, y = e.y() + 8;
                catchSlot = f.enemySpawns().spawnPuzzleActor(ENTITY_FISHERMAN_FISHING_GAME, x, y, 0);
                if (catchSlot < 0) break;
                catchVector = RomVectorMath.vectorTowardsLink(
                        x, y, 0, f.inputs().linkEntityX(), f.inputs().linkEntityY(), 0x0A);
                catchSpeedZ = 0x20;
                TradeNpcSupport.splash(f, e, x, y);
                TradeNpcSupport.jingle(f, e, 8);
                f.story().writeTradeSequenceItem(slot, 0x0C, true);
                state = 4;
            }
            case 4 -> {
                f.emit(new LinkMotionBlockRequest(slot));
                state = 0;
            }
            default -> throw new IllegalStateException();
        }
        return true;
    }

    private boolean advanceRaft(EntityFrameExecution f, RoomEntity e) {
        int y = raftY + bob[(raftTicks >> 3) & 7];
        var platform = e.withPosition(e.x(), y);
        f.slotFrame().updated(f.sprites().present(platform, boat, 0));
        var parent = f.entityAt(fisherman);
        f.replaceEntityInSlot(parent.withPosition(parent.x(), y - 0x10));
        boolean standing = (f.link().currentLinkSpeedY() & 0x80) == 0
                && EntityMotionMath.sideViewPlatformOverlapsLink(
                        platform, f.inputs().linkEntityX(), f.inputs().linkEntityY())
                && (byte) (f.inputs().linkEntityY() - y + 8) < 0;
        if (standing) f.emit(new SideViewPlatformLinkRequest(raft, 0, y - 15, 2, true, false));
        if (f.gates().handlerInteractive() && (++raftTicks & 7) == 0)
            raftY += Integer.compare(standing ? 0x4B : 0x48, raftY);
        return true;
    }

    /** Only the bridge catch uses the private-state-4 branch of $04:5F5C. */
    private boolean advanceCatch(EntityFrameExecution f) {
        var sf = f.slotFrame();
        var e = sf.updated();
        if (e.slot() != catchSlot) return true;
        sf.applyGenericGroundInteraction(false);
        if (flying == null) {
            var pair = f.sprites().decodePair(e.type(), 4, 0x5F58, 1);
            flying = TradeNpcSprites.definition(
                    e.type(),
                    4,
                    0x5F58,
                    List.of(new TradeNpcSprites()
                            .pair(pair, 0, 4, 0, EntitySpriteDefinition.DynamicSprite.TileSource.GPU)));
        }
        int x = RomVectorMath.addSpeedToPosition(e.x(), RomVectorMath.vectorX(catchVector), xFraction, catchSlot);
        int y = RomVectorMath.addSpeedToPosition(e.y(), RomVectorMath.vectorY(catchVector), yFraction, catchSlot);
        int z = RomVectorMath.addSpeedToPosition(e.z(), catchSpeedZ--, zFraction, catchSlot);
        if ((byte) z < 0) {
            f.lifecycle().disableEntityWithoutPersistence(catchSlot);
            f.story().writeTradeSequenceExchanging(catchSlot, 0);
            catchSlot = -1;
            f.enemySpawns()
                    .spawnTradingItem(
                            EntitySnapshots.withZ(e, 0),
                            f.inputs().linkEntityX(),
                            f.inputs().linkEntityY());
            return false;
        }
        sf.updated(f.sprites().present(EntitySnapshots.withZ(e.withPosition(x, y), z), flying, 0));
        f.emit(new LinkMotionBlockRequest(catchSlot));
        return true;
    }
}
