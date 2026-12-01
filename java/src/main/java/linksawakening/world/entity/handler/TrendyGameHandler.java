package linksawakening.world.entity.handler;

import java.util.ArrayList;
import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteDefinition.OamAttribute;
import linksawakening.entity.EntitySpriteDefinition.RectangleSprite;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;
import linksawakening.state.ShopPurchases;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.entity.event.LinkFacingRequest;
import linksawakening.world.entity.event.LinkMotionBlockRequest;
import linksawakening.world.entity.motion.EnemyRecoilMotion;

/** Bank 04, $6E79–76C5. The placed owner and the six prize slots share one crane. */
final class TrendyGameHandler {
    private static final int TYPE = 0x4F;

    private enum Stage {
        STOCK,
        OFFER,
        PAYMENT,
        PANEL,
        HORIZONTAL,
        WAIT_A,
        VERTICAL,
        LOWER,
        GRIP,
        LIFT,
        RETURN,
        RELEASE
    }

    private enum PrizeState {
        BELT,
        HELD,
        CHUTE,
        FLOOR
    }

    private static final class Prize {
        private int variant, direction, x16, y16, z16, speedZ;
        private PrizeState state = PrizeState.BELT;
    }

    private final Rom rom;
    private final ShopPurchases purchases;
    private final Prize[] prizes = new Prize[RoomEntity.SLOT_COUNT];
    private Stage stage = Stage.STOCK;
    private int x16 = 0x18 << 4, y16 = 0x16 << 4, depth, claw = 4, held = -1;
    private int direction, animation, won, available, pickupDelay;
    private boolean played;

    private TrendyGameHandler(Rom rom, ShopPurchases purchases) {
        this.rom = rom;
        this.purchases = purchases;
    }

    static void install(EntityHandlerRegistry registry, Rom rom, ShopPurchases purchases) {
        registry.registerTick(TYPE, EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES, f -> registry.motion(
                        TrendyGameHandler.class, () -> new TrendyGameHandler(rom, purchases))
                .tick(f));
    }

    private boolean tick(EntityFrameExecution f) {
        RoomEntity e = f.slotFrame().entity();
        if (e.sourceLoadOrder() < 0) {
            Prize p = prizes[e.slot()];
            if (p != null) advancePrize(f, e, p);
            return false;
        }
        if (f.slotFrame().wasInitializing()) e = EntitySnapshots.withStatus(e, EntityStatus.ACTIVE);
        f.setShopItemInHand(0); // wBlockItemUsage = 2 while the owner is loaded.
        int clock = f.inputs().frameCounter();
        if ((clock & 31) == 0)
            direction = TradeNpcSupport.directionToLink(
                    e, f.inputs().linkEntityX(), f.inputs().linkEntityY());
        f.replaceEntity(EntitySnapshots.withDefinition(e, display(e, clock), 0));
        TradeNpcSupport.pushLinkOut(f, e);
        if (f.link().dialogActive() || f.link().inventoryAppearing()) return false;
        if (pickupDelay > 0) pickupDelay--;
        if (stage == Stage.STOCK) stock(f, e);
        else if (stage == Stage.OFFER) {
            int dx = f.inputs().linkEntityX() - e.x(), dy = f.inputs().linkEntityY() - e.y();
            if (((dx + 32) & 255) < 48
                    && ((dy + 16) & 255) < 32
                    && (f.inputs().romLinkDirection() ^ 1)
                            == TradeNpcSupport.directionToLink(
                                    e, f.inputs().linkEntityX(), f.inputs().linkEntityY())
                    && f.link().dialogCooldown() == 0
                    && f.link().windowY() == 0x80
                    && f.link().actionButtonAPressed()) {
                TradeNpcSupport.dialog(f, won >= available ? 0x40 : played ? 0x3e : 0x3b);
                if (won < available) stage = Stage.PAYMENT;
            }
        } else if (stage == Stage.PAYMENT) {
            if (f.dialogSelection() != 0) stage = Stage.OFFER;
            else if (!purchases.payTrendyGameFee()) {
                TradeNpcSupport.dialog(f, 0x34);
                stage = Stage.OFFER;
            } else {
                TradeNpcSupport.dialog(f, played ? 0x3f : 0x3c);
                played = true;
                stage = Stage.PANEL;
            }
        } else advanceCrane(f, e, clock);
        return false;
    }

    private void stock(EntityFrameExecution f, RoomEntity owner) {
        available = f.story().tradeSequenceItem() == 0 ? 6 : 5;
        for (int i = 0; i < 6; i++) {
            int slot = f.enemySpawns().spawnInRange(owner, TYPE, 14, 0, 0);
            if (slot < 0) break;
            Prize p = new Prize();
            prizes[slot] = p;
            // $6F4A and $6F54 read overlapping ranges starting inside the jump table.
            p.x16 = rom.u8(RomSymbols.Data_004_6F12.plus(slot - 9)) << 4;
            p.y16 = rom.u8(RomSymbols.Data_004_6F12.plus(slot - 3)) << 4;
            p.variant = rom.u8(RomSymbols.Data_004_6F1B.plus(slot));
            p.direction = rom.u8(RomSymbols.Data_004_6F15.plus(slot));
            f.slot().setPhysicsFlags(slot, rom.u8(RomSymbols.Data_004_6F21.plus(slot)));
            f.replaceEntityInSlot(f.entityAt(slot).withPosition(p.x16 >> 4, p.y16 >> 4));
        }
        stage = Stage.OFFER;
    }

    private void advanceCrane(EntityFrameExecution f, RoomEntity e, int clock) {
        int slot = e.slot(), timer = f.slot().transitionCountdown(slot);
        boolean b = f.link().actionButtonBHeld(), a = f.link().actionButtonAHeld();
        if (stage == Stage.HORIZONTAL || stage == Stage.WAIT_A || stage == Stage.VERTICAL) {
            f.emit(new LinkMotionBlockRequest(slot, 0, 0, 1));
            f.emit(new LinkFacingRequest(slot, 2));
        }
        switch (stage) {
            case PANEL -> {
                if (b && f.inputs().linkEntityX() >= 32 && f.inputs().linkEntityX() < 48) {
                    stage = Stage.HORIZONTAL;
                    noise(f, e, 0x20);
                }
            }
            case HORIZONTAL -> {
                if (b && (clock & 3) == 0) x16 += 16;
                if (!b || x16 >= 0x880) {
                    stage = Stage.WAIT_A;
                    noise(f, e, 0x21);
                }
            }
            case WAIT_A -> {
                if (a) {
                    stage = Stage.VERTICAL;
                    noise(f, e, 0x20);
                }
            }
            case VERTICAL -> {
                if (a && (clock & 3) == 0) y16 += 16;
                if (!a || y16 >= 0x550) {
                    stage = Stage.LOWER;
                    f.slot().setTransitionCountdown(slot, 0x60);
                    noise(f, e, 0x21);
                }
            }
            case LOWER -> {
                if (timer < 0x30) claw = 2;
                if (timer == 0 && (clock & 3) == 0 && ++depth == 15) {
                    stage = Stage.GRIP;
                    f.slot().setTransitionCountdown(slot, 255);
                }
            }
            case GRIP -> {
                if (timer == 0xc8) depth = 16;
                if (timer == 0xa0) claw = 3;
                if (timer == 0x50) {
                    claw = 4;
                    grab();
                }
                if (timer == 0) {
                    stage = Stage.LIFT;
                    noise(f, e, 0x20);
                }
            }
            case LIFT -> {
                if ((clock & 3) == 0 && --depth == 0) stage = Stage.RETURN;
            }
            case RETURN -> {
                var speed = EnemyRecoilMotion.vectorTowardsLink(x16 >> 4, y16 >> 4, 0, 24, 22, 4);
                x16 += speed.x();
                y16 += speed.y();
                if ((x16 >> 4) == 24 && (y16 >> 4) == 22) {
                    stage = Stage.RELEASE;
                    f.slot().setTransitionCountdown(slot, 0xc0);
                    noise(f, e, 0x21);
                }
            }
            case RELEASE -> {
                if (timer == 0x60) {
                    claw = 2;
                    if (held >= 0) {
                        prizes[held].state = PrizeState.CHUTE;
                        held = -1;
                    }
                }
                if (timer == 0) {
                    claw = 4;
                    stage = Stage.OFFER;
                }
            }
            default -> throw new IllegalStateException();
        }
    }

    private void grab() {
        for (int s = prizes.length - 1; s >= 0; s--) {
            Prize p = prizes[s];
            if (p == null || p.state != PrizeState.BELT) continue;
            if ((((x16 >> 4) - (p.x16 >> 4) + 4) & 255) < 8 && (((y16 >> 4) + 24 - (p.y16 >> 4) + 6) & 255) < 12) {
                held = s;
                p.state = PrizeState.HELD;
                won++;
                return;
            }
        }
    }

    private void advancePrize(EntityFrameExecution f, RoomEntity e, Prize p) {
        if ((p.variant == 0 && f.story().tradeSequenceItem() != 0) || (p.variant == 3 && purchases.hasToadstool())) {
            remove(f, e);
            return;
        }
        if (!f.link().dialogActive() && !f.link().inventoryAppearing()) {
            switch (p.state) {
                case BELT -> {
                    p.x16 += (byte) rom.u8(RomSymbols.Data_004_76A0.plus(p.direction));
                    p.y16 += (byte) rom.u8(RomSymbols.Data_004_76A5.plus(p.direction));
                    boolean corner =
                            switch (p.direction) {
                                case 0 -> (p.x16 >> 4) < 0x3a;
                                case 1 -> (p.y16 >> 4) >= 0x4e;
                                case 2 -> (p.x16 >> 4) >= 0x78;
                                case 3 -> (p.y16 >> 4) < 0x2e;
                                default -> false;
                            };
                    if (corner) p.direction = (p.direction + 1) & 3;
                }
                case HELD -> {
                    p.x16 = x16;
                    p.y16 = y16 + 24 * 16;
                    p.z16 = (14 - depth) * 16;
                }
                case CHUTE, FLOOR -> {
                    p.z16 += p.speedZ;
                    p.speedZ -= 2;
                    boolean landed = p.z16 < 0;
                    if (landed) {
                        p.z16 = 0;
                        p.speedZ = ~(p.speedZ >> 1);
                        if (p.speedZ < 7) p.speedZ = 0;
                    }
                    if (p.state == PrizeState.CHUTE) {
                        if ((f.inputs().frameCounter() & 3) == 0) {
                            if ((p.y16 >> 4) == 0x56) {
                                p.state = PrizeState.FLOOR;
                                p.y16 += 160;
                                p.z16 = 160;
                            } else p.y16 += 16;
                        }
                    } else if (landed
                            && pickupDelay == 0
                            && ((((p.x16 >> 4) - f.inputs().linkEntityX() + 7) & 255) < 14)
                            && ((((p.y16 >> 4) - f.inputs().linkEntityY() + 5) & 255) < 10)) {
                        if (p.variant == 0) {
                            f.story().writeTradeSequenceItem(e.slot(), 1, true);
                            f.enemySpawns()
                                    .spawnTradingItem(
                                            e,
                                            f.inputs().linkEntityX(),
                                            f.inputs().linkEntityY());
                        } else {
                            purchases.collectTrendyPrize(p.variant);
                            TradeNpcSupport.dialog(f, rom.u8(RomSymbols.TrendyPrizeDialogs.plus(p.variant)));
                        }
                        pickupDelay = 24;
                        remove(f, e);
                        return;
                    }
                }
            }
        }
        var table = p.variant == 0 ? RomSymbols.Unknown095SpriteVariants : RomSymbols.Data_004_74C1;
        var def = p.variant == 0
                ? f.sprites().decodePair(TYPE, 4, table.address(), 1)
                : f.sprites().decodeSingle(TYPE, 4, table.address(), 6, 0);
        RoomEntity moved = EntitySnapshots.withZ(e.withPosition(p.x16 >> 4, p.y16 >> 4), (p.z16 >> 4) & 255);
        f.replaceEntity(EntitySnapshots.withDefinition(moved, def, p.variant));
    }

    private void remove(EntityFrameExecution f, RoomEntity e) {
        prizes[e.slot()] = null;
        f.lifecycle().disableEntityWithoutPersistence(e.slot());
    }

    private static void noise(EntityFrameExecution f, RoomEntity e, int id) {
        f.emit(EntityCombatEvent.builder(e.slot(), TYPE)
                .soundChannel(EntityCombatEvent.SoundChannel.NOISE)
                .soundId(id)
                .build());
    }

    private EntitySpriteDefinition display(RoomEntity e, int clock) {
        var pieces = new ArrayList<RectangleSprite>();
        int variant = rom.u8(RomSymbols.EntityVariantForDirection_04.plus(direction)) | ((++animation >>> 3) & 1);
        pair(pieces, 0, 0, RomSymbols.ShopOwnerSpriteVariants.plus(variant * 4));
        int x = (x16 >> 4) - e.x(), y = (y16 >> 4) - e.y();
        var crane = RomSymbols.Unknown093SpriteVariants;
        pair(pieces, x, y + depth + 8, crane.plus(claw * 4));
        int motorVariant =
                switch (stage) {
                    case LOWER, GRIP, LIFT, RETURN, RELEASE -> (clock >>> 3) & 1;
                    case PANEL, HORIZONTAL, WAIT_A, VERTICAL -> (clock >>> 4) & 1;
                    default -> 0;
                };
        pair(pieces, x, y, crane.plus(motorVariant * 4));
        if (depth >= 8) pair(pieces, x, y + 16, crane.plus(20));
        if ((clock & 1) == 0) pair(pieces, x, y + 32, RomSymbols.Unknown094SpriteVariants);
        int flash = 3 + ((clock >>> 3) & 1);
        for (int i = 0; i < 2; i++) {
            int panelX = 40 + i * 8 - e.x();
            pieces.add(new RectangleSprite(80 - e.y(), panelX, new OamAttribute(0x7a + i * 2, 3)));
            boolean lit = i == 0
                    ? (stage == Stage.PANEL || stage == Stage.HORIZONTAL)
                    : (stage == Stage.WAIT_A || stage == Stage.VERTICAL);
            pieces.add(new RectangleSprite(96 - e.y(), panelX, new OamAttribute(0x3e, lit ? flash : 16)));
        }
        return new EntitySpriteDefinition(
                TYPE, 4, crane.address(), EntitySpriteDefinition.Shape.RECTANGLE, 0, List.of(), List.of(pieces));
    }

    private void pair(List<RectangleSprite> out, int x, int y, RomAddress address) {
        for (int part = 0; part < 2; part++) {
            var a = address.plus(part * 2);
            out.add(new RectangleSprite(y, x + part * 8, new OamAttribute(rom.u8(a), rom.u8(a.plus(1)))));
        }
    }
}
