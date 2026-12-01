package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_MR_WRITE;

import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntityLinkCollisionRules;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;

/** Room $A8 branch of the bank $18 handler shared with Christine. */
final class MrWriteHandler {
    private static final int LETTER = 9, BROOM = 10;

    private enum State {
        TALK,
        LETTER,
        OFFER,
        CHOICE,
        THANKS
    }

    private State state = State.TALK;
    private final EntitySpriteDefinition sprites;
    private int pose;

    private MrWriteHandler(EntityFrameExecution f) {
        var table = RomSymbols.Data_018_4B55;
        sprites = f.sprites().decodeRectangle(ENTITY_MR_WRITE, table.bank(), table.address(), 4, 4);
    }

    static void install(EntityHandlerRegistry registry) {
        registry.registerTick(ENTITY_MR_WRITE, EntityTickStage.PHASE_4_BEFORE_FOLLOWER, f -> {
            if (!f.roomInspection().indoorRoom()) return true;
            if (f.roomInspection().entityRoomId() == 0xD9) return ChristineHandler.advance(f);
            if (f.roomInspection().entityRoomId() != 0xA8) return true;
            if (f.slotFrame().status() == EntityStatus.ACTIVE && !f.slotFrame().wasInitializing()) {
                f.motion(MrWriteHandler.class, () -> new MrWriteHandler(f)).tick(f);
            }
            return true;
        });
    }

    private void tick(EntityFrameExecution f) {
        var e = f.slotFrame().updated();
        f.slotFrame().updated(f.sprites().present(e, sprites, pose));
        int x = f.inputs().linkEntityX(), y = f.inputs().linkEntityY();
        pose = (f.inputs().frameCounter() >>> 5) & 1;
        if (((y - e.y() + 12) & 255) < 24 && ((x - e.x() + 16) & 255) < 32) {
            pose = 2 + TradeNpcSupport.xDirectionToLink(e, x);
        }
        if (!f.gates().handlerInteractive() || f.link().dialogActive()) return;
        switch (state) {
            case TALK, THANKS -> talk(f, e, x, y);
            case LETTER -> {
                f.requestLetterPicture();
                state = State.OFFER;
            }
            case OFFER -> {
                TradeNpcSupport.dialog(f, 0x135);
                state = State.CHOICE;
            }
            case CHOICE -> {
                if (f.dialogSelection() != 0) {
                    TradeNpcSupport.dialog(f, 0x137);
                } else {
                    f.enemySpawns().spawnTradingItem(e, x, y);
                    f.story().writeTradeSequenceItem(e.slot(), BROOM, true);
                    state = State.THANKS;
                }
            }
        }
    }

    private void talk(EntityFrameExecution f, RoomEntity e, int x, int y) {
        if (!EntityLinkCollisionRules.withinNpcTalkRange(e, x, y, 0x14, 0x38)
                || TradeNpcSupport.directionToLink(e, x, y) != (f.inputs().romLinkDirection() ^ 1)) return;
        f.reserveAForNpcTalk();
        if (!TradeNpcSupport.talkButtonAvailable(f)) return;
        int item = f.story().tradeSequenceItem();
        if (state == State.THANKS) TradeNpcSupport.dialog(f, 0x138);
        else if (item == LETTER) {
            TradeNpcSupport.dialog(f, 0x134);
            state = State.LETTER;
        } else TradeNpcSupport.dialog(f, item < LETTER ? 0x133 : 0x139);
    }
}
