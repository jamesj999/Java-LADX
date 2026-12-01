package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_BANANAS_SCHULE_SALE;

import java.util.ArrayList;
import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteDefinition.DynamicSprite.TileSource;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomBank;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntityLinkCollisionRules;
import linksawakening.world.entity.EntityMotionMath;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.RoomEntityCombatRules;

/** Bank $19's indoor $FE branch of BananasSchuleSaleEntityHandler. */
final class SaleHandler {
    private static final int TYPE = ENTITY_BANANAS_SCHULE_SALE;
    private static final int DOG_FOOD = 3;
    private static final int BANANAS = 4;
    private static final int TRADED = 0x20;

    private enum State {
        IDLE,
        OFFER,
        ACCEPTED,
        HANDOFF
    }

    private final int[] handoffVariants;
    private final int eatingColor1;
    private final int eatingColor2;
    private State state = State.IDLE;
    private int bodyVariant;
    private int foodSlot = -1;
    private int foodSpeedZ;
    private final int[] foodZFraction = new int[RoomEntity.SLOT_COUNT];
    // Decoded once when each actor first needs its ROM display list.
    private EntitySpriteDefinition seller;
    private EntitySpriteDefinition food;

    private SaleHandler(Rom rom) {
        handoffVariants = rom.u8Table(RomSymbols.Data_019_6DDC, 4);
        // $19:6DC3–6DCD loads the two CGB colors as individual immediate operands.
        RomAddress paletteWrites = RomSymbols.BananasSchuleState2Handler.plus(0x39);
        eatingColor1 = RomBank.decodeRgb555(rom.u8(paletteWrites) | rom.u8(paletteWrites.plus(3)) << 8);
        eatingColor2 = RomBank.decodeRgb555(rom.u8(paletteWrites.plus(6)) | rom.u8(paletteWrites.plus(9)) << 8);
    }

    static void install(EntityHandlerRegistry registry, Rom rom) {
        registry.registerTick(TYPE, EntityTickStage.PHASE_4_BEFORE_FOLLOWER, frame -> {
            if (!frame.roomInspection().saleBeachHouse()) return true;
            return registry.motion(SaleHandler.class, () -> new SaleHandler(rom))
                    .tick(frame);
        });
    }

    private boolean tick(EntityFrameExecution frame) {
        var current = frame.slotFrame();
        if (current.status() != EntityStatus.ACTIVE || current.wasInitializing()) return true;
        RoomEntity entity = current.updated();
        if (entity.slot() == foodSlot) return tickFood(frame, entity);

        if (seller == null) seller = sellerSprites(frame, entity);
        int trade = frame.story().tradeSequenceItem();
        if (seller.supported()) {
            current.updated(frame.sprites().present(entity, seller, bodyVariant + (trade == BANANAS ? 4 : 0)));
        }

        // $19:6D09 sets the seller's custom hitbox before PushLinkOutOfEntity_19.
        if (frame.gates().handlerLinkCollisionEnabled()
                && !frame.inputs().linkAirborne()
                && RoomEntityCombatRules.overlapsLink(
                        entity, frame.inputs().linkEntityX(), frame.inputs().linkEntityY(), 11, 9, 8, 11)) {
            frame.background().requestLinkPush(entity, EntityLinkCollisionRules.STANDARD_PUSH_WITH_SPEED_CLEAR);
        }
        if (!frame.roomInspection().gameplayWorld() || frame.lifecycle().transitionSequenceCounter() != 4) return true;

        switch (state) {
            case IDLE -> idle(frame, entity, trade);
            case OFFER -> {
                if (frame.link().dialogActive()) return true;
                boolean accepted = frame.link().dialogAskSelectionIndex() == 0;
                state = accepted ? State.ACCEPTED : State.IDLE;
                TradeNpcSupport.dialog(frame, accepted ? 0x1C8 : 0x1C9);
            }
            case ACCEPTED -> {
                if (!frame.link().dialogActive()) launchFood(frame, entity);
            }
            case HANDOFF -> handoff(frame, entity);
        }
        return true;
    }

    private void idle(EntityFrameExecution frame, RoomEntity entity, int trade) {
        if (TradeNpcSupport.talkRequested(frame, entity)) {
            var room = frame.roomInspection();
            if ((room.entityRoomStatus() & TRADED) != 0) {
                TradeNpcSupport.dialog(frame, 0x1CD);
            } else if ((frame.story().savedRoomStatus().indoorB(room.entityRoomId()) & TRADED) != 0) {
                TradeNpcSupport.dialog(frame, 0x1CC);
            } else if (trade == DOG_FOOD) {
                state = State.OFFER;
                TradeNpcSupport.dialog(frame, 0x1C7);
                return;
            } else {
                TradeNpcSupport.dialog(frame, 0x1C6);
            }
        }
        bodyVariant = (frame.inputs().frame() >>> 4) & 1;
    }

    private void launchFood(EntityFrameExecution frame, RoomEntity seller) {
        foodSlot = frame.enemySpawns()
                .spawnInRange(
                        seller.withPosition(seller.x() - 2, seller.y()), TYPE, RoomEntity.SLOT_COUNT - 1, 0xC2, 0);
        if (foodSlot >= 0) {
            foodSpeedZ = 0x20;
            foodZFraction[foodSlot] = 0;
        }
        TradeNpcSupport.jingle(frame, seller, 0x24);
        frame.setObjectPaletteColors(5, 1, eatingColor1, eatingColor2);
        frame.slot().setTransitionCountdown(seller.slot(), 0xC0);
        state = State.HANDOFF;
    }

    private boolean tickFood(EntityFrameExecution frame, RoomEntity entity) {
        if (food == null) {
            RomAddress pair = RomSymbols.Unknown069SpriteVariants;
            var decoded = frame.sprites().decodePair(TYPE, pair.bank(), pair.address(), 1);
            // ReplaceTradingItemTiles writes the current item to VRAM tiles $9A–$9D.
            food = TradeNpcSprites.definition(
                    TYPE,
                    pair.bank(),
                    pair.address(),
                    List.of(new TradeNpcSprites().pair(decoded, 0, 0, 0, TileSource.GPU)));
        }
        int z = EntityMotionMath.addFallingSpeedToPosition(entity.z(), foodSpeedZ--, foodZFraction, entity.slot());
        if ((z & 0x80) != 0) {
            frame.lifecycle().disableEntityWithoutPersistence(entity.slot());
            foodSlot = -1;
            return false;
        }
        if (food.supported()) entity = frame.sprites().present(entity, food, 0);
        frame.slotFrame().updated(EntitySnapshots.withZ(entity, z));
        return true;
    }

    private void handoff(EntityFrameExecution frame, RoomEntity seller) {
        int slot = seller.slot();
        int countdown = frame.slot().transitionCountdown(slot);
        if (countdown == 0) {
            frame.story().writeTradeSequenceItem(slot, BANANAS, true);
            frame.enemySpawns()
                    .spawnTradingItem(
                            seller, frame.inputs().linkEntityX(), frame.inputs().linkEntityY());
            state = State.IDLE;
        } else if (countdown >= 0x80) {
            bodyVariant = 3;
        } else {
            if (countdown == 8) {
                frame.slot().setTransitionCountdown(slot, 7);
                TradeNpcSupport.dialog(frame, 0x1CA);
            }
            bodyVariant = handoffVariants[(frame.inputs().frame() >>> 3) & 3];
        }
    }

    private static EntitySpriteDefinition sellerSprites(EntityFrameExecution frame, RoomEntity seller) {
        var sprites = frame.sprites();
        RomAddress bodyTable = RomSymbols.Data_019_6E25;
        RomAddress shelfTable = RomSymbols.Data_019_6EA5;
        // The body stride is 32 bytes, including the unused $FF padding entries.
        var body = sprites.decodeRectangle(TYPE, bodyTable.bank(), bodyTable.address(), 4, 8);
        var fullShelf = sprites.decodeRectangle(TYPE, shelfTable.bank(), shelfTable.address(), 1, 8);
        var usedShelf = sprites.decodeRectangle(TYPE, shelfTable.bank(), shelfTable.address(), 1, 6);
        List<TradeNpcSprites> presentations = new ArrayList<>(8);
        for (int i = 0; i < 8; i++) {
            presentations.add(new TradeNpcSprites()
                    .rectangle(body, i & 3, 0, 3)
                    .rectangle(i < 4 ? fullShelf : usedShelf, 0, 0x5C - seller.y(), 0x78 - seller.x()));
        }
        return TradeNpcSprites.definition(TYPE, bodyTable.bank(), bodyTable.address(), presentations);
    }
}
