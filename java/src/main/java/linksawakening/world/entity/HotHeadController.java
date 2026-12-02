package linksawakening.world.entity;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_HOT_HEAD;

import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.vfx.TransientVfxType;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.EntityCombatEvent.SoundChannel;
import linksawakening.world.entity.event.TransientVfxRequest;

/** HotHeadEntityHandler, bank $05. The shell counts flashes inside the lava region. */
public final class HotHeadController {
    private final Rom rom;
    private final EntitySpriteDefinition shell, core, drops, fragments;
    private DungeonBossFrame.Motion speed;
    private int state, qualifyingHits, zSub, vz;
    private boolean dying;
    private final DungeonBossFrame.Motion[] dropMotion = new DungeonBossFrame.Motion[16];
    private final int[] dropZ = new int[16], dropVz = new int[16];

    static final class Contact {
        private boolean active;

        boolean active() {
            return active;
        }
    }

    public HotHeadController(Rom rom) {
        this.rom = rom;
        var catalog = new EntitySpriteHandlerCatalog(rom);
        var a = RomSymbols.Data_005_6665;
        shell = catalog.decodeRectangle(ENTITY_HOT_HEAD, a.bank(), a.address(), 2, 8, 0);
        a = RomSymbols.Data_005_66A5;
        core = catalog.decodeRectangle(ENTITY_HOT_HEAD, a.bank(), a.address(), 5, 4, 0);
        a = RomSymbols.HotHead1SpriteVariants;
        drops = catalog.decodePair(ENTITY_HOT_HEAD, a.bank(), a.address(), 4, 0);
        a = RomSymbols.HotHead2SpriteVariants;
        fragments = catalog.decodePair(ENTITY_HOT_HEAD, a.bank(), a.address(), 2, 0);
    }

    public boolean advance(EntityFrameExecution f) {
        RoomEntity e = f.slotFrame().entity();
        int s = e.slot(), timer = f.slot().transitionCountdown(s);
        if (e.sourceLoadOrder() < 0) {
            if (e.spriteDefinition() == core) {
                // The splash renderer selects its pose directly from the countdown.
                if (timer == 0) f.lifecycle().disableEntityWithoutPersistence(s);
                else f.replaceEntity(e.withSpriteVariant(timer < 10 ? 3 : 4));
            } else if (f.gates().handlerInteractive()) {
                advanceDrop(f, e, timer);
            }
            return false;
        }
        if (e.status() == EntityStatus.INIT) {
            if (!f.lifecycle().initializeBossBattle(e)) return false;
            speed = new DungeonBossFrame.Motion();
            state = qualifyingHits = zSub = vz = 0;
            f.motion(Contact.class, Contact::new).active = false;
            dying = false;
            f.slot().setHealth(s, 255);
            f.slot().setTransitionCountdown(s, 64);
            f.physicsTables().writeSlowTimerInitialized(s, true);
            f.replaceEntity(EntitySnapshots.withStatus(e, EntityStatus.ACTIVE).withSpriteVariant(-1));
            return false;
        }
        DungeonBossFrame.intro(f, e);
        if (e.status() == EntityStatus.DYING) {
            if (!dying) {
                dying = true;
                f.emit(new DialogRequest(0, 0xBD));
                f.requestMusic(0x5E);
                f.slot().setTransitionCountdown(s, 255);
            } else if (timer == 0) {
                f.bossRewards().dropHotHeadHeart(f.inputs().linkEntityX());
                f.lifecycle().disableEntityWithoutPersistence(s);
                f.events().sound(s, e.type(), SoundChannel.NOISE, 0x1A);
            } else {
                f.slot().setFlashCountdown(s, timer);
                if (timer < 128 && (timer & 7) == 0 && f.gates().handlerInteractive()) {
                    var random = f.inputs().randomByteSupplier();
                    f.bossRewards()
                            .createMoldormPoof(
                                    e,
                                    (e.x() + (random.getAsInt() & 31) - 16) & 255,
                                    (e.y() - e.z() + (random.getAsInt() & 31) - 16) & 255);
                }
            }
            return false;
        }
        if (!f.gates().handlerInteractive()) return false;
        DungeonBossFrame.decrementIgnoreHits(f, s);
        f.lifecycle().decrementSlowTransitionCountdown(s, f.inputs().frame());
        int flash = f.slot().flashCountdown(s), anim = (f.inputs().frame() >> 3) & 1;
        switch (state) {
            case 0 -> {
                if (timer != 0) return false;
                int i = f.inputs().randomByteSupplier().getAsInt() & 7;
                e = e.withPosition(rom.u8(RomSymbols.Data_005_6388.plus(i)), rom.u8(RomSymbols.Data_005_6390.plus(i)));
                speed.setSpeed(rom.s8(RomSymbols.Data_005_6398.plus(i)), rom.s8(RomSymbols.Data_005_63A0.plus(i)));
                vz = 24;
                state = 1;
                spawnSplashOverlay(f, e);
                f.events().sound(s, e.type(), SoundChannel.WAVE, 0x16);
            }
            case 1 -> {
                if (speed.speedX() != 0 && flash >= 11 && qualifyingHits < 5) {
                    state = 2;
                    f.slot().setTransitionCountdown(s, 64);
                    f.slot().setSlowTransitionCountdown(s, 64);
                    speed.setSpeed(24, 24);
                    vz = 0;
                } else if (speed.speedX() == 0 || flash < 11) {
                    e = speed.move(e);
                    zSub += vz--;
                    if (zSub < 0) {
                        zSub &= 15;
                        state = 0;
                        f.slot().setTransitionCountdown(s, 64);
                        spawnLavaDrops(f, e);
                        spawnSplashOverlay(f, e);
                        f.events().sound(s, e.type(), SoundChannel.JINGLE, 0x32);
                    }
                }
            }
            case 2 -> {
                if (timer == 0) {
                    boolean lava = e.x() < 0x70 && e.y() - e.z() < 0x50;
                    if (lava && f.slot().slowTransitionCountdown(s) == 0) {
                        state = 1;
                        speed.setSpeed(0, 0);
                    } else if (lava && flash == 8 && ++qualifyingHits == 5) {
                        state = 3;
                        speed.setSpeed(0, 0);
                        f.slot().setTransitionCountdown(s, 128);
                    } else if (flash < 11) {
                        // Bank $05:6522 uses the active position latched before movement.
                        if ((f.inputs().frame() & 7) == 0) {
                            f.emit(new TransientVfxRequest(TransientVfxType.LAVA_SPLASH, e.x(), (e.y() - e.z()) & 255));
                        }
                        e = speed.moveAgainstWalls(f, e, true);
                    }
                }
            }
            case 3 -> {
                if (timer == 64) {
                    f.events().sound(s, e.type(), SoundChannel.NOISE, 0x29);
                    spawnFragments(f, e);
                }
                if (timer >= 64) {
                    int dx = (timer & 2) == 0 ? 1 : -1;
                    e = e.withPosition((e.x() + dx) & 255, e.y());
                }
                if (timer == 0) {
                    state = 1;
                    f.slot().setHealth(s, 8);
                }
            }
            default -> throw new IllegalStateException();
        }
        f.motion(Contact.class, Contact::new).active = state == 2 && f.slot().transitionCountdown(s) == 0;
        e = EntitySnapshots.withZ(e, zSub >> 4);
        e = state == 2
                ? EntitySnapshots.withDefinition(e, core, 0)
                : qualifyingHits >= 5 && (state != 3 || timer < 64)
                        ? EntitySnapshots.withDefinition(e, core, 1 + anim)
                        : EntitySnapshots.withDefinition(e, shell, anim);
        if (state == 0) e = e.withSpriteVariant(-1);
        f.replaceEntity(e);
        return false;
    }

    private void spawnSplashOverlay(EntityFrameExecution f, RoomEntity e) {
        int slot = DungeonBossFrame.spawn(f, 15, e.type(), e.x(), e.y(), core, 4, 0xC4, 0);
        if (slot >= 0) f.slot().setTransitionCountdown(slot, 20);
    }

    private void spawnFragments(EntityFrameExecution f, RoomEntity e) {
        // The ROM indexes the adjacent $657A/$657C bytes with 2 and then 1.
        for (int i = 2; i >= 1; i--) {
            int slot = DungeonBossFrame.spawn(
                    f,
                    15,
                    e.type(),
                    e.x() + rom.s8(RomSymbols.Data_005_657A.plus(i)),
                    e.y(),
                    fragments,
                    i - 1,
                    0xC2,
                    0);
            if (slot < 0) break;
            dropMotion[slot] = new DungeonBossFrame.Motion();
            dropMotion[slot].setSpeed(rom.s8(RomSymbols.Data_005_657C.plus(i)), 4);
            dropZ[slot] = e.z() << 4;
            dropVz[slot] = 8;
            f.slots().replace(slot, EntitySnapshots.withZ(f.slots().get(slot), e.z()));
        }
    }

    private void spawnLavaDrops(EntityFrameExecution f, RoomEntity e) {
        for (int i = 3; i >= 0; i--) {
            int s = DungeonBossFrame.spawn(
                    f,
                    15,
                    e.type(),
                    e.x() + rom.s8(RomSymbols.Data_005_6601.plus(i)),
                    e.y() + rom.s8(RomSymbols.Data_005_6605.plus(i)),
                    drops,
                    0,
                    0x42,
                    0);
            if (s < 0) break;
            dropMotion[s] = new DungeonBossFrame.Motion();
            dropMotion[s].setSpeed(rom.s8(RomSymbols.Data_005_6609.plus(i)), rom.s8(RomSymbols.Data_005_660D.plus(i)));
            dropZ[s] = 0;
            dropVz[s] = 0x13;
        }
    }

    private void advanceDrop(EntityFrameExecution f, RoomEntity e, int timer) {
        int s = e.slot();
        boolean fragment = e.spriteDefinition() == fragments;
        if (dropZ[s] < 0) {
            if (timer == 0) f.lifecycle().disableEntityWithoutPersistence(s);
            else f.replaceEntity(e.withSpriteVariant(2 + ((timer >> 3) & 1)));
            return;
        }
        e = dropMotion[s].move(e);
        dropZ[s] += dropVz[s]--;
        if (dropZ[s] < 0) {
            f.slot().setTransitionCountdown(s, 15);
            if (fragment) {
                f.slot().setPhysicsFlags(s, 0x42);
                f.replaceEntity(EntitySnapshots.withDefinition(EntitySnapshots.withZ(e, 0), drops, -1));
                return;
            }
        }
        f.replaceEntity(EntitySnapshots.withZ(e, Math.max(0, dropZ[s] >> 4))
                .withSpriteVariant(fragment ? e.spriteVariant() : (f.inputs().frame() >> 3) & 1));
    }
}
