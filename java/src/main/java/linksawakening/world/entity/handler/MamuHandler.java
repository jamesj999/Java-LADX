package linksawakening.world.entity.handler;

import java.util.ArrayList;
import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteDefinition.RectangleSprite;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.state.OcarinaLessons;
import linksawakening.state.OcarinaSong;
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
import linksawakening.world.entity.event.MamuStageCue;

/** Bank $18:4000. Mamu and both backing singers share one performance counter. */
final class MamuHandler {
    private static final int TYPE = 0xC3;
    private final Rom rom;
    private final OcarinaLessons lesson;
    private final EntitySpriteDefinition mamu, frogs, singingFrogs;
    private final EntitySpriteDefinition.OamAttribute songIcon;
    private final int[] idle = new int[RoomEntity.SLOT_COUNT];

    private enum Phase {
        INVITE,
        CHOICE,
        PRELUDE,
        SINGING,
        THANKS,
        AWARD,
        FAREWELL
    }

    private Phase phase = Phase.INVITE;
    private int performanceFrame;

    private MamuHandler(Rom rom, OcarinaLessons lesson) {
        this.rom = rom;
        this.lesson = lesson;
        var icon = RomSymbols.Data_018_474D;
        songIcon = new EntitySpriteDefinition.OamAttribute(rom.u8(icon), rom.u8(icon.plus(1)));
        var catalog = new EntitySpriteHandlerCatalog(rom);
        var t = RomSymbols.Data_018_42BA;
        mamu = catalog.decodeRectangle(TYPE, t.bank(), t.address(), 5, 8, 0);
        t = RomSymbols.MamuAndFrogsSpriteVariants;
        frogs = catalog.decodePair(TYPE, t.bank(), t.address(), 4, 0);
        t = RomSymbols.MamuAndFrogsSpriteList;
        singingFrogs = catalog.decodeRectangle(TYPE, t.bank(), t.address(), 2, 4, 0);
    }

    static void install(EntityHandlerRegistry registry, Rom rom, OcarinaLessons lesson) {
        registry.registerTick(TYPE, EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES, f -> registry.motion(
                        MamuHandler.class, () -> new MamuHandler(rom, lesson))
                .tick(f));
    }

    private boolean tick(EntityFrameExecution f) {
        var e = f.slotFrame().entity();
        int slot = e.slot();
        boolean initializing = e.status() == EntityStatus.INIT;
        if (initializing) e = EntitySnapshots.withStatus(e, EntityStatus.ACTIVE);
        if (e.x() != 0x48) {
            e = e.withPosition(e.x(), 0x4A);
            f.slot().setHitboxFlags(slot, 0x98);
            if (initializing) idle[slot] = f.inputs().randomByteSupplier().getAsInt();
            int variant = (++idle[slot] & 0x30) == 0 ? 0 : 1;
            if (phase == Phase.SINGING || phase == Phase.THANKS) {
                var table = e.x() < 0x48 ? RomSymbols.Data_018_4158 : RomSymbols.Data_018_4192;
                variant = rom.u8(table.plus(performanceFrame / 28));
            }
            f.replaceEntity(EntitySnapshots.withDefinition(
                    e, variant < 4 ? frogs : singingFrogs, variant < 4 ? variant : variant - 4));
            TradeNpcSupport.pushLinkOut(f, e);
            return false;
        }
        int variant = phase == Phase.SINGING
                ? rom.u8(RomSymbols.Data_018_411E.plus(performanceFrame / 28))
                : (f.inputs().frame() >>> 4) & 1;
        if (phase == Phase.AWARD) {
            var pieces = new ArrayList<>(mamu.rectangleVariant(variant));
            pieces.add(new RectangleSprite(
                    (byte) (f.inputs().linkEntityY() - 12 - e.y()),
                    (byte) (f.inputs().linkEntityX() - e.x()),
                    songIcon));
            var display = new EntitySpriteDefinition(
                    TYPE,
                    RomSymbols.Data_018_42BA.bank(),
                    RomSymbols.Data_018_42BA.address(),
                    EntitySpriteDefinition.Shape.RECTANGLE,
                    0,
                    List.of(),
                    List.of(pieces));
            f.replaceEntity(EntitySnapshots.withDefinition(e, display, 0));
        } else f.replaceEntity(EntitySnapshots.withDefinition(e, mamu, variant));
        TradeNpcSupport.pushLinkOut(f, e);
        if (f.link().dialogActive() || f.link().inventoryAppearing()) return false;
        int timer = f.slot().transitionCountdown(slot);
        switch (phase) {
            case INVITE -> {
                if (lesson.learned(OcarinaSong.FROGS_SONG_OF_THE_SOUL)) {
                    if (TradeNpcSupport.talkRequested(f, e, 0x28, 0x50, true)) dialog(f, 0xE0);
                } else if (f.inputs().linkEntityY() < 0x4C) {
                    f.emit(new LinkMotionBlockRequest(slot, 0, 0x4C - f.inputs().linkEntityY(), 0));
                    f.emit(new LinkAttackClearRequest(slot));
                    if (lesson.hasOcarina()) {
                        dialog(f, 0xDC);
                        phase = Phase.CHOICE;
                    } else dialog(f, 0xDB);
                }
            }
            case CHOICE -> {
                if (f.link().dialogAskSelectionIndex() != 0 || !lesson.payMamu()) {
                    dialog(f, 0xDE);
                    phase = Phase.INVITE;
                } else {
                    f.slot().setTransitionCountdown(slot, 0xFF);
                    f.requestMusic(0xFF);
                    f.emit(MamuStageCue.BEGIN);
                    phase = Phase.PRELUDE;
                }
            }
            case PRELUDE -> {
                f.emit(new LinkMotionBlockRequest(slot));
                if (timer == 0) {
                    f.requestMusic(0x35);
                    performanceFrame = 0;
                    phase = Phase.SINGING;
                }
            }
            case SINGING -> {
                f.emit(new LinkMotionBlockRequest(slot));
                switch (performanceFrame) {
                    case 0 -> f.emit(MamuStageCue.CENTER_LEFT);
                    case 1 -> f.emit(MamuStageCue.CENTER_RIGHT);
                    case 0x38 -> f.emit(MamuStageCue.LEFT);
                    case 0x70 -> f.emit(MamuStageCue.RIGHT);
                }
                if (++performanceFrame == 0x620) {
                    f.emit(MamuStageCue.END);
                    dialog(f, 0xDD);
                    phase = Phase.THANKS;
                }
            }
            case THANKS -> {
                f.requestMusic(0x10);
                f.slot().setTransitionCountdown(slot, 0x70);
                phase = Phase.AWARD;
            }
            case AWARD -> {
                if (timer == 0) {
                    lesson.learn(OcarinaSong.FROGS_SONG_OF_THE_SOUL);
                    phase = Phase.FAREWELL;
                } else {
                    f.emit(new LinkMotionBlockRequest(slot));
                    f.emit(new LinkHeldItemPoseRequest(slot));
                    if (timer == 8) {
                        f.slot().setTransitionCountdown(slot, 7);
                        dialog(f, 0xDF);
                    }
                }
            }
            case FAREWELL -> {
                dialog(f, 0xE0);
                phase = Phase.INVITE;
            }
        }
        return false;
    }

    private static void dialog(EntityFrameExecution f, int low) {
        f.emit(DialogRequest.atLinkY(0, low, 0x10));
    }
}
