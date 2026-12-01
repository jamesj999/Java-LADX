package linksawakening.world.entity;

import java.util.ArrayList;
import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteDefinition.DynamicSprite;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.event.EntityCombatEvent.SoundChannel;
import linksawakening.world.entity.motion.EnemyRecoilMotion;

/** The stone head in overworld room $10, bank $18:7301. */
public final class TurtleRockHeadController {
    private static final int TYPE = EntityRomConstants.ENTITY_TURTLE_ROCK_HEAD;
    private final Rom rom;
    private final EntitySpriteDefinition head, shell;
    private final EntitySpriteDefinition.Variant neckSprites;
    private int neckRootX, neckRootY;

    static final class Neck {
        private int x, y, rootX, rootY;
        private boolean visible;

        private int segmentX(int index) {
            return rootX + (((byte) (x - rootX)) >> (index + 1));
        }

        private int segmentY(int index) {
            return y - 32 - index * 16;
        }

        int recoilX(int linkX, int linkY) {
            for (int i = 0; visible && segmentY(i) >= rootY; i++) {
                int dx = linkX - segmentX(i), dy = linkY - segmentY(i);
                if (dx >= -12 && dx < 12 && dy >= -12 && dy < 12) return dx < 0 ? -32 : 32;
            }
            return 0;
        }
    }

    private final DungeonBossFrame.Motion motion = new DungeonBossFrame.Motion();
    private final DungeonBossFrame.Motion[] fragments = new DungeonBossFrame.Motion[RoomEntity.SLOT_COUNT];
    private final int[] height = new int[RoomEntity.SLOT_COUNT], rise = new int[RoomEntity.SLOT_COUNT];
    private int phase, variant, swings, anchorX, anchorY, death;

    public TurtleRockHeadController(Rom rom) {
        this.rom = rom;
        var sprites = new EntitySpriteHandlerCatalog(rom);
        var table = RomSymbols.Data_018_758E;
        head = sprites.decodeRectangle(TYPE, table.bank(), table.address(), 9, 6, 0);
        table = RomSymbols.Data_018_72F5;
        var neck = RomSymbols.TurtleRockHeadSpriteVariants;
        neckSprites =
                sprites.decodePair(TYPE, neck.bank(), neck.address(), 1, 0).variant(0);
        shell = sprites.decodeSingle(TYPE, table.bank(), table.address(), 6, 0);
    }

    public boolean advance(EntityFrameExecution f) {
        RoomEntity e = f.slotFrame().entity();
        int s = e.slot(), timer = f.slot().transitionCountdown(s);
        if ((f.roomInspection().entityRoomStatus() & 0x20) != 0) {
            f.lifecycle().disableEntityWithoutPersistence(s);
            return false;
        }
        if (e.sourceLoadOrder() < 0) {
            if (f.gates().handlerInteractive()) {
                height[s] += rise[s];
                rise[s] -= 2;
                if (height[s] < 0) f.lifecycle().disableEntityWithoutPersistence(s);
                else f.replaceEntity(EntitySnapshots.withZ(fragments[s].move(e), height[s] >> 4));
            }
            return false;
        }
        if (e.status() == EntityStatus.INIT) {
            phase = variant = swings = death = 0;
            f.slot().setPhysicsFlags(s, 0x82);
            f.slot().setOptions1Override(s, 0x40);
            f.replaceEntity(
                    EntitySnapshots.withDefinition(EntitySnapshots.withStatus(e, EntityStatus.ACTIVE), head, 0));
            return false;
        }
        if (phase == 0 && f.linkState().readSelectedSongIndex() == 2 && f.link().linkPlayingOcarinaCountdown() != 0) {
            phase = 1;
            f.slot().setHealth(s, 16);
            f.slot().setOptions1Override(s, 0xC4);
            return false;
        }
        if (e.status() == EntityStatus.DYING) {
            f.replaceEntity(display(f, e));
            advanceDeath(f, e, timer);
            return false;
        }
        if (!f.gates().handlerInteractive() || f.link().linkPlayingOcarinaCountdown() != 0) return false;
        DungeonBossFrame.decrementIgnoreHits(f, s);
        if (phase < 5
                && RoomEntityCombatRules.overlapsLink(
                        e, f.inputs().linkEntityX(), f.inputs().linkEntityY()))
            f.background().requestLinkPush(e, EntityLinkCollisionRules.STANDARD_PUSH);
        switch (phase) {
            case 0 -> {}
            case 1 -> {
                f.requestMusic(0x39);
                next(f, s, 128);
            }
            case 2 -> {
                neckRootX = e.x();
                neckRootY = e.y() - 20;
                if (timer == 0) next(f, s, 255);
                else {
                    motion.setSpeed((timer & 4) == 0 ? 8 : -8, 0);
                    e = motion.move(e);
                }
            }
            case 3 -> {
                if (timer == 0) next(f, s, 128);
                else if ((timer & 31) == 0 && variant < 7) {
                    if (variant < 6) spawnShell(f, e, variant);
                    variant++;
                }
            }
            case 4 -> {
                if (timer == 0) next(f, s, 128);
                else variant = timer >= 0x60 || timer < 0x30 ? 8 : 7;
            }
            case 5 -> {
                if (timer == 0) {
                    anchorX = e.x();
                    anchorY = e.y();
                    f.slot().setPhysicsFlags(s, 2);
                    f.slot().setOptions1Override(s, 0x84);
                    next(f, s, 64);
                } else {
                    motion.setSpeed(0, 4);
                    e = motion.move(e);
                }
            }
            case 6 -> {
                if (timer == 0) {
                    motion.setSpeed(8, 0);
                    next(f, s, 32);
                }
            }
            case 7 -> {
                if (timer == 0) next(f, s, 8 + (f.inputs().randomByteSupplier().getAsInt() & 31));
                e = motion.move(e);
            }
            case 8 -> {
                if (timer == 0) {
                    if (++swings >= 3 && (f.inputs().randomByteSupplier().getAsInt() & 1) == 0) next(f, s, 32);
                    else {
                        phase = 7;
                        motion.setSpeed(-motion.speedX(), 0);
                        f.slot().setTransitionCountdown(s, 64);
                    }
                }
            }
            case 9 -> {
                if (timer == 0) {
                    var v = EnemyRecoilMotion.vectorTowardsLink(
                            e.x(),
                            e.y(),
                            0,
                            f.inputs().linkEntityX(),
                            f.inputs().linkEntityY(),
                            24);
                    motion.setSpeed(v.x(), Math.abs((byte) v.y()));
                    next(f, s, 32);
                }
            }
            case 10 -> {
                if (timer == 0 || f.slot().flashCountdown(s) != 0) phase++;
                e = motion.move(e);
            }
            case 11 -> {
                var v = EnemyRecoilMotion.vectorTowardsLink(e.x(), e.y(), 0, anchorX, anchorY, 8);
                motion.setSpeed(v.x(), v.y());
                if (((anchorX - e.x() + 1) & 255) < 2 && ((anchorY - e.y() + 1) & 255) < 2) {
                    phase = 6;
                    f.slot().setTransitionCountdown(s, 32);
                }
                e = motion.move(e);
            }
        }
        f.replaceEntity(display(f, e));
        return false;
    }

    private RoomEntity display(EntityFrameExecution frame, RoomEntity entity) {
        int pose = frame.slot().flashCountdown(entity.slot()) > 0 ? 7 : variant;
        var neck = frame.motion(Neck.class, Neck::new);
        neck.visible = phase >= 5;
        neck.x = entity.x();
        neck.y = entity.y();
        neck.rootX = neckRootX;
        neck.rootY = neckRootY;
        if (!neck.visible || neck.segmentY(0) < neck.rootY) return EntitySnapshots.withDefinition(entity, head, pose);
        var pieces = new ArrayList<DynamicSprite>();
        for (var part : head.rectangleVariant(pose))
            pieces.add(new DynamicSprite(
                    part.yOffset(), part.xOffset(), part.oam(), DynamicSprite.TileSource.ENTITY_SHEETS, true));
        for (int i = 0; neck.segmentY(i) >= neck.rootY; i++) {
            int dx = neck.segmentX(i) - entity.x(), dy = neck.segmentY(i) - entity.y();
            pieces.add(new DynamicSprite(dy, dx, neckSprites.first(), DynamicSprite.TileSource.ENTITY_SHEETS, true));
            pieces.add(
                    new DynamicSprite(dy, dx + 8, neckSprites.second(), DynamicSprite.TileSource.ENTITY_SHEETS, true));
        }
        return EntitySnapshots.withDefinition(
                entity, EntitySpriteDefinition.dynamic(TYPE, head.bank(), head.address(), 0, List.of(pieces)), 0);
    }

    private void next(EntityFrameExecution f, int slot, int timer) {
        phase++;
        f.slot().setTransitionCountdown(slot, timer);
    }

    private void spawnShell(EntityFrameExecution f, RoomEntity e, int i) {
        f.events().sound(e.slot(), TYPE, SoundChannel.NOISE, 0x13);
        int s = DungeonBossFrame.spawn(
                f,
                15,
                TYPE,
                e.x() + rom.s8(RomSymbols.Data_018_73EE.plus(i)),
                e.y() + rom.s8(RomSymbols.Data_018_73F4.plus(i)),
                shell,
                i,
                0x82,
                0x40);
        if (s < 0) return;
        fragments[s] = new DungeonBossFrame.Motion();
        fragments[s].setSpeed(rom.s8(RomSymbols.Data_018_73FA.plus(i)), rom.s8(RomSymbols.Data_018_7400.plus(i)));
        height[s] = 0;
        rise[s] = rom.s8(RomSymbols.Data_018_7406.plus(i));
    }

    private void advanceDeath(EntityFrameExecution f, RoomEntity e, int timer) {
        int s = e.slot();
        if (death == 0 || (death == 1 && timer == 0)) {
            f.slot().setTransitionCountdown(s, death++ == 0 ? 0xA0 : 0xC0);
            f.slot().setFlashCountdown(s, 255);
        } else if (death == 2 && timer == 0) {
            f.lifecycle().requestRoomStatusMask(0x20);
            f.events().sound(s, TYPE, SoundChannel.JINGLE, 2);
            f.lifecycle().disableEntityWithoutPersistence(s);
        } else if (death == 2 && (timer & 7) == 0) {
            var rng = f.inputs().randomByteSupplier();
            f.bossRewards()
                    .createMoldormPoof(e, e.x() + (rng.getAsInt() & 31) - 16, e.y() + (rng.getAsInt() & 31) - 16);
        }
    }
}
