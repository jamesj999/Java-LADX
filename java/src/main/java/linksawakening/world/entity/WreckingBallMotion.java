package linksawakening.world.entity;

import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.entity.event.LinkMotionBlockRequest;
import linksawakening.world.entity.event.ScreenShakeRequest;

/** Bank 7 ball and pillar handlers. Each room runtime owns a single ball and at most one pillar. */
public final class WreckingBallMotion {
    private int vx, vy, vz;
    private int fractionX, fractionY, fractionZ;
    private boolean thrown;
    private PillarPhase pillarPhase = PillarPhase.INTACT;
    private boolean finalPillar;
    private PillarEvent pillarEvent = PillarEvent.NONE;
    // Visual draws are room-local so slot availability cannot shift enemy movement RNG.
    private final RomRandomByteSource effectRandom = new RomRandomByteSource();
    private final Debris[] debris = new Debris[RoomEntity.SLOT_COUNT];

    private enum PillarPhase {
        INTACT,
        SHAKING,
        BREAKING,
        BEFORE_CUTSCENE,
        AFTER_CUTSCENE
    }

    public enum PillarEvent {
        NONE,
        BROKEN,
        START_COLLAPSE,
        FINISH_COLLAPSE
    }

    public void setFinalPillar(boolean finalPillar) {
        this.finalPillar = finalPillar;
    }

    public PillarEvent consumePillarEvent() {
        var event = pillarEvent;
        pillarEvent = PillarEvent.NONE;
        return event;
    }

    public static void install(EntityHandlerRegistry registry) {
        var puzzle = registry.motion(WreckingBallMotion.class, WreckingBallMotion::new);
        registry.registerTick(0xA8, EntityTickStage.PHASE_5_BEFORE_COMMIT, 0, puzzle::advanceBall);
        registry.registerTick(0xA7, EntityTickStage.PHASE_1_AFTER_STATUS_TIMERS, puzzle::advancePillarEffect);
        registry.registerTick(0xA7, EntityTickStage.PHASE_5_BEFORE_COMMIT, 0, puzzle::advancePillar);
    }

    void launch(int direction) {
        vx = direction == 0 ? 0x30 : direction == 1 ? -0x30 : 0;
        vy = direction == 3 ? 0x30 : direction == 2 ? -0x30 : 0;
        vz = 4;
        fractionX = fractionY = fractionZ = 0;
        thrown = true;
    }

    private boolean advanceBall(EntityFrameExecution frame) {
        if (!frame.gates().handlerInteractive()) return true;
        RoomEntity ball = frame.slotFrame().updated();
        // $07:6093 arms the pit branch before applying background interaction.
        frame.slot().setIgnoreHits(ball.slot(), 3);
        fractionX += vx;
        fractionY += vy;
        fractionZ += vz;
        int x = (ball.x() + (fractionX >> 4)) & 255;
        int y = (ball.y() + (fractionY >> 4)) & 255;
        int z = ball.z() + (fractionZ >> 4);
        fractionX &= 15;
        fractionY &= 15;
        fractionZ &= 15;
        vz -= 2;
        boolean landed = z < 0;
        if (landed) {
            z = 0;
            vz = ~(vz >> 1);
            if (vz < 7) vz = 0;
            else sound(frame, ball, EntityCombatEvent.SoundChannel.NOISE, 0x17);
            vx >>= 1;
            vy >>= 1;
        }
        var walls = frame.background().interaction();
        boolean blockedX = vx != 0
                && walls.probeOrNone(
                                ball,
                                vx > 0 ? 0 : 1,
                                x,
                                ball.y() + 3,
                                3,
                                frame.inputs().frame())
                        .blocked();
        boolean blockedY = vy != 0
                && walls.probeOrNone(
                                ball,
                                vy > 0 ? 3 : 2,
                                x,
                                y + 3,
                                3,
                                frame.inputs().frame())
                        .blocked();
        if (blockedX) x = ball.x();
        if (blockedY) y = ball.y();
        var moved = EntitySnapshots.withMotion(ball, x, y, 0, ball.entityFlipAttribute(), z, -1, false);
        frame.slotFrame().updated(moved);
        if (thrown) {
            var pillar = loadedPillar(frame);
            boolean hit = !landed
                    && !blockedX
                    && !blockedY
                    && pillar != null
                    && frame.slot().transitionCountdown(ball.slot()) == 0
                    && ((x - pillar.x() + 16) & 255) < 32
                    && ((y - z - pillar.y() + 24) & 255) < 40;
            if (hit || blockedX || blockedY) {
                vx = -vx >> 1;
                vy = -vy >> 1;
                sound(frame, ball, EntityCombatEvent.SoundChannel.JINGLE, hit ? 0x0B : 7);
            }
            if (hit) {
                sound(frame, ball, EntityCombatEvent.SoundChannel.NOISE, 0x25);
                frame.slot().setTransitionCountdown(ball.slot(), 16);
                if (pillarPhase == PillarPhase.INTACT) {
                    pillarPhase = PillarPhase.SHAKING;
                    frame.slot().setTransitionCountdown(pillar.slot(), 0x50);
                }
            }
            if (hit || landed || blockedX || blockedY) {
                thrown = false;
                frame.playerCommands().clearThrownDirection(ball.slot());
            } else {
                frame.liftThrow()
                        .collideThrownEntityWithEntities(moved, frame.inputs().frame(), vx & 255, vy & 255);
            }
        } else {
            if (z == 0) {
                vx -= Integer.signum(vx);
                vy -= Integer.signum(vy);
            }
            if (frame.gates().handlerLinkCollisionEnabled()
                    && frame.linkState().braceletPressed()
                    && frame.link().linkAttackStepAnimationCountdown() == 0
                    && Math.abs((byte) (moved.x() - frame.inputs().linkEntityX())) < 9
                    && Math.abs((byte) (moved.y() - moved.z() - frame.inputs().linkEntityY())) < 9
                    && frame.liftThrow().beginLift(ball.slot(), frame.inputs().romLinkDirection())) {
                sound(frame, ball, EntityCombatEvent.SoundChannel.WAVE, 2);
                return false;
            }
        }
        return true;
    }

    private boolean advancePillarEffect(EntityFrameExecution frame) {
        RoomEntity effect = frame.slotFrame().entity();
        if (effect.spriteDefinition().address() == RomSymbols.SmashablePillarDebrisSpriteVariants.address()) {
            advanceDebris(frame, effect);
            return false;
        }
        if (effect.spriteDefinition().address() != RomSymbols.SmashablePillarDustSpriteVariants.address()) return true;

        int countdown = frame.slot().transitionCountdown(effect.slot());
        if (countdown == 0) {
            frame.lifecycle().disableEntityWithoutPersistence(effect.slot());
        } else if (countdown == 4) {
            // $07:5F4D renders before changing variants at the ROM's countdown $04.
            frame.slots().replace(effect.slot(), EntitySnapshots.withVariant(effect, 1));
        }
        return false;
    }

    private static RoomEntity loadedPillar(EntityFrameExecution frame) {
        for (int slot = 0; slot < frame.slots().size(); slot++) {
            RoomEntity entity = frame.slots().get(slot);
            if (entity.loaded() && entity.type() == 0xA7 && entity.sourceLoadOrder() >= 0) return entity;
        }
        return null;
    }

    private boolean advancePillar(EntityFrameExecution frame) {
        RoomEntity pillar = frame.slotFrame().updated();
        if (pillar.sourceLoadOrder() < 0
                || pillarPhase == PillarPhase.INTACT
                || !frame.gates().handlerInteractive()) return true;

        if (pillarPhase == PillarPhase.BEFORE_CUTSCENE || pillarPhase == PillarPhase.AFTER_CUTSCENE) {
            return advanceFinalPillar(frame, pillar);
        }
        frame.emit(new LinkMotionBlockRequest(pillar.slot()));
        // State 1 hands off to the breaking handler on the next tick.
        if (pillarPhase == PillarPhase.SHAKING) {
            int countdown = frame.slot().transitionCountdown(pillar.slot());
            if (countdown == 0) pillarPhase = PillarPhase.BREAKING;
            else shake(frame, pillar, countdown);
            return true;
        }

        int clock = frame.inputs().frame();
        effectRandom.beginFrame(clock & 255, 0);
        shake(frame, pillar, clock);
        if ((clock & 31) == 0) {
            int variant = pillar.spriteVariant() + 1;
            if (variant == 5) {
                pillarEvent = PillarEvent.BROKEN;
                if (finalPillar) {
                    pillarPhase = PillarPhase.BEFORE_CUTSCENE;
                    frame.story().setScriptedInteractionLocked(true);
                    frame.slotFrame().updated(EntitySnapshots.withVariant(pillar, -1));
                    frame.slot().setTransitionCountdown(pillar.slot(), 0x20);
                    return true;
                }
                finishPillar(frame, pillar);
                return false;
            }
            frame.slotFrame().updated(EntitySnapshots.withVariant(pillar, variant));
            if ((effectRandom.getAsInt() & 3) != 0) {
                int slot = frame.playerSpawns().spawnPillarDebris(pillar, effectRandom);
                if (slot >= 0) debris[slot] = new Debris();
            }
        }
        if ((clock & 3) == 0) frame.playerSpawns().spawnPillarDust(pillar, effectRandom);
        return true;
    }

    private void advanceDebris(EntityFrameExecution frame, RoomEntity piece) {
        Debris motion = debris[piece.slot()];
        motion.x += motion.vx;
        motion.y += motion.vy;
        motion.z += motion.vz;
        int x = (piece.x() + (motion.x >> 4)) & 255;
        int y = (piece.y() + (motion.y >> 4)) & 255;
        int z = piece.z() + (motion.z >> 4);
        motion.x &= 15;
        motion.y &= 15;
        motion.z &= 15;
        motion.vz -= 2;

        int variant = piece.spriteVariant();
        if (z < 0) {
            if (motion.bounces == Debris.BOUNCE_SPEEDS.length) {
                debris[piece.slot()] = null;
                frame.lifecycle().disableEntityWithoutPersistence(piece.slot());
                return;
            }
            z = 0;
            motion.vz = Debris.BOUNCE_SPEEDS[motion.bounces++];
            effectRandom.beginFrame(frame.inputs().frame() & 255, 0);
            int direction = effectRandom.getAsInt() & 3;
            motion.vx = (direction & 1) == 0 ? 12 : -12;
            motion.vy = (direction & 2) == 0 ? -12 : 12;
            variant = direction & 1;
        }
        var moved = EntitySnapshots.withMotion(piece, x, y, variant, piece.entityFlipAttribute(), z, -1, false);
        frame.slots().replace(piece.slot(), moved);
    }

    // $07:5EC5 and $07:5EF2 on either side of the world screen's suspension.
    private boolean advanceFinalPillar(EntityFrameExecution frame, RoomEntity pillar) {
        int countdown = frame.slot().transitionCountdown(pillar.slot());
        if (pillarPhase == PillarPhase.AFTER_CUTSCENE && countdown == 0) {
            frame.story().setScriptedInteractionLocked(false);
            finishPillar(frame, pillar);
            pillarEvent = PillarEvent.FINISH_COLLAPSE;
            return false;
        }

        frame.emit(new LinkMotionBlockRequest(pillar.slot()));
        if (pillarPhase == PillarPhase.BEFORE_CUTSCENE) {
            if (countdown == 0) {
                pillarPhase = PillarPhase.AFTER_CUTSCENE;
                frame.slot().setTransitionCountdown(pillar.slot(), 0x20);
                pillarEvent = PillarEvent.START_COLLAPSE;
            } else {
                shake(frame, pillar, countdown);
            }
        }
        return true;
    }

    private static void finishPillar(EntityFrameExecution frame, RoomEntity pillar) {
        frame.lifecycle().requestRoomStatusMask(0x20);
        frame.lifecycle().disableEntityWithoutPersistence(pillar.slot());
    }

    private static void shake(EntityFrameExecution frame, RoomEntity pillar, int clock) {
        frame.emit(ScreenShakeRequest.horizontalFrame(pillar.slot(), (clock & 4) == 0 ? -1 : 1));
    }

    private static final class Debris {
        // SmashablePillarDebrisZSpeeds ($07:5F9F).
        private static final int[] BOUNCE_SPEEDS = {0x18, 0x10, 0x0C, 0x08};
        private int x, y, z;
        private int vx, vy, vz;
        private int bounces;
    }

    private static void sound(
            EntityFrameExecution frame, RoomEntity entity, EntityCombatEvent.SoundChannel channel, int id) {
        frame.emit(new EntityCombatEvent(entity.slot(), entity.type(), 0, false, channel, id));
    }
}
