package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_MR_WRITE;

import java.util.ArrayList;
import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntityLinkCollisionRules;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;

/** MrWriteEntityHandler, Christine's branch in indoor B room D9 ($18:4B9D–4C74). */
final class ChristineHandler {
    private static final int HIBISCUS = 8;
    private static final int LETTER = 9;

    private enum State {
        TALK,
        OFFER,
        GIVE_LETTER
    }

    private State state = State.TALK;
    private int bodyVariant;
    private EntitySpriteDefinition sprites;

    static void install(EntityHandlerRegistry registry) {
        registry.registerTick(ENTITY_MR_WRITE, EntityTickStage.PHASE_4_BEFORE_FOLLOWER, frame -> {
            var room = frame.roomInspection();
            if (!room.indoorRoom() || room.entityRoomId() != 0xD9) return true;
            return frame.motion(ChristineHandler.class, ChristineHandler::new).tick(frame);
        });
    }

    private boolean tick(EntityFrameExecution frame) {
        var slot = frame.slotFrame();
        if (slot.status() != EntityStatus.ACTIVE || slot.wasInitializing()) return true;
        var entity = slot.updated();
        int item = frame.story().tradeSequenceItem();
        if (sprites == null) sprites = decodeSprites(frame);
        if (sprites.supported())
            slot.updated(frame.sprites().present(entity, sprites, bodyVariant + (item >= LETTER ? 4 : 0)));

        int x = frame.inputs().linkEntityX();
        int y = frame.inputs().linkEntityY();
        bodyVariant = EntityLinkCollisionRules.withinNpcTalkRange(entity, x, y, 0x0C, 0x18)
                ? 2 + TradeNpcSupport.xDirectionToLink(entity, x)
                : (frame.inputs().frameCounter() >>> 5) & 1;
        // The slot pipeline applies the standard bank 18 push for entity $76.
        if (!frame.gates().handlerInteractive() || frame.link().dialogActive()) return true;

        switch (state) {
            case TALK -> {
                if (!frame.roomInspection().gameplayWorld()
                        || frame.lifecycle().transitionSequenceCounter() != 4
                        || !EntityLinkCollisionRules.withinNpcTalkRange(entity, x, y, 0x14, 0x38)
                        || TradeNpcSupport.directionToLink(entity, x, y)
                                != (frame.inputs().romLinkDirection() ^ 1)) return true;
                frame.reserveAForNpcTalk();
                if (!TradeNpcSupport.talkButtonAvailable(frame)) return true;
                if (item == HIBISCUS) {
                    TradeNpcSupport.dialog(frame, 0x167);
                    state = State.OFFER;
                } else {
                    TradeNpcSupport.dialog(frame, item < HIBISCUS ? 0x166 : 0x16B);
                }
            }
            case OFFER -> {
                boolean accepted = frame.dialogSelection() == 0;
                TradeNpcSupport.dialog(frame, accepted ? 0x168 : 0x169);
                state = accepted ? State.GIVE_LETTER : State.TALK;
            }
            case GIVE_LETTER -> {
                frame.enemySpawns().spawnTradingItem(entity, x, y);
                frame.story().writeTradeSequenceItem(entity.slot(), LETTER, true);
                state = State.TALK;
            }
        }
        return true;
    }

    private static EntitySpriteDefinition decodeSprites(EntityFrameExecution frame) {
        var table = RomSymbols.Data_018_4B15;
        var body = frame.sprites().decodeRectangle(ENTITY_MR_WRITE, table.bank(), table.address(), 4, 4);
        var presentations = new ArrayList<TradeNpcSprites>(8);
        for (var pair : List.of(RomSymbols.MrWrite1SpriteVariants, RomSymbols.MrWrite2SpriteVariants)) {
            var decoration = frame.sprites().decodePair(ENTITY_MR_WRITE, pair.bank(), pair.address(), 1);
            for (int pose = 0; pose < 4; pose++) {
                presentations.add(
                        new TradeNpcSprites().rectangle(body, pose, 0, 0).pair(decoration, 0, 8, 24));
            }
        }
        return TradeNpcSprites.definition(ENTITY_MR_WRITE, table.bank(), table.address(), presentations);
    }
}
