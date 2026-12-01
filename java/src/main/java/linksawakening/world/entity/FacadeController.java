package linksawakening.world.entity;

import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;
import linksawakening.vfx.TransientVfxType;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.EntityCombatEvent.SoundChannel;
import linksawakening.world.entity.event.FacadeFloor;
import linksawakening.world.entity.event.TransientVfxRequest;
import linksawakening.world.entity.motion.EnemyRecoilMotion;

/** Bank 04 FacadeMainBossHandler and the three hazards sharing its type. */
public final class FacadeController {
    private static final int TYPE = EntityRomConstants.ENTITY_FACADE;
    private final Rom rom;
    private final EntitySpriteDefinition pit, tile, towerTile, pot;
    private final int[] spawnedTiles = new int[RoomEntity.SLOT_COUNT];
    private final FacadeFloor[] pendingFloor = new FacadeFloor[RoomEntity.SLOT_COUNT];
    private final DungeonBossFrame.Motion[] flight = new DungeonBossFrame.Motion[RoomEntity.SLOT_COUNT];
    private int phase, death, tiles, pots, tileTimer, potTimer, hidden, lastPit;

    public FacadeController(Rom rom) {
        this.rom = rom;
        var catalog = new EntitySpriteHandlerCatalog(rom);
        pit = pair(catalog, RomSymbols.FacadePitSpriteVariants, 4);
        tile = pair(catalog, RomSymbols.FacadeFlyingTileSpriteVariants0, 2);
        towerTile = pair(catalog, RomSymbols.FacadeFlyingTileSpriteVariants2, 2);
        pot = pair(catalog, RomSymbols.Facade4SpriteVariants, 1);
    }

    private static EntitySpriteDefinition pair(EntitySpriteHandlerCatalog catalog, RomAddress table, int count) {
        return catalog.decodePair(TYPE, table.bank(), table.address(), count, 0);
    }

    public boolean advanceSpawner(EntityFrameExecution f) {
        var parent = f.slotFrame().entity();
        int s = parent.slot();
        if (!f.gates().handlerInteractive()) return false;
        if (f.slotFrame().wasInitializing()) {
            spawnedTiles[s] = 0;
            f.slot().setTransitionCountdown(s, 0x80);
            f.replaceEntity(
                    EntitySnapshots.withStatus(parent, EntityStatus.ACTIVE).withSpriteVariant(-1));
        } else if (spawnedTiles[s] == 16) {
            f.lifecycle().disableEntityWithoutPersistence(s);
        } else if (f.slot().transitionCountdown(s) == 0) {
            int map = f.roomInspection().entityMapId();
            f.slot().setTransitionCountdown(s, rom.u8(RomSymbols.Data_007_749F.plus(map)));
            int location = rom.u8(RomSymbols.Data_007_741F.plus((parent.x() & 0x70) + spawnedTiles[s]));
            int x = ((location & 15) << 4) + 8;
            int y = (location & 0xF0) + 16;
            int child = DungeonBossFrame.spawn(f, 15, TYPE, x, y, map == 6 ? towerTile : tile, 0, 0x12, 0);
            if (child >= 0) {
                spawnedTiles[s]++;
                f.slot().setHitboxFlags(child, 0);
                f.slot().setHealthGroup(child, 0);
                prepareFlight(child, location, (parent.y() - 16) & 0xF0, false);
            }
        }
        return false;
    }

    private void prepareFlight(int slot, int location, int selector, boolean flyingPot) {
        pendingFloor[slot] = switch (selector) {
            case 0x10 -> new FacadeFloor(location, 0x1D, RomSymbols.Data_004_5603);
            case 0x20 -> new FacadeFloor(location, 0xAE, RomSymbols.Data_004_55FF);
            default -> new FacadeFloor(location, 0x0D, flyingPot ? RomSymbols.Data_004_55F7 : RomSymbols.Data_004_55F3);
        };
        flight[slot] = null;
    }

    public boolean advance(EntityFrameExecution f) {
        var e = f.slotFrame().entity();
        int s = e.slot(), timer = f.slot().transitionCountdown(s);
        if (e.sourceLoadOrder() < 0) {
            if (f.gates().handlerInteractive()) hazard(f, e, timer);
            return false;
        }
        if (e.status() == EntityStatus.INIT) {
            if (!f.lifecycle().initializeBossBattle(e)) return false;
            phase = death = tiles = pots = hidden = lastPit = potTimer = 0;
            f.slot().setHealth(s, 0x12);
            f.slot().setIgnoreHits(s, 8);
            f.slot().setHitboxFlags(s, rom.u8(RomSymbols.HitboxFlagsForEntity.plus(TYPE)));
            f.slot().setTransitionCountdown(s, 255);
            f.replaceEntity(EntitySnapshots.withStatus(e, EntityStatus.ACTIVE).withSpriteVariant(-1));
            return false;
        }
        if (!f.gates().handlerInteractive()) return false;
        if (e.status() == EntityStatus.DYING) {
            f.replaceEntity(EntitySnapshots.withFlipAttribute(e, (f.inputs().frame() << 2) & 16));
            if (death == 0) {
                f.emit(new DialogRequest(0, 0xB7));
                for (var child : f.entities())
                    if (child.loaded() && child.type() == TYPE && child.sourceLoadOrder() < 0)
                        f.lifecycle().disableEntityWithoutPersistence(child.slot());
                death++;
                f.slot().setTransitionCountdown(s, 0x80);
            } else if (death == 1 && timer == 0) {
                death++;
                f.slot().setTransitionCountdown(s, 255);
            } else if (death == 2 && timer == 0) {
                f.bossRewards().spawnMoldormHeartContainer(e);
                f.lifecycle().disableEntityWithoutPersistence(s);
                f.events().sound(s, TYPE, SoundChannel.NOISE, 0x1A);
            } else if (death == 2 && (timer & 7) == 0) {
                var rng = f.inputs().randomByteSupplier();
                f.emit(new TransientVfxRequest(
                        TransientVfxType.POOF, e.x() + (rng.getAsInt() & 31) - 16, e.y() + (rng.getAsInt() & 31) - 16));
            }
            return false;
        }
        DungeonBossFrame.intro(f, e);
        f.lifecycle().decrementSlowTransitionCountdown(s, f.inputs().frame());
        f.slot().setPhysicsFlags(s, 8);
        if (f.slot().flashCountdown(s) != 0) hidden = 255;
        int variant = -1;
        if (phase == 0 && timer == 0) {
            phase++;
            f.slot().setTransitionCountdown(s, 255);
        } else if (phase == 1) {
            variant = rom.u8(RomSymbols.Data_004_5138.plus(timer >> 3));
            if (timer == 0) {
                phase++;
                tileTimer = 0xA0;
                f.slot().setSlowTransitionCountdown(s, 255);
                f.slot().setSlowTimerInitialized(s, true);
                f.emit(new DialogRequest(0, 0xB6));
            }
        } else if (phase == 2) {
            if ((f.inputs().frame() & 63) == 0
                    && (f.inputs().randomByteSupplier().getAsInt() & 1) == 0) {
                timer = 31;
                f.slot().setTransitionCountdown(s, timer);
            }
            spawnHazards(f, s);
            variant = rom.u8(RomSymbols.Data_004_517E.plus((timer >> 3) & 3));
            if (hidden != 0) {
                variant = rom.s8(RomSymbols.Data_004_537F.plus(hidden-- >> 4));
                f.slot().setPhysicsFlags(s, 0x48);
            }
        }
        f.replaceEntity(e.withSpriteVariant(variant));
        return false;
    }

    private void spawnHazards(EntityFrameExecution f, int parent) {
        if (f.slot().slowTransitionCountdown(parent) == 0) {
            var random = f.inputs().randomByteSupplier();
            f.slot().setSlowTransitionCountdown(parent, 24 + (random.getAsInt() & 15));
            if (tiles == 20 && pots == 4) {
                int index = random.getAsInt() & 15;
                for (int retry = 0; index == lastPit && retry < 16; retry++) index = random.getAsInt() & 15;
                // A fixed diagnostic RNG can never leave the ROM's rejection loop.
                if (index == lastPit) index = (index + 1) & 15;
                if (spawn(f, pit, RomSymbols.Data_004_5182, RomSymbols.Data_004_5192, index)) lastPit = index;
            }
        }
        if (--tileTimer <= 0) {
            tileTimer = 64;
            if (tiles < 20
                    && spawn(
                            f,
                            tile,
                            RomSymbols.Data_004_51A2,
                            RomSymbols.Data_004_51B6,
                            rom.u8(RomSymbols.Data_004_51CA.plus(tiles)))) tiles++;
        }
        if (--potTimer <= 0) {
            potTimer = 64;
            if (tiles >= 18 && pots < 4 && spawn(f, pot, RomSymbols.Data_004_51DE, RomSymbols.Data_004_51E2, pots))
                pots++;
        }
    }

    private boolean spawn(EntityFrameExecution f, EntitySpriteDefinition def, RomAddress xs, RomAddress ys, int index) {
        int s = DungeonBossFrame.spawn(
                f, 15, TYPE, rom.u8(xs.plus(index)), rom.u8(ys.plus(index)), def, 0, def == pit ? 0xC2 : 0x92, 0);
        if (s < 0) return false;
        var child = f.entityAt(s);
        if (def == pot && !f.inputs().backgroundCollision().blocks(child, 0, child.x() + 1, child.y())) {
            f.lifecycle().disableEntityWithoutPersistence(s);
            return true;
        }
        f.slot().setHitboxFlags(s, 0);
        f.slot().setHealthGroup(s, def == pot ? 0x1B : 2);
        if (def == pit) f.slot().setTransitionCountdown(s, 0x7F);
        else prepareFlight(s, ((child.y() - 15) & 0xF0) | ((child.x() - 7) >> 4), 0, def == pot);
        return true;
    }

    private void hazard(EntityFrameExecution f, RoomEntity e, int timer) {
        int s = e.slot();
        if (e.spriteDefinition() == pit) {
            if (timer == 0) f.lifecycle().disableEntityWithoutPersistence(s);
            else {
                int variant = rom.u8(RomSymbols.Data_004_5456.plus(timer >> 3));
                if (timer == 0x50) f.events().sound(s, TYPE, SoundChannel.JINGLE, 0x40);
                f.replaceEntity(e.withSpriteVariant(variant));
            }
            return;
        }
        if (e.status() != EntityStatus.ACTIVE || f.slot().flashCountdown(s) != 0) {
            smash(f, e);
            return;
        }
        if (e.spriteDefinition() != pot) {
            e = e.withSpriteVariant((f.inputs().frame() >> 3) & 1);
            if ((f.inputs().frame() & 7) == 0) f.events().sound(s, TYPE, SoundChannel.JINGLE, 0x3F);
        }
        if (pendingFloor[s] != null) {
            f.emit(pendingFloor[s]);
            pendingFloor[s] = null;
            f.slot().setTransitionCountdown(s, 0x60);
        } else if (timer > 0) {
            if (timer < 0x60 && timer >= 0x30 && (timer & 3) == 0) e = EntitySnapshots.withZ(e, e.z() + 1);
        } else if (flight[s] == null) {
            var v = EnemyRecoilMotion.vectorTowardsLink(
                    e.x(), e.y(), e.z(), f.inputs().linkEntityX(), f.inputs().linkEntityY(), 0x18);
            flight[s] = new DungeonBossFrame.Motion();
            flight[s].setSpeed(v.x(), v.y());
            f.slot().setPhysicsFlags(s, 0x12);
        } else {
            var motion = flight[s];
            var moved = motion.move(e);
            var bg = f.inputs().backgroundCollision();
            if ((motion.speedX() != 0 && bg.blocks(e, motion.speedX() < 0 ? 1 : 0, moved.x(), e.y()))
                    || (motion.speedY() != 0 && bg.blocks(e, motion.speedY() < 0 ? 2 : 3, moved.x(), moved.y()))) {
                smash(f, moved);
                return;
            }
            e = moved;
        }
        f.replaceEntity(e);
    }

    private static void smash(EntityFrameExecution f, RoomEntity e) {
        if (f.playerSpawns()
                        .spawnLiftableRockSmash(
                                e.x(), (e.y() - e.z()) & 255, EntityRomConstants.LIFTABLE_ROCK_SMASH_MODE_ROCK)
                >= 0) f.lifecycle().disableEntityWithoutPersistence(e.slot());
    }
}
