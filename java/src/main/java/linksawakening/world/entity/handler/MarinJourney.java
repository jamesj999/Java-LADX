package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_BUNNY_CALLING_MARIN;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_MARIN_AT_THE_SHORE;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_WALRUS;

import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.MarinJourneyProgress;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.LinkFacingRequest;
import linksawakening.world.entity.event.LinkHeldItemPoseRequest;
import linksawakening.world.entity.event.LinkMotionBlockRequest;
import linksawakening.world.entity.event.TransientVfxRequest;

/** Room-local interaction state for the shore ($18:618A), walrus ($18:5501), and village bunny ($18:52A6). */
public final class MarinJourney implements MarinJourneyProgress {
    private enum Shore {
        START,
        WAIT,
        ASK,
        ANSWER,
        WAVES,
        STORY,
        ISLAND,
        LISTEN,
        ANSWER_LISTEN,
        REQUEST,
        JOIN,
        DONE
    }

    private enum Walrus {
        SLEEP,
        OFFER,
        REFUSED,
        WAKE,
        DANCE,
        ROLL,
        FALL,
        SPLASH,
        CALL_BUNNY,
        BUNNY_ENTER,
        INVITE,
        REPLY,
        EXIT,
        DEPART
    }

    private Shore shore = Shore.START;
    private Walrus walrus = Walrus.SLEEP;
    // The world reload after $01:64FC took 48 frames in the staged original-game capture.
    private static final int BEACH_RETURN_FRAMES = 48;
    private static final int OBTAIN_MARIN_COUNTDOWN = 0x70; // $18:5A52
    private int joiningCountdown;

    @Override
    public void startJoining() {
        joiningCountdown = BEACH_RETURN_FRAMES + OBTAIN_MARIN_COUNTDOWN;
    }

    private Handoff handoff = Handoff.NONE;
    private boolean inVillage;
    private int delay, variant, danceIndex, height, speedZ, bunnyX, marinX;

    @Override
    public void setInVillage(boolean present) {
        inVillage = present;
    }

    @Override
    public Handoff consumeHandoff() {
        var result = handoff;
        handoff = Handoff.NONE;
        return result;
    }

    static void install(EntityHandlerRegistry registry, Rom rom) {
        var stage = EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES;
        registry.registerTick(ENTITY_MARIN_AT_THE_SHORE, stage, f -> {
            var e = f.slotFrame().entity();
            if (e.sourceLoadOrder() < 0
                    && (f.roomInspection().indoorRoom()
                            || (f.roomInspection().entityRoomId() != 0xFD
                                    && f.roomInspection().entityRoomId() != 0xF5))) return true;
            var scene = registry.motion(MarinJourney.class, MarinJourney::new);
            return e.sourceLoadOrder() < 0 ? scene.follower(f, e, rom) : scene.shore(f, active(e));
        });
        registry.registerTick(ENTITY_WALRUS, stage, f -> registry.motion(MarinJourney.class, MarinJourney::new)
                .walrus(f, active(f.slotFrame().entity()), rom));
        registry.registerTick(
                ENTITY_BUNNY_CALLING_MARIN, stage, f -> registry.motion(MarinJourney.class, MarinJourney::new)
                        .bunny(f, active(f.slotFrame().entity())));
    }

    private static RoomEntity active(RoomEntity e) {
        return e.status() == EntityStatus.INIT ? EntitySnapshots.withStatus(e, EntityStatus.ACTIVE) : e;
    }

    private static boolean ready(EntityFrameExecution f) {
        return f.roomInspection().gameplayWorld()
                && !f.roomInspection().roomTransitionActive()
                && f.lifecycle().transitionSequenceCounter() == 4
                && !f.link().inventoryAppearing()
                && !f.link().dialogActive();
    }

    private static boolean remove(EntityFrameExecution f, RoomEntity e) {
        f.lifecycle().disableEntityWithoutPersistence(e.slot());
        return false;
    }

    private static void lock(EntityFrameExecution f, RoomEntity e) {
        f.story().setScriptedInteractionLocked(true);
        f.emit(new LinkMotionBlockRequest(e.slot()));
    }

    private boolean shore(EntityFrameExecution f, RoomEntity e) {
        if (inVillage
                || (f.story().savedRoomStatus().overworld(0xFD) & 0x20) != 0
                || f.story().tradeSequenceItem() < 7) return remove(f, e);
        f.replaceEntity(e.withSpriteVariant(variant));
        TradeNpcSupport.pushLinkOut(f, e);
        if (!ready(f)) return false;
        if (shore != Shore.START && shore != Shore.WAIT && shore != Shore.WAVES && shore != Shore.DONE) lock(f, e);
        if (shore == Shore.ASK && delay <= 0x0C) variant = 2;
        if (delay > 0 && --delay > 0) return false;
        switch (shore) {
            case START -> {
                f.requestMusic(0x4D);
                shore = Shore.WAIT;
            }
            case WAIT -> {
                if (((f.inputs().linkEntityY() - e.y() + 0x14) & 255) < 0x28) {
                    lock(f, e);
                    variant = 4;
                    delay = 0x18;
                    shore = Shore.ASK;
                }
            }
            case ASK -> {
                variant = 2;
                TradeNpcSupport.dialog(f, 0x1D5);
                shore = Shore.ANSWER;
            }
            case ANSWER -> {
                if (f.dialogSelection() != 0) {
                    TradeNpcSupport.dialog(f, 0x1D6);
                    f.story().setScriptedInteractionLocked(false);
                    shore = Shore.WAVES;
                } else {
                    f.requestMusic(0x4E);
                    delay = 0x80;
                    shore = Shore.STORY;
                }
            }
            case WAVES -> {
                variant = 0;
                shore = Shore.DONE;
            }
            case STORY -> {
                TradeNpcSupport.dialog(f, 0x1D8);
                delay = 0xC0;
                shore = Shore.ISLAND;
            }
            case ISLAND -> {
                TradeNpcSupport.dialog(f, 0x1D9);
                delay = 0xC0;
                shore = Shore.LISTEN;
            }
            case LISTEN -> {
                TradeNpcSupport.dialog(f, 0x1DA);
                shore = Shore.ANSWER_LISTEN;
            }
            case ANSWER_LISTEN -> {
                if (f.dialogSelection() != 0) {
                    TradeNpcSupport.dialog(f, 0x1DE);
                    delay = 5;
                    shore = Shore.STORY;
                } else {
                    TradeNpcSupport.dialog(f, 0x1DB);
                    shore = Shore.REQUEST;
                }
            }
            case REQUEST -> {
                TradeNpcSupport.dialog(f, 0x1DC);
                delay = 0x30;
                shore = Shore.JOIN;
            }
            case JOIN -> {
                handoff = Handoff.JOIN;
                shore = Shore.DONE;
            }
            case DONE -> {}
        }
        return false;
    }

    private boolean follower(EntityFrameExecution f, RoomEntity e, Rom rom) {
        if (joiningCountdown > 0) {
            lock(f, e);
            if (ready(f)) {
                joiningCountdown--;
                if (joiningCountdown == OBTAIN_MARIN_COUNTDOWN) f.requestMusic(0x10);
                if (joiningCountdown <= OBTAIN_MARIN_COUNTDOWN) {
                    f.replaceEntity(EntitySnapshots.withPositionAndVariant(
                            e, f.inputs().linkEntityX(), (f.inputs().linkEntityY() - 16) & 255, 0));
                    f.emit(new LinkFacingRequest(e.slot(), 3));
                    f.emit(new LinkHeldItemPoseRequest(e.slot()));
                }
                if (joiningCountdown == 0x10) f.emit(DialogRequest.atLinkY(0, 0x1F, 0x28));
                if (joiningCountdown == 0) {
                    f.requestMusic(0x31);
                    f.story().setScriptedInteractionLocked(false);
                }
            }
            return false;
        }
        if (walrus == Walrus.SLEEP || walrus == Walrus.REFUSED) return true;
        int frame = f.inputs().frameCounter();
        int pose = e.spriteVariant();
        if (walrus == Walrus.WAKE || walrus == Walrus.DANCE) {
            pose = rom.u8(new RomAddress(0x18, 0x5A80 + ((frame >>> 4) & 7)));
            if (ready(f) && (frame & 31) == 0) f.playerSpawns().spawnMusicalNote(e.x(), e.y(), frame >>> 5);
        } else if (walrus == Walrus.DEPART) {
            if (ready(f)) marinX -= 12;
            e = e.withPosition((marinX >> 4) & 255, e.y());
            pose = 4 + ((frame >>> 3) & 1);
            if (e.x() == 0xF0) {
                handoff = Handoff.LEAVE;
                f.story().setScriptedInteractionLocked(false);
                return remove(f, e);
            }
        }
        f.replaceEntity(e.withSpriteVariant(pose));
        return false;
    }

    private boolean walrus(EntityFrameExecution f, RoomEntity e, Rom rom) {
        if ((f.story().savedRoomStatus().overworld(0xFD) & 0x20) != 0) return remove(f, e);
        var body = e.spriteDefinition().supported()
                ? e.spriteDefinition()
                : f.sprites().decodeRectangle(ENTITY_WALRUS, 0x18, 0x579B, 6, 8);
        f.replaceEntity(EntitySnapshots.withZ(EntitySnapshots.withDefinition(e, body, variant), height >> 4));
        if (variant < 0) f.replaceEntity(e.withSpriteVariant(-1));
        if (variant >= 0) TradeNpcSupport.pushLinkOut(f, e);
        if (!ready(f)) return false;
        if (walrus != Walrus.SLEEP && walrus != Walrus.REFUSED) lock(f, e);
        switch (walrus) {
            case SLEEP -> {
                if (!f.story().followingNpcState().marinFollowing()) {
                    if (TradeNpcSupport.talkRequested(f, e, 0x18, 0x38, false)) TradeNpcSupport.dialog(f, 0x1E0);
                } else if (((f.inputs().linkEntityX() - e.x() + 19) & 255) < 38
                        && ((f.inputs().linkEntityY() - e.y() + 32) & 255) < 64
                        && !f.inputs().linkAirborne()) {
                    RoomEntity marin = findFollower(f);
                    if (marin != null && marin.z() == 0) {
                        lock(f, e);
                        TradeNpcSupport.dialog(f, 0x1E1);
                        walrus = Walrus.OFFER;
                    }
                }
            }
            case OFFER -> {
                if (f.dialogSelection() != 0) {
                    TradeNpcSupport.dialog(f, 0x1E4);
                    walrus = Walrus.REFUSED;
                    f.story().setScriptedInteractionLocked(false);
                } else {
                    f.requestMusic(0x2F);
                    delay = 0x50;
                    walrus = Walrus.WAKE;
                }
            }
            case REFUSED -> {}
            case WAKE -> {
                if (delay < 0x10) variant = 2;
                else if (delay >= 0x40 || (delay >= 0x20 && delay <= 0x22)) variant = 0;
                else variant = 1;
                if ((f.inputs().frameCounter() & 3) == 0 && --delay == 0) {
                    delay = 0xC0;
                    walrus = Walrus.DANCE;
                }
            }
            case DANCE -> {
                int frame = f.inputs().frameCounter();
                variant = rom.u8(new RomAddress(0x18, 0x5616 + danceIndex));
                if ((frame & 7) == 0 && ++danceIndex < 0x60 && (danceIndex & 15) == 0) {
                    speedZ = 0x10;
                    TradeNpcSupport.jingle(f, e, 0x24);
                }
                if (variant == 2 && (frame & 63) == 0) TradeNpcSupport.jingle(f, e, 0x27);
                fall();
                if ((frame & 3) == 0 && --delay == 0) {
                    variant = 2;
                    delay = 8;
                    walrus = Walrus.ROLL;
                    TradeNpcSupport.noiseSfx(f, e, 0x11);
                }
            }
            case ROLL -> {
                if (--delay == 0) {
                    variant++;
                    delay = 0x10;
                    int dy = 4;
                    if (variant == 4) {
                        height = 0x18 << 4;
                        speedZ = 0;
                        dy += 0x18;
                        walrus = Walrus.FALL;
                        TradeNpcSupport.jingle(f, e, 8);
                    }
                    f.replaceEntity(EntitySnapshots.withDefinition(e.withPosition(e.x(), e.y() + dy), body, variant));
                }
            }
            case FALL -> {
                fall();
                if (height == 0) {
                    TradeNpcSupport.noiseSfx(f, e, 0x24);
                    for (int dx = 0; dx <= 16; dx += 16)
                        f.emit(new TransientVfxRequest(
                                linksawakening.vfx.TransientVfxType.WATER_SPLASH, e.x() + dx, e.y() + 16));
                    variant = 5;
                    delay = 8;
                    walrus = Walrus.SPLASH;
                }
            }
            case SPLASH -> {
                if (--delay == 0) {
                    variant = -1;
                    f.requestMusic(f.roomInspection().defaultMusicTrack());
                    f.emit(new LinkFacingRequest(e.slot(), 3));
                    TradeNpcSupport.dialog(f, 0x1E2);
                    walrus = Walrus.CALL_BUNNY;
                }
            }
            case CALL_BUNNY -> {
                if (f.enemySpawns().spawnPuzzleActor(ENTITY_BUNNY_CALLING_MARIN, 0xF8, 0x48, 0) < 0) return false;
                f.story().orCurrentRoomStatus(e.slot(), 0x20);
                bunnyX = -8 << 4;
                delay = 0x20;
                walrus = Walrus.BUNNY_ENTER;
                return remove(f, e);
            }
            default -> {}
        }
        return false;
    }

    private void fall() {
        height = Math.max(0, height + speedZ--);
        if (height == 0 && speedZ < 0) speedZ = 0;
    }

    private static RoomEntity findFollower(EntityFrameExecution f) {
        for (int i = 0; i < RoomEntity.SLOT_COUNT; i++) {
            var e = f.entityAt(i);
            if (e.type() == ENTITY_MARIN_AT_THE_SHORE && e.sourceLoadOrder() < 0 && e.loaded()) return e;
        }
        return null;
    }

    private boolean bunny(EntityFrameExecution f, RoomEntity e) {
        var body = e.spriteDefinition().supported()
                ? e.spriteDefinition()
                : f.sprites().decodePair(e.type(), 0x18, 0x5296, 4);
        int pose = (f.inputs().frameCounter() >>> 3) & 1;
        if (walrus == Walrus.DEPART) pose += 2;
        f.replaceEntity(EntitySnapshots.withDefinition(e.withPosition((bunnyX >> 4) & 255, e.y()), body, pose));
        if (handoff == Handoff.LEAVE || !f.story().followingNpcState().marinFollowing()) return remove(f, e);
        if (!ready(f)) return false;
        lock(f, e);
        if (delay > 0 && --delay > 0) return false;
        switch (walrus) {
            case BUNNY_ENTER -> {
                bunnyX += 12;
                if ((bunnyX >> 4) == 0x20) f.emit(new LinkFacingRequest(e.slot(), 1));
                if ((bunnyX >> 4) == 0x48) {
                    delay = 0x40;
                    walrus = Walrus.INVITE;
                }
            }
            case INVITE -> {
                TradeNpcSupport.dialog(f, 0x1E3);
                delay = 16;
                walrus = Walrus.REPLY;
            }
            case REPLY -> {
                TradeNpcSupport.dialog(f, 0x1E5);
                delay = 16;
                walrus = Walrus.EXIT;
            }
            case EXIT -> {
                var marin = findFollower(f);
                if (marin != null) marinX = marin.x() << 4;
                handoff = Handoff.ARRIVE;
                walrus = Walrus.DEPART;
            }
            case DEPART -> {
                if (bunnyX > (-32 << 4)) bunnyX -= 20;
            }
            default -> {}
        }
        return false;
    }
}
