package linksawakening.world.entity;

import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.EntityCombatEvent.SoundChannel;
import linksawakening.world.entity.motion.BossIntroMotion;

/** Shared ROM calls used by dungeon boss handlers. */
final class DungeonBossFrame {
    private DungeonBossFrame() {}

    static void decrementIgnoreHits(EntityFrameExecution frame, int slot) {
        int ignore = frame.slot().ignoreHits(slot);
        if (ignore != 0) frame.slot().setIgnoreHits(slot, ignore - 1);
    }

    static void intro(EntityFrameExecution frame, RoomEntity entity) {
        if (frame.link().inventoryAppearing() || frame.roomInspection().roomTransitionActive()) return;
        var intro = frame.motion(BossIntroMotion.class, BossIntroMotion::new)
                .advance(
                        frame.slotProperties().options1(entity.slot()),
                        entity.type(),
                        frame.roomInspection().entityMapId(),
                        frame.lifecycle().transitionSequenceCounter());
        if (intro.musicTrack() >= 0) frame.requestMusic(intro.musicTrack());
        if (intro.dialogLowId() >= 0) frame.emit(new DialogRequest(intro.dialogTableId(), intro.dialogLowId()));
    }

    /** Shared bank $05 finish routine at $7E9D used by Ghoma and Dodongo Snake. */
    static void finishBankFivePairedBoss(EntityFrameExecution f, RoomEntity e) {
        f.events()
                .sound(
                        e.slot(),
                        e.type(),
                        SoundChannel.NOISE,
                        0x1A);
        f.bossRewards().handleTerminalEnemyDeath(e, f.inputs().randomByteSupplier());
        for (RoomEntity other : f.entities()) {
            if (other.loaded() && (f.slotProperties().options1(other.slot()) & 0x80) != 0) {
                if (f.roomInspection().entityMapId() < 5) {
                    var room = f.roomVariables();
                    room.writePendingRoomStatusMask(room.readPendingRoomStatusMask() | 0x20);
                }
                return;
            }
        }
        f.requestMusic(f.roomInspection().defaultMusicTrack());
    }

    static int spawn(
            EntityFrameExecution frame,
            int highestSlot,
            int type,
            int x,
            int y,
            EntitySpriteDefinition sprites,
            int variant,
            int physics,
            int options) {
        int slot = frame.slots().findFree(highestSlot);
        if (slot < 0) return -1;
        frame.lifecycle().disableEntityWithoutPersistence(slot);
        frame.slots()
                .replace(
                        slot,
                        new RoomEntity(
                                slot,
                                -1,
                                type,
                                x & 255,
                                y & 255,
                                EntityStatus.ACTIVE,
                                sprites,
                                variant,
                                0,
                                0,
                                0,
                                -1,
                                false));
        frame.lifecycle().initializeHealthGroup(slot);
        frame.slot().setHealth(slot, frame.slotProperties().initialHealth(type));
        frame.slot().setPhysicsFlags(slot, physics);
        frame.slot().setOptions1Override(slot, options);
        frame.slot().setIgnoreHits(slot, 1);
        return slot;
    }

    static final class Motion {
        private int speedX;
        private int speedY;

        int speedX() {
            return speedX;
        }

        int speedY() {
            return speedY;
        }

        void setSpeedX(int x) {
            speedX = x;
        }

        void setSpeedY(int y) {
            speedY = y;
        }

        void setSpeed(int x, int y) {
            speedX = x;
            speedY = y;
        }

        private int fractionX;
        private int fractionY;

        RoomEntity moveAgainstWalls(EntityFrameExecution f, RoomEntity entity, boolean bounce) {
            RoomEntity moved = move(entity);
            var walls = f.context().backgroundCollision();
            int x = moved.x(), y = moved.y();
            if (speedX != 0 && walls.blocks(entity, speedX < 0 ? 1 : 0, x, entity.y())) {
                x = entity.x();
                if (bounce) speedX = -speedX;
            }
            if (speedY != 0 && walls.blocks(entity, speedY < 0 ? 2 : 3, x, y)) {
                y = entity.y();
                if (bounce) speedY = -speedY;
            }
            return moved.withPosition(x, y);
        }

        RoomEntity move(RoomEntity entity) {
            int x = fractionX + (byte) speedX;
            int y = fractionY + (byte) speedY;
            fractionX = x & 15;
            fractionY = y & 15;
            return entity.withPosition((entity.x() + (x >> 4)) & 255, (entity.y() + (y >> 4)) & 255);
        }
    }
}
