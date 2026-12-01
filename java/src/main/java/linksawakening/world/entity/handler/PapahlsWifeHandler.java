package linksawakening.world.entity.handler;

import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;

/** The placed mother in indoor B room A6, bank 18:4E47. */
final class PapahlsWifeHandler {
    private static final int TYPE = 0x74;

    private enum State {
        TALK,
        CHOICE,
        PRESENT_RIBBON
    }

    private State state = State.TALK;
    private int variant;
    private EntitySpriteDefinition sprites;

    static void install(EntityHandlerRegistry registry) {
        registry.registerTick(TYPE, EntityTickStage.PHASE_4_BEFORE_FOLLOWER, f -> f.motion(
                        PapahlsWifeHandler.class, PapahlsWifeHandler::new)
                .tick(f));
    }

    private boolean tick(EntityFrameExecution f) {
        var slot = f.slotFrame();
        if (slot.status() != EntityStatus.ACTIVE || slot.wasInitializing()) return true;
        var entity = slot.updated();
        if (sprites == null) {
            var table = RomSymbols.Data_018_4E2B;
            sprites = f.sprites().decodeRectangle(TYPE, table.bank(), table.address(), 2, 3);
        }
        slot.updated(f.sprites().present(entity, sprites, variant));
        variant = (f.inputs().frameCounter() >>> 4) & 1;
        if (!f.gates().handlerInteractive()) return true;
        TradeNpcSupport.pushLinkOut(f, entity);
        var story = f.story();
        switch (state) {
            case TALK -> {
                if (!TradeNpcSupport.talkRequested(f, entity)) return true;
                int item = story.tradeSequenceItem();
                if (item == 1) {
                    TradeNpcSupport.dialog(f, 0x12B);
                    state = State.CHOICE;
                } else if (item < 8 && (story.instrument3Flags() & 2) != 0) {
                    TradeNpcSupport.dialog(f, 0x1EE);
                } else {
                    TradeNpcSupport.dialog(f, item == 0 ? 0x12A : 0x12C);
                }
            }
            case CHOICE -> {
                if (f.dialogSelection() != 0) {
                    TradeNpcSupport.dialog(f, 0x127);
                    state = State.TALK;
                } else {
                    story.writeTradeSequenceItem(entity.slot(), 2, true);
                    TradeNpcSupport.dialog(f, 0x128);
                    state = State.PRESENT_RIBBON;
                }
            }
            case PRESENT_RIBBON -> {
                f.enemySpawns()
                        .spawnTradingItem(
                                entity, f.inputs().linkEntityX(), f.inputs().linkEntityY());
                state = State.TALK;
            }
        }
        return true;
    }
}
