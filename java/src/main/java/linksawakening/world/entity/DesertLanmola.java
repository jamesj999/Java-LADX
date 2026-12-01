package linksawakening.world.entity;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_DESERT_LANMOLA;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteDefinition.RectangleSprite;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.event.EntityCombatEvent.SoundChannel;
import linksawakening.world.entity.motion.EnemyRecoilMotion;

/** DesertLanmolaEntityHandler, bank 06. The six body segments trail the head through its position history. */
public final class DesertLanmola {
    private enum Phase {
        BURIED,
        RUMBLE,
        RISE,
        ARC,
        DIVE
    }

    private final Rom rom;
    private final EntitySpriteDefinition pairs, sand;
    private final DungeonBossFrame.Motion motion = new DungeonBossFrame.Motion();
    private final int[] historyX = new int[256], historyY = new int[256], historyZ = new int[256];
    private final DungeonBossFrame.Motion[] debris = new DungeonBossFrame.Motion[RoomEntity.SLOT_COUNT];
    private Phase phase = Phase.BURIED;
    private int historyIndex, speedZ, fractionZ, height = -1, wave, plume, plumeX, plumeY;

    private DesertLanmola(Rom rom) {
        this.rom = rom;
        Arrays.fill(historyZ, -1);
        var catalog = new EntitySpriteHandlerCatalog(rom);
        var table = RomSymbols.DesertLanmolaSpriteVariants;
        pairs = catalog.decodePair(ENTITY_DESERT_LANMOLA, table.bank(), table.address(), 9, 0);
        table = RomSymbols.Data_006_5980;
        sand = catalog.decodeSingle(ENTITY_DESERT_LANMOLA, table.bank(), table.address(), 4, 0);
    }

    public static void install(EntityHandlerRegistry registry, Rom rom) {
        registry.registerTick(
                ENTITY_DESERT_LANMOLA, EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES, f -> registry.motion(
                                DesertLanmola.class, () -> new DesertLanmola(rom))
                        .advance(f));
    }

    private boolean advance(EntityFrameExecution f) {
        var e = f.slotFrame().entity();
        int slot = e.slot();
        if (e.sourceLoadOrder() < 0) {
            if (f.gates().handlerInteractive()) moveDebris(f, e);
            return false;
        }
        if (e.status() == EntityStatus.INIT) {
            if (!f.lifecycle().initializeBossBattle(e)) return false;
            f.slot().setTransitionCountdown(slot, 0x50);
            f.slot().setPhysicsFlags(slot, 0xC2);
            f.replaceEntity(EntitySnapshots.withStatus(e, EntityStatus.ACTIVE).withSpriteVariant(-1));
            return false;
        }
        if (e.status() == EntityStatus.DYING) {
            int timer = f.slot().transitionCountdown(slot);
            if (f.bossRewards().readBossDeathProducerState(slot) == 2 && timer != 0 && (timer & 31) == 0) {
                int i = (historyIndex - rom.u8(RomSymbols.Data_006_58C3.plus((timer >>> 5) - 1))) & 255;
                if (historyZ[i] >= 0) {
                    f.bossRewards().createMoldormPoof(e, historyX[i], historyY[i] - historyZ[i]);
                    historyZ[i] = -1;
                    f.events().sound(slot, e.type(), SoundChannel.NOISE, 0x13);
                }
            }
            draw(f, e, directionVariant());
            return true;
        }
        if (e.status() != EntityStatus.ACTIVE || !f.gates().handlerInteractive()) return false;
        DungeonBossFrame.intro(f, e);
        DungeonBossFrame.decrementIgnoreHits(f, slot);
        int frame = f.inputs().frame();
        if (plume > 0 && --plume != 0 && (plume & 15) == 0) spawnDebris(f);
        boolean moving = phase == Phase.RISE || phase == Phase.ARC || phase == Phase.DIVE;
        if (moving) {
            historyX[historyIndex] = e.x();
            historyY[historyIndex] = e.y();
            historyZ[historyIndex] = height;
            historyIndex = (historyIndex + 1) & 255;
        }
        int timer = f.slot().transitionCountdown(slot);
        int head = directionVariant();
        switch (phase) {
            case BURIED -> {
                if (timer == 0) {
                    int x = rom.u8(RomSymbols.Data_006_5763.plus(
                            f.inputs().randomByteSupplier().getAsInt() & 7));
                    int y = rom.u8(RomSymbols.Data_006_576B.plus(
                            f.inputs().randomByteSupplier().getAsInt() & 7));
                    e = e.withPosition(x, y);
                    height = 0;
                    f.slot().setTransitionCountdown(slot, 0x18);
                    phase = Phase.RUMBLE;
                }
            }
            case RUMBLE -> {
                head = 5 + ((frame >>> 4) & 1);
                if (timer == 0) {
                    var v = EnemyRecoilMotion.vectorTowardsLink(e.x(), e.y(), 0, 0x58, 0x50, 8);
                    motion.setSpeed(v.x(), v.y());
                    speedZ = 8;
                    startPlume(e, 0x61);
                    f.slot().setTransitionCountdown(slot, 0x20);
                    phase = Phase.RISE;
                }
            }
            case RISE -> {
                if (timer == 0) {
                    f.slot()
                            .setTransitionCountdown(
                                    slot, 32 + (f.inputs().randomByteSupplier().getAsInt() & 31));
                    wave = 0x20;
                    phase = Phase.ARC;
                }
            }
            case ARC -> {
                if (timer == 0) {
                    f.slot().setTransitionCountdown(slot, 0x80);
                    phase = Phase.DIVE;
                }
                if ((++wave & 1) == 0) speedZ += (wave & 0x20) == 0 ? 1 : -1;
            }
            case DIVE -> {
                if (timer == 0) {
                    f.slot().setTransitionCountdown(slot, 0x60);
                    phase = Phase.BURIED;
                    moving = false;
                } else {
                    if (timer == 0x78) {
                        startPlume(e, 0x60);
                        f.events().sound(slot, e.type(), SoundChannel.NOISE, 0x23);
                    }
                    if (speedZ >= -12) speedZ--;
                    if ((frame & 7) == 0) {
                        motion.setSpeed(
                                motion.speedX() - Integer.signum(motion.speedX()),
                                motion.speedY() - Integer.signum(motion.speedY()));
                    }
                }
            }
        }
        if (moving) {
            e = motion.move(e);
            int z = fractionZ + speedZ;
            height = (byte) (height + (z >> 4));
            fractionZ = z & 15;
        }
        boolean exposed = moving && height >= 0;
        int physics = rom.u8(RomSymbols.PhysicsFlagsForEntity.plus(e.type()));
        f.slot().setPhysicsFlags(slot, exposed ? physics : physics | 0xC0);
        draw(f, EntitySnapshots.withZ(e, Math.max(0, height)), head);
        return false;
    }

    private int directionVariant() {
        int vx = motion.speedX(), vy = motion.speedY();
        if (Math.abs(vx) > Math.abs(vy)) return vx < 0 ? 0 : 1;
        return vy < 0 ? 2 : 3;
    }

    private void draw(EntityFrameExecution f, RoomEntity e, int head) {
        var pieces = new ArrayList<RectangleSprite>(14);
        if (height >= 0) pair(pieces, head, 0, 0);
        int frame = f.inputs().frame();
        for (int n = 0; n < 6; n++) {
            int segment = (frame & 1) == 0 ? 5 - n : n;
            int i = (historyIndex - rom.u8(RomSymbols.Data_006_58C3.plus(segment))) & 255;
            if (historyZ[i] < 0) continue;
            pair(
                    pieces,
                    segment == 5 ? 7 + ((frame >>> 3) & 1) : 4,
                    historyX[i] - e.x(),
                    historyY[i] - historyZ[i] - e.y() + e.z());
        }
        if (pieces.isEmpty()) {
            f.replaceEntity(EntitySnapshots.withDefinition(e, pairs, 0).withSpriteVariant(-1));
            return;
        }
        var display = new EntitySpriteDefinition(
                e.type(),
                pairs.bank(),
                pairs.address(),
                EntitySpriteDefinition.Shape.RECTANGLE,
                0,
                List.of(),
                List.of(pieces));
        f.replaceEntity(EntitySnapshots.withDefinition(e, display, 0));
    }

    private void pair(List<RectangleSprite> pieces, int variant, int x, int y) {
        var pair = pairs.variant(variant);
        pieces.add(new RectangleSprite(y, x, pair.first()));
        pieces.add(new RectangleSprite(y, x + 8, pair.second()));
    }

    private void startPlume(RoomEntity e, int ticks) {
        plume = ticks;
        plumeX = e.x();
        plumeY = e.y();
    }

    private void spawnDebris(EntityFrameExecution f) {
        for (int i = 2; i > 0; i--) {
            int slot = DungeonBossFrame.spawn(
                    f,
                    15,
                    ENTITY_DESERT_LANMOLA,
                    plumeX + rom.s8(RomSymbols.Data_006_55E3.plus(i)),
                    plumeY,
                    sand,
                    i & 2,
                    0xC1,
                    0);
            if (slot < 0) return;
            debris[slot] = new DungeonBossFrame.Motion();
            debris[slot].setSpeed(rom.s8(RomSymbols.Data_006_55E5.plus(i)), -16);
            f.slot().setHitboxFlags(slot, 0);
        }
    }

    private void moveDebris(EntityFrameExecution f, RoomEntity e) {
        var m = debris[e.slot()];
        if (m == null) return;
        var moved = m.move(e);
        m.setSpeedY(m.speedY() + 1);
        if (m.speedY() == 16) f.lifecycle().disableEntityWithoutPersistence(e.slot());
        else f.replaceEntity(m.speedY() == 0 ? moved.withSpriteVariant(e.spriteVariant() + 1) : moved);
    }
}
