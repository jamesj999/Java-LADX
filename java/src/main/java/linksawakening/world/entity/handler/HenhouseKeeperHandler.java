package linksawakening.world.entity.handler;

import java.util.ArrayList;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.DungeonBossFrame;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.RoomEntity;

/** The indoor keeper branch of FlyingRoosterEventsEntityHandler ($19:500D). */
final class HenhouseKeeperHandler {
    private static final int TYPE = 0xDC;

    private final Rom rom;
    private final EntitySpriteDefinition keeper;
    private final EntitySpriteDefinition reunion;
    private final DungeonBossFrame.Motion motion = new DungeonBossFrame.Motion();
    private boolean entered;
    private boolean flying;
    private int idleDirection;
    private int keeperPose;

    static boolean tick(EntityHandlerRegistry registry, Rom rom, EntityFrameExecution f) {
        if (!f.roomInspection().indoorRoom()
                || f.roomInspection().entityMapId() != 0x10
                || f.roomInspection().entityRoomId() != 0x9F) return true;
        return registry.motion(HenhouseKeeperHandler.class, () -> new HenhouseKeeperHandler(rom))
                .tick(f);
    }

    private HenhouseKeeperHandler(Rom rom) {
        this.rom = rom;
        var catalog = new EntitySpriteHandlerCatalog(rom);
        var keeperTable = RomSymbols.Unknown065SpriteVariants;
        var roosterTable = RomSymbols.Unknown066SpriteVariants;
        keeper = catalog.decodePair(TYPE, keeperTable.bank(), keeperTable.address(), 8, 0);
        var rooster = catalog.decodePair(TYPE, roosterTable.bank(), roosterTable.address(), 4, 0);
        var poses = new ArrayList<TradeNpcSprites>();
        for (int pose = 0; pose < 8; pose++) {
            for (int bird = 0; bird < 4; bird++) {
                poses.add(new TradeNpcSprites().pair(keeper, pose, 0, 0).pair(rooster, bird, -16, 0));
            }
        }
        reunion = TradeNpcSprites.definition(TYPE, keeperTable.bank(), keeperTable.address(), poses);
    }

    private boolean tick(EntityFrameExecution f) {
        var entity = EntitySnapshots.withStatus(f.slotFrame().entity(), EntityStatus.ACTIVE);
        if (!entered) {
            f.requestMusic(0x57);
            entered = true;
        }
        boolean following = f.story().followingNpcState().roosterFollowing();
        boolean reunited = !following && f.story().hasEaglesTowerProgress();
        f.slot().setPhysicsFlags(entity.slot(), reunited ? 0xC2 : 0xD2);
        if (reunited) {
            fly(f, entity);
        } else {
            idle(f, entity, following);
        }
        return false;
    }

    private void idle(EntityFrameExecution f, RoomEntity entity, boolean following) {
        f.replaceEntity(EntitySnapshots.withDefinition(entity, keeper, keeperPose));
        if (!f.gates().handlerInteractive()) return;
        TradeNpcSupport.pushLinkOut(f, entity);
        int frame = f.inputs().frame();
        if ((frame & 0x7F) == 0) idleDirection = f.inputs().randomByteSupplier().getAsInt() & 2;
        keeperPose = idleDirection + ((frame & 0x30) == 0 ? 0 : 1);
        if ((frame & 0x3F) == 0x0F) {
            f.playerSpawns()
                    .spawnKeeperPowder(
                            entity.x() + (byte) rom.u8(RomSymbols.Data_019_500B.plus(idleDirection >> 1)), entity.y());
        } else if (TradeNpcSupport.talkRequested(f, entity)) {
            TradeNpcSupport.dialog(f, following ? 0x18C : 0x18B);
        }
    }

    private void fly(EntityFrameExecution f, RoomEntity entity) {
        if (!flying) {
            entity = entity.withPosition(entity.x(), 0x50);
            flying = true;
        }
        int frame = f.inputs().frame();
        int cycle = (frame >> 3) & 7;
        int direction = motion.speedX() < 0 ? 0 : 2;
        int sprite = keeperPose * 4 + direction + ((frame >> 2) & 1);
        entity = EntitySnapshots.withDefinition(entity, reunion, sprite);
        entity = EntitySnapshots.withZ(entity, rom.u8(RomSymbols.Data_019_50A4.plus(cycle)) - 3);
        keeperPose = 4 + direction + ((frame & 0x20) == 0 ? 1 : 0);
        if (f.gates().handlerInteractive()) {
            entity = moveAndTalk(f, entity, frame, cycle);
        }
        f.replaceEntity(entity);
    }

    private RoomEntity moveAndTalk(EntityFrameExecution f, RoomEntity entity, int frame, int cycle) {
        var random = f.inputs().randomByteSupplier();
        if ((frame & 0x3F) == 0 && (random.getAsInt() & 1) == 0) {
            int index = random.getAsInt() & 7;
            motion.setSpeed((byte) rom.u8(RomSymbols.Data_019_50B4.plus(index)), (byte)
                    rom.u8(RomSymbols.Data_019_50AC.plus(index)));
        }
        if ((frame & rom.u8(RomSymbols.Data_019_50BC.plus(cycle))) == 0) {
            entity = motion.moveAgainstWalls(f, entity, true);
        }
        int dx = f.inputs().linkEntityX() - entity.x();
        int dy = f.inputs().linkEntityY() - entity.y();
        if (dx >= -18 && dx < 18 && dy >= -16 && dy < 16 && f.slot().transitionCountdown(entity.slot()) == 0) {
            f.slot().setTransitionCountdown(entity.slot(), 0x80);
            TradeNpcSupport.dialog(f, 0x18D);
        }
        return entity;
    }
}
