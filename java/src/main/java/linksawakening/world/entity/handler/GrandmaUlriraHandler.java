package linksawakening.world.entity.handler;

import java.util.ArrayList;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntityLinkCollisionRules;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.LinkMotionBlockRequest;

/** Bank 18's placed $75 in Mabe ($B1) and Animal Village ($CD). */
final class GrandmaUlriraHandler {
    private static final int TYPE = 0x75;
    private static final int BROOM = 0x0A;
    private static final int HOOK = 0x0B;

    private enum State {
        TALK,
        CHOICE,
        EXCHANGING,
        PRESENT_HOOK
    }

    private State state = State.TALK;
    private boolean checkedLocation;
    private int pose;
    private final EntitySpriteDefinition sweeping;
    private final EntitySpriteDefinition waiting;
    private final EntitySpriteDefinition holdingBroom;

    private GrandmaUlriraHandler(EntityFrameExecution f) {
        sweeping = decode(f, RomSymbols.GrandmaUlrira1SpriteVariants, 3);
        waiting = decode(f, RomSymbols.GrandmaUlrira2SpriteVariants, 3);
        var item = RomSymbols.GrandmaUlrira3SpriteVariants;
        var broom = decode(f, item, 1);
        var poses = new ArrayList<TradeNpcSprites>();
        for (int variant = 0; variant < 3; variant++) {
            poses.add(new TradeNpcSprites()
                    .pair(waiting, variant, 0, 0)
                    .pair(broom, 0, -14, -4, EntitySpriteDefinition.DynamicSprite.TileSource.GPU));
        }
        holdingBroom = TradeNpcSprites.definition(TYPE, item.bank(), item.address(), poses);
    }

    private static EntitySpriteDefinition decode(EntityFrameExecution f, RomAddress table, int count) {
        return f.sprites().decodePair(TYPE, table.bank(), table.address(), count);
    }

    static void install(EntityHandlerRegistry registry) {
        registry.registerTick(TYPE, EntityTickStage.PHASE_4_BEFORE_FOLLOWER, f -> f.motion(
                        GrandmaUlriraHandler.class, () -> new GrandmaUlriraHandler(f))
                .tick(f));
    }

    private boolean tick(EntityFrameExecution f) {
        var sf = f.slotFrame();
        if (sf.status() != EntityStatus.ACTIVE || sf.wasInitializing()) return true;
        var e = sf.updated();
        int slot = e.slot();
        var story = f.story();
        boolean animalVillage = story.hasInstrument5();
        if (!checkedLocation) {
            checkedLocation = true;
            if (f.roomInspection().entityRoomId() != (animalVillage ? 0xCD : 0xB1)) {
                f.lifecycle().disableEntityWithoutPersistence(slot);
                return false;
            }
        }

        int item = story.tradeSequenceItem();
        boolean missingBroom = item < HOOK && (animalVillage || item >= BROOM);
        int displayedPose = pose;
        sf.updated(f.sprites().present(e, missingBroom ? waiting : sweeping, displayedPose));
        if (!f.gates().handlerInteractive()) return true;
        pose = (f.inputs().frameCounter() >>> 4) & 1;
        TradeNpcSupport.pushLinkOut(f, e);
        switch (state) {
            case TALK -> talk(f, e, item, missingBroom);
            case CHOICE -> {
                if (f.dialogSelection() != 0) {
                    story.setScriptedInteractionLocked(false);
                    TradeNpcSupport.dialog(f, 0x159);
                    state = State.TALK;
                } else {
                    TradeNpcSupport.jingle(f, e, 1);
                    story.writeTradeSequenceExchanging(slot, 1);
                    f.slot().setTransitionCountdown(slot, 0x80);
                    state = State.EXCHANGING;
                }
            }
            case EXCHANGING -> {
                if (f.slot().transitionCountdown(slot) != 0) {
                    pose = 2;
                    sf.updated(f.sprites().present(e, holdingBroom, displayedPose));
                    f.emit(new LinkMotionBlockRequest(slot));
                } else {
                    story.writeTradeSequenceItem(slot, HOOK, true);
                    TradeNpcSupport.dialog(f, 0x15D);
                    state = State.PRESENT_HOOK;
                }
            }
            case PRESENT_HOOK -> {
                story.setScriptedInteractionLocked(false);
                story.writeTradeSequenceExchanging(slot, 0);
                f.enemySpawns()
                        .spawnTradingItem(
                                e, f.inputs().linkEntityX(), f.inputs().linkEntityY());
                state = State.TALK;
            }
        }
        return true;
    }

    private void talk(EntityFrameExecution f, RoomEntity e, int item, boolean missingBroom) {
        if (!f.roomInspection().gameplayWorld() || f.lifecycle().transitionSequenceCounter() != 4) return;
        int x = f.inputs().linkEntityX(), y = f.inputs().linkEntityY();
        if (!EntityLinkCollisionRules.withinNpcTalkRange(e, x, y, 0x14, 0x28)
                || TradeNpcSupport.directionToLink(e, x, y) != (f.inputs().romLinkDirection() ^ 1)) return;
        f.reserveAForNpcTalk();
        if (!TradeNpcSupport.talkButtonAvailable(f)) return;
        if (f.story().bowWowState() == 0x80) {
            TradeNpcSupport.dialog(f, 0x178);
        } else if (item == BROOM) {
            f.story().setScriptedInteractionLocked(true);
            TradeNpcSupport.dialog(f, 0x15C);
            state = State.CHOICE;
        } else {
            TradeNpcSupport.dialog(f, missingBroom ? 0x15B : item < HOOK ? 0x15A : 0x15F);
        }
    }
}
