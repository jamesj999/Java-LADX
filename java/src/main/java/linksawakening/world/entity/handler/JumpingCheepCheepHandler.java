package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_CHEEP_CHEEP_JUMPING;

import linksawakening.vfx.TransientVfxType;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.entity.event.TransientVfxRequest;
import linksawakening.world.entity.motion.JumpingCheepCheepMotion;

/** Bank $19:6BC7, used in Catfish's Maw side-view rooms A6 and A7. */
final class JumpingCheepCheepHandler {
    static void install(EntityHandlerRegistry registry) {
        registry.registerInitializer(ENTITY_CHEEP_CHEEP_JUMPING, (entity, random) -> registry.motion(
                        JumpingCheepCheepMotion.class, JumpingCheepCheepMotion::new)
                .initialize(entity.slot()));
        registry.registerTick(
                ENTITY_CHEEP_CHEEP_JUMPING, EntityTickStage.PHASE_3_AFTER_LASER, 17, JumpingCheepCheepHandler::tick);
    }

    private static boolean tick(EntityFrameExecution frame) {
        var slotFrame = frame.slotFrame();
        slotFrame.applyGenericGroundInteraction(false);
        if (slotFrame.status() != EntityStatus.ACTIVE
                || slotFrame.wasInitializing()
                || !frame.gates().handlerLinkCollisionEnabled()
                || slotFrame.ignoreHitsBeforeRecoil() != 0) {
            return true;
        }

        var entity = slotFrame.updated();
        int slot = entity.slot();
        var fish = frame.motion(JumpingCheepCheepMotion.class, JumpingCheepCheepMotion::new)
                .fish(slot);
        var random = frame.inputs().randomByteSupplier();
        int countdown = frame.slot().transitionCountdown(slot);
        int x = entity.x();
        int y = entity.y();
        int variant = fish.state == 5
                ? entity.spriteVariant()
                : ((frame.inputs().frame() >> 3) & 1) | (fish.speedX < 0 ? 2 : 0);
        int flip = fish.state == 5 ? 0x40 : 0;
        boolean applyGround = false;
        if (fish.turnCountdown > 0) fish.turnCountdown--;

        switch (fish.state) {
            case 0 -> {
                fish.surfaceY = y;
                fish.state = 1;
            }
            case 1 -> {
                frame.slot().setTransitionCountdown(slot, 0x30 + (random.getAsInt() & 0x7F));
                fish.speedX = (random.getAsInt() & 1) == 0 ? -12 : 12;
                fish.state = 2;
            }
            case 2 -> {
                if (countdown == 0) {
                    fish.speedY = -44;
                    fish.state = 3;
                    frame.emit(new TransientVfxRequest(TransientVfxType.WATER_SPLASH, x, (y - 8) & 255));
                    frame.emit(new EntityCombatEvent(
                            slot, entity.type(), 0, false, EntityCombatEvent.SoundChannel.JINGLE, 0x24));
                } else {
                    if (fish.turnCountdown == 0) {
                        fish.turnCountdown = (random.getAsInt() & 0x3F) | 0x10;
                        fish.speedX = -fish.speedX;
                    }
                    int nextX = fish.moveX(x);
                    var collision = frame.inputs().backgroundCollision();
                    if (!collision.blocks(entity, fish.speedX < 0 ? 1 : 0, nextX, y)) x = nextX;
                    applyGround = true;
                }
            }
            case 3 -> {
                if (countdown == 0) {
                    y = fish.moveY(y);
                    applyGround = true;
                    if (++fish.speedY == 24) fish.state = 4;
                }
            }
            case 4 -> {
                if (y > fish.surfaceY) {
                    fish.state = 1;
                } else {
                    y = fish.moveY(y);
                    applyGround = true;
                }
            }
            case 5 -> {
                frame.slot().orPhysicsFlags(slot, 0xC0);
                fish.speedY = frame.background().entityGroundStatus(slot) == 0 ? (byte) (fish.speedY + 1) : 6;
                if (y >= 0x88) {
                    frame.lifecycle().disableEntityWithoutPersistence(slot);
                    return false;
                }
                applyGround = y < 0x70;
                y = fish.moveY(y);
            }
            default -> throw new IllegalStateException("Invalid jumping Cheep Cheep state " + fish.state);
        }

        slotFrame.updated(EntitySnapshots.withMotion(entity, x, y, variant, flip, entity.z(), -1, false));
        slotFrame.applyGenericGroundInteraction(applyGround);
        return true;
    }
}
