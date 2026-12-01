package linksawakening.world.entity.handler;

import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;

/** BookEntityHandler ($15:7E75), for the eight placed library books. */
final class BookHandler {
    private static final int TYPE = 0xDD;
    private final EntitySpriteDefinition[] closed = new EntitySpriteDefinition[16];
    private EntitySpriteDefinition open;
    private int readingSlot = -1;
    private int prompt;

    static void install(EntityHandlerRegistry registry) {
        registry.registerTick(
                TYPE, EntityTickStage.PHASE_4_BEFORE_FOLLOWER, f -> f.motion(BookHandler.class, BookHandler::new)
                        .tick(f));
    }

    private boolean tick(EntityFrameExecution f) {
        var books = f.roomInspection().library();
        if (books == null) return false;
        var slot = f.slotFrame();
        if (slot.status() != EntityStatus.ACTIVE || slot.wasInitializing()) return true;
        var entity = slot.updated();
        int index = entity.slot();
        var table = RomSymbols.BookSpriteVariants;
        if (closed[index] == null) {
            closed[index] = f.sprites().decodeSingle(TYPE, table.bank(), books.closedSpriteAddress(index), 1, 0);
        }
        if (open == null)
            open = f.sprites().decodePair(TYPE, table.bank(), table.plus(4).address(), 1);
        boolean reading = readingSlot == index;
        slot.updated(f.sprites().present(entity, reading ? open : closed[index], 0));
        if (!f.gates().handlerInteractive()) return true;
        if (reading) {
            readingSlot = -1;
            if (f.dialogSelection() != 0) return true;
            if (prompt == 0x20C) {
                books.requestMap();
            } else {
                boolean hasLens =
                        f.story().tradeSequenceItem() == 0x0E && f.story().tradeSequenceExchanging() == 0;
                TradeNpcSupport.dialog(f, prompt == 0x20D && hasLens ? books.readEggClue() : prompt + 1);
            }
        } else if (readingSlot < 0 && TradeNpcSupport.talkRequested(f, entity)) {
            readingSlot = index;
            prompt = books.prompt(entity.x(), entity.y());
            TradeNpcSupport.dialog(f, prompt);
        }
        return true;
    }
}
