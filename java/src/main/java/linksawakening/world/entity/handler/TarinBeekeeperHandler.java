package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_HONEYCOMB;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_TARIN_BEEKEEPER;
import static linksawakening.world.entity.motion.RomVectorMath.addSpeedToPosition;

import java.util.ArrayList;
import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.EnemyProjectileCollision;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.RoomEntityCombatRules;
import linksawakening.world.entity.event.LinkFacingRequest;
import linksawakening.world.entity.event.LinkMotionBlockRequest;
import linksawakening.world.entity.motion.RomVectorMath;

/** Bank 07's two placed actors share the hive slot, swarm signal and Tarin slot ($D201–$D204). */
final class TarinBeekeeperHandler {
    private final EntitySpriteDefinition tarin, hive, bee;
    private final Rom rom;
    private final int[] fractionX = new int[RoomEntity.SLOT_COUNT];
    private final int[] fractionY = new int[RoomEntity.SLOT_COUNT];
    private final int[] fractionZ = new int[RoomEntity.SLOT_COUNT];
    private final Bee[] bees = new Bee[RoomEntity.SLOT_COUNT];
    private int hiveSlot = -1, tarinSlot = -1;
    private int tarinState, tarinDirection, tarinPose = 2, tarinSpeedZ, leg;
    private int hiveState, hiveSpeedZ, extraBees;
    private boolean swarm;

    private static final class Bee {
        private final int index;
        private int vx, vy, ax = 1, ay = 1;
        private boolean chasing;

        Bee(int index) {
            this.index = index;
            vx = index == 0 ? 14 : 0;
        }
    }

    private TarinBeekeeperHandler(Rom rom, EntityFrameExecution f) {
        this.rom = rom;
        var body =
                f.sprites().decodePair(ENTITY_TARIN_BEEKEEPER, 7, RomSymbols.TarinBeekeeperSpriteVariants.address(), 9);
        var stick = f.sprites().decodePair(ENTITY_TARIN_BEEKEEPER, 7, RomSymbols.Unknown102SpriteVariants.address(), 2);
        var poses = new ArrayList<TradeNpcSprites>();
        for (int i = 0; i < 9; i++) poses.add(new TradeNpcSprites().pair(body, i, 0, 0));
        poses.add(new TradeNpcSprites().pair(body, 8, 0, 0).pair(stick, 0, -16, 0));
        for (int i = 2; i <= 3; i++)
            poses.add(new TradeNpcSprites().pair(body, i, 0, 0).pair(stick, 1, 0, -12));
        poses.add(new TradeNpcSprites().pair(body, 2, 0, 0).pair(stick, 0, -16, 0));
        poses.add(new TradeNpcSprites().pair(body, 3, 0, 0).pair(stick, 1, -8, -14));
        tarin = TradeNpcSprites.definition(ENTITY_TARIN_BEEKEEPER, 7, body.address(), poses);
        var comb = f.sprites().decodePair(ENTITY_HONEYCOMB, 7, RomSymbols.HoneycombSpriteVariants.address(), 1);
        hive = TradeNpcSprites.definition(
                ENTITY_HONEYCOMB,
                7,
                comb.address(),
                List.of(new TradeNpcSprites().pair(comb, 0, 0, 0), new TradeNpcSprites().pair(comb, 0, 0, -1)));
        bee = f.sprites().decodeSingle(ENTITY_HONEYCOMB, 7, RomSymbols.Data_007_4D80.address(), 2, 0);
    }

    static void install(EntityHandlerRegistry registry, Rom rom) {
        for (int type : new int[] {ENTITY_HONEYCOMB, ENTITY_TARIN_BEEKEEPER}) {
            registry.registerTick(type, EntityTickStage.PHASE_4_BEFORE_FOLLOWER, f -> f.motion(
                            TarinBeekeeperHandler.class, () -> new TarinBeekeeperHandler(rom, f))
                    .tick(f));
        }
    }

    private boolean tick(EntityFrameExecution f) {
        var sf = f.slotFrame();
        sf.applyGenericGroundInteraction(false);
        if (sf.status() != EntityStatus.ACTIVE) return true;
        var e = sf.updated();
        int slot = e.slot();
        int status = f.roomInspection().entityRoomStatus();
        int timer = f.slot().transitionCountdown(slot);
        boolean active = f.gates().handlerInteractive() && !f.link().dialogActive();
        if (e.type() == ENTITY_TARIN_BEEKEEPER) {
            if ((tarinSlot < 0 && (status & 0x40) != 0) || (f.story().instrument3Flags() & 2) == 0)
                return remove(f, slot);
            tarinSlot = slot;
            if (tarinState >= 2 && tarinState <= 5) f.emit(new LinkMotionBlockRequest(slot));
            if (active && !advanceTarin(f, e, timer)) return false;
            sf.updated(f.sprites().present(sf.updated(), tarin, tarinPose));
        } else if ((status & 0x20) != 0) {
            return remove(f, slot);
        } else if (bees[slot] != null) {
            if (active && !advanceBee(f, e, bees[slot])) return false;
            sf.updated(f.sprites().present(sf.updated(), bee, (f.inputs().frame() >> 2) & 1));
        } else {
            hiveSlot = slot;
            if (active && !advanceHive(f, e, timer)) return false;
            sf.updated(f.sprites().present(sf.updated(), hive, (timer >> 5) & 1));
        }
        return true;
    }

    private boolean advanceTarin(EntityFrameExecution f, RoomEntity e, int timer) {
        int slot = e.slot();
        int z = addSpeedToPosition(e.z(), tarinSpeedZ, fractionZ, slot);
        tarinSpeedZ = (byte) z < 0 ? 0 : tarinSpeedZ - 2;
        e = EntitySnapshots.withZ(e, Math.max((byte) z, 0));
        f.slotFrame().updated(e);
        switch (tarinState) {
            case 0 -> {
                e = e.withPosition(0x60, 0x58);
                f.slotFrame().updated(e);
                tarinPose = 2;
                TradeNpcSupport.pushLinkOut(f, e);
                if (TradeNpcSupport.talkRequested(f, e)) {
                    TradeNpcSupport.dialog(f, 0x1C0);
                    tarinState++;
                }
            }
            case 1 -> {
                TradeNpcSupport.pushLinkOut(f, e);
                if (f.dialogSelection() != 0) {
                    TradeNpcSupport.dialog(f, 0x1C2);
                    tarinState = 0;
                } else {
                    f.story().writeTradeSequenceExchanging(slot, 2);
                    f.story().orOverworldRoomStatus(slot, 0x87, 0x40);
                    TradeNpcSupport.jingle(f, e, 1);
                    f.slot().setTransitionCountdown(slot, 0xA0);
                    tarinState++;
                }
            }
            case 2 -> {
                tarinPose = timer >= 0x30 ? 9 : 10 + ((timer >> 4) & 1);
                if (timer < 0x18) {
                    f.emit(new LinkFacingRequest(slot, 2));
                    f.slotFrame().updated(move(e, -2, -12));
                    if (timer == 0) {
                        f.requestMusic(0x34);
                        f.slot().setTransitionCountdown(slot, 0xC0);
                        tarinState++;
                    }
                }
            }
            case 3 -> {
                if (timer == 0) {
                    f.slot().setTransitionCountdown(slot, 12);
                    tarinState++;
                }
                if (timer == 0xA0 && hiveSlot >= 0) f.slot().setTransitionCountdown(hiveSlot, 0xA0);
                if (timer == 0x60) swarm = true;
                if (timer == 0x20) {
                    tarinSpeedZ = 0x18;
                    TradeNpcSupport.jingle(f, e, 0x24);
                }
                tarinPose = 12 + ((timer >> 5) & 1);
            }
            case 4 -> {
                if (timer == 0) {
                    if (++leg == 11) {
                        tarinState++;
                        break;
                    }
                    f.slot().setTransitionCountdown(slot, rom.u8(RomSymbols.Data_007_503D.plus(leg)));
                }
                int turn = leg & 3;
                tarinDirection = rom.u8(RomSymbols.Data_007_503A.plus(turn));
                f.emit(new LinkFacingRequest(
                        slot,
                        TradeNpcSupport.directionToLink(
                                        e, f.inputs().linkEntityX(), f.inputs().linkEntityY())
                                ^ 1));
                f.slotFrame()
                        .updated(move(
                                e,
                                rom.u8(RomSymbols.Data_007_5032.plus(turn)),
                                rom.u8(RomSymbols.Data_007_5036.plus(turn))));
                runPose(f);
            }
            case 5 -> {
                // $50DF rejoins $509A and moves a second time, even on the last frame.
                tarinDirection = 1;
                var step = move(e, -28, 8);
                f.slotFrame().updated(move(step, -28, 8));
                if (step.x() >= 0xC0 && step.x() < 0xC4) tarinState++;
                f.emit(new LinkFacingRequest(slot, 1));
                runPose(f);
            }
            case 6 -> {
                if (hiveSlot >= 0) {
                    var hanging = f.entityAt(hiveSlot);
                    f.replaceEntityInSlot(drop(hanging));
                    f.slot().setTransitionCountdown(hiveSlot, 0x50);
                    hiveState = 4;
                }
                tarinSlot = -1;
                return remove(f, slot);
            }
            default -> throw new IllegalStateException();
        }
        return true;
    }

    private void runPose(EntityFrameExecution f) {
        tarinPose = rom.u8(RomSymbols.Data_007_504A.plus(tarinDirection))
                | ((f.inputs().frame() >> 3) & 1);
    }

    private static RoomEntity drop(RoomEntity e) {
        return EntitySnapshots.withZ(e.withPosition(e.x(), (e.y() + 16) & 255), 16);
    }

    private boolean advanceHive(EntityFrameExecution f, RoomEntity e, int timer) {
        switch (hiveState) {
            case 0 -> {
                if (f.story().tradeSequenceExchanging() == 2) {
                    hiveState = 4;
                    f.slotFrame().updated(drop(e));
                } else {
                    spawnBee(f, e, 0);
                    hiveState = 1;
                }
            }
            case 1 -> {
                if (swarm) hiveState++;
            }
            case 2 -> {
                if (extraBees == 5) hiveState++;
                else if ((f.inputs().frame() & 7) == 0 && spawnBee(f, e, extraBees + 1)) extraBees++;
            }
            case 4 -> {
                if (timer != 0) break;
                int z = addSpeedToPosition(e.z(), hiveSpeedZ, fractionZ, e.slot());
                hiveSpeedZ -= 2;
                if ((byte) z < 0) {
                    z = 0;
                    hiveSpeedZ = 0;
                    var link = f.inputs().projectileLinkState();
                    if (link.z() == 0
                            && link.motionState() < EnemyProjectileCollision.LINK_MOTION_NON_INTERACTIVE
                            && RoomEntityCombatRules.overlapsLink(
                                    e, f.inputs().linkEntityX(), f.inputs().linkEntityY())) {
                        f.story().writeTradeSequenceExchanging(e.slot(), 0);
                        f.story().writeTradeSequenceItem(e.slot(), 6, true);
                        f.enemySpawns()
                                .spawnTradingItem(
                                        EntitySnapshots.withZ(e, 0),
                                        f.inputs().linkEntityX(),
                                        f.inputs().linkEntityY());
                        return remove(f, e.slot());
                    }
                }
                f.slotFrame().updated(EntitySnapshots.withZ(e, z));
            }
            default -> {
                /* Swarm is out. Wait for Tarin to leave. */
            }
        }
        return true;
    }

    private boolean spawnBee(EntityFrameExecution f, RoomEntity e, int index) {
        int child = f.enemySpawns().spawnPuzzleActor(ENTITY_HONEYCOMB, e.x(), e.y(), 0);
        if (child < 0) return false;
        bees[child] = new Bee(index);
        f.slot().setPhysicsFlags(child, 0xC1);
        f.slot().setHitboxFlags(child, 0);
        return true;
    }

    private boolean advanceBee(EntityFrameExecution f, RoomEntity e, Bee b) {
        int frame = f.inputs().frame();
        if (!b.chasing) {
            if ((frame & 1) == 0) {
                b.vx += b.ax;
                if (Math.abs(b.vx) == 16) b.ax = -b.ax;
                b.vy += b.ay;
                if (Math.abs(b.vy) == 11) b.ay = -b.ay;
            }
            b.chasing = swarm;
        } else {
            TradeNpcSupport.jingle(f, e, 0x22);
            if (tarinSlot < 0) return remove(f, e.slot());
            if ((frame & 7) == b.index) {
                var target = f.entityAt(tarinSlot);
                int offset = tarinDirection * 6 + b.index;
                int x = target.x() + rom.u8(RomSymbols.Data_007_4DF5.plus(offset));
                int y = target.y() + rom.u8(RomSymbols.Data_007_4E0D.plus(offset));
                int vector = RomVectorMath.vectorTowardsLink(e.x(), e.y(), 0, x & 255, y & 255, 0x24);
                b.vx = (byte) vector;
                b.vy = (byte) (vector >> 8);
            }
        }
        f.slotFrame().updated(move(e, b.vx, b.vy));
        return true;
    }

    private RoomEntity move(RoomEntity e, int vx, int vy) {
        return e.withPosition(
                addSpeedToPosition(e.x(), vx, fractionX, e.slot()), addSpeedToPosition(e.y(), vy, fractionY, e.slot()));
    }

    private static boolean remove(EntityFrameExecution f, int slot) {
        f.lifecycle().disableEntityWithoutPersistence(slot);
        return false;
    }
}
