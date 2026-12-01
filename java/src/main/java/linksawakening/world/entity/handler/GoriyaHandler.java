package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_MASKED_MIMIC_GORIYA;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_PHYSICS_HARMLESS;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_PHYSICS_PROJECTILE_NOCLIP;

import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.rom.Rom;
import linksawakening.rom.RomBank;
import linksawakening.rom.RomSymbols;
import linksawakening.state.InventoryItem;
import linksawakening.state.ShopPurchases;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.LinkAttackClearRequest;
import linksawakening.world.entity.event.LinkHeldItemPoseRequest;
import linksawakening.world.entity.event.LinkMotionBlockRequest;

/** The map $1F branch of MaskedMimicGoriyaEntityHandler ($19:45E4). */
final class GoriyaHandler {
    private enum State {
        TALK,
        OFFER,
        RETURN,
        PRESENT
    }

    private final Rom rom;
    private final ShopPurchases purchases;
    private final EntitySpriteDefinition body;
    private final EntitySpriteDefinition items;
    private State state = State.TALK;
    private int held, direction, inertia, pose;

    private GoriyaHandler(EntityFrameExecution f, Rom rom, ShopPurchases purchases) {
        this.rom = rom;
        this.purchases = purchases;
        var actor = RomSymbols.GoriyaSpriteVariants;
        body = f.sprites().decodePair(ENTITY_MASKED_MIMIC_GORIYA, actor.bank(), actor.address(), 8);
        var prizes = RomSymbols.Data_019_472B;
        items = f.sprites().decodeSingle(ENTITY_MASKED_MIMIC_GORIYA, prizes.bank(), prizes.address(), 14, 0);
    }

    static void install(EntityHandlerRegistry registry, Rom rom, ShopPurchases purchases) {
        registry.registerTick(ENTITY_MASKED_MIMIC_GORIYA, EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES, f -> {
            if (f.roomInspection().entityMapId() != 0x1F) return true;
            registry.motion(GoriyaHandler.class, () -> new GoriyaHandler(f, rom, purchases))
                    .tick(f);
            return false;
        });
    }

    private void tick(EntityFrameExecution f) {
        RoomEntity e = f.slotFrame().entity();
        int slot = e.slot();
        if (f.story().tradeSequenceItem() != 14 || f.story().tradeSequenceExchanging() != 0) {
            f.lifecycle().disableEntityWithoutPersistence(slot);
            return;
        }
        if (f.slotFrame().wasInitializing()) e = EntitySnapshots.withStatus(e, EntityStatus.ACTIVE);
        e = e.withPosition(0x50, e.y());
        f.slot()
                .setPhysicsFlags(
                        slot, f.slot().physicsFlags(slot) | ENTITY_PHYSICS_HARMLESS | ENTITY_PHYSICS_PROJECTILE_NOCLIP);
        int x = f.inputs().linkEntityX(), y = f.inputs().linkEntityY();
        if (state == State.PRESENT && f.slot().transitionCountdown(slot) != 0) {
            var sprites = new TradeNpcSprites().pair(body, pose, 0, 0).single(items, held, y - 12 - e.y(), x - e.x());
            var display = TradeNpcSprites.definition(e.type(), body.bank(), body.address(), List.of(sprites));
            f.replaceEntity(EntitySnapshots.withDefinition(e, display, 0));
        } else {
            f.replaceEntity(EntitySnapshots.withDefinition(e, body, pose));
        }
        pose = rom.u8(RomSymbols.EntityVariantForDirection_19.plus(direction)) | ((++inertia >>> 4) & 1);
        if ((f.inputs().frameCounter() & 63) == 0) direction = TradeNpcSupport.directionToLink(e, x, y);
        TradeNpcSupport.pushLinkOut(f, e);
        if (state == State.PRESENT) {
            int timer = f.slot().transitionCountdown(slot);
            if (timer == 0) {
                f.story().setScriptedInteractionLocked(false);
                state = State.TALK;
            } else {
                f.emit(new LinkMotionBlockRequest(slot));
                f.emit(new LinkHeldItemPoseRequest(slot));
                f.emit(new LinkAttackClearRequest(slot));
                if (timer == 8) {
                    f.slot().setTransitionCountdown(slot, 7);
                    TradeNpcSupport.dialog(f, held == InventoryItem.BOOMERANG.romValue() ? 0x224 : 0x226);
                }
            }
            return;
        }
        if (!f.gates().handlerInteractive() || f.link().dialogActive()) return;
        if (state == State.TALK) {
            if (!TradeNpcSupport.talkRequested(f, e, 0x26, 0x4C, true)) return;
            int traded = purchases.boomerangTradedItem();
            boolean returning = traded != 0 && traded != InventoryItem.BOOMERANG.romValue();
            if (returning) {
                var palette = RomSymbols.Data_019_4634.plus(4 * traded - 1);
                f.setObjectPaletteColors(
                        7,
                        1,
                        RomBank.decodeRgb555(rom.u16le(palette)),
                        RomBank.decodeRgb555(rom.u16le(palette.plus(2))));
            }
            state = returning ? State.RETURN : State.OFFER;
            TradeNpcSupport.dialog(f, returning ? 0x225 : 0x221);
        } else {
            boolean returning = state == State.RETURN;
            state = State.TALK;
            int offered = purchases.offeredBItem();
            if (f.dialogSelection() != 0 || (!returning && offered == 0)) {
                TradeNpcSupport.dialog(f, 0x223);
                return;
            }
            if (!returning && !accepts(offered)) {
                TradeNpcSupport.dialog(f, 0x227);
                return;
            }
            held = returning ? purchases.boomerangTradedItem() : InventoryItem.BOOMERANG.romValue();
            if (!purchases.exchangeBoomerang(returning)) {
                TradeNpcSupport.dialog(f, 0x223);
                return;
            }
            f.slot().setTransitionCountdown(slot, 0x80);
            f.story().setScriptedInteractionLocked(true);
            f.requestMusic(0x10);
            state = State.PRESENT;
        }
    }

    private static boolean accepts(int item) {
        return switch (InventoryItem.fromRom(item)) {
            case HOOKSHOT, MAGIC_ROD, PEGASUS_BOOTS, ROCS_FEATHER, SHOVEL -> true;
            default -> false;
        };
    }
}
