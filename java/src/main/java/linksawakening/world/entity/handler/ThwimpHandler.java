package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_THWIMP;

import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.entity.motion.ThwimpMotion;

/** ThwimpEntityHandler ($19:56C5) stages. */
final class ThwimpHandler {
    static void install(EntityHandlerRegistry registry) {
        registry.registerInitializer(
                ENTITY_THWIMP, (entity, random) -> registry.motion(ThwimpMotion.class, ThwimpMotion::new)
                        .initialize(entity.slot()));
        registry.registerTick(ENTITY_THWIMP, EntityTickStage.PHASE_4_BEFORE_FOLLOWER, 0, ThwimpHandler::tick);
    }

    private static boolean tick(EntityFrameExecution state) {
        var slotState = state.slotFrame();
        if (slotState.status() != EntityStatus.ACTIVE || slotState.wasInitializing()) return true;
        // The background step is only reached from state 2.
        slotState.applyGenericGroundInteraction(false);
        if (!state.gates().handlerInteractive()) return true;
        int slot = slotState.entity().slot();
        // DecrementEntityIgnoreHitsCountdown follows ReturnIfNonInteractive_19.
        if (state.slot().ignoreHits(slot) > 0) state.slot().decrementIgnoreHits(slot);
        ThwimpMotion.Update update = state.motion(ThwimpMotion.class, ThwimpMotion::new)
                .advance(
                        slotState.updated(),
                        state.slot().transitionCountdown(slot),
                        state.inputs().linkEntityX(),
                        state.inputs().backgroundCollision());
        state.slot().setTransitionCountdown(slot, update.transitionCountdown());
        slotState.updated(update.entity());
        slotState.applyGenericGroundInteraction(update.backgroundApplied());
        if (update.jingle() != ThwimpMotion.NO_JINGLE) {
            state.emit(new EntityCombatEvent(
                    slot, ENTITY_THWIMP, 0, false, EntityCombatEvent.SoundChannel.JINGLE, update.jingle()));
        }
        return true;
    }
}
