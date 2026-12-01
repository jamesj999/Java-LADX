package linksawakening.world.entity.handler;

import java.util.ArrayList;
import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteDefinition.RectangleSprite;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;
import linksawakening.state.OcarinaLessons;
import linksawakening.state.OcarinaSong;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.LinkHeldItemPoseRequest;
import linksawakening.world.entity.event.LinkMotionBlockRequest;

/** Bank $18:4500. The lead fish owns the clock shared by all three performers. */
final class ManboHandler {
    private static final int TYPE = 0xC7;

    private enum Phase {
        INVITE,
        CHOICE,
        PRELUDE,
        SINGING,
        FINISH,
        AWARD
    }

    private Phase phase = Phase.INVITE;
    private int performanceFrame;
    private final Rom rom;
    private final OcarinaLessons lessons;
    private final EntitySpriteDefinition body, lips, fish, idleFish, notes;
    private final EntitySpriteDefinition.OamAttribute songIcon;

    private ManboHandler(Rom rom, OcarinaLessons lessons) {
        this.rom = rom;
        this.lessons = lessons;
        var catalog = new EntitySpriteHandlerCatalog(rom);
        var t = RomSymbols.Data_018_478F;
        body = catalog.decodeRectangle(TYPE, t.bank(), t.address(), 4, 9, 0);
        t = RomSymbols.ManboAndFishes1SpriteVariants;
        lips = catalog.decodePair(TYPE, t.bank(), t.address(), 5, 0);
        t = RomSymbols.ManboAndFishes2SpriteVariants;
        fish = catalog.decodePair(TYPE, t.bank(), t.address(), 9, 0);
        t = RomSymbols.Data_018_4894;
        idleFish = catalog.decodeRectangle(TYPE, t.bank(), t.address(), 2, 3, 0);
        t = RomSymbols.Data_018_4728;
        notes = catalog.decodeRectangle(TYPE, t.bank(), t.address(), 1, 3, 0);
        t = RomSymbols.Data_018_474D;
        songIcon = new EntitySpriteDefinition.OamAttribute(rom.u8(t), rom.u8(t.plus(1)));
    }

    static void install(EntityHandlerRegistry registry, Rom rom, OcarinaLessons lessons) {
        registry.registerTick(TYPE, EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES, f -> registry.motion(
                        ManboHandler.class, () -> new ManboHandler(rom, lessons))
                .tick(f));
    }

    private boolean tick(EntityFrameExecution f) {
        var e = f.slotFrame().entity();
        if (e.status() == EntityStatus.INIT) e = EntitySnapshots.withStatus(e, EntityStatus.ACTIVE);
        boolean lead = e.y() < 0x50;
        if (lead) e = e.withPosition(e.x(), 0x3E);
        draw(f, e, lead);
        if (!lead) return false;
        TradeNpcSupport.pushLinkOut(f, e);
        if (f.link().dialogActive() || f.link().inventoryAppearing()) return false;
        int slot = e.slot();
        int timer = f.slot().transitionCountdown(slot);
        switch (phase) {
            case INVITE -> {
                if (lessons.learned(OcarinaSong.MANBO_MAMBO)) {
                    if (TradeNpcSupport.talkRequested(f, e, 0x18, 0x38, true)) TradeNpcSupport.dialog(f, 0x189);
                } else if (f.inputs().linkEntityX() >= 0x30) {
                    f.emit(new LinkMotionBlockRequest(slot, 0x2F - f.inputs().linkEntityX(), 0, 0));
                    TradeNpcSupport.dialog(f, 0x185);
                    phase = Phase.CHOICE;
                }
            }
            case CHOICE -> {
                boolean accepted = f.link().dialogAskSelectionIndex() == 0 && lessons.hasOcarina();
                TradeNpcSupport.dialog(f, accepted ? 0x187 : 0x18A);
                phase = accepted ? Phase.PRELUDE : Phase.INVITE;
            }
            case PRELUDE -> {
                f.requestMusic(0x30);
                performanceFrame = 0;
                phase = Phase.SINGING;
            }
            case SINGING -> {
                f.emit(new LinkMotionBlockRequest(slot));
                if (++performanceFrame == 0x5F0) {
                    f.slot().setTransitionCountdown(slot, 0x20);
                    phase = Phase.FINISH;
                }
            }
            case FINISH -> {
                f.emit(new LinkMotionBlockRequest(slot));
                if (timer == 0) {
                    f.requestMusic(0x10);
                    f.slot().setTransitionCountdown(slot, 0x70);
                    phase = Phase.AWARD;
                }
            }
            case AWARD -> {
                if (timer == 0) {
                    lessons.learn(OcarinaSong.MANBO_MAMBO);
                    phase = Phase.INVITE;
                } else {
                    f.emit(new LinkMotionBlockRequest(slot));
                    f.emit(new LinkHeldItemPoseRequest(slot));
                    if (timer == 8) {
                        f.slot().setTransitionCountdown(slot, 7);
                        TradeNpcSupport.dialog(f, 0x188);
                    }
                }
            }
        }
        return false;
    }

    private int beat(RomAddress table) {
        return rom.u8(table.plus(performanceFrame / 20));
    }

    private void draw(EntityFrameExecution f, RoomEntity e, boolean lead) {
        boolean singing = phase == Phase.SINGING;
        boolean finalNotes = singing && performanceFrame >= 0x5BE && performanceFrame < 0x5BE + 40;
        var pieces = new ArrayList<RectangleSprite>();
        if (lead) {
            int variant = singing ? beat(RomSymbols.Data_018_4605) : (f.inputs().frame() >>> 3) & 1;
            int lip = singing ? beat(RomSymbols.Data_018_45B7) : 0;
            if (lip != 0) addPair(pieces, lips.variant(lip), 3);
            boolean withNotes = finalNotes || (singing && performanceFrame >= 0xCC && performanceFrame < 0xCC + 40);
            pieces.addAll(body.rectangleVariant(withNotes ? 3 : variant));
            if (withNotes) addNotes(pieces);
            if (phase == Phase.AWARD)
                pieces.add(new RectangleSprite(
                        (byte) (f.inputs().linkEntityY() - 12 - e.y()),
                        (byte) (f.inputs().linkEntityX() + 4 - e.x()),
                        songIcon));
        } else {
            int variant = singing ? beat(RomSymbols.Data_018_4653) : 0;
            if (variant == 0) variant = (f.inputs().frame() >>> 4) & 1;
            if (finalNotes) {
                addNotes(pieces);
                variant = 7;
            }
            if (variant < 2) pieces.addAll(idleFish.rectangleVariant(variant));
            else addPair(pieces, fish.variant(variant), 0);
        }
        var display = new EntitySpriteDefinition(
                TYPE,
                body.bank(),
                body.address(),
                EntitySpriteDefinition.Shape.RECTANGLE,
                0,
                List.of(),
                List.of(pieces));
        f.replaceEntity(EntitySnapshots.withDefinition(e, display, 0));
    }

    private static void addPair(List<RectangleSprite> pieces, EntitySpriteDefinition.Variant pair, int y) {
        pieces.add(new RectangleSprite(y, 0, pair.first()));
        pieces.add(new RectangleSprite(y, 8, pair.second()));
    }

    private void addNotes(List<RectangleSprite> pieces) {
        for (var sprite : notes.rectangleVariant(0))
            pieces.add(new RectangleSprite(sprite.yOffset() - 0x10, sprite.xOffset() - 0x18, sprite.oam()));
    }
}
