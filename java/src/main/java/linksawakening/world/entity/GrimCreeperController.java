package linksawakening.world.entity;

import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.EntityCombatEvent.SoundChannel;
import linksawakening.world.entity.motion.EnemyRecoilMotion;

/** Bank 18. Escaped bats keep their slots and continue to count against the room clear. */
public final class GrimCreeperController {
    private static final int TYPE = EntityRomConstants.ENTITY_GRIM_CREEPER;
    private final Rom rom;
    private final EntitySpriteDefinition sprites;
    private final Bat[] bats = new Bat[RoomEntity.SLOT_COUNT];

    private static final class Bat {
        private final DungeonBossFrame.Motion motion = new DungeonBossFrame.Motion();
        private int number, state, zFraction, zSpeed;
    }

    private int phase, formation, spawned, ready;
    private boolean taunted, fleeing;

    public GrimCreeperController(Rom rom) {
        this.rom = rom;
        var table = RomSymbols.GrimCreeperSpriteVariants;
        sprites = new EntitySpriteHandlerCatalog(rom).decodePair(TYPE, table.bank(), table.address(), 2, 0);
    }

    public boolean advance(EntityFrameExecution f) {
        var e = f.slotFrame().entity();
        int s = e.slot();
        if (e.sourceLoadOrder() < 0) {
            if (e.status() != EntityStatus.ACTIVE) return true;
            if (f.gates().handlerInteractive()) advanceBat(f, e, bats[s]);
            return false;
        }
        if (e.status() == EntityStatus.INIT) {
            if (!f.lifecycle().initializeBossBattle(e)) return false;
            formation = 7;
            phase = 1;
            fleeing = taunted = false;
            f.slot().setOptions1Override(s, 0x84);
            f.slot().setPhysicsFlags(s, 0x52);
            f.replaceEntity(EntitySnapshots.withStatus(e, EntityStatus.ACTIVE));
            return false;
        }
        DungeonBossFrame.intro(f, e);
        if (!f.gates().handlerInteractive()) return false;
        if (f.roomInspection().roomEventEffectExecuted()) {
            if (!fleeing) {
                fleeing = true;
                f.emit(new DialogRequest(0, 0x25));
            } else if (e.z() >= 0x78) {
                f.bossRewards().writeInBossBattle(false);
                f.lifecycle().disableEntityWithoutPersistence(s);
            } else {
                if (e.z() == 0) f.events().sound(s, TYPE, SoundChannel.NOISE, 0x3F);
                f.replaceEntity(EntitySnapshots.withZ(e, e.z() + 2));
            }
            return false;
        }
        int timer = f.slot().transitionCountdown(s);
        int variant = (f.inputs().frame() >> 5) & 1;
        switch (phase) {
            case 1 -> {
                formation = (formation + 1) & 7;
                spawned = ready = 0;
                f.slot().setTransitionCountdown(s, 128);
                phase++;
            }
            case 2 -> {
                if (timer == 0) {
                    f.slot().setOptions1Override(s, 0x84);
                    for (var old : f.entities()) {
                        if (old.loaded() && old.type() == TYPE && old.sourceLoadOrder() < 0)
                            f.lifecycle().disableEntityWithoutPersistence(old.slot());
                    }
                    f.slot().setTransitionCountdown(s, 255);
                    phase++;
                }
            }
            case 3 -> {
                if ((timer & 31) == 0 && spawned < 6) {
                    int b = DungeonBossFrame.spawn(
                            f, 15, TYPE, rom.u8(RomSymbols.Data_018_7089.plus(spawned)), 0, sprites, 0, 0x52, 0);
                    if (b >= 0) {
                        bats[b] = new Bat();
                        bats[b].number = spawned++;
                        f.slots().replace(b, EntitySnapshots.withZ(f.entityAt(b), 28));
                        f.slot().setHealth(b, 1);
                        f.events().sound(s, TYPE, SoundChannel.JINGLE, 0x31);
                    }
                }
                if (timer == 0 && spawned == 6) {
                    f.slot().setOptions1Override(s, 0x86);
                    phase++;
                }
            }
            case 4 -> {
                if (ready == 6) {
                    phase++;
                    f.slot().setTransitionCountdown(s, 64);
                }
            }
            case 5 -> {
                if (timer == 0) {
                    phase++;
                    slow(f, s, 64);
                }
            }
            case 6 -> {
                variant = 2;
                f.lifecycle().decrementSlowTransitionCountdown(s, f.inputs().frame());
                if (f.slot().slowTransitionCountdown(s) == 0) {
                    if (!taunted) f.emit(new DialogRequest(1, 0xDF));
                    taunted = true;
                    phase = 1;
                }
            }
        }
        f.replaceEntity(e.withSpriteVariant(variant));
        return false;
    }

    private static void slow(EntityFrameExecution f, int s, int value) {
        f.slot().setSlowTransitionCountdown(s, value);
        f.physicsTables().writeSlowTimerInitialized(s, true);
    }

    private void advanceBat(EntityFrameExecution f, RoomEntity e, Bat b) {
        int s = e.slot(), frame = f.inputs().frame();
        int variant = (frame >> 3) & 1;
        switch (b.state) {
            case 0 -> {
                int index = formation * 6 + b.number;
                int x = rom.u8(RomSymbols.Data_018_71BC.plus(index)), y = rom.u8(RomSymbols.Data_018_71EC.plus(index));
                if (((frame ^ s) & 3) == 0) aim(b, e, x, y, 16);
                if (((x - e.x() + 3) & 255) < 6 && ((y - e.y() + e.z() + 3) & 255) < 6) {
                    ready++;
                    b.state++;
                }
                e = b.motion.move(e);
            }
            case 1 -> {
                if (phase == 6) {
                    slow(f, s, rom.u8(RomSymbols.Data_018_7280.plus(b.number)));
                    b.state++;
                }
            }
            case 2 -> {
                f.lifecycle().decrementSlowTransitionCountdown(s, frame);
                if (f.slot().slowTransitionCountdown(s) == 0) {
                    aim(b, e, f.inputs().linkEntityX(), f.inputs().linkEntityY(), 32);
                    b.zSpeed = -12;
                    b.state++;
                    f.slot().setPhysicsFlags(s, 0x12);
                    f.events().sound(s, TYPE, SoundChannel.JINGLE, 0x31);
                }
            }
            case 3 -> {
                int sum = b.zFraction + b.zSpeed;
                b.zFraction = sum & 15;
                e = EntitySnapshots.withZ(b.motion.move(e), (e.z() + (sum >> 4)) & 255);
                if ((frame & 3) == 0 && b.zSpeed < 12) b.zSpeed++;
                if (e.x() >= 168 || ((e.y() - e.z()) & 255) >= 136) {
                    b.state++;
                    f.slot().setPhysicsFlags(s, 0x52);
                    variant = -1;
                }
            }
            default -> {
                return;
            }
        }
        f.replaceEntity(e.withSpriteVariant(variant));
    }

    private static void aim(Bat b, RoomEntity e, int x, int y, int length) {
        var v = EnemyRecoilMotion.vectorTowardsLink(e.x(), e.y(), e.z(), x, y, length);
        b.motion.setSpeed(v.x(), v.y());
    }
}
