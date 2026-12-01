package linksawakening.world.entity;

import linksawakening.audio.music.MusicTrackIds;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.rom.Rom;
import linksawakening.rom.RomBank;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.entity.event.LinkMotionBlockRequest;
import linksawakening.world.entity.event.ScreenShakeRequest;

/** The placed $DE conductor, its instrument sprites and the flying shell ($19:4ACB). */
public final class EggSongEvent {
    private static final int TYPE = 0xDE;

    private enum Phase {
        IDLE,
        INTRO,
        PLAYING,
        SHAKE,
        OPEN
    }

    private final Rom rom;
    private final byte[] instruments;
    private final Runnable openDoor;
    private final int[] variant = new int[RoomEntity.SLOT_COUNT];
    private final int[] fragmentAge = new int[RoomEntity.SLOT_COUNT];
    private final int[] fragmentLife = new int[RoomEntity.SLOT_COUNT];
    private Phase phase = Phase.IDLE;
    private int elapsed;
    private int track;
    private int previousButtons;
    private int remainingFragments;
    private int lastPaletteOffset = -1;
    private EntitySpriteDefinition pairs;
    private EntitySpriteDefinition chips;

    public EggSongEvent(Rom rom, byte[] instruments, Runnable openDoor) {
        this.rom = rom;
        this.instruments = instruments;
        this.openDoor = openDoor;
    }

    public boolean playingEnsemble() {
        return phase == Phase.PLAYING;
    }

    public void install(EntityHandlerRegistry registry) {
        registry.registerTick(TYPE, EntityTickStage.PHASE_2_AFTER_RECOIL_APPLICATION, 4, this::tick);
    }

    private boolean tick(EntityFrameExecution f) {
        var entity = f.slotFrame().entity();
        int slot = entity.slot();
        if (entity.sourceLoadOrder() < 0) {
            tickChild(f, entity);
            return false;
        }
        if ((f.roomInspection().entityRoomStatus() & 0x10) != 0) {
            f.lifecycle().disableEntityWithoutPersistence(slot);
            return false;
        }
        if (f.slotFrame().wasInitializing())
            f.replaceEntity(
                    EntitySnapshots.withStatus(entity, EntityStatus.ACTIVE).withSpriteVariant(-1));
        if (!f.gates().handlerInteractive()) return false;
        int buttons = (f.link().actionButtonAHeld() ? 1 : 0) | (f.link().actionButtonBHeld() ? 2 : 0);
        boolean pressed = (buttons & ~previousButtons) != 0;
        previousButtons = buttons;
        if (phase == Phase.IDLE) {
            if (f.link().balladSelectedAndLearned() && f.link().linkPlayingOcarinaCountdown() == 1) {
                f.requestMusic(MusicTrackIds.MUSIC_SILENCE);
                f.story().setScriptedInteractionLocked(true);
                phase = Phase.INTRO;
                elapsed = 0;
                f.emit(new LinkMotionBlockRequest(slot));
            }
            return false;
        }
        f.emit(new LinkMotionBlockRequest(slot));
        elapsed++;
        switch (phase) {
            case INTRO -> {
                // $30 initial wait, one dispatch frame, then eight $20-spaced opportunities.
                int offset = elapsed - 0x31;
                if (offset >= 0 && offset < 0x100 && (offset & 31) == 0) {
                    int index = offset >>> 5;
                    if (owned(index)) spawnInstrument(f, index);
                }
                if (offset == 0x140) {
                    track = 0x41;
                    for (int i = 2; i < 8 && owned(i); i++) track++;
                    f.requestMusic(track);
                    elapsed = 0;
                    phase = Phase.PLAYING;
                }
            }
            case PLAYING -> {
                if (elapsed == 0x8D0 || (pressed && track != 0x47)) {
                    boolean complete = true;
                    for (int i = 0; i < 8; i++) complete &= owned(i);
                    for (var child : f.entities()) {
                        if (child.type() == TYPE && child.sourceLoadOrder() < 0)
                            f.lifecycle().disableEntityWithoutPersistence(child.slot());
                    }
                    if (complete) {
                        phase = Phase.SHAKE;
                    } else {
                        f.story().setScriptedInteractionLocked(false);
                        phase = Phase.IDLE;
                        f.requestMusic(f.roomInspection().defaultMusicTrack());
                    }
                    elapsed = 0;
                }
            }
            case SHAKE -> {
                int remaining = 0xA0 - elapsed;
                if (remaining > 0) {
                    f.emit(ScreenShakeRequest.horizontalFrame(slot, (remaining & 4) == 0 ? 1 : -1));
                } else {
                    f.requestMusic(MusicTrackIds.MUSIC_SILENCE);
                    openDoor.run();
                    sound(f, EntityCombatEvent.SoundChannel.JINGLE, 0x23);
                    sound(f, EntityCombatEvent.SoundChannel.NOISE, 0x0C);
                    spawnFragments(f);
                    phase = Phase.OPEN;
                }
            }
            default -> {}
        }
        return false;
    }

    private boolean owned(int i) {
        return (instruments[i] & 2) != 0;
    }

    private void spawnInstrument(EntityFrameExecution f, int i) {
        int x = rom.u8(RomSymbols.Data_019_4ABB.plus(i)) + 8;
        int y = rom.u8(RomSymbols.Data_019_4AC3.plus(i));
        int child = f.enemySpawns().spawnPuzzleActor(TYPE, x, y, 0);
        if (child < 0) return;
        if (pairs == null) {
            var table = RomSymbols.Unknown063SpriteVariants;
            pairs = f.sprites().decodePair(TYPE, table.bank(), table.address(), 8);
        }
        variant[child] = i;
        f.replaceEntityInSlot(EntitySnapshots.withDefinition(f.entityAt(child), pairs, i));
        sound(f, EntityCombatEvent.SoundChannel.NOISE, 0x2B);
    }

    private void spawnFragments(EntityFrameExecution f) {
        var table = RomSymbols.Data_019_4CF7;
        chips = f.sprites().decodeSingle(TYPE, table.bank(), table.address(), 4, 0);
        for (int i = 0; i < 8; i++) {
            int x = 0x54 + rom.u8(RomSymbols.Data_019_4D25.plus(i));
            int y = 0x3C + rom.u8(RomSymbols.Data_019_4D2D.plus(i));
            int child = f.enemySpawns().spawnPuzzleActor(TYPE, x, y, 0);
            if (child < 0) break;
            variant[child] = i;
            remainingFragments++;
            fragmentLife[child] = 0x30 + (f.inputs().randomByteSupplier().getAsInt() & 31);
            f.replaceEntityInSlot(EntitySnapshots.withDefinition(f.entityAt(child), chips, 0));
        }
    }

    private void tickChild(EntityFrameExecution f, RoomEntity entity) {
        int slot = entity.slot();
        int i = variant[slot];
        if (phase != Phase.OPEN) {
            int offset = (f.inputs().frame() >>> 1) & 0x3C;
            if (offset != lastPaletteOffset) {
                var colors = RomSymbols.Data_019_4A50.plus(offset);
                f.setObjectPaletteColors(
                        6, 2, RomBank.decodeRgb555(rom.u16le(colors)), RomBank.decodeRgb555(rom.u16le(colors.plus(2))));
                lastPaletteOffset = offset;
            }
            boolean hidden = (((f.inputs().frame() >>> 3) ^ i) & 3) == 0;
            f.replaceEntity(entity.withSpriteVariant(hidden ? -1 : i));
        } else if (f.gates().handlerInteractive()) {
            int age = ++fragmentAge[slot];
            if (age >= fragmentLife[slot]) {
                if (--remainingFragments == 0) f.story().setScriptedInteractionLocked(false);
                f.lifecycle().requestRoomStatusMask(0x10);
                f.lifecycle().disableEntityWithoutPersistence(slot);
                return;
            }
            int vx = (byte) rom.u8(RomSymbols.Data_019_4D35.plus(i));
            int vy = (byte) rom.u8(RomSymbols.Data_019_4D3D.plus(i)) - 8;
            int x = 0x54 + rom.u8(RomSymbols.Data_019_4D25.plus(i)) + ((vx * age) >> 4);
            int y = 0x3C + rom.u8(RomSymbols.Data_019_4D2D.plus(i)) + ((vy * age + age * (age - 1) / 2) >> 4);
            f.replaceEntity(entity.withPosition(x & 255, y & 255));
            f.emit(new LinkMotionBlockRequest(slot));
        }
    }

    private static void sound(EntityFrameExecution f, EntityCombatEvent.SoundChannel channel, int sound) {
        f.emit(new EntityCombatEvent(f.slotFrame().index(), TYPE, 0, false, channel, sound));
    }
}
