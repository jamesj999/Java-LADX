package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_COLOR_GHOUL_BLUE;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_COLOR_GHOUL_RED;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_PHYSICS_GRABBABLE;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_PHYSICS_HARMLESS;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_PHYSICS_PROJECTILE_NOCLIP;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_PHYSICS_SHADOW;

import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntityMotionMath;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;

/** Color Ghouls pursue a captured position while underground, then surface and attack in place. */
final class ColorGhoulHandler {
    private static final int HIDDEN_FLAGS =
            ENTITY_PHYSICS_HARMLESS | ENTITY_PHYSICS_PROJECTILE_NOCLIP | ENTITY_PHYSICS_SHADOW;

    private final int[] state = new int[RoomEntity.SLOT_COUNT];
    private final int[] targetX = new int[RoomEntity.SLOT_COUNT];
    private final int[] targetY = new int[RoomEntity.SLOT_COUNT];
    private final int[] xFraction = new int[RoomEntity.SLOT_COUNT];
    private final int[] yFraction = new int[RoomEntity.SLOT_COUNT];
    private boolean roomEntered;

    static void install(EntityHandlerRegistry registry, Rom rom) {
        int[] speed = rom.u8Table(RomSymbols.Data_036_6424, 3);
        int[] attackDelay = rom.u8Table(RomSymbols.Data_036_64BA, 3);
        for (int type = ENTITY_COLOR_GHOUL_RED; type <= ENTITY_COLOR_GHOUL_BLUE; type++) {
            int color = type - ENTITY_COLOR_GHOUL_RED;
            registry.registerTick(type, EntityTickStage.PHASE_2_AFTER_RECOIL_APPLICATION, 4, frame -> frame.motion(
                            ColorGhoulHandler.class, ColorGhoulHandler::new)
                    .tick(frame, speed[color], attackDelay[color]));
        }
    }

    private boolean tick(EntityFrameExecution frame, int speed, int attackDelay) {
        var visit = frame.slotFrame();
        RoomEntity entity = visit.updated();
        int slot = entity.slot();
        if (visit.wasInitializing()) {
            state[slot] = 0;
            xFraction[slot] = 0;
            yFraction[slot] = 0;
            frame.slot().orPhysicsFlags(slot, HIDDEN_FLAGS);
            return true;
        }
        if (!frame.gates().handlerInteractive()) return true;
        int linkX = frame.inputs().linkEntityX();
        int linkY = frame.inputs().linkEntityY();
        // The shutter event sets wC190 when Link enters the room interior ($02:5E7B).
        roomEntered |= ((linkX - 0x11) & 0xFF) < 0x7E && ((linkY - 0x16) & 0xFF) < 0x5E;
        if (!roomEntered) return true;

        switch (state[slot]) {
            case 0 -> state[slot] = 1;
            case 1 -> {
                visit.updated(entity.withSpriteVariant(0));
                if (Math.abs((byte) (linkX - entity.x())) < 0x28 && Math.abs((byte) (linkY - entity.y())) < 0x28) {
                    targetX[slot] = linkX;
                    targetY[slot] = linkY;
                    state[slot] = 2;
                }
            }
            case 2 -> pursue(frame, entity, speed);
            case 3 -> {
                if (frame.slot().transitionCountdown(slot) != 0) return true;
                int variant = entity.spriteVariant() + 1;
                visit.updated(entity.withSpriteVariant(variant));
                boolean attacking = (variant & 3) == 3;
                frame.slot().setTransitionCountdown(slot, attacking ? 0x10 : 8);
                if (attacking) state[slot] = 4 + attackDelay;
            }
            case 11 -> {
                if (frame.slot().transitionCountdown(slot) != 0) return true;
                int variant = entity.spriteVariant() - 1;
                visit.updated(entity.withSpriteVariant(variant));
                frame.slot().setTransitionCountdown(slot, 8);
                if (variant == 0 || variant == 4) {
                    state[slot] = 1;
                    frame.slot().orPhysicsFlags(slot, HIDDEN_FLAGS);
                }
            }
            default -> {
                if (frame.slot().transitionCountdown(slot) != 0) return true;
                int variant = entity.spriteVariant() ^ 4;
                if (state[slot]++ >= 10) variant--;
                visit.updated(entity.withSpriteVariant(variant));
                frame.slot().setTransitionCountdown(slot, 8);
            }
        }
        return true;
    }

    private void pursue(EntityFrameExecution frame, RoomEntity entity, int speed) {
        int slot = entity.slot();
        int dx = (byte) (targetX[slot] - entity.x());
        int dy = (byte) (targetY[slot] - entity.y());
        int x = EntityMotionMath.addFallingSpeedToPosition(entity.x(), Integer.signum(dx) * speed, xFraction, slot);
        int y = EntityMotionMath.addFallingSpeedToPosition(entity.y(), Integer.signum(dy) * speed, yFraction, slot);
        var collision = frame.inputs().backgroundCollision();
        boolean blockedX = dx != 0 && collision.blocks(entity, dx < 0 ? 1 : 0, x, entity.y());
        boolean blockedY = dy != 0 && collision.blocks(entity, dy < 0 ? 2 : 3, x, y);
        RoomEntity moved = entity.withPosition(blockedX ? entity.x() : x, blockedY ? entity.y() : y);
        if (((dx | dy) & 0xFE) == 0) {
            int direction =
                    TradeNpcSupport.xDirectionToLink(moved, frame.inputs().linkEntityX()) ^ 1;
            moved = moved.withSpriteVariant(direction * 4 + 1);
            frame.slot().andPhysicsFlags(slot, 0x0F);
            frame.slot().setTransitionCountdown(slot, 8);
            state[slot] = 3;
        } else if (blockedX || blockedY) {
            frame.slot().andPhysicsFlags(slot, ~ENTITY_PHYSICS_GRABBABLE);
            state[slot] = 1;
        }
        frame.slotFrame().updated(moved);
    }
}
