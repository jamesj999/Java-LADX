package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_MAD_BATTER;

import java.util.ArrayList;
import java.util.List;
import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.entity.EntitySpriteDefinition.RectangleSprite;
import linksawakening.entity.EntitySpriteHandlerCatalog;
import linksawakening.rom.Rom;
import linksawakening.rom.RomBank;
import linksawakening.rom.RomSymbols;
import linksawakening.state.InventoryItem;
import linksawakening.state.PlayerRewards;
import linksawakening.vfx.TransientVfxType;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.LinkMotionBlockRequest;
import linksawakening.world.entity.event.TransientVfxRequest;

/** MadBatterEntityHandler ($18:4EDD). Each cave begins with the same rotating offer list. */
final class MadBatterHandler {
    private static final int ROOM_STATUS_EVENT_2 = 0x20;
    private static final InventoryItem[] UPGRADE_ITEMS = {
        InventoryItem.MAGIC_POWDER, InventoryItem.BOMBS, InventoryItem.BOW
    };
    private static final EntitySpriteDefinition DORMANT = EntitySpriteDefinition.unsupported(ENTITY_MAD_BATTER);

    private enum Phase {
        DORMANT,
        RISE,
        HOVER,
        TRANSFORM,
        GREETING,
        OFFER,
        LIGHTNING,
        EXIT
    }

    private final PlayerRewards rewards;
    private final EntitySpriteDefinition small;
    private final EntitySpriteDefinition large;
    private final EntitySpriteDefinition lightning;
    private final int[] lightningCounts = new int[4];
    private final int[] capacities = new int[3];
    private final int[] offerDialogs = new int[3];
    private final int[][] normalPalettes;
    private final int[][] invertedPalettes;

    private Phase phase = Phase.DORMANT;
    private int anchorX;
    private int anchorY;
    private int xFraction;
    private int yFraction;
    private int exitSpeed;
    private int offer;
    private int nextOffer;

    private MadBatterHandler(Rom rom, PlayerRewards rewards) {
        this.rewards = rewards;
        var catalog = new EntitySpriteHandlerCatalog(rom);
        var sprites = RomSymbols.MadBatterSpriteVariants;
        small = catalog.decodePair(ENTITY_MAD_BATTER, sprites.bank(), sprites.address(), 2, 0);
        sprites = RomSymbols.Data_018_5090;
        large = catalog.decodeRectangle(ENTITY_MAD_BATTER, sprites.bank(), sprites.address(), 2, 3, 0);
        sprites = RomSymbols.Data_018_5110;
        lightning = catalog.decodeRectangle(ENTITY_MAD_BATTER, sprites.bank(), sprites.address(), 2, 12, 0);
        for (int i = 0; i < capacities.length; i++) {
            int bcd = rom.u8(RomSymbols.MadBatterUpgradedMaximumTable.plus(i));
            capacities[i] = (bcd >>> 4) * 10 + (bcd & 0x0F);
            offerDialogs[i] = rom.u8(RomSymbols.MadBatterUpgradeDialogs.plus(i));
        }
        for (int i = 0; i < lightningCounts.length; i++) lightningCounts[i] = rom.u8(RomSymbols.Data_018_5170.plus(i));
        var palette = RomSymbols.MadBatterBGPalettes;
        normalPalettes = RomBank.loadPalettes(rom, palette.plus(0x40), 8);
        invertedPalettes = RomBank.loadPalettes(rom, palette.plus(0xC0), 8);
    }

    static void install(EntityHandlerRegistry registry, Rom rom, PlayerRewards rewards) {
        registry.registerTick(ENTITY_MAD_BATTER, EntityTickStage.PHASE_2_BEFORE_STATUS_BRANCHES, frame -> {
            registry.motion(MadBatterHandler.class, () -> new MadBatterHandler(rom, rewards))
                    .tick(frame);
            return false;
        });
    }

    private void tick(EntityFrameExecution frame) {
        RoomEntity batter = frame.slotFrame().entity();
        if (frame.slotFrame().wasInitializing()) batter = EntitySnapshots.withStatus(batter, EntityStatus.ACTIVE);
        int slot = batter.slot();
        int timer = frame.slot().transitionCountdown(slot);
        if ((frame.roomInspection().entityRoomStatus() & ROOM_STATUS_EVENT_2) != 0) {
            frame.lifecycle().disableEntityWithoutPersistence(slot);
            return;
        }
        batter = presentation(frame, batter, timer);
        frame.replaceEntity(batter);
        switch (phase) {
            case DORMANT -> {
                if (!hasUpgrade()) {
                    frame.lifecycle().disableEntityWithoutPersistence(slot);
                } else if (frame.projectiles().consumeMadBatterPowderHit()) {
                    anchorX = batter.x();
                    anchorY = batter.y();
                    frame.emit(new TransientVfxRequest(TransientVfxType.POOF, anchorX, anchorY));
                    TradeNpcSupport.jingle(frame, batter, 0x06);
                    start(frame, slot, Phase.RISE, 0x90);
                }
            }
            case RISE -> {
                if (timer == 0) start(frame, slot, Phase.HOVER, 0x60);
                else move(frame, batter, ((timer - 8) & 0x10) != 0 ? 4 : -4, -4);
            }
            case HOVER -> {
                if (timer == 0) {
                    frame.enemySpawns().spawnMadBatterBomb(anchorX, anchorY);
                    start(frame, slot, Phase.TRANSFORM, 0x48);
                }
            }
            case TRANSFORM -> {
                holdLink(frame, slot);
                if (timer == 0 && !frame.link().dialogActive()) {
                    dialog(frame, 0xE1);
                    phase = Phase.GREETING;
                }
            }
            case GREETING -> {
                holdLink(frame, slot);
                if (!frame.link().dialogActive()) offerNextUpgrade(frame);
            }
            case OFFER -> {
                holdLink(frame, slot);
                if (!frame.link().dialogActive()) {
                    if (frame.dialogSelection() == 0) {
                        TradeNpcSupport.noiseSfx(frame, batter, 0x26);
                        start(frame, slot, Phase.LIGHTNING, 0xC0);
                    } else {
                        offerNextUpgrade(frame);
                    }
                }
            }
            case LIGHTNING -> {
                holdLink(frame, slot);
                frame.requestBackgroundPalettes(timer == 0 || (timer & 2) != 0 ? normalPalettes : invertedPalettes);
                if (timer == 0) {
                    rewards.applyAmmunitionUpgrade(UPGRADE_ITEMS[offer], capacities[offer]);
                    dialog(frame, 0xE5);
                    phase = Phase.EXIT;
                }
            }
            case EXIT -> {
                holdLink(frame, slot);
                if (frame.link().dialogActive()) return;
                if (exitSpeed == 0) TradeNpcSupport.jingle(frame, batter, 0x3B);
                batter = move(frame, batter, 0, exitSpeed);
                exitSpeed -= 3;
                if (batter.y() >= 0xF0) {
                    frame.lifecycle().requestRoomStatusMask(ROOM_STATUS_EVENT_2);
                    frame.story().setScriptedInteractionLocked(false);
                    frame.lifecycle().disableEntityWithoutPersistence(slot);
                }
            }
        }
    }

    private boolean hasUpgrade() {
        for (int i = 0; i < capacities.length; i++) {
            if (rewards.ammunitionCapacity(UPGRADE_ITEMS[i]) != capacities[i]) return true;
        }
        return false;
    }

    private void offerNextUpgrade(EntityFrameExecution frame) {
        for (int i = 0; i < capacities.length; i++) {
            offer = nextOffer;
            nextOffer = (nextOffer + 1) % capacities.length;
            if (rewards.ammunitionCapacity(UPGRADE_ITEMS[offer]) != capacities[offer]) {
                dialog(frame, offerDialogs[offer]);
                phase = Phase.OFFER;
                return;
            }
        }
        frame.story().setScriptedInteractionLocked(false);
        frame.lifecycle()
                .disableEntityWithoutPersistence(frame.slotFrame().entity().slot());
    }

    private RoomEntity presentation(EntityFrameExecution frame, RoomEntity batter, int timer) {
        int flap = (frame.inputs().frameCounter() >>> 3) & 1;
        return switch (phase) {
                // Variant zero remains eligible for the ROM's powder collision even with an empty OAM list.
            case DORMANT -> batter.spriteDefinition() == DORMANT
                    ? batter
                    : EntitySnapshots.withDefinition(batter, DORMANT, 0).withSpriteVariant(0);
            case RISE, HOVER -> EntitySnapshots.withDefinition(batter, small, flap);
            case LIGHTNING -> EntitySnapshots.withDefinition(batter, lightningDisplay(frame, batter, timer), 0);
            default -> EntitySnapshots.withDefinition(batter, large, flap);
        };
    }

    private EntitySpriteDefinition lightningDisplay(EntityFrameExecution frame, RoomEntity batter, int timer) {
        var pieces = new ArrayList<RectangleSprite>(large.rectangleVariant(0));
        int count = timer >= 0xB0 ? lightningCounts[((timer - 0xB0) >>> 2) & 3] : 12;
        var beam = lightning.rectangleVariant((frame.inputs().frameCounter() >>> 2) & 1);
        for (int i = 0; i < count && timer != 0; i++) {
            var sprite = beam.get(i);
            pieces.add(new RectangleSprite(
                    sprite.yOffset() + anchorY - batter.y() - 5,
                    sprite.xOffset() + anchorX - batter.x(),
                    sprite.oam()));
        }
        return new EntitySpriteDefinition(
                ENTITY_MAD_BATTER,
                large.bank(),
                large.address(),
                EntitySpriteDefinition.Shape.RECTANGLE,
                0,
                List.of(),
                List.of(pieces));
    }

    private RoomEntity move(EntityFrameExecution frame, RoomEntity batter, int speedX, int speedY) {
        // UpdateEntityPosWithSpeed uses signed 4.4 fixed-point increments.
        xFraction += speedX;
        yFraction += speedY;
        RoomEntity moved =
                batter.withPosition((batter.x() + (xFraction >> 4)) & 0xFF, (batter.y() + (yFraction >> 4)) & 0xFF);
        frame.replaceEntity(moved);
        xFraction &= 0x0F;
        yFraction &= 0x0F;
        return moved;
    }

    private void start(EntityFrameExecution frame, int slot, Phase next, int timer) {
        frame.slot().setTransitionCountdown(slot, timer);
        phase = next;
    }

    private static void holdLink(EntityFrameExecution frame, int slot) {
        frame.emit(LinkMotionBlockRequest.madBatter(slot));
        frame.story().setScriptedInteractionLocked(true);
    }

    private static void dialog(EntityFrameExecution frame, int id) {
        frame.emit(DialogRequest.atLinkY(0, id, 0x20));
    }
}
