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
    private boolean pillarCollapsing;

    public static void install(EntityHandlerRegistry registry) {
        var puzzle = registry.motion(WreckingBallMotion.class, WreckingBallMotion::new);
        registry.registerTick(0xA8, EntityTickStage.PHASE_5_BEFORE_COMMIT, 0, puzzle::advanceBall);
        registry.registerTick(0xA7, EntityTickStage.PHASE_1_AFTER_STATUS_TIMERS, WreckingBallMotion::advancePillarDust);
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
            var pillar = frame.roomInspection().firstLoadedEntityOfType(0xA7);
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
                if (!pillarCollapsing) {
                    pillarCollapsing = true;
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

    private static boolean advancePillarDust(EntityFrameExecution frame) {
        RoomEntity dust = frame.slotFrame().entity();
        if (dust.spriteDefinition().address() != RomSymbols.SmashablePillarDustSpriteVariants.address()) return true;

        int countdown = frame.slot().transitionCountdown(dust.slot());
        if (countdown == 0) {
            frame.lifecycle().disableEntityWithoutPersistence(dust.slot());
        } else if (countdown == 4) {
            // $07:5F4D renders before changing variants at the ROM's countdown $04.
            frame.slots().replace(dust.slot(), EntitySnapshots.withVariant(dust, 1));
        }
        return false;
    }

    private boolean advancePillar(EntityFrameExecution frame) {
        RoomEntity pillar = frame.slotFrame().updated();
        int countdown = frame.slot().transitionCountdown(pillar.slot());
        if (!pillarCollapsing || !frame.gates().handlerInteractive()) return true;
        frame.emit(new LinkMotionBlockRequest(pillar.slot()));
        int clock = countdown == 0 ? frame.inputs().frame() : countdown;
        frame.emit(ScreenShakeRequest.horizontalFrame(pillar.slot(), (clock & 4) == 0 ? -1 : 1));
        if (countdown == 0 && (clock & 31) == 0) {
            int variant = pillar.spriteVariant() + 1;
            if (variant == 5) {
                frame.lifecycle().requestRoomStatusMask(0x20);
                frame.lifecycle().disableEntityWithoutPersistence(pillar.slot());
                return false;
            }
            frame.slotFrame().updated(EntitySnapshots.withVariant(pillar, variant));
        }
        return true;
    }

    private static void sound(
            EntityFrameExecution frame, RoomEntity entity, EntityCombatEvent.SoundChannel channel, int id) {
        frame.emit(new EntityCombatEvent(entity.slot(), entity.type(), 0, false, channel, id));
    }
}
