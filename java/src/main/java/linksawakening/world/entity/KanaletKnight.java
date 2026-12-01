package linksawakening.world.entity;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_KNIGHT;

import java.util.ArrayList;
import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteDefinition.DynamicSprite;
import linksawakening.entity.EntitySpriteDefinition.OamAttribute;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.vfx.TransientVfxType;
import linksawakening.world.entity.event.EntityCombatEvent.SoundChannel;
import linksawakening.world.entity.event.TransientVfxRequest;
import linksawakening.world.entity.motion.RomVectorMath;

/** Bank 04 terrestrial Knight. C6 owns one slot for both the body and weapon. */
public final class KanaletKnight {
    private static final OamAttribute CHAIN = new OamAttribute(0x24, 0);
    private final Rom rom;
    private DungeonBossFrame.Motion walk = new DungeonBossFrame.Motion();
    private int state, direction, inertia, bodyVariant;
    private int radius, fraction, speed, sideways, wallCooldown;

    /** The combat pass precedes the entity tick and samples its incoming pose. */
    static final class Ball {
        private int dx, dy;
        private boolean collidable;
        private boolean deflected;

        boolean collidable() {
            return collidable;
        }

        RoomEntity positionFrom(RoomEntity body) {
            return body.withPosition((body.x() + dx) & 255, (body.y() + dy) & 255);
        }

        void deflect() {
            deflected = true;
            collidable = false;
        }
    }

    private KanaletKnight(Rom rom) {
        this.rom = rom;
    }

    public static void install(EntityHandlerRegistry registry, Rom rom) {
        var knight = new KanaletKnight(rom);
        registry.registerTick(ENTITY_KNIGHT, EntityTickStage.PHASE_2_AFTER_RECOIL_APPLICATION, knight::advance);
    }

    private boolean advance(EntityFrameExecution frame) {
        var slot = frame.slotFrame();
        if (slot.status() != EntityStatus.ACTIVE) return true;
        var body = slot.entity();
        var ball = frame.motion(Ball.class, Ball::new);
        if (slot.wasInitializing()) {
            walk = new DungeonBossFrame.Motion();
            state = direction = inertia = bodyVariant = 0;
            radius = fraction = speed = sideways = wallCooldown = 0;
            ball.deflected = false;
            updateBall(ball);
            return true;
        }
        boolean interactive =
                frame.gates().handlerInteractive() && !frame.gates().countdownBlocksInteraction();
        var origin = slot.originalEntity();
        updateBall(ball);
        int dx = ball.dx, dy = ball.dy;
        boolean chain = sideways != 0;
        int variant = bodyVariant;
        if (interactive) {
            if (wallCooldown > 0) wallCooldown--;
            if (ball.deflected) {
                speed = -speed;
                wallCooldown = 12;
                ball.deflected = false;
                // $6B79 still probes the wall after a weapon clash.
                checkWall(frame, origin, dx, dy);
            } else if (chain && speed >= 0 && wallCooldown == 0) {
                checkWall(frame, origin, dx, dy);
            }
            if (slot.ignoreHitsBeforeRecoil() == 0 && !frame.gates().ignoreHitsDecrementedBeforeHandler()) {
                frame.slot().setOptions1Override(body.slot(), 0);
                body = advanceState(frame, body);
            }
        }
        // Both pairs and the chain were emitted before recoil and movement.
        var pairs = frame.sprites().forEntityType(ENTITY_KNIGHT, EntityRoomLoader.RoomTable.INDOORS_B);
        if (pairs.supported()) {
            int x = origin.x() - body.x(), y = origin.y() - body.y();
            var sprites = new ArrayList<DynamicSprite>(7);
            addPair(sprites, pairs.variant(variant), x, y);
            addPair(sprites, pairs.variant(2), x + dx, y + dy);
            if (chain) {
                int stepX = (dx + 4) >> 2, stepY = dy >> 2;
                for (int i = 1; i <= 3; i++) {
                    sprites.add(new DynamicSprite(
                            y + i * stepY, x + i * stepX, CHAIN, DynamicSprite.TileSource.GPU, false));
                }
            }
            var definition =
                    EntitySpriteDefinition.dynamic(ENTITY_KNIGHT, pairs.bank(), pairs.address(), 0, List.of(sprites));
            body = EntitySnapshots.withDefinition(body, definition, 0);
        }
        slot.updated(body);
        updateBall(ball);
        return true;
    }

    private static void addPair(List<DynamicSprite> list, EntitySpriteDefinition.Variant pair, int x, int y) {
        list.add(new DynamicSprite(y, x, pair.first(), DynamicSprite.TileSource.ENTITY_SHEETS, true));
        list.add(new DynamicSprite(y, x + 8, pair.second(), DynamicSprite.TileSource.ENTITY_SHEETS, true));
    }

    private RoomEntity advanceState(EntityFrameExecution frame, RoomEntity body) {
        int timer = frame.slot().transitionCountdown(body.slot());
        int tick = frame.inputs().frame();
        int linkX = frame.inputs().linkEntityX(), linkY = frame.inputs().linkEntityY();
        switch (state) {
            case 0 -> {
                if (timer == 0) {
                    if (((tick ^ body.slot()) & 7) == 0) {
                        int vector = RomVectorMath.vectorTowardsLink(body.x(), body.y(), 0, linkX, linkY, 4);
                        walk.setSpeed((byte) vector, (byte) (vector >> 8));
                    }
                    body = walk.moveAgainstWalls(frame, body, false);
                    if (RomVectorMath.withinWindow(linkX - body.x(), 0x30)
                            && RomVectorMath.withinWindow(linkY - body.y(), 0x30)) {
                        state = 1;
                        frame.slot().setTransitionCountdown(body.slot(), 0x28);
                        return body;
                    }
                }
                if ((tick & 1) == 0) animate();
            }
            case 1 -> {
                if (timer == 0) {
                    int dx = (byte) (linkX - body.x()), dy = (byte) (linkY - body.y());
                    direction = Math.abs(dx) > Math.abs(dy) ? (dx < 0 ? 1 : 0) : (dy < 0 ? 2 : 3);
                    if ((inertia & 15) == startingAngle()) {
                        state = 2;
                        speed = 0x38;
                        sideways = 0;
                    }
                }
                animate();
            }
            case 2 -> {
                int sum = fraction + speed;
                radius += sum >> 4;
                fraction = sum & 15;
                speed -= 2;
                if ((tick & 3) == 0) sideways++;
                if (radius <= 0) {
                    radius = 0;
                    state = 0;
                    frame.slot().setTransitionCountdown(body.slot(), 0x10);
                    inertia = startingAngle() + 8;
                }
            }
            default -> throw new IllegalStateException("Knight state " + state);
        }
        return body;
    }

    private void animate() {
        inertia = (inertia + 1) & 255;
        bodyVariant = (inertia >> 3) & 1;
    }

    private int startingAngle() {
        return rom.u8(RomSymbols.KnightIronBallAttackStartingAngle.plus(direction));
    }

    private void updateBall(Ball ball) {
        if (radius == 0) {
            int angle = inertia & 15;
            ball.dx = rom.u8(RomSymbols.KnightIronBallSpinningXOffsets.plus(angle)) - 13;
            // The 16-byte Y window overlaps the first twelve bytes of the X table.
            ball.dy = rom.u8(RomSymbols.KnightIronBallSpinningYOffsets.plus(angle)) - 16;
        } else if (direction < 2) {
            ball.dx = direction == 0 ? radius : -radius;
            ball.dy = (direction == 0 ? sideways : (~sideways & 15)) - 13;
        } else {
            ball.dx = (direction == 2 ? sideways : (~sideways & 15)) - 8;
            ball.dy = direction == 2 ? -radius : radius;
        }
        ball.collidable = sideways != 0 && speed >= 0 && wallCooldown <= 1;
    }

    private void checkWall(EntityFrameExecution frame, RoomEntity body, int dx, int dy) {
        int x = (body.x() + dx) & 255, y = (body.y() + dy) & 255;
        // The room's ground query subtracts (1,7); $6BE1 samples (ballX,ballY-12).
        var probe = body.withPosition((x + 1) & 255, (y - 5) & 255);
        if (frame.background().objectQuery().sampleOrAbsent(probe).physicsFlag() != 1) return;
        speed = -speed;
        wallCooldown = 8;
        frame.events().sound(body.slot(), ENTITY_KNIGHT, SoundChannel.JINGLE, 7);
        frame.emit(new TransientVfxRequest(TransientVfxType.SWORD_POKE, x, y));
    }
}
