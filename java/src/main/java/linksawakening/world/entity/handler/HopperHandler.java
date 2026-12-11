package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_BOMB;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_FLYING_HOPPER_BOMBS;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_HOPPER;

import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntityMotionMath;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.RoomObjectChange;

/** The shared flying, detonation and ground-hop states at $36:5FA2. */
final class HopperHandler {
    private static final int PICK_SPEED = 0;
    private static final int ACCELERATE = 1;
    private static final int SLOW_DOWN = 2;
    private static final int LOSE_WINGS = 3;
    private static final int HOP = 4;

    private final int[] state = new int[RoomEntity.SLOT_COUNT];
    private final int[] speedX = new int[RoomEntity.SLOT_COUNT];
    private final int[] speedY = new int[RoomEntity.SLOT_COUNT];
    private final int[] speedZ = new int[RoomEntity.SLOT_COUNT];
    private final int[] targetX = new int[RoomEntity.SLOT_COUNT];
    private final int[] targetY = new int[RoomEntity.SLOT_COUNT];
    private final int[] fractionX = new int[RoomEntity.SLOT_COUNT];
    private final int[] fractionY = new int[RoomEntity.SLOT_COUNT];
    private final int[] height = new int[RoomEntity.SLOT_COUNT];
    private final int[] fractionZ = new int[RoomEntity.SLOT_COUNT];

    static void install(EntityHandlerRegistry registry, Rom rom) {
        int[] speeds = rom.s8Table(RomSymbols.Data_036_60B3, 8);
        int[] tileX = rom.u8Table(RomSymbols.Data_020_486C, 4);
        int[] tileY = rom.u8Table(RomSymbols.Data_020_4870, 4);
        for (int type = ENTITY_FLYING_HOPPER_BOMBS; type <= ENTITY_HOPPER; type++) {
            registry.registerTick(type, EntityTickStage.PHASE_2_AFTER_RECOIL_APPLICATION, 4, frame -> frame.motion(
                            HopperHandler.class, HopperHandler::new)
                    .tick(frame, speeds, tileX, tileY));
        }
    }

    private boolean tick(EntityFrameExecution frame, int[] speeds, int[] tileX, int[] tileY) {
        var visit = frame.slotFrame();
        RoomEntity entity = visit.updated();
        int slot = entity.slot();
        if (visit.wasInitializing()) {
            boolean grounded = entity.type() == ENTITY_HOPPER;
            state[slot] = grounded ? LOSE_WINGS : PICK_SPEED;
            speedX[slot] = speedY[slot] = speedZ[slot] = 0;
            height[slot] = 0x10;
            fractionX[slot] = fractionY[slot] = fractionZ[slot] = 0;
            visit.updated(EntitySnapshots.withZ(entity.withSpriteVariant(grounded ? 0 : 4), 0x10));
            return true;
        }
        if (!frame.gates().handlerInteractive()) return true;

        entity = move(frame, entity);
        int variant = entity.spriteVariant();
        int age = frame.inputs().frame();
        var random = frame.inputs().randomByteSupplier();
        if (state[slot] < LOSE_WINGS) {
            if (frame.slot().flashCountdown(slot) != 0) {
                frame.slot().setHealthGroup(slot, 0);
                state[slot] = LOSE_WINGS;
            } else {
                frame.slot().setIgnoreHits(slot, 0);
                if ((age & 7) == 0) variant ^= 1;
            }
        }

        switch (state[slot]) {
            case PICK_SPEED -> {
                targetX[slot] = turnAtEdges(speeds[random.getAsInt() & 7], entity.x(), 0x10, 0x70);
                targetY[slot] = turnAtEdges(speeds[random.getAsInt() & 7], entity.y(), 0x20, 0x60);
                variant = (variant & ~2) | (targetX[slot] < 0 ? 0 : 2);
                state[slot] = ACCELERATE;
                fleeLink(frame, entity);
            }
            case ACCELERATE -> {
                if ((age & 1) != 0) {
                    speedX[slot] += Integer.signum(targetX[slot] - speedX[slot]);
                    speedY[slot] += Integer.signum(targetY[slot] - speedY[slot]);
                    if (speedX[slot] == targetX[slot] && speedY[slot] == targetY[slot]) state[slot] = SLOW_DOWN;
                }
                fleeLink(frame, entity);
            }
            case SLOW_DOWN -> {
                if ((age & 1) != 0) {
                    speedX[slot] -= Integer.signum(speedX[slot]);
                    speedY[slot] -= Integer.signum(speedY[slot]);
                    if (speedX[slot] == 0 && speedY[slot] == 0) {
                        frame.slot().setTransitionCountdown(slot, 0x10);
                        state[slot] = PICK_SPEED;
                        boolean bombPlaced = frame.entities().stream()
                                .anyMatch(e -> e.loaded()
                                        && e.type() == ENTITY_BOMB
                                        && frame.bombInteractions().bombOrigin(e.slot()) == 0);
                        if (!bombPlaced && (random.getAsInt() & 3) == 0) {
                            int bomb = frame.enemySpawns()
                                    .spawnEnemyBomb(entity.x(), entity.y(), entity.z(), 0x48, 0, 0, 8);
                            if (bomb >= 0)
                                frame.slot()
                                        .setOptions1Override(
                                                bomb, frame.slotProperties().options1(bomb) & ~1);
                        }
                    }
                }
                fleeLink(frame, entity);
            }
            case LOSE_WINGS -> {
                speedX[slot] = speedY[slot] = 0;
                frame.slot().setIgnoreHits(slot, 0);
                state[slot] = HOP;
                variant = 0;
            }
            case HOP -> {
                int vz = --speedZ[slot];
                int z = EntityMotionMath.addFallingSpeedToPosition(height[slot], vz, fractionZ, slot);
                height[slot] = z;
                entity = EntitySnapshots.withZ(entity, Math.max(0, (byte) z));
                if ((z & 0x80) != 0 && vz < 0) {
                    speedX[slot] = (random.getAsInt() & 1) == 0 ? 4 : -4;
                    speedY[slot] = (random.getAsInt() & 1) == 0 ? 3 : -3;
                    speedZ[slot] = 0x14;
                    variant = speedX[slot] < 0 ? 0 : 2;
                    TradeNpcSupport.jingle(frame, entity, 0x0D);
                    wearFloorTile(frame, entity, variant >>> 1, tileX, tileY);
                }
            }
            default -> throw new IllegalStateException("Invalid Hopper state");
        }
        visit.updated(entity.withSpriteVariant(variant));
        return true;
    }

    private RoomEntity move(EntityFrameExecution frame, RoomEntity entity) {
        int slot = entity.slot();
        int x = EntityMotionMath.addFallingSpeedToPosition(entity.x(), speedX[slot], fractionX, slot);
        int y = EntityMotionMath.addFallingSpeedToPosition(entity.y(), speedY[slot], fractionY, slot);
        // $36:5FBF temporarily sets ignore-hits for the background probe.
        var collision = frame.inputs().hinoxBackgroundInteraction();
        int age = frame.inputs().frame();
        if (speedX[slot] != 0
                && collision
                        .probeOrNone(entity, speedX[slot] < 0 ? 1 : 0, x, y, 1, age)
                        .blocked()) {
            x = entity.x();
        }
        if (speedY[slot] != 0
                && collision
                        .probeOrNone(entity, speedY[slot] < 0 ? 2 : 3, x, y, 1, age)
                        .blocked()) {
            y = entity.y();
        }
        return entity.withPosition(x, y);
    }

    private void fleeLink(EntityFrameExecution frame, RoomEntity entity) {
        int dx = (byte) (frame.inputs().linkEntityX() - entity.x());
        int dy = (byte) (frame.inputs().linkEntityY() - entity.y());
        if (Math.abs(dx) >= 0x10 || Math.abs(dy) >= 0x10) return;
        int slot = entity.slot();
        speedX[slot] = 0x10;
        speedY[slot] = dy < 0 ? -0x10 : 0x10;
        state[slot] = SLOW_DOWN;
    }

    private static int turnAtEdges(int speed, int position, int low, int high) {
        if ((position < low && speed < 0) || (position >= high && speed > 0)) return -speed;
        return speed;
    }

    private static void wearFloorTile(
            EntityFrameExecution frame, RoomEntity entity, int direction, int[] tileX, int[] tileY) {
        int x = (entity.x() + tileX[direction] - 8) & 0xF0;
        int y = (entity.y() + tileY[direction] - 16) & 0xF0;
        var tile = frame.background().objectQuery().sampleOrAbsent(entity.withPosition(x + 8, y + 16));
        int object = tile.objectId();
        if (object >= 0x53 && object <= 0x55) {
            frame.emit(new RoomObjectChange(y | (x >>> 4), object == 0x55 ? 0xAE : object + 1));
        }
    }
}
