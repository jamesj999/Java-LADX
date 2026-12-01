package linksawakening.world.entity;

import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.entity.event.TractorPull;
import linksawakening.world.entity.motion.EnemyRecoilMotion;

/** Bank $04 tractor devices. Their temporary motion is added to the actors' own movement. */
public final class TractorDevice {
    private static final int INWARD = 0x52;
    private static final int OUTWARD = 0x53;
    private static final int[] SPIN = {0, 3, 1, 2};
    private final boolean[] resting = new boolean[RoomEntity.SLOT_COUNT];
    private final DungeonBossFrame.Motion[] drift = new DungeonBossFrame.Motion[RoomEntity.SLOT_COUNT];

    public static void install(EntityHandlerRegistry registry) {
        var device = registry.motion(TractorDevice.class, TractorDevice::new);
        for (int type : new int[] {INWARD, OUTWARD}) {
            registry.registerInitializer(type, (entity, random) -> {
                int unusedDirection = random.getAsInt() & 3; // EntityInitWithRandomDirection.
                device.resting[entity.slot()] = false;
            });
            registry.registerTick(type, EntityTickStage.PHASE_2_AFTER_RECOIL_APPLICATION, device::advance);
        }
    }

    private boolean advance(EntityFrameExecution f) {
        var e = f.slotFrame().entity();
        int slot = e.slot();
        if (f.slotFrame().wasInitializing()) {
            f.slot().setSlowTimerInitialized(slot, true);
            f.replaceEntity(EntitySnapshots.withStatus(e, EntityStatus.ACTIVE).withSpriteVariant(0));
            return false;
        }
        if (!f.gates().handlerInteractive()) return false;
        int frame = f.inputs().frame();
        if (f.slot().slowTransitionCountdown(slot) == 0) {
            resting[slot] = !resting[slot];
            f.slot().setSlowTransitionCountdown(slot, resting[slot] ? 0x10 : 0x40);
            return false;
        }
        if (resting[slot]) {
            f.replaceEntity(e.withSpriteVariant(0));
            return false;
        }

        boolean inward = e.type() == INWARD;
        if (f.inputs().projectileLinkState().motionState() == 0) {
            var v = EnemyRecoilMotion.vectorTowardsLink(
                    e.x(), e.y(), e.z(), f.inputs().linkEntityX(), f.inputs().linkEntityY(), inward ? 8 : 20);
            f.emit(new TractorPull(
                    inward ? -v.x() : v.x(),
                    inward ? -v.y() : v.y(),
                    e.x(),
                    e.y() - e.z(),
                    inward ? SPIN[(frame >>> 3) & 3] : -1));
        }
        for (int i = RoomEntity.SLOT_COUNT - 1; i >= 0; i--) {
            var other = f.entityAt(i);
            if (i != slot && other.loaded() && ((frame ^ i) & 1) == 0) moveEntity(f, e, other, inward);
        }
        f.replaceEntity(e.withSpriteVariant((frame >>> 4) & 1));
        if ((frame & 31) == 0)
            f.emit(new EntityCombatEvent(slot, e.type(), 0, false, EntityCombatEvent.SoundChannel.NOISE, 0x1F));
        return false;
    }

    private void moveEntity(EntityFrameExecution f, RoomEntity device, RoomEntity other, boolean inward) {
        int i = other.slot();
        var v = EnemyRecoilMotion.vectorTowardsLink(other.x(), other.y(), other.z(), device.x(), device.y(), 16);
        if (drift[i] == null) drift[i] = new DungeonBossFrame.Motion();
        drift[i].setSpeed(inward ? v.x() : -v.x(), inward ? v.y() : -v.y());
        // CopyEntityPositionToActivePosition precedes the move. The unload test uses the cached origin.
        if (((other.x() - device.x() + 2) & 255) < 4 && ((other.y() - other.z() - device.y() + 2) & 255) < 4) {
            f.lifecycle().disableEntityWithoutPersistence(i);
            drift[i] = null;
        } else {
            f.replaceEntityInSlot(drift[i].moveAgainstWalls(f, other, false));
        }
    }
}
