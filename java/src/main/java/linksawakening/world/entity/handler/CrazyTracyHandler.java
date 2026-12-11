package linksawakening.world.entity.handler;

import static linksawakening.world.entity.RoomEntityCombatRules.ENTITY_CRAZY_TRACY;

import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.state.ShopPurchases;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.LinkAttackClearRequest;
import linksawakening.world.entity.event.LinkHeldItemPoseRequest;
import linksawakening.world.entity.event.LinkMotionBlockRequest;

/** CrazyTracyEntityHandler ($06:5E95). */
final class CrazyTracyHandler {
    private enum Phase {
        GREET,
        OFFER,
        CHOICE,
        DISCOUNT,
        PRESENT
    }

    private final ShopPurchases purchases;
    private final EntitySpriteDefinition body;
    private final EntitySpriteDefinition idle;
    private final EntitySpriteDefinition medicine;
    private final int[] prices;
    private Phase phase = Phase.GREET;
    private int priceIndex;

    private CrazyTracyHandler(Rom rom, ShopPurchases purchases) {
        this.purchases = purchases;
        var catalog = new EntitySpriteHandlerCatalog(rom);
        var sprites = RomSymbols.CrazyTracySpriteAttributes;
        body = catalog.decodeRectangle(ENTITY_CRAZY_TRACY, sprites.bank(), sprites.address(), 3, 4, 0);
        idle = definition(List.of(tracySprite(0), tracySprite(1), tracySprite(2)));
        var item = RomSymbols.MedicineSpriteAttributes;
        medicine = catalog.decodeSingle(ENTITY_CRAZY_TRACY, item.bank(), item.address(), 1, 0);
        prices = new int[4];
        for (int i = 0; i < prices.length; i++) prices[i] = rom.u8(RomSymbols.MedicinePriceDecimal.plus(i));
    }

    static void install(EntityHandlerRegistry registry, Rom rom, ShopPurchases purchases) {
        registry.registerTick(ENTITY_CRAZY_TRACY, EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES, frame -> {
            registry.motion(CrazyTracyHandler.class, () -> new CrazyTracyHandler(rom, purchases))
                    .tick(frame);
            return false;
        });
    }

    private void tick(EntityFrameExecution frame) {
        RoomEntity tracy = frame.slotFrame().entity();
        tracy = tracy.withPosition(tracy.x(), 0x28);
        if (frame.slotFrame().wasInitializing()) tracy = EntitySnapshots.withStatus(tracy, EntityStatus.ACTIVE);
        int slot = tracy.slot();
        int linkX = frame.inputs().linkEntityX();
        int variant = linkX < 0x30 ? 0 : linkX < 0x60 ? 1 : 2;
        int timer = frame.slot().transitionCountdown(slot);
        if (phase == Phase.PRESENT && timer != 0) {
            var sprites = new TradeNpcSprites()
                    .single(
                            medicine,
                            0,
                            frame.inputs().linkEntityY() - frame.inputs().linkZ() - 16 - tracy.y(),
                            linkX - tracy.x())
                    .rectangle(body, variant, -4, 0);
            frame.replaceEntity(EntitySnapshots.withDefinition(tracy, definition(List.of(sprites)), 0));
            frame.emit(new LinkMotionBlockRequest(slot));
            frame.emit(new LinkHeldItemPoseRequest(slot));
            frame.emit(new LinkAttackClearRequest(slot));
            return;
        }
        frame.replaceEntity(EntitySnapshots.withDefinition(tracy, idle, variant));
        if (!frame.gates().handlerInteractive() || frame.link().dialogActive()) return;
        TradeNpcSupport.pushLinkOut(frame, tracy);
        switch (phase) {
            case GREET -> {
                if (!TradeNpcSupport.talkRequested(frame, tracy, 0x28, 0x50, true)) return;
                priceIndex = purchases.medicinePriceIndex(
                        frame.roomInspection().enemyDropCounters().pieceOfPowerKillCount());
                dialog(frame, 0x017);
                phase = Phase.OFFER;
            }
            case OFFER -> {
                if (!TradeNpcSupport.talkRequested(frame, tracy, 0x28, 0x50, true)) return;
                if (purchases.hasMedicine()) {
                    dialog(frame, 0x01C);
                } else {
                    dialog(frame, 0x018 + (priceIndex & 1));
                    phase = Phase.CHOICE;
                }
            }
            case CHOICE -> {
                if (frame.dialogSelection() != 0) {
                    dialog(frame, 0x01D);
                    phase = Phase.GREET;
                } else if (!purchases.canAffordMedicine(prices[priceIndex])) {
                    dialog(frame, 0x01B);
                    phase = Phase.GREET;
                } else if (purchases.recordMedicinePurchase()) {
                    dialog(frame, 0x01E);
                    phase = Phase.DISCOUNT;
                } else {
                    buy(frame, tracy);
                }
            }
            case DISCOUNT -> buy(frame, tracy);
            case PRESENT -> {
                if (purchases.healAfterMedicinePurchase()) dialog(frame, 0x19A);
                frame.emit(new LinkMotionBlockRequest(slot));
                phase = Phase.GREET;
            }
        }
    }

    private void buy(EntityFrameExecution frame, RoomEntity tracy) {
        purchases.giveMedicine(prices[priceIndex]);
        dialog(frame, 0x01A);
        TradeNpcSupport.jingle(frame, tracy, 0x01);
        frame.slot().setTransitionCountdown(tracy.slot(), 0x20);
        phase = Phase.PRESENT;
    }

    private TradeNpcSprites tracySprite(int variant) {
        return new TradeNpcSprites().rectangle(body, variant, -4, 0);
    }

    private EntitySpriteDefinition definition(List<TradeNpcSprites> sprites) {
        return TradeNpcSprites.definition(ENTITY_CRAZY_TRACY, body.bank(), body.address(), sprites);
    }

    private static void dialog(EntityFrameExecution frame, int id) {
        frame.emit(DialogRequest.atLinkY(id >>> 8, id & 0xFF, 0x20));
    }
}
