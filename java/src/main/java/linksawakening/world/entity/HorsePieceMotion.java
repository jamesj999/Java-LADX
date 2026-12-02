package linksawakening.world.entity;

import static linksawakening.world.entity.EntityMotionMath.unsignedByteAbs;

import linksawakening.world.entity.event.EntityCombatEvent;

/** Bank $07 horse-piece handler and bank $14 throw setup. */
public final class HorsePieceMotion {
    private static final int TYPE = EntityRomConstants.ENTITY_HORSE_PIECE;
    private static final int[] DIRECTION = {2, 6, 0, 4};
    private static final int[] BOUNCE_X = {0, 12, 16, 12, 0, -12, -16, -12};
    private static final int[] BOUNCE_Y = {-16, -12, 0, 12, 16, 12, 0, -12};
    private static final int[] LANDING_VARIANT = {0, 1, 4, 0};

    private enum Phase {
        READY,
        RELEASED,
        TUMBLING,
        WAITING,
        FINISHED
    }

    private final Piece[] pieces = new Piece[RoomEntity.SLOT_COUNT];

    public static void install(EntityHandlerRegistry registry) {
        var motion = registry.motion(HorsePieceMotion.class, HorsePieceMotion::new);
        registry.registerTick(TYPE, EntityTickStage.PHASE_5_BEFORE_COMMIT, 0, motion::advance);
    }

    void launch(int slot, int direction) {
        Piece piece = pieces[slot];
        piece.phase = Phase.RELEASED;
        piece.direction = DIRECTION[direction];
        piece.vx = Integer.signum(BOUNCE_X[piece.direction]) * 48;
        piece.vy = Integer.signum(BOUNCE_Y[piece.direction]) * 48;
        piece.vz = 4;
    }

    private boolean advance(EntityFrameExecution frame) {
        if (!frame.gates().handlerInteractive()) return true;
        RoomEntity entity = frame.slotFrame().updated();
        int slot = entity.slot();
        Piece piece = pieces[slot];
        if (piece == null) pieces[slot] = piece = new Piece();
        if (piece.phase == Phase.RELEASED) {
            piece.countdown = 0x30 + (frame.inputs().randomByteSupplier().getAsInt() & 31);
            piece.phase = Phase.TUMBLING;
            return true;
        }

        Phase startingPhase = piece.phase;
        entity = move(frame, piece, entity);
        if (startingPhase == Phase.WAITING && entity.sourceLoadOrder() == 0) {
            checkPair(frame, entity, piece);
        }
        if (startingPhase == Phase.FINISHED && piece.countdown > 0 && --piece.countdown == 1) {
            entity = EntitySnapshots.withVariant(entity, 1);
        }
        frame.slotFrame().updated(entity);
        if ((piece.phase == Phase.READY || piece.phase == Phase.FINISHED)
                && frame.gates().handlerLinkCollisionEnabled()
                && frame.linkState().braceletPressed()
                && frame.link().linkAttackStepAnimationCountdown() == 0
                && frame.inputs().linkZ() == 0
                // CheckLinkCollisionWithEnemy uses HitboxPositions._00.
                && unsignedByteAbs(entity.x() - frame.inputs().linkEntityX()) < 9
                && unsignedByteAbs(entity.y() - entity.z() - frame.inputs().linkEntityY()) < 9
                && frame.liftThrow().beginLift(slot, frame.inputs().romLinkDirection())) {
            frame.emit(new EntityCombatEvent(slot, TYPE, 0, false, EntityCombatEvent.SoundChannel.WAVE, 2));
            return false;
        }
        return true;
    }

    private RoomEntity move(EntityFrameExecution frame, Piece piece, RoomEntity entity) {
        piece.xFraction += piece.vx;
        piece.yFraction += piece.vy;
        piece.zFraction += piece.vz;
        int x = (entity.x() + (piece.xFraction >> 4)) & 255;
        int y = (entity.y() + (piece.yFraction >> 4)) & 255;
        int z = entity.z() + (piece.zFraction >> 4);
        piece.xFraction &= 15;
        piece.yFraction &= 15;
        piece.zFraction &= 15;
        int fallingSpeed = piece.vz -= 2;
        boolean onFloor = z <= 0;
        if (onFloor) {
            z = 0;
            piece.vz = ~(fallingSpeed >> 1);
            if (piece.vz < 7) piece.vz = 0;
        }

        var walls = frame.background().interaction();
        RoomEntity elevated = EntitySnapshots.withMotion(
                entity, x, y, entity.spriteVariant(), entity.entityFlipAttribute(), z, -1, false);
        int clock = frame.inputs().frame();
        boolean blockedX = piece.vx != 0
                && walls.probeOrNone(elevated, piece.vx > 0 ? 0 : 1, x, y, 0, clock)
                        .blocked();
        if (blockedX) x = entity.x();
        boolean blockedY = piece.vy != 0
                && walls.probeOrNone(elevated, piece.vy > 0 ? 3 : 2, x, y, 0, clock)
                        .blocked();
        if (blockedY) y = entity.y();

        int variant = entity.spriteVariant();
        if (piece.phase == Phase.TUMBLING) {
            if (--piece.countdown == 0) {
                piece.vx = piece.vy = 0;
                piece.phase = Phase.WAITING;
                variant = LANDING_VARIANT[frame.inputs().randomByteSupplier().getAsInt() & 3];
            } else {
                if ((piece.countdown & 7) == 0) variant = (variant + 1) & 3;
                if (onFloor) {
                    frame.playerCommands().clearThrownDirection(entity.slot());
                    if (fallingSpeed < -4 || (clock & 7) == 0) {
                        int turn = (frame.inputs().randomByteSupplier().getAsInt() & 1) == 0 ? 1 : -1;
                        piece.direction = (piece.direction + turn) & 7;
                        piece.vx = BOUNCE_X[piece.direction];
                        piece.vy = BOUNCE_Y[piece.direction];
                    }
                }
                if (blockedX || blockedY) {
                    piece.direction ^= 4;
                    piece.countdown >>= 1;
                    // Countdown zero settles on the following tick.
                    piece.countdown = Math.max(piece.countdown, 1);
                    piece.vx = -piece.vx >> 1;
                    piece.vy = -piece.vy >> 1;
                    frame.playerCommands().clearThrownDirection(entity.slot());
                }
            }
        }
        return EntitySnapshots.withMotion(entity, x, y, variant, entity.entityFlipAttribute(), z, -1, false);
    }

    private void checkPair(EntityFrameExecution frame, RoomEntity first, Piece piece) {
        for (int slot = 0; slot < frame.slots().size(); slot++) {
            RoomEntity second = frame.slots().get(slot);
            Piece other = pieces[slot];
            if (!second.loaded()
                    || second.type() != TYPE
                    || second.sourceLoadOrder() == 0
                    || other == null
                    || other.phase != Phase.WAITING) continue;

            piece.phase = other.phase = Phase.FINISHED;
            if (first.spriteVariant() == 0 && second.spriteVariant() == 0) {
                frame.roomVariables().setRoomEventResolved(true);
            } else {
                piece.countdown = other.countdown = 0x40;
                frame.emit(new EntityCombatEvent(
                        first.slot(), TYPE, 0, false, EntityCombatEvent.SoundChannel.JINGLE, 0x1D));
            }
            return;
        }
    }

    private static final class Piece {
        private Phase phase = Phase.READY;
        private int vx, vy, vz;
        private int xFraction, yFraction, zFraction;
        private int direction, countdown;
    }
}
