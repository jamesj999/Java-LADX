package linksawakening.world.entity.handler;

import static linksawakening.state.OcarinaSong.BALLAD_OF_THE_WIND_FISH;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_MARIN_INDOOR;

import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.state.OcarinaLessons;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.LinkFacingRequest;
import linksawakening.world.entity.event.LinkHeldItemPoseRequest;
import linksawakening.world.entity.event.LinkMotionBlockRequest;

/** Outdoor branch of MarinEntityHandler in bank 05. */
final class MarinBalladHandler {
    private enum Phase {
        TALK,
        START_SONG,
        PERFORM,
        CHOICE,
        AWARD,
        AFTER_LESSON
    }

    private final Rom rom;
    private final OcarinaLessons lessons;
    private final EntitySpriteDefinition body, songIcon;
    private Phase phase = Phase.TALK;
    private int tick, direction = 3, inertia, track;
    private boolean singing;

    private MarinBalladHandler(Rom rom, OcarinaLessons lessons) {
        this.rom = rom;
        this.lessons = lessons;
        var catalog = new EntitySpriteHandlerCatalog(rom);
        var table = RomSymbols.MarinCreditsSpriteVariants;
        body = catalog.decodePair(ENTITY_MARIN_INDOOR, table.bank(), table.address(), 11, 0);
        table = RomSymbols.Data_005_515F;
        songIcon = catalog.decodeSingle(ENTITY_MARIN_INDOOR, table.bank(), table.address(), 1, 0);
    }

    static void install(EntityHandlerRegistry registry, Rom rom, OcarinaLessons lessons) {
        registry.registerTick(ENTITY_MARIN_INDOOR, EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES, f -> {
            if (f.roomInspection().indoorRoom()) return true;
            return registry.motion(MarinBalladHandler.class, () -> new MarinBalladHandler(rom, lessons))
                    .advance(f);
        });
    }

    private boolean advance(EntityFrameExecution f) {
        var e = f.slotFrame().entity();
        boolean village = f.roomInspection().entityRoomId() >= 0xC0;
        boolean rescued = (f.story().savedRoomStatus().overworld(8) & 0x10) != 0;
        if (f.roomInspection().chestSwordLevel() == 0
                || f.story().followingNpcState().marinFollowing()
                || (village
                        ? !lessons.marinInAnimalVillage()
                        : !rescued && f.story().tradeSequenceItem() >= 7)) {
            f.lifecycle().disableEntityWithoutPersistence(e.slot());
            return false;
        }
        if (e.status() == EntityStatus.INIT) {
            e = EntitySnapshots.withStatus(e, EntityStatus.ACTIVE);
            singing = village;
            if (village) f.requestMusic(0x2F);
        }
        int x = f.inputs().linkEntityX(), y = f.inputs().linkEntityY();
        int facing = TradeNpcSupport.directionToLink(e, x, y);
        if ((f.inputs().frameCounter() & 31) == 0) {
            direction = Math.abs(e.x() - x) < 20 && Math.abs(e.y() - y) < 20 ? facing : 3;
        }
        int frame = f.inputs().frameCounter();
        if (singing && ((frame + 16) & 31) == 0) {
            f.playerSpawns().spawnMusicalNote(e.x(), e.y(), (frame + 16) >>> 5);
        }
        draw(f, e);
        TradeNpcSupport.pushLinkOut(f, e);
        if (!f.roomInspection().gameplayWorld()
                || f.lifecycle().transitionSequenceCounter() != 4
                || f.link().dialogActive()
                || f.link().inventoryAppearing()) return false;
        int slot = e.slot();
        switch (phase) {
            case TALK -> {
                if ((!singing || village) && TradeNpcSupport.talkRequested(f, e)) greet(f, slot, village, rescued);
            }
            case START_SONG -> {
                f.requestMusic(track);
                singing = true;
                tick = 0;
                phase = track == 0x4A ? Phase.PERFORM : Phase.TALK;
                if (phase == Phase.PERFORM) f.story().setScriptedInteractionLocked(true);
            }
            case PERFORM -> {
                f.emit(new LinkMotionBlockRequest(slot));
                if (tick == 0x7E8) {
                    TradeNpcSupport.dialog(f, 0x016);
                    phase = Phase.CHOICE;
                } else {
                    tick++;
                    boolean playing = tick >= 0x1D0 && tick < 0x7E0;
                    int pose = playing ? 0x75 + ((frame >>> 6) & 1) : -1;
                    f.emit(new LinkFacingRequest(slot, facing ^ 1, false, pose));
                    if (playing && (frame & 31) == 0) {
                        f.playerSpawns().spawnMusicalNote(x, y, frame >>> 5);
                    }
                    singing = tick < 0x1D0 || (tick >= 0x3B0 && tick < 0x7E0);
                }
            }
            case CHOICE -> {
                if (f.dialogSelection() == 0) {
                    f.requestMusic(0x10);
                    f.slot().setTransitionCountdown(slot, 0x80);
                    phase = Phase.AWARD;
                } else {
                    TradeNpcSupport.dialog(f, 0x015);
                    phase = Phase.START_SONG;
                }
            }
            case AWARD -> {
                int timer = f.slot().transitionCountdown(slot);
                if (timer == 0) {
                    lessons.learn(BALLAD_OF_THE_WIND_FISH);
                    f.story().setScriptedInteractionLocked(false);
                    TradeNpcSupport.dialog(f, village ? 0x193 : 0x014);
                    phase = village ? Phase.TALK : Phase.AFTER_LESSON;
                } else {
                    f.emit(new LinkMotionBlockRequest(slot));
                    f.emit(new LinkHeldItemPoseRequest(slot));
                    if (timer == 8) {
                        f.slot().setTransitionCountdown(slot, 7);
                        TradeNpcSupport.dialog(f, 0x013);
                    }
                }
            }
            case AFTER_LESSON -> {
                if (TradeNpcSupport.talkRequested(f, e)) TradeNpcSupport.dialog(f, 0x197);
            }
        }
        return false;
    }

    private void greet(EntityFrameExecution f, int slot, boolean village, boolean rescued) {
        boolean knows = lessons.learned(BALLAD_OF_THE_WIND_FISH);
        if (rescued) {
            if ((f.story().savedRoomStatus().overworld(0x92) & 0x40) == 0) {
                f.story().orOverworldRoomStatus(slot, 0x92, 0x40);
                TradeNpcSupport.dialog(f, 0x194);
                return;
            }
            if (knows || !lessons.hasOcarina()) {
                TradeNpcSupport.dialog(f, 0x195);
                return;
            }
        }
        int tarin = f.story().tarinFlag();
        int dialog = tarin == 0 ? 3 : tarin == 2 ? (village ? 0x192 : 5) : 6;
        track = 0x2F;
        if (tarin != 0 && lessons.hasOcarina()) {
            dialog = knows ? (village ? 0x192 : 5) : 4;
            if (!knows) track = 0x4A;
        }
        TradeNpcSupport.dialog(f, dialog);
        phase = Phase.START_SONG;
    }

    private void draw(EntityFrameExecution f, RoomEntity e) {
        int variant = singing
                ? rom.u8(RomSymbols.Data_005_4E56.plus((f.inputs().frameCounter() >>> 4) & 7))
                : rom.u8(RomSymbols.EntityVariantForDirection_05.plus(direction)) + ((++inertia >>> 4) & 1);
        if (phase != Phase.AWARD) {
            f.replaceEntity(EntitySnapshots.withDefinition(e, body, variant));
            return;
        }
        var pieces = new TradeNpcSprites()
                .pair(body, variant, 0, 0)
                .single(
                        songIcon,
                        0,
                        f.inputs().linkEntityY() - 12 - e.y(),
                        f.inputs().linkEntityX() - e.x());
        f.replaceEntity(EntitySnapshots.withDefinition(
                e, TradeNpcSprites.definition(e.type(), body.bank(), body.address(), List.of(pieces)), 0));
    }
}
