package linksawakening.world.entity.handler;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteDefinition.OamAttribute;
import linksawakening.entity.EntitySpriteDefinition.RectangleSprite;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomBank;
import linksawakening.rom.RomSymbols;
import linksawakening.state.ShopPurchases;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.BackgroundDrawCommand;
import linksawakening.world.entity.event.LinkMotionBlockRequest;

/** Town Tool Shop, ShopOwnerEntityHandler. One controller per room visit. */
final class ShopOwnerHandler {
    private static final int OWNER = 0x4D;

    private enum State {
        STOCK,
        BROWSE,
        OFFER,
        REFUSED,
        WARNING,
        STRIKE
    }

    private final Rom rom;
    private final ShopPurchases purchases;
    private final int[] stock = new int[4];
    private State state = State.STOCK;
    private int beamCountdown;
    private int[][] normalBeamPalettes;
    private int[][] invertedBeamPalettes;
    private int selectedSlot;
    private int carried;
    private int direction;
    private int animation;
    private int previousButtons;

    private ShopOwnerHandler(Rom rom, ShopPurchases purchases) {
        this.rom = rom;
        this.purchases = purchases;
    }

    static void install(EntityHandlerRegistry registry, Rom rom, ShopPurchases purchases) {
        registry.registerTick(OWNER, EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES, f -> registry.motion(
                        ShopOwnerHandler.class, () -> new ShopOwnerHandler(rom, purchases))
                .tick(f));
    }

    private boolean tick(EntityFrameExecution frame) {
        RoomEntity owner = frame.slotFrame().entity();
        if (frame.slotFrame().wasInitializing()) owner = EntitySnapshots.withStatus(owner, EntityStatus.ACTIVE);
        int x = frame.inputs().linkEntityX();
        int y = frame.inputs().linkEntityY();
        int facingLink = TradeNpcSupport.directionToLink(owner, x, y);
        if (frame.roomInspection().chestSwordLevel() == 0 || (frame.inputs().frameCounter() & 0x5F) == 0)
            direction = facingLink;
        int buttons = (frame.link().actionButtonAHeld() ? 1 : 0) | (frame.link().actionButtonBHeld() ? 2 : 0);
        int pressed = buttons & ~previousButtons;
        previousButtons = buttons;
        // The owner and merchandise are sent to OAM before the state table changes the shelf.
        if ((state == State.STOCK && purchases.punishmentPending())
                || state == State.WARNING
                || state == State.STRIKE) {
            owner = EntitySnapshots.withPositionAndVariant(owner, 0x50, 0x40, 0);
            direction = TradeNpcSupport.DIRECTION_DOWN;
            if (!punishment(frame, owner, y)) return false;
            frame.setShopItemInHand(0);
            frame.replaceEntity(EntitySnapshots.withDefinition(
                    owner, sprites(owner, x, y, frame.inputs().frameCounter()), 0));
            return false;
        }
        EntitySpriteDefinition display = sprites(owner, x, y, frame.inputs().frameCounter());
        TradeNpcSupport.pushLinkOut(frame, owner);

        if (state == State.STOCK) {
            int row = purchases.stockRow(frame.hasSecondInstrument());
            for (int slot = 0; slot < stock.length; slot++) {
                stock[slot] = rom.u8(RomSymbols.Data_004_77B5.plus(row * 4 + slot));
                if (stock[slot] != 0) drawPrice(frame, stock[slot]);
            }
            state = State.BROWSE;
        } else if (!frame.link().dialogActive() && !frame.link().inventoryAppearing()) {
            switch (state) {
                case OFFER -> resolveChoice(frame);
                case REFUSED -> returnToShelf(frame);
                case BROWSE -> browse(frame, owner, x, y, facingLink, pressed);
                default -> throw new IllegalStateException();
            }
        }
        frame.setShopItemInHand(carried);
        frame.replaceEntity(EntitySnapshots.withDefinition(owner, display, 0));
        return false;
    }

    private boolean punishment(EntityFrameExecution frame, RoomEntity owner, int y) {
        int slot = owner.slot();
        frame.story().setScriptedInteractionLocked(true);
        int dy = 0;
        if (state == State.STOCK && frame.lifecycle().transitionSequenceCounter() == 4) {
            dy = y > 0x74 ? -1 : 0;
            if (y + dy <= 0x74) {
                TradeNpcSupport.dialog(frame, 0x38);
                frame.requestMusic(0x19);
                state = State.WARNING;
            }
        } else if (state == State.WARNING && !frame.link().dialogActive()) {
            TradeNpcSupport.noiseSfx(frame, owner, 0x26);
            purchases.strike();
            normalBeamPalettes = RomBank.loadPalettes(rom, RomSymbols.MadBatterBGPalettes, 8);
            invertedBeamPalettes = RomBank.loadPalettes(rom, RomSymbols.MadBatterBGPalettes.plus(0x80), 8);
            int[] colors = new int[4];
            for (int i = 0; i < colors.length; i++)
                colors[i] = RomBank.decodeRgb555(rom.u16le(RomSymbols.Data_004_7AE5.plus(2 * i)));
            frame.setObjectPaletteColors(7, 0, colors);
            beamCountdown = 0xC0;
            state = State.STRIKE;
        } else if (state == State.STRIKE) {
            if (beamCountdown > 0) beamCountdown--;
            if (beamCountdown == 0 && purchases.finishPunishment()) {
                frame.story().setScriptedInteractionLocked(false);
                frame.setShopItemInHand(-1);
                frame.lifecycle().disableEntityWithoutPersistence(slot);
                return false;
            }
        }
        if (beamCountdown > 0)
            frame.requestBackgroundPalettes((beamCountdown & 2) != 0 ? normalBeamPalettes : invertedBeamPalettes);
        frame.emit(new LinkMotionBlockRequest(slot, 0, dy));
        return true;
    }

    private void browse(EntityFrameExecution frame, RoomEntity owner, int x, int y, int facingLink, int pressed) {
        if (carried != 0
                && (direction & 1) != 0
                && frame.inputs().projectileLinkState().motionState() == 0
                && y >= 0x7B) {
            frame.emit(new LinkMotionBlockRequest(owner.slot(), 0, -2, 0));
            TradeNpcSupport.dialog(frame, 0x2F);
            return;
        }
        int facing = frame.inputs().romLinkDirection();
        if (y < 0x48 && facing == TradeNpcSupport.DIRECTION_UP && pressed != 0) {
            int slot = rom.u8(RomSymbols.Data_004_78A5.plus((x & 0xFF) >>> 4));
            if (slot < stock.length) {
                if (carried != 0 && selectedSlot == slot) {
                    TradeNpcSupport.jingle(frame, owner, 0x13);
                    returnToShelf(frame);
                    return;
                }
                if (carried == 0) {
                    selectedSlot = slot;
                    carried = stock[slot];
                    stock[slot] = 0;
                    if (carried != 0) TradeNpcSupport.jingle(frame, owner, 0x13);
                    frame.emit(new BackgroundDrawCommand(
                            owner.slot(), rom.u8Table(RomSymbols.Data_004_7775.plus(slot * 16), 13)));
                }
            }
        }
        if (((x - owner.x() + 0x20) & 255) >= 0x30
                || ((y - owner.y() + 0x10) & 255) >= 0x20
                || (facing ^ 1) != facingLink
                || (pressed & 1) == 0
                || frame.link().dialogCooldown() != 0
                || frame.link().windowY() != 0x80) return;
        if (carried == 0) {
            TradeNpcSupport.dialog(frame, 0x2E);
        } else {
            TradeNpcSupport.dialog(frame, rom.u8(RomSymbols.ShopItemPresentationDialogs.plus(carried - 1)));
            state = State.OFFER;
        }
    }

    private void resolveChoice(EntityFrameExecution frame) {
        int choice = frame.dialogSelection();
        if (choice == 2) {
            state = State.BROWSE;
            return;
        }
        if (choice != 0) {
            returnToShelf(frame);
            return;
        }
        int low = rom.u8(RomSymbols.Data_004_77DC.plus(carried));
        int price = rom.u8(RomSymbols.Data_004_77D3.plus(carried)) * 100 + (low >>> 4) * 10 + (low & 15);
        int debit =
                rom.u8(RomSymbols.Data_004_77E5.plus(carried)) * 256 + rom.u8(RomSymbols.Data_004_77EE.plus(carried));
        int dialog = purchases.completeSale(carried, price, debit);
        TradeNpcSupport.dialog(frame, dialog);
        if (dialog == 0x35) {
            carried = 0;
            state = State.BROWSE;
        } else {
            state = State.REFUSED;
        }
    }

    private void returnToShelf(EntityFrameExecution frame) {
        stock[selectedSlot] = carried;
        drawPrice(frame, carried);
        carried = 0;
        state = State.BROWSE;
    }

    private void drawPrice(EntityFrameExecution frame, int item) {
        int[] data = rom.u8Table(RomSymbols.Data_004_7732.plus((item - 1) * 11), 11);
        frame.emit(new BackgroundDrawCommand(frame.slotFrame().index(), Arrays.copyOf(data, 12)));
    }

    private EntitySpriteDefinition sprites(RoomEntity owner, int linkX, int linkY, int frameCounter) {
        List<RectangleSprite> pieces = new ArrayList<>();
        int variant = rom.u8(RomSymbols.EntityVariantForDirection_04.plus(direction)) | ((++animation >>> 3) & 1);
        RomAddress table = RomSymbols.ShopOwnerSpriteVariants;
        appendPair(pieces, 0, 0, table.plus(variant * 4));
        if (beamCountdown > 0) {
            var beam = (frameCounter & 4) == 0 ? RomSymbols.Data_018_5110 : RomSymbols.Data_018_5140;
            int count = beamCountdown < 0xB0
                    ? 12
                    : rom.u8(RomSymbols.Data_018_5170.plus(((beamCountdown - 0xB0) >>> 2) & 3));
            for (int i = 0; i < count; i++) {
                var part = beam.plus(4 * i);
                append(pieces, (byte) rom.u8(part.plus(1)), (byte) rom.u8(part) - 5, part.plus(2));
            }
        }
        for (int slot = stock.length - 1; slot >= 0; slot--) {
            if (stock[slot] == 0) continue;
            int x = rom.u8(RomSymbols.Data_004_7B56.plus(slot));
            addItem(
                    pieces,
                    stock[slot],
                    x - owner.x(),
                    (stock[slot] == ShopPurchases.HEARTS ? 0x2F : 0x32) - owner.y());
        }
        if (carried != 0) addItem(pieces, carried, linkX - owner.x(), linkY - 0x0E - owner.y());
        return new EntitySpriteDefinition(
                OWNER,
                table.bank(),
                table.address(),
                EntitySpriteDefinition.Shape.RECTANGLE,
                0,
                List.of(),
                List.of(pieces));
    }

    private void addItem(List<RectangleSprite> pieces, int item, int x, int y) {
        if (item == ShopPurchases.ARROWS) {
            appendPair(pieces, x, y, RomSymbols.Unknown091SpriteVariants.plus((item - 1) * 4));
        } else {
            append(pieces, x + 4, y, RomSymbols.Data_004_7B5A.plus((item - 1) * 2));
        }
    }

    private void appendPair(List<RectangleSprite> pieces, int x, int y, RomAddress address) {
        append(pieces, x, y, address);
        append(pieces, x + 8, y, address.plus(2));
    }

    private void append(List<RectangleSprite> pieces, int x, int y, RomAddress address) {
        pieces.add(new RectangleSprite((byte) y, (byte) x, new OamAttribute(rom.u8(address), rom.u8(address.plus(1)))));
    }
}
