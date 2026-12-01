package linksawakening.world.entity;

import java.util.function.IntSupplier;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.event.EntityCombatEvent;

/** Bank $36:6E1F. The authored controller tracks tile entries. Its temporary children only animate. */
public final class TileGlintPuzzle {
    private static final int SHOWN = 0x8A;
    private static final int HIDDEN = 0x8B;

    private final Rom rom;
    private final int sequence;
    private final IntSupplier objectUnderLink;
    private boolean solved;
    private int step;
    private int previousObject;

    public TileGlintPuzzle(Rom rom, int sequence, IntSupplier objectUnderLink) {
        this.rom = rom;
        this.sequence = sequence;
        this.objectUnderLink = objectUnderLink;
    }

    public boolean solved() {
        return solved;
    }

    public void install(EntityHandlerRegistry registry) {
        for (int type : new int[] {SHOWN, HIDDEN}) {
            registry.registerTick(type, EntityTickStage.PHASE_2_AFTER_RECOIL_APPLICATION, 4, this::tick);
        }
    }

    private boolean tick(EntityFrameExecution frame) {
        var entity = frame.slotFrame().entity();
        if (entity.sourceLoadOrder() < 0) {
            int countdown = frame.slot().transitionCountdown(entity.slot());
            if (countdown == 0) frame.lifecycle().disableEntityWithoutPersistence(entity.slot());
            else frame.replaceEntity(entity.withSpriteVariant((countdown >>> 2) & 3));
            return false;
        }
        if (!frame.gates().handlerInteractive()) return false;
        int index = sequence * 5 + step;
        int x = rom.u8(RomSymbols.TileGlintSequenceTable.plus(index));
        int y = rom.u8(RomSymbols.Data_036_6DCB.plus(index));
        int variant = entity.type() == SHOWN ? (frame.inputs().frame() >>> 2) & 3 : -1;
        frame.replaceEntity(EntitySnapshots.withStatus(entity, EntityStatus.ACTIVE)
                .withPosition(x, y)
                .withSpriteVariant(variant));

        int linkX = frame.inputs().linkEntityX();
        int linkY = frame.inputs().linkEntityY();
        int object = objectUnderLink.getAsInt();
        boolean enteredTile = object == 0x8D && previousObject != object;
        previousObject = object;
        if (!enteredTile) return false;
        // HitboxPositions._04 has half-extents 10, plus Link's four pixels.
        var link = frame.inputs().projectileLinkState();
        if (link.z() != 0
                || link.motionState() >= EnemyProjectileCollision.LINK_MOTION_NON_INTERACTIVE
                || Math.abs(linkX - x) >= 14
                || Math.abs(linkY - y) >= 14) {
            step = 0;
        } else if (step == 4) {
            frame.lifecycle().disableEntityWithoutPersistence(entity.slot());
            solved = true;
        } else {
            step++;
            frame.emit(new EntityCombatEvent(
                    entity.slot(), entity.type(), 0, false, EntityCombatEvent.SoundChannel.JINGLE, 0x13));
            int child = frame.enemySpawns().spawnPuzzleActor(SHOWN, x, y, 0);
            if (child >= 0) {
                var table = RomSymbols.Data_036_6DDF;
                var sparkle = frame.sprites().decodeRectangle(SHOWN, table.bank(), table.address(), 4, 4);
                frame.replaceEntityInSlot(EntitySnapshots.withDefinition(frame.entityAt(child), sparkle, 2));
                frame.slot().setTransitionCountdown(child, 0x18);
            }
        }
        return false;
    }
}
