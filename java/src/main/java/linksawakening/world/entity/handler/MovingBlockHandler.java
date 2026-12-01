package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityMotionMath.addFallingSpeedToPosition;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_MOVING_BLOCK_BOTTOM_RIGHT;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_MOVING_BLOCK_LEFT_BOTTOM;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_MOVING_BLOCK_LEFT_TOP;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_MOVING_BLOCK_MOVER;

import java.util.ArrayList;
import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteDefinition.OamAttribute;
import linksawakening.entity.EntitySpriteDefinition.RectangleSprite;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;
import linksawakening.state.InventoryItem;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntityLinkCollisionRules;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.entity.event.LinkMotionBlockRequest;

/** The bracelet handle and its four independently timed block slots. */
final class MovingBlockHandler {
    private static final int RELEASED = 0;
    private static final int PULLING = 1;
    private static final int GRABBED = 2;
    private static final int DOWN_BUTTON = 0x08;
    private static final int A_BUTTON = 0x10;
    private static final int B_BUTTON = 0x20;

    private final int[] openPosition = new int[RoomEntity.SLOT_COUNT];
    private final int[] inertia = new int[RoomEntity.SLOT_COUNT];
    private final boolean[] blockInitialized = new boolean[RoomEntity.SLOT_COUNT];
    private final int[] moverFraction = new int[RoomEntity.SLOT_COUNT];
    private final OamAttribute[][] handle;
    private final OamAttribute[][] rod;
    private EntitySpriteDefinition previousMoverDefinition =
            EntitySpriteDefinition.unsupported(ENTITY_MOVING_BLOCK_MOVER);
    private int previousRodOffset = Integer.MIN_VALUE;

    // hMovingBlockMoverState is shared by the blocks and the single mover in each room.
    private int moverState;
    private int moverStartY;

    private MovingBlockHandler(Rom rom) {
        handle = loadPairs(rom, RomSymbols.MovingBlockMoverHandleSpriteVariants);
        rod = loadPairs(rom, RomSymbols.MovingBlockMoverRodSpriteVariants);
    }

    static void install(EntityHandlerRegistry registry, Rom rom) {
        var handler = new MovingBlockHandler(rom);
        registry.registerTick(
                ENTITY_MOVING_BLOCK_MOVER, EntityTickStage.PHASE_2_AFTER_RECOIL_APPLICATION, 4, handler::tickMover);
        for (int type = ENTITY_MOVING_BLOCK_LEFT_TOP; type <= ENTITY_MOVING_BLOCK_BOTTOM_RIGHT; type++) {
            registry.registerTick(type, EntityTickStage.PHASE_2_AFTER_RECOIL_APPLICATION, 4, handler::tickBlock);
        }
    }

    private boolean tickBlock(EntityFrameExecution frame) {
        RoomEntity block = frame.slotFrame().entity();
        int slot = block.slot();
        if (frame.slotFrame().wasInitializing()) {
            blockInitialized[slot] = false;
            inertia[slot] = 0;
            frame.replaceEntity(EntitySnapshots.withStatus(block, EntityStatus.ACTIVE));
        }
        if (!frame.gates().handlerInteractive()) return false;

        boolean vertical = block.type() <= ENTITY_MOVING_BLOCK_LEFT_BOTTOM;
        int position = vertical ? block.y() : block.x();
        int closeDirection = (block.type() & 1) == 0 ? 1 : -1;
        if (!blockInitialized[slot]) {
            openPosition[slot] = position;
            blockInitialized[slot] = true;
            return false;
        }

        if (moverState == PULLING) {
            inertia[slot] = (inertia[slot] + 1) & 0xFF;
            if (inertia[slot] >= 10) {
                inertia[slot] = 0;
                frame.emit(new EntityCombatEvent(
                        slot, block.type(), 0, false, EntityCombatEvent.SoundChannel.NOISE, 0x11));
                if (position != openPosition[slot]) moveBlock(frame, block, vertical, position - closeDirection);
            }
            return false;
        }

        boolean fullyClosed = false;
        if (moverState == RELEASED) {
            fullyClosed = position == ((openPosition[slot] + 16 * closeDirection) & 0xFF);
            if (!fullyClosed) {
                int previous = inertia[slot];
                inertia[slot] = (previous + 1) & 0xFF;
                if (previous >= 0x0D) {
                    inertia[slot] = 0;
                    block = moveBlock(frame, block, vertical, position + closeDirection);
                }
            }
        }
        pushLink(frame, block, fullyClosed);
        return false;
    }

    private static RoomEntity moveBlock(EntityFrameExecution frame, RoomEntity block, boolean vertical, int position) {
        RoomEntity moved = vertical
                ? block.withPosition(block.x(), position & 0xFF)
                : block.withPosition(position & 0xFF, block.y());
        frame.replaceEntity(moved);
        return moved;
    }

    private static void pushLink(EntityFrameExecution frame, RoomEntity block, boolean fullyClosed) {
        int dx = (byte) (frame.inputs().linkEntityX() - block.x());
        int dy = (byte) (frame.inputs().linkEntityY() - block.y());
        if (((dx + 0x0C) & 0xFF) >= 0x18 || ((dy + 0x10) & 0xFF) >= 0x1C) return;

        int adjustX = 0;
        int adjustY = 0;
        if (Math.abs(dx) > Math.abs(dy)) {
            adjustX = (dx < 0 ? -0x0C : 0x0C) - dx;
        } else if (dy < 0) {
            if (!fullyClosed || block.type() != ENTITY_MOVING_BLOCK_LEFT_BOTTOM) adjustY = -0x10 - dy;
        } else if (!fullyClosed || block.type() != ENTITY_MOVING_BLOCK_LEFT_TOP) {
            adjustY = 0x0C - dy;
        }
        frame.emit(LinkMotionBlockRequest.movingBlockPush(block.slot(), adjustX, adjustY));
        updateLinkPosition(frame, adjustX, adjustY);
    }

    private boolean tickMover(EntityFrameExecution frame) {
        RoomEntity mover = frame.slotFrame().entity();
        int slot = mover.slot();
        if (frame.slotFrame().wasInitializing()) {
            moverStartY = (mover.y() + 0x0A) & 0xFF;
            moverState = RELEASED;
            inertia[slot] = 0;
            moverFraction[slot] = 0;
            mover = EntitySnapshots.withStatus(mover.withPosition(mover.x(), moverStartY), EntityStatus.ACTIVE);
        }
        int nextY = frame.gates().handlerInteractive() ? advanceMover(frame, mover) : mover.y();
        EntitySpriteDefinition definition = moverSprites(frame.roomInspection().entityMapId(), nextY);
        frame.replaceEntity(EntitySnapshots.withDefinition(mover.withPosition(mover.x(), nextY), definition, 0));
        return false;
    }

    private int advanceMover(EntityFrameExecution frame, RoomEntity mover) {
        int slot = mover.slot();
        int dx = (byte) (mover.x() - frame.inputs().linkEntityX());
        int dy = (byte) (mover.y() - frame.inputs().linkEntityY());
        if (((dx + 4) & 0xFF) < 8 && ((mover.y() + 4) & 0xFF) >= (frame.inputs().linkEntityY() & 0xFF)) {
            frame.background().requestLinkPush(mover, EntityLinkCollisionRules.STANDARD_PUSH);
        }

        int bracelet = InventoryItem.POWER_BRACELET.romValue();
        int button =
                frame.link().linkItemB() == bracelet ? B_BUTTON : frame.link().linkItemA() == bracelet ? A_BUTTON : 0;
        int held = frame.link().linkPressedButtonsMask();
        if (((dx + 6) & 0xFF) >= 0x0C || ((dy + 8) & 0xFF) >= 4 || (held & button) == 0) {
            if (mover.y() < 0x1B) return mover.y();
            moverState = RELEASED;
            return addFallingSpeedToPosition(mover.y(), -3, moverFraction, slot);
        }

        moverState = GRABBED;
        boolean pulling = false;
        if (((mover.y() + 8) & 0xFF) < 0x50 && (held & DOWN_BUTTON) != 0) {
            int previous = inertia[slot];
            inertia[slot] = (previous + 1) & 0xFF;
            pulling = (previous & 0x18) != 0;
        } else {
            inertia[slot] = 8;
        }

        frame.emit(LinkMotionBlockRequest.moverGrab(slot, dx, dy + 8, pulling));
        updateLinkPosition(frame, dx, dy + 8);
        if (!pulling) return mover.y();
        moverState = PULLING;
        return addFallingSpeedToPosition(mover.y(), 4, moverFraction, slot);
    }

    private static void updateLinkPosition(EntityFrameExecution frame, int dx, int dy) {
        frame.inputs().linkEntityX((frame.inputs().linkEntityX() + dx) & 0xFF);
        frame.inputs().linkEntityY((frame.inputs().linkEntityY() + dy) & 0xFF);
    }

    private EntitySpriteDefinition moverSprites(int mapId, int currentY) {
        int top = (moverStartY - 4) & 0xFF;
        int offset = (byte) (top - currentY);
        if (offset == previousRodOffset) return previousMoverDefinition;

        int variant = mapId == 1 ? 1 : 0;
        List<RectangleSprite> sprites = new ArrayList<>();
        appendPair(sprites, 0, handle[variant]);
        if (top < 0xF0) {
            int y = top;
            do {
                appendPair(sprites, (byte) (y - currentY), rod[variant]);
                y += 0x10;
            } while (y < currentY);
        }

        RomAddress anchor = RomSymbols.MovingBlockMoverHandleSpriteVariants;
        previousMoverDefinition = new EntitySpriteDefinition(
                ENTITY_MOVING_BLOCK_MOVER,
                anchor.bank(),
                anchor.address(),
                EntitySpriteDefinition.Shape.RECTANGLE,
                0,
                List.of(),
                List.of(sprites));
        previousRodOffset = offset;
        return previousMoverDefinition;
    }

    private static void appendPair(List<RectangleSprite> sprites, int y, OamAttribute[] pair) {
        sprites.add(new RectangleSprite(y, 0, pair[0]));
        sprites.add(new RectangleSprite(y, 8, pair[1]));
    }

    private static OamAttribute[][] loadPairs(Rom rom, RomAddress start) {
        OamAttribute[][] pairs = new OamAttribute[2][2];
        for (int variant = 0; variant < pairs.length; variant++) {
            for (int part = 0; part < pairs[variant].length; part++) {
                int offset = variant * 4 + part * 2;
                pairs[variant][part] = new OamAttribute(rom.u8(start.plus(offset)), rom.u8(start.plus(offset + 1)));
            }
        }
        return pairs;
    }
}
