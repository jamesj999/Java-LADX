package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_PAPAHL;

import java.util.ArrayList;
import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntitySlotExecution;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.LinkMotionBlockRequest;

/**
 * PapahlEntityHandler ($07:4A1B). Indoors (his house) Papahl only talks; on the mountain (overworld
 * room $19) he trades the Pineapple for the Hibiscus (Dialog170 -> Dialog172 -> Dialog173).
 */
final class PapahlHandler {
    static final int TRADING_ITEM_PINEAPPLE = 0x07;
    static final int TRADING_ITEM_HIBISCUS = 0x08;
    private static final int ROOM_STATUS_EVENT_2 = 0x20;
    // Display lists in bank $07 (operands of the ld de instructions at $07:4A30-$07:4A97).
    private static final int PAPAHL1_SPRITE_VARIANTS = 0x49EF;
    private static final int PAPAHL_DIRECTION_SPRITE_VARIANTS = 0x49F7;
    private static final int PAPAHL2_SPRITE_VARIANTS = 0x4A07;
    private static final int PAPAHL4_SPRITE_VARIANTS = 0x4A17;

    private PapahlHandler() {}

    static void install(EntityHandlerRegistry registry) {
        registry.registerTick(ENTITY_PAPAHL, EntityTickStage.PHASE_4_BEFORE_FOLLOWER, PapahlHandler::tick);
    }

    /** Per-slot wEntitiesStateTable, wEntitiesDirectionTable and wEntitiesSpriteVariantTable bytes. */
    private static final class Slots {
        private final int[] state = new int[RoomEntity.SLOT_COUNT];
        private final int[] direction = new int[RoomEntity.SLOT_COUNT];
        private final int[] variant = new int[RoomEntity.SLOT_COUNT];
        // Absent until the first presentation in a room; built once from the ROM display lists.
        private EntitySpriteDefinition indoor;
        private EntitySpriteDefinition outdoor;
    }

    private static boolean tick(EntityFrameExecution frame) {
        var slotState = frame.slotFrame();
        if (slotState.status() != EntityStatus.ACTIVE || slotState.wasInitializing()) return true;
        Slots slots = frame.motion(Slots.class, Slots::new);
        RoomEntity entity = slotState.updated();
        int slot = entity.slot();
        var story = frame.story();
        int trade = story.tradeSequenceItem();
        int linkX = frame.inputs().linkEntityX();

        if (frame.roomInspection().indoorRoom()) {
            if (trade < TRADING_ITEM_HIBISCUS && (story.instrument3Flags() & 0x02) != 0) {
                frame.lifecycle().disableEntityWithoutPersistence(slot);
                return false;
            }
            // Papahl1 shows the facing returned by GetEntityXDistanceToLink_07; Papahl2 shows the
            // variant written by the previous frame's SetEntitySpriteVariant.
            boolean beforeHibiscus = trade < TRADING_ITEM_HIBISCUS;
            int shown = beforeHibiscus ? TradeNpcSupport.xDirectionToLink(entity, linkX) : slots.variant[slot];
            slots.variant[slot] = (frame.inputs().frame() >>> 4) & 0x01;
            present(frame, slotState, slots, entity, true, (beforeHibiscus ? 0 : 2) + shown);
            entity = slotState.updated();
            TradeNpcSupport.pushLinkOut(frame, entity);
            if (TradeNpcSupport.talkRequested(frame, entity)) {
                TradeNpcSupport.dialog(frame, beforeHibiscus ? 0x027 : 0x176);
            }
            return true;
        }

        if ((frame.roomInspection().entityRoomStatus() & ROOM_STATUS_EVENT_2) != 0) {
            frame.lifecycle().disableEntityWithoutPersistence(slot);
            return false;
        }
        // $07:4A70: a nonzero direction selects PapahlDirectionSpriteVariants, zero Papahl2.
        int list = slots.direction[slot] != 0 ? 4 : 0;
        int extra = trade < TRADING_ITEM_HIBISCUS ? 8 : 0;
        present(frame, slotState, slots, entity, false, extra + list + slots.variant[slot]);
        entity = slotState.updated();
        if (!frame.gates().handlerInteractive()) return true; // ReturnIfNonInteractive_07
        TradeNpcSupport.pushLinkOut(frame, entity);
        switch (slots.state[slot]) {
            case 0 -> waitForLink(frame, slots, entity, trade);
            case 1 -> answer(frame, slots, entity, trade);
            case 2 -> {
                if (frame.link().dialogActive()) {
                    animate(frame, slots, slot);
                } else if (frame.slot().transitionCountdown(slot) != 0) {
                    frame.emit(new LinkMotionBlockRequest(slot));
                    animate(frame, slots, slot);
                } else {
                    TradeNpcSupport.dialog(frame, 0x173);
                    story.writeTradeSequenceItem(slot, TRADING_ITEM_HIBISCUS, true);
                    slots.state[slot] = 3;
                }
            }
            case 3 -> {
                if (!frame.link().dialogActive()) {
                    frame.enemySpawns()
                            .spawnTradingItem(
                                    entity,
                                    frame.inputs().linkEntityX(),
                                    frame.inputs().linkEntityY());
                    slots.state[slot] = 4;
                }
            }
            default -> {
                animate(frame, slots, slot);
                if (TradeNpcSupport.talkRequested(frame, entity)) TradeNpcSupport.dialog(frame, 0x175);
            }
        }
        return true;
    }

    /** func_007_4AB3: turn towards Link and offer the pineapple question within $24 pixels. */
    private static void waitForLink(EntityFrameExecution frame, Slots slots, RoomEntity entity, int trade) {
        int slot = entity.slot();
        int linkX = frame.inputs().linkEntityX();
        int linkY = frame.inputs().linkEntityY();
        slots.direction[slot] = TradeNpcSupport.xDirectionToLink(entity, linkX);
        boolean near = ((linkX - entity.x() + 0x24) & 0xFF) < 0x48 && ((linkY - entity.y() + 0x24) & 0xFF) < 0x48;
        if (!near) {
            slots.variant[slot] = (frame.inputs().frame() >>> 3) & 0x01;
            return;
        }
        if (TradeNpcSupport.talkRequested(frame, entity)) {
            TradeNpcSupport.dialog(frame, trade == TRADING_ITEM_PINEAPPLE ? 0x170 : 0x177);
            slots.state[slot] = 1;
        }
        slots.variant[slot] = 0;
    }

    /** func_007_4AF3: "Yes" with the Pineapple starts the $C0-frame exchange; anything else resets. */
    private static void answer(EntityFrameExecution frame, Slots slots, RoomEntity entity, int trade) {
        int slot = entity.slot();
        if (frame.link().dialogAskSelectionIndex() == 0 && trade == TRADING_ITEM_PINEAPPLE) {
            TradeNpcSupport.dialog(frame, 0x172);
            slots.state[slot] = 2;
            frame.slot().setTransitionCountdown(slot, 0xC0);
            return;
        }
        TradeNpcSupport.dialog(frame, 0x171);
        slots.state[slot] = 0;
    }

    /** func_007_4B44. */
    private static void animate(EntityFrameExecution frame, Slots slots, int slot) {
        slots.variant[slot] = ((frame.inputs().frame() >>> 3) & 0x01) + 2;
    }

    private static void present(
            EntityFrameExecution frame,
            EntitySlotExecution slotState,
            Slots slots,
            RoomEntity entity,
            boolean indoor,
            int presentation) {
        EntitySpriteDefinition definition = indoor ? slots.indoor : slots.outdoor;
        if (definition == null) {
            definition = indoor ? indoorDefinition(frame) : outdoorDefinition(frame);
            if (indoor) slots.indoor = definition;
            else slots.outdoor = definition;
        }
        if (!definition.supported()) return;
        slotState.updated(frame.sprites().present(entity, definition, presentation));
    }

    /** Variants 0-1: Papahl1[facing]; 2-5: Papahl2[variant]. */
    private static EntitySpriteDefinition indoorDefinition(EntityFrameExecution frame) {
        var papahl1 = pairs(frame, PAPAHL1_SPRITE_VARIANTS, 2);
        var papahl2 = pairs(frame, PAPAHL2_SPRITE_VARIANTS, 4);
        List<TradeNpcSprites> presentations = new ArrayList<>();
        for (int variant = 0; variant < 2; variant++)
            presentations.add(new TradeNpcSprites().pair(papahl1, variant, 0, 0));
        for (int variant = 0; variant < 4; variant++)
            presentations.add(new TradeNpcSprites().pair(papahl2, variant, 0, 0));
        return TradeNpcSprites.definition(ENTITY_PAPAHL, 0x07, PAPAHL1_SPRITE_VARIANTS, presentations);
    }

    /**
     * Variants 0-3 Papahl2, 4-7 PapahlDirection; +8 adds the Papahl4 pair drawn $10 right and $10 up
     * before the Hibiscus has been handed over ($07:4A88).
     */
    private static EntitySpriteDefinition outdoorDefinition(EntityFrameExecution frame) {
        var papahl2 = pairs(frame, PAPAHL2_SPRITE_VARIANTS, 4);
        var direction = pairs(frame, PAPAHL_DIRECTION_SPRITE_VARIANTS, 4);
        var papahl4 = pairs(frame, PAPAHL4_SPRITE_VARIANTS, 1);
        List<TradeNpcSprites> presentations = new ArrayList<>();
        for (int extra = 0; extra < 2; extra++) {
            for (int list = 0; list < 2; list++) {
                for (int variant = 0; variant < 4; variant++) {
                    var sprites = new TradeNpcSprites().pair(list == 0 ? papahl2 : direction, variant, 0, 0);
                    if (extra == 1) sprites.pair(papahl4, 0, -0x10, 0x10);
                    presentations.add(sprites);
                }
            }
        }
        return TradeNpcSprites.definition(ENTITY_PAPAHL, 0x07, PAPAHL2_SPRITE_VARIANTS, presentations);
    }

    private static EntitySpriteDefinition pairs(EntityFrameExecution frame, int address, int variants) {
        return frame.sprites().decodePair(ENTITY_PAPAHL, 0x07, address, variants);
    }
}
