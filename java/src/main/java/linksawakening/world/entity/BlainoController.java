package linksawakening.world.entity;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_BLAINO;

import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.event.EntityCombatEvent.SoundChannel;
import linksawakening.world.entity.event.LinkMotionBlockRequest;
import linksawakening.world.entity.motion.EnemyRecoilMotion;

/** Bank $18 boxing sequences. The leading glove OAM entry supplies the weapon rectangle. */
public final class BlainoController {
    private final Rom rom;
    private final EntitySpriteDefinition sprites;
    private final EntitySpriteDefinition mirrored;
    private DungeonBossFrame.Motion speed;
    private int action, step, openingJabs, direction, zSub, vz;

    static final class Glove {
        private int x, y, direction, action, step, daze;
        private boolean launched, launchPending;

        int x() {
            return x;
        }

        int y() {
            return y;
        }

        int direction() {
            return direction;
        }

        int action() {
            return action;
        }

        boolean launched() {
            return launched;
        }

        void onContact(boolean clash) {
            if (action == 3 && step >= 0x22) {
                launched = true;
                launchPending = true;
            } else if (!clash && action == 2) daze = 0xA0;
        }
    }

    public BlainoController(Rom rom) {
        this.rom = rom;
        var a = RomSymbols.Data_018_673A;
        sprites = new EntitySpriteHandlerCatalog(rom).decodeRectangle(ENTITY_BLAINO, a.bank(), a.address(), 18, 6, 0);
        var poses = sprites.rectangleVariants().stream()
                .map(pose -> pose.stream()
                        .map(part -> new EntitySpriteDefinition.RectangleSprite(
                                part.yOffset(), 8 - part.xOffset(), part.oam()))
                        .toList())
                .toList();
        mirrored = new EntitySpriteDefinition(
                ENTITY_BLAINO,
                a.bank(),
                a.address(),
                EntitySpriteDefinition.Shape.RECTANGLE,
                0,
                java.util.List.of(),
                poses);
    }

    public boolean advance(EntityFrameExecution f) {
        var e = f.slotFrame().entity();
        int s = e.slot();
        var glove = f.motion(Glove.class, Glove::new);
        if (e.status() == EntityStatus.INIT) {
            if (!f.lifecycle().initializeBossBattle(e)) return false;
            speed = new DungeonBossFrame.Motion();
            action = step = openingJabs = direction = zSub = vz = 0;
            f.slot().setHitboxFlags(s, rom.u8(RomSymbols.HitboxFlagsForEntity.plus(ENTITY_BLAINO)));
            glove.launched = glove.launchPending = false;
            glove.daze = 0;
            f.slot().setSlowTransitionCountdown(s, 32);
            f.physicsTables().writeSlowTimerInitialized(s, true);
            f.replaceEntity(
                    EntitySnapshots.withDefinition(EntitySnapshots.withStatus(e, EntityStatus.ACTIVE), sprites, 0));
            return false;
        }
        if (e.status() != EntityStatus.ACTIVE) return true;
        if (!f.gates().handlerInteractive()) return false;
        DungeonBossFrame.intro(f, e);

        f.lifecycle().decrementSlowTransitionCountdown(s, f.inputs().frame());
        if ((!glove.launched || glove.launchPending) && glove.daze > 0 && --glove.daze < 0x80) {
            f.emit(new LinkMotionBlockRequest(
                    s, 0, 0, glove.launchPending ? 0 : 2, LinkMotionBlockRequest.Effect.BLAINO_DAZE));
        }
        if (glove.launchPending) {
            glove.launchPending = false;
            f.emit(new LinkMotionBlockRequest(
                    s, direction == 0 ? 3 : -3, 0, 1, LinkMotionBlockRequest.Effect.BLAINO_UPPERCUT));
            f.events().sound(s, e.type(), SoundChannel.JINGLE, 0x0B);
        }
        if (glove.launched) return false;
        f.combat().applyWeaponRecoil(e);
        if (f.slot().ignoreHits(s) != 0) {
            DungeonBossFrame.decrementIgnoreHits(f, s);
            e = f.motion(EnemyRecoilMotion.class, EnemyRecoilMotion::new)
                    .advance(e, f.inputs().backgroundCollision(), false)
                    .entity();
            f.replaceEntity(e);
            return false;
        }
        e = speed.moveAgainstWalls(f, e, false);
        zSub += vz;
        vz -= 3;
        boolean landed = zSub < 0;
        if (landed) {
            zSub &= 15;
            vz = 0;
            speed.setSpeed(0, 0);
        }
        int variant = e.spriteVariant();
        if (action == 0) {
            int dx = f.inputs().linkEntityX() - e.x();
            direction = dx < 0 ? 1 : 0;
            speed.setSpeedY(Integer.signum(f.inputs().linkEntityY() - e.y()) * 20);
            if (landed) {
                vz = 16;
                int vx = (random(f) & 15) - 8;
                if (Math.abs(dx) >= 40)
                    vx += EnemyRecoilMotion.vectorTowardsLink(
                                    e.x(),
                                    e.y(),
                                    e.z(),
                                    f.inputs().linkEntityX(),
                                    f.inputs().linkEntityY(),
                                    8)
                            .x();
                speed.setSpeedX(vx);
            }
            variant = (f.inputs().frame() >> 4) & 1;
            if (glove.daze > 0) start(f, 3);
            else if (f.slot().slowTransitionCountdown(s) == 0) {
                if (openingJabs < 4) {
                    openingJabs++;
                    start(f, 1);
                } else start(f, (random(f) & 3) + 1);
            }
        } else if (f.slot().transitionCountdown(s) == 0) {
            boolean jab = action == 1 || action == 4;
            int count = jab ? 13 : action == 2 ? 21 : 42;
            if (step == count) {
                if (jab && (random(f) & 3) != 0) start(f, 1);
                else {
                    action = 0;
                    f.slot().setSlowTransitionCountdown(s, 12 + (random(f) & 15));
                }
            } else {
                var poses = jab
                        ? RomSymbols.Data_018_65DF
                        : action == 2 ? RomSymbols.Data_018_6619 : RomSymbols.Data_018_6679;
                variant = rom.u8(poses.plus(step));
                if (!jab) {
                    var xs = action == 2 ? RomSymbols.Data_018_662E : RomSymbols.Data_018_66A3;
                    speed.setSpeedX((direction == 0 ? -1 : 1) * rom.s8(xs.plus(step)));
                }
                if (action == 3
                        && glove.daze > 0
                        && step < 23
                        && Math.abs(f.inputs().linkEntityX() - e.x()) >= 48) {
                    var v = EnemyRecoilMotion.vectorTowardsLink(
                            e.x(),
                            e.y(),
                            e.z(),
                            f.inputs().linkEntityX(),
                            f.inputs().linkEntityY(),
                            16);
                    speed.setSpeed(v.x(), v.y());
                }
                step++;
                f.slot().setTransitionCountdown(s, jab ? 1 : 3);
            }
        }
        var hand = sprites.rectangleVariant(variant).getFirst();
        glove.direction = direction;
        glove.x = direction == 0 ? 8 - hand.xOffset() : hand.xOffset() + 8;
        glove.y = hand.yOffset() + 8;
        glove.action = action;
        glove.step = step;
        e = EntitySnapshots.withDefinition(
                EntitySnapshots.withZ(e, zSub >> 4), direction == 0 ? mirrored : sprites, variant);
        f.replaceEntity(EntitySnapshots.withFlipAttribute(e, direction == 0 ? 0x20 : 0));
        return false;
    }

    private void start(EntityFrameExecution f, int next) {
        action = next;
        step = 0;
        f.slot().setTransitionCountdown(f.slotFrame().entity().slot(), 0);
        if (action == 1) f.events().sound(f.slotFrame().entity().slot(), ENTITY_BLAINO, SoundChannel.NOISE, 0x0A);
    }

    private static int random(EntityFrameExecution f) {
        return f.inputs().randomByteSupplier().getAsInt();
    }
}
