package linksawakening.world.entity;

import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.entity.event.ScreenShakeRequest;
import linksawakening.world.entity.event.SideViewPlatformLinkRequest;

/** Bank $19, ThwompRammableEntityHandler ($558B) and landed contact ($58A2). */
public final class RammableThwomp {
    public static final int TYPE = 0xD9;
    private final EntitySpriteDefinition idle;
    private final EntitySpriteDefinition falling;
    private final int[] phase = new int[RoomEntity.SLOT_COUNT];
    private final int[] speed = new int[RoomEntity.SLOT_COUNT];
    private final int[] fraction = new int[RoomEntity.SLOT_COUNT];

    public RammableThwomp(Rom rom) {
        var sprites = new EntitySpriteHandlerCatalog(rom);
        var a = RomSymbols.Data_019_554B;
        var b = RomSymbols.Data_019_556B;
        idle = sprites.decodeRectangle(TYPE, a.bank(), a.address(), 1, 8, 0);
        falling = sprites.decodeRectangle(TYPE, b.bank(), b.address(), 1, 8, 0);
    }

    public boolean advance(EntityFrameExecution f) {
        RoomEntity e = f.slotFrame().entity();
        int slot = e.slot();
        if (e.status() == EntityStatus.INIT) {
            phase[slot] = speed[slot] = fraction[slot] = 0;
            f.replaceEntity(
                    EntitySnapshots.withDefinition(EntitySnapshots.withStatus(e, EntityStatus.ACTIVE), idle, 0));
            return false;
        }
        if (e.status() != EntityStatus.ACTIVE || !f.gates().handlerInteractive()) return false;
        int x = f.inputs().linkEntityX(), y = f.inputs().linkEntityY();
        boolean contact =
                f.gates().handlerLinkCollisionEnabled() && EntityMotionMath.sideViewPlatformOverlapsLink(e, x, y);
        if (phase[slot] == 2) {
            if (contact && y - e.y() >= -8) {
                var v = EntityMotionMath.vectorTowardsTarget(e.x(), e.y(), 0, x, y, 16);
                f.emit(EntityCombatEvent.builder(slot, TYPE)
                        .linkAction(EntityCombatEvent.LinkAction.HURT_BY_SPIKES)
                        .linkCollisionResponse(new EntityCombatEvent.LinkCollisionResponse(v.x(), v.y(), 0))
                        .build());
            } else if (contact && (f.link().currentLinkSpeedY() & 128) == 0) {
                f.emit(new SideViewPlatformLinkRequest(slot, 0, (e.y() - 16) & 255, 2, true, false));
            }
            return false;
        }
        if (contact) f.background().requestLinkPush(e, EntityLinkCollisionRules.STANDARD_PUSH_WITH_SPEED_CLEAR);
        if (phase[slot] == 0) {
            if (contact && f.link().runningWithPegasusBoots()) {
                phase[slot] = 1;
                f.slot().setTransitionCountdown(slot, 32);
                f.emit(EntityCombatEvent.builder(slot, TYPE)
                        .soundChannel(EntityCombatEvent.SoundChannel.JINGLE)
                        .soundId(0x0B)
                        .linkCollisionResponse(new EntityCombatEvent.LinkCollisionResponse(
                                (-(byte) f.link().currentLinkSpeedX() >> 2) & 255, 0xE8, 0))
                        .build());
                f.replaceEntity(EntitySnapshots.withTileOffset(EntitySnapshots.withDefinition(e, falling, 0), 8));
            }
            return false;
        }
        int timer = f.slot().transitionCountdown(slot);
        if (timer == 1) f.events().sound(slot, TYPE, EntityCombatEvent.SoundChannel.JINGLE, 0x08);
        if (timer != 0) return false;
        int sub = fraction[slot] + speed[slot];
        int nextY = e.y() + (sub >> 4);
        fraction[slot] = sub & 15;
        if (speed[slot] < 0x70) speed[slot] += 3;
        // $55FD shifts the entity down one tile for its background collision probe.
        if (f.inputs().backgroundCollision().blocks(e, 3, e.x(), nextY + 16)) {
            phase[slot] = 2;
            f.slot().setTransitionCountdown(slot, 0x30);
            f.emit(new ScreenShakeRequest(slot, 0x30, 4));
            f.events().sound(slot, TYPE, EntityCombatEvent.SoundChannel.NOISE, 0x0C);
        } else {
            f.replaceEntity(e.withPosition(e.x(), nextY));
        }
        return false;
    }
}
