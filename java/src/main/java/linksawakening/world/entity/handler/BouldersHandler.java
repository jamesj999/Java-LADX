package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityMotionMath.addFallingSpeedToPosition;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_BOULDERS;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_PHYSICS_SHADOW;

import java.util.function.IntSupplier;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.EntityCombatEvent;

/** Bank $15 mountain boulder spawner and independent bouncing slot motion. */
final class BouldersHandler {
    private final int[] bounceX;
    private final int[] bounceY;
    private final int[] bounceZ;
    private final int[] speedX = new int[RoomEntity.SLOT_COUNT];
    private final int[] speedY = new int[RoomEntity.SLOT_COUNT];
    private final int[] speedZ = new int[RoomEntity.SLOT_COUNT];
    private final int[] fractionX = new int[RoomEntity.SLOT_COUNT];
    private final int[] fractionY = new int[RoomEntity.SLOT_COUNT];
    private final int[] fractionZ = new int[RoomEntity.SLOT_COUNT];

    private BouldersHandler(Rom rom) {
        bounceX = rom.s8Table(RomSymbols.Data_015_43BE, 4);
        bounceY = rom.s8Table(RomSymbols.Data_015_43C2, 4);
        bounceZ = rom.s8Table(RomSymbols.Data_015_43C6, 4);
    }

    static void install(EntityHandlerRegistry registry, Rom rom) {
        var handler = new BouldersHandler(rom);
        registry.registerTick(ENTITY_BOULDERS, EntityTickStage.PHASE_2_AFTER_RECOIL_APPLICATION, 4, handler::tick);
    }

    private boolean tick(EntityFrameExecution frame) {
        RoomEntity entity = frame.slotFrame().entity();
        if (frame.slotFrame().wasInitializing()) {
            frame.replaceEntity(
                    EntitySnapshots.withStatus(entity, EntityStatus.ACTIVE).withSpriteVariant(-1));
        }
        if (frame.gates().handlerInteractive()) {
            if (entity.sourceLoadOrder() >= 0) spawn(frame, entity.slot());
            else bounce(frame, entity);
        }
        return false;
    }

    private void spawn(EntityFrameExecution frame, int slot) {
        if (frame.slot().transitionCountdown(slot) != 0) return;
        IntSupplier random = frame.inputs().randomByteSupplier();
        frame.slot().setTransitionCountdown(slot, (random.getAsInt() & 0x3F) + 0x30);
        if ((frame.inputs().linkEntityY() & 0xFF) < 0x18) return;

        int child = frame.enemySpawns().spawnPuzzleActor(ENTITY_BOULDERS, 0, 0x10, 0);
        if (child < 0) return;
        int x = ((random.getAsInt() << 4) & 0x70) + 0x18;
        frame.replaceEntityInSlot(frame.entityAt(child).withPosition(x, 0x10));
        frame.slot().setPhysicsFlags(child, 2 | ENTITY_PHYSICS_SHADOW);
        frame.slot().setHitboxFlags(child, frame.slot().hitboxFlags(child) | 0x80);
        speedX[child] = speedY[child] = speedZ[child] = 0;
        fractionX[child] = fractionY[child] = fractionZ[child] = 0;
    }

    private void bounce(EntityFrameExecution frame, RoomEntity entity) {
        int slot = entity.slot();
        int x = addFallingSpeedToPosition(entity.x(), speedX[slot], fractionX, slot);
        int y = addFallingSpeedToPosition(entity.y(), speedY[slot], fractionY, slot);
        int z = addFallingSpeedToPosition(entity.z(), speedZ[slot], fractionZ, slot);
        speedZ[slot] = (speedZ[slot] - 2) & 0xFF;
        if ((z & 0x80) != 0) {
            z = 0;
            IntSupplier random = frame.inputs().randomByteSupplier();
            speedX[slot] = bounceX[random.getAsInt() & 3];
            speedY[slot] = bounceY[random.getAsInt() & 3];
            speedZ[slot] = bounceZ[random.getAsInt() & 3];
            frame.emit(new EntityCombatEvent(
                    slot, ENTITY_BOULDERS, 0, false, EntityCombatEvent.SoundChannel.JINGLE, 0x20));
        }

        // The bounds check uses the active position captured before moving.
        if (entity.x() >= 0xA8 || ((entity.y() - entity.z()) & 0xFF) >= 0x84) {
            frame.lifecycle().disableEntityWithoutPersistence(slot);
        } else {
            int variant = (frame.inputs().frame() >> 3) & 3;
            frame.replaceEntity(EntitySnapshots.withZ(entity.withPosition(x, y).withSpriteVariant(variant), z));
        }
    }
}
