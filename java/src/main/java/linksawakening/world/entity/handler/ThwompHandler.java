package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityMotionMath.sideViewPlatformOverlapsLink;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_THWOMP;

import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.entity.event.EntityProjectileEvent;
import linksawakening.world.entity.event.ScreenShakeRequest;
import linksawakening.world.entity.event.SideViewPlatformLinkRequest;
import linksawakening.world.entity.motion.EnemyRecoilMotion;
import linksawakening.world.entity.motion.ThwompMotion;

/** The falling side-view Thwomp at $19:57B4. */
final class ThwompHandler {
    static void install(EntityHandlerRegistry registry) {
        registry.registerTick(ENTITY_THWOMP, EntityTickStage.PHASE_2_BEFORE_RECOIL, 0, ThwompHandler::tick);
    }

    private static boolean tick(EntityFrameExecution frame) {
        var slotFrame = frame.slotFrame();
        if (slotFrame.status() != EntityStatus.ACTIVE || !frame.gates().handlerInteractive()) return true;

        var entity = slotFrame.entity();
        int slot = entity.slot();
        var input = frame.inputs();
        var motion = frame.motion(ThwompMotion.class, ThwompMotion::new).slot(slot);
        int countdown = frame.slot().transitionCountdown(slot);
        int y = entity.y();
        int variant = entity.spriteVariant();
        if (motion.phase == ThwompMotion.Phase.WAITING) {
            motion.homeY = y;
            int dx = input.linkEntityX() - entity.x();
            if (countdown == 0 && dx >= -16 && dx < 32) {
                motion.speed = 0;
                motion.phase = ThwompMotion.Phase.FALLING;
                variant = 0;
                frame.emit(
                        new EntityCombatEvent(slot, entity.type(), 0, false, EntityCombatEvent.SoundChannel.JINGLE, 8));
            }
        } else if (motion.phase == ThwompMotion.Phase.FALLING) {
            y += motion.step();
            if (motion.speed < 0x70) motion.speed += 3;
            // $5854 samples the background with both active and stored Y offset by 16.
            if (input.backgroundCollision().blocks(entity, 3, entity.x(), y + 16)) {
                y = entity.y();
                motion.phase = ThwompMotion.Phase.RETURNING;
                frame.slot().setTransitionCountdown(slot, 0x30);
                frame.emit(new ScreenShakeRequest(slot, 0x30, 4));
                frame.emit(new EntityCombatEvent(
                        slot, entity.type(), 0, false, EntityCombatEvent.SoundChannel.NOISE, 0x0C));
            }
        } else if (countdown == 0) {
            if (y == motion.homeY) {
                motion.phase = ThwompMotion.Phase.WAITING;
                frame.slot().setTransitionCountdown(slot, 0x20);
            } else {
                motion.speed = -8;
                y += motion.step();
            }
        }
        // $58A2 tests the pre-movement hitbox.
        var link = input.projectileLinkState();
        if (frame.gates().handlerLinkCollisionEnabled()
                && sideViewPlatformOverlapsLink(entity, input.linkEntityX(), input.linkEntityY())) {
            if (input.linkEntityY() < entity.y() - 8) {
                if ((frame.link().currentLinkSpeedY() & 0x80) == 0) {
                    frame.emit(new SideViewPlatformLinkRequest(slot, 0, y - 16, 2, true, false));
                }
            } else if (link != null && link.invincibilityCounter() == 0 && !link.ignoringContactCollisions()) {
                var recoil = EnemyRecoilMotion.vectorTowardsLink(
                        entity.x(), entity.y(), 0, input.linkEntityX(), input.linkEntityY(), 0x10);
                input.projectileEvents()
                        .add(EntityProjectileEvent.builder(slot, entity.type(), EntityProjectileEvent.Kind.LINK_DAMAGE)
                                .linkDamage(4)
                                .soundChannel(EntityProjectileEvent.SoundChannel.WAVE)
                                .soundId(3)
                                .linkSpeedX(recoil.x() & 255)
                                .linkSpeedY(recoil.y() & 255)
                                .linkIgnoreCollisionCountdown(0x10)
                                .build());
            }
        }
        slotFrame.updated(EntitySnapshots.withPositionAndVariant(entity, entity.x(), y, variant));
        return true;
    }
}
