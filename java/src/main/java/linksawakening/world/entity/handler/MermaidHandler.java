package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_MERMAID;

import java.util.ArrayList;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.LinkMotionBlockRequest;
import linksawakening.world.entity.motion.RomVectorMath;

/** The Siren in overworld C9, MermaidEntityHandler ($07:46BB). */
final class MermaidHandler {
    private final int[] bob;
    private final int[] xFraction = new int[RoomEntity.SLOT_COUNT];
    private final int[] zFraction = new int[RoomEntity.SLOT_COUNT];
    private final EntitySpriteDefinition swimming, jumping, submerging;
    private int state, variant, jumpCount, jumpSpeedZ;
    private int diveOffset = 0x30;

    private MermaidHandler(Rom rom, EntityFrameExecution f) {
        bob = rom.u8Table(new RomAddress(7, 0x46B3), 8);
        submerging = f.sprites().decodePair(ENTITY_MERMAID, 7, 0x4683, 4);
        jumping = f.sprites().decodeRectangle(ENTITY_MERMAID, 7, 0x469B, 2, 3);
        var water = f.sprites().decodePair(ENTITY_MERMAID, 7, 0x4693, 1);
        var poses = new ArrayList<TradeNpcSprites>();
        for (int dy = 0; dy <= 2; dy++) {
            for (int facing = 0; facing < 2; facing++)
                poses.add(new TradeNpcSprites().pair(submerging, facing, dy, 0).pair(water, 0, 11, 0));
        }
        swimming = TradeNpcSprites.definition(ENTITY_MERMAID, 7, 0x4683, poses);
    }

    static void install(EntityHandlerRegistry registry, Rom rom) {
        registry.registerTick(ENTITY_MERMAID, EntityTickStage.PHASE_4_BEFORE_FOLLOWER, f -> f.motion(
                        MermaidHandler.class, () -> new MermaidHandler(rom, f))
                .advance(f));
    }

    private boolean advance(EntityFrameExecution f) {
        var sf = f.slotFrame();
        sf.applyGenericGroundInteraction(false);
        if (sf.status() != EntityStatus.ACTIVE || sf.wasInitializing()) return true;
        var e = sf.updated();
        int slot = e.slot();
        if (state < 2 && (f.roomInspection().entityRoomStatus() & 0x20) != 0) {
            // $07:490F waits offscreen until the later statue sequence.
            f.lifecycle().disableEntityWithoutPersistence(slot);
            return false;
        }
        if (variant < 0) e = e.withSpriteVariant(-1);
        else if (variant >= 4) e = f.sprites().present(e, jumping, variant - 4);
        else if (state < 3 || state == 5) {
            int dy = state < 2 ? bob[(f.inputs().frame() >> 3) & 7] : 0;
            e = f.sprites().present(e, swimming, dy * 2 + variant);
        } else e = f.sprites().present(e, submerging, variant);
        sf.updated(e);
        if (state >= 7) f.emit(new LinkMotionBlockRequest(slot));
        if (!f.gates().handlerInteractive() || f.link().dialogActive()) return true;
        int timer = f.slot().transitionCountdown(slot);
        int linkX = f.inputs().linkEntityX(), linkY = f.inputs().linkEntityY();
        switch (state) {
            case 0 -> {
                diveOffset = 0x30;
                state = 1;
            }
            case 1 -> {
                if (f.lifecycle().transitionSequenceCounter() != 4) break;
                variant = TradeNpcSupport.xDirectionToLink(e, linkX);
                TradeNpcSupport.pushLinkOut(f, e);
                if (f.inputs().projectileLinkState().physicsModifier() != 0
                        && RomVectorMath.withinWindow(linkX - e.x(), 0x12)
                        && RomVectorMath.withinWindow(linkY - e.y(), 0x12)) {
                    TradeNpcSupport.dialog(f, 0x1F1);
                    f.slot().setTransitionCountdown(slot, 0x14);
                    state = 2;
                } else if (TradeNpcSupport.talkRequested(f, e)) {
                    if (f.story().tradeSequenceItem() == 0x0C) {
                        TradeNpcSupport.dialog(f, 0x1F2);
                        state = 5;
                    } else TradeNpcSupport.dialog(f, 0x1F0);
                }
            }
            case 2 -> state = 3;
            case 3 -> {
                if (timer == 0) {
                    f.slot().setTransitionCountdown(slot, 0x40);
                    TradeNpcSupport.splash(f, e, e.x(), e.y());
                    state = 4;
                }
                variant = timer == 0 || timer >= 0x10 ? -1 : timer >= 8 ? 3 : 2;
            }
            case 4 -> {
                if (timer != 0) break;
                diveOffset = -diveOffset;
                e = e.withPosition(e.x() + diveOffset, e.y());
                sf.updated(e);
                TradeNpcSupport.splash(f, e, e.x(), e.y());
                state = 1;
            }
            case 5 -> {
                if (f.dialogSelection() != 0) {
                    TradeNpcSupport.dialog(f, 0x1F4);
                    state = 0;
                } else {
                    f.slot().setTransitionCountdown(slot, 0xC0);
                    state = 6;
                }
            }
            case 6 -> {
                if (timer == 0) {
                    f.story().writeTradeSequenceItem(slot, MermaidStatueHandler.TRADING_ITEM_SCALE, true);
                    f.enemySpawns().spawnTradingItem(e, linkX, linkY);
                    f.slot().setTransitionCountdown(slot, 0x30);
                    state = 7;
                } else {
                    f.emit(LinkMotionBlockRequest.mermaidDive(slot, timer >= 0x20 && timer < 0x90));
                    if (timer == 0x90) TradeNpcSupport.splash(f, e, linkX, linkY - 3);
                    if (timer == 0x70) {
                        f.slot().setTransitionCountdown(slot, 0x6F);
                        TradeNpcSupport.dialog(f, 0x1F3);
                    }
                }
            }
            case 7 -> {
                if (timer != 0) break;
                variant += 4;
                jumpSpeedZ = 0x20;
                TradeNpcSupport.splash(f, e, e.x(), e.y());
                TradeNpcSupport.jingle(f, e, 0x24);
                state = 8;
            }
            case 8 -> {
                int x = RomVectorMath.addSpeedToPosition(e.x(), variant == 4 ? -8 : 8, xFraction, slot);
                int z = RomVectorMath.addSpeedToPosition(e.z(), jumpSpeedZ, zFraction, slot);
                jumpSpeedZ -= 2;
                if ((byte) z < 0) {
                    z = 0;
                    state = 9;
                    f.slot().setTransitionCountdown(slot, 0x10);
                    TradeNpcSupport.splash(f, e, x, e.y());
                }
                sf.updated(EntitySnapshots.withZ(e.withPosition(x, e.y()), z));
            }
            case 9 -> {
                variant = timer >= 8 ? 2 : 3;
                if (timer == 0) {
                    variant = -1;
                    state = 10;
                    f.slot().setTransitionCountdown(slot, 0x20);
                }
            }
            case 10 -> {
                if (timer != 0) break;
                if (jumpCount++ == 3) {
                    f.lifecycle().disableEntityWithoutPersistence(slot);
                    return false;
                }
                variant = f.inputs().randomByteSupplier().getAsInt() & 1;
                sf.updated(e.withPosition(e.x(), (e.y() + (variant == 0 ? 0x10 : -0x10)) & 255));
                state = 7;
            }
            default -> throw new IllegalStateException();
        }
        return true;
    }
}
