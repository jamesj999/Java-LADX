package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_BOW_WOW;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_KIKI_THE_MONKEY;
import static linksawakening.world.entity.motion.RomVectorMath.addSpeedToPosition;

import java.util.ArrayList;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.KikiBridgePlank;
import linksawakening.world.entity.event.LinkMotionBlockRequest;
import linksawakening.world.entity.motion.RomVectorMath;

/** Kiki and the seven summoned builders ($07:5842–5BEF). One controller per room runtime. */
final class KikiHandler {
    private static final int TYPE = ENTITY_KIKI_THE_MONKEY;
    private final int[] startX, startY, goalX, goalY, plankY;
    private final EntitySpriteDefinition sprites;
    private final Monkey[] monkeys = new Monkey[RoomEntity.SLOT_COUNT];
    private final int[] fractionX = new int[RoomEntity.SLOT_COUNT];
    private final int[] fractionY = new int[RoomEntity.SLOT_COUNT];
    private final int[] fractionZ = new int[RoomEntity.SLOT_COUNT];
    private int helpers, planks;
    private boolean finished;

    private static final class Monkey {
        private int state, pose, direction, vx, vy, vz, arrivalTimer, index;
    }

    private KikiHandler(Rom rom, EntityFrameExecution f) {
        goalX = rom.u8Table(new RomAddress(7, 0x5978), 7);
        goalY = rom.u8Table(new RomAddress(7, 0x597F), 7);
        startX = rom.u8Table(new RomAddress(7, 0x5986), 7);
        startY = rom.u8Table(new RomAddress(7, 0x598D), 7);
        plankY = rom.u8Table(new RomAddress(7, 0x5994), 3);
        var poses = new ArrayList<TradeNpcSprites>();
        var bananas = f.sprites().decodePair(TYPE, 7, 0x594D, 1);
        for (int dir = 0; dir < 2; dir++) {
            var body = f.sprites().decodePair(TYPE, 7, dir == 0 ? 0x582E : 0x581A, 5);
            for (int pose = 0; pose < 5; pose++) poses.add(new TradeNpcSprites().pair(body, pose, 0, 0));
            poses.add(new TradeNpcSprites()
                    .pair(body, 3, 0, 0)
                    .pair(bananas, 0, -14, 0, EntitySpriteDefinition.DynamicSprite.TileSource.GPU));
        }
        sprites = TradeNpcSprites.definition(TYPE, 7, 0x581A, poses);
    }

    static void install(EntityHandlerRegistry registry, Rom rom) {
        registry.registerTick(TYPE, EntityTickStage.PHASE_4_BEFORE_FOLLOWER, f -> f.motion(
                        KikiHandler.class, () -> new KikiHandler(rom, f))
                .tick(f));
    }

    private boolean tick(EntityFrameExecution f) {
        var sf = f.slotFrame();
        sf.applyGenericGroundInteraction(false);
        if (sf.status() != EntityStatus.ACTIVE) return true;
        var e = sf.updated();
        int slot = e.slot();
        if ((f.roomInspection().entityRoomStatus() & 0x10) != 0) return remove(f, slot);
        if (monkeys[slot] == null) monkeys[slot] = new Monkey();
        var m = monkeys[slot];
        e = f.sprites().present(e, sprites, m.direction * 6 + m.pose);
        sf.updated(e);
        if (m.state >= 2 && m.state <= 4) f.emit(new LinkMotionBlockRequest(slot));
        if (!f.gates().handlerInteractive() || f.link().dialogActive()) return true;
        int z = addSpeedToPosition(e.z(), m.vz, fractionZ, slot);
        m.vz -= 2;
        boolean landed = (byte) z < 0;
        if (landed) {
            z = 0;
            m.vz = 0;
        }
        e = EntitySnapshots.withZ(e, z);
        sf.updated(e);
        int timer = f.slot().transitionCountdown(slot);
        switch (m.state) {
            case 0 -> {
                if (f.roomInspection().bowWowState() == 1) {
                    if (f.slot().flashCountdown(slot) > 0
                            || (RomVectorMath.withinWindow(f.inputs().linkEntityX() - e.x(), 24)
                                    && RomVectorMath.withinWindow(f.inputs().linkEntityY() - e.y(), 24))) {
                        TradeNpcSupport.dialog(f, 0x160);
                        f.slot().setTransitionCountdown(slot, 16);
                        m.state = 5;
                    }
                    break;
                }
                TradeNpcSupport.pushLinkOut(f, e);
                if (TradeNpcSupport.talkRequested(f, e)) {
                    boolean offer = f.story().tradeSequenceItem() == 4;
                    TradeNpcSupport.dialog(f, offer ? 0x165 : 0x161);
                    if (offer) m.state = 1;
                }
                idle(f, m);
            }
            case 1 -> {
                if (f.dialogSelection() != 0) {
                    TradeNpcSupport.dialog(f, 0x161);
                    m.state = 0;
                } else {
                    f.slot().setTransitionCountdown(slot, 16);
                    m.state = 2;
                }
            }
            case 2 -> {
                if (timer == 0) {
                    f.slot().setTransitionCountdown(slot, 128);
                    TradeNpcSupport.jingle(f, e, 1);
                    m.pose = 5;
                    m.state = 3;
                }
            }
            case 3 -> {
                if (timer == 16) TradeNpcSupport.dialog(f, 0x162);
                if (timer == 0) {
                    f.requestMusic(0x36);
                    f.slot().setSlowTransitionCountdown(slot, 128);
                    f.slot().setSlowTimerInitialized(slot, true);
                    m.pose = 3;
                    m.state = 4;
                }
            }
            case 4 -> buildBridge(f, e, m);
            case 5 -> {
                idle(f, m);
                if (timer != 0) {
                    if (finished) m.pose = 4;
                    break;
                }
                if (finished) {
                    m.vz = 16 + (f.inputs().randomByteSupplier().getAsInt() & 15);
                    m.vx = (m.vz & 1) == 0 ? 16 : -16;
                    m.vy = -16;
                } else {
                    for (int i = 0; i < RoomEntity.SLOT_COUNT; i++) {
                        var dog = f.entityAt(i);
                        if (dog != null && dog.type() == ENTITY_BOW_WOW && dog.status() == EntityStatus.ACTIVE) {
                            aim(m, e, dog.x(), dog.y(), 20);
                            break;
                        }
                    }
                    m.vz = 24;
                }
                m.direction = m.vx < 0 ? 1 : 0;
                m.state = 6;
            }
            case 6 -> {
                if (e.y() < 8) return remove(f, slot);
                move(f, m, e);
                if (landed) {
                    int pause = finished
                            ? 16
                            : 48 + (f.inputs().randomByteSupplier().getAsInt() & 63);
                    f.slot().setTransitionCountdown(slot, pause);
                    m.state = 5;
                }
                m.pose = 3;
            }
            case 7 -> {
                if (timer == 0) {
                    int speed = finished || m.arrivalTimer > 0 ? 16 : 8;
                    aim(m, e, goalX[m.index], goalY[m.index], speed);
                    if (finished) {
                        if (e.y() >= 0x90) return remove(f, slot);
                        m.vx = -m.vx;
                        m.vy = -m.vy;
                    }
                    m.direction = m.vx < 0 ? 1 : 0;
                    m.vz = speed;
                    m.state = 8;
                }
                m.pose = m.vy < 0 ? 4 : 2;
            }
            case 8 -> {
                move(f, m, e);
                m.pose = 3;
                if (landed) {
                    f.slot().setTransitionCountdown(slot, 8);
                    m.state = 7;
                }
            }
            default -> throw new IllegalStateException();
        }
        if (m.arrivalTimer > 0) m.arrivalTimer--;
        return true;
    }

    private void buildBridge(EntityFrameExecution f, RoomEntity e, Monkey m) {
        int slot = e.slot();
        int frame = f.inputs().frame();
        idle(f, m);
        int slow = f.slot().slowTransitionCountdown(slot);
        if (slow == 0) {
            TradeNpcSupport.jingle(f, e, 2);
            f.story().orOverworldRoomStatus(slot, 0x7B, 0x10);
            f.story().writeTradeSequenceExchanging(slot, 1);
            TradeNpcSupport.dialog(f, 0x163);
            finished = true;
            m.state = 5;
            return;
        }
        if (slow == 1 && f.story().tradeSequenceItem() != 5) f.story().writeTradeSequenceItem(slot, 5, true);
        if ((frame & 31) == 0 && helpers < startX.length) {
            int child = f.enemySpawns().spawnPuzzleActor(TYPE, startX[helpers], startY[helpers], 0);
            if (child >= 0) {
                Monkey builder = new Monkey();
                builder.state = 7;
                builder.index = helpers++;
                builder.arrivalTimer = 128;
                monkeys[child] = builder;
            }
        }
        if (slow < 64 && (frame & 63) == 0 && planks < plankY.length)
            f.emit(new KikiBridgePlank(plankY[planks++] >> 4));
    }

    private static void idle(EntityFrameExecution f, Monkey m) {
        m.pose = (f.inputs().frame() >> 3) & 1;
        if ((f.inputs().frame() & 31) == 0 && (f.inputs().randomByteSupplier().getAsInt() & 1) == 0) m.direction ^= 1;
    }

    private static void aim(Monkey m, RoomEntity e, int x, int y, int speed) {
        int vector = RomVectorMath.vectorTowardsLink(e.x(), e.y(), e.z(), x, y, speed);
        m.vx = (byte) vector;
        m.vy = (byte) (vector >> 8);
    }

    private void move(EntityFrameExecution f, Monkey m, RoomEntity e) {
        f.slotFrame()
                .updated(e.withPosition(
                        addSpeedToPosition(e.x(), m.vx, fractionX, e.slot()),
                        addSpeedToPosition(e.y(), m.vy, fractionY, e.slot())));
    }

    private static boolean remove(EntityFrameExecution f, int slot) {
        f.lifecycle().disableEntityWithoutPersistence(slot);
        return false;
    }
}
