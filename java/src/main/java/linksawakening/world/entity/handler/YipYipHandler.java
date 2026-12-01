package linksawakening.world.entity.handler;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_YIP_YIP;

import linksawakening.entity.EntitySpriteDefinition;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.EntityFrameExecution;
import linksawakening.world.entity.EntityHandlerRegistry;
import linksawakening.world.entity.EntityLinkCollisionRules;
import linksawakening.world.entity.EntitySnapshots;
import linksawakening.world.entity.EntityStatus;
import linksawakening.world.entity.EntityTickStage;
import linksawakening.world.entity.RoomEntity;
import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.entity.motion.RomVectorMath;

/** Bank 06's $78 actor, shared by the house and the annex. */
final class YipYipHandler {
    private static final int ANNEX_ROOM = 0xB2;
    private static final int RIBBON = 0x02;
    private static final int DOG_FOOD = 0x03;
    private static final int REWARD_DIALOG = 0x182;
    private static final int CHAIN_CHOMP_WAVE = 0x18;

    private enum State {
        RESTING,
        WANDERING,
        OFFERING,
        THANKING
    }

    private static final class Pet {
        private State state = State.RESTING;
        private int direction;
        private int variant;
        private int speedX;
        private int speedY;
        private int speedZ;
    }

    private final Pet[] pets = new Pet[RoomEntity.SLOT_COUNT];
    private final int[] fractionX = new int[RoomEntity.SLOT_COUNT];
    private final int[] fractionY = new int[RoomEntity.SLOT_COUNT];
    private final int[] fractionZ = new int[RoomEntity.SLOT_COUNT];
    private final int[] speeds;
    // Decoded once on the first tick, when the room's sprite source is available.
    private EntitySpriteDefinition plain;
    private EntitySpriteDefinition withRibbon;

    private YipYipHandler(Rom rom) {
        speeds = rom.u8Table(RomSymbols.Data_006_5ADF, 8);
    }

    static void install(EntityHandlerRegistry registry, Rom rom) {
        registry.registerInitializer(
                ENTITY_YIP_YIP, (entity, random) -> registry.motion(YipYipHandler.class, () -> new YipYipHandler(rom))
                        .initialize(entity.slot()));
        registry.registerTick(ENTITY_YIP_YIP, EntityTickStage.PHASE_4_BEFORE_FOLLOWER, frame -> frame.motion(
                        YipYipHandler.class, () -> new YipYipHandler(rom))
                .advance(frame));
    }

    private void initialize(int slot) {
        pets[slot] = new Pet();
        fractionX[slot] = 0;
        fractionY[slot] = 0;
        fractionZ[slot] = 0;
    }

    private boolean advance(EntityFrameExecution frame) {
        var slotFrame = frame.slotFrame();
        slotFrame.applyGenericGroundInteraction(false);
        if (slotFrame.status() != EntityStatus.ACTIVE || slotFrame.wasInitializing()) return true;
        RoomEntity entity = slotFrame.updated();
        int slot = entity.slot();
        Pet pet = pets[slot];
        boolean annex =
                frame.roomInspection().indoorRoom() && frame.roomInspection().entityRoomId() == ANNEX_ROOM;
        int trade = frame.story().tradeSequenceItem();
        int linkX = frame.inputs().linkEntityX();
        int linkY = frame.inputs().linkEntityY();

        int mouth = pet.variant;
        if (frame.link().dialogActive() && (frame.link().romDialogId() & 0xFF) != (REWARD_DIALOG & 0xFF)) {
            pet.direction = TradeNpcSupport.xDirectionToLink(entity, linkX);
            pet.speedX = 0;
            pet.speedY = 0;
            mouth = (frame.link().dialogCharacterIndex() & 0x06) == 0 ? 0 : 1;
        }
        entity = present(frame, entity, annex && trade >= DOG_FOOD, pet.direction, mouth);
        slotFrame.updated(entity);
        if (!frame.gates().handlerInteractive()) return true;

        int z = RomVectorMath.addSpeedToPosition(entity.z(), pet.speedZ, fractionZ, slot);
        pet.speedZ = (pet.speedZ - 2) & 0xFF;
        boolean landed = (z & 0x80) != 0;
        if (landed) {
            z = 0;
            pet.speedZ = 0;
        }
        slotFrame.updated(EntitySnapshots.withZ(entity, z));

        if ((pet.state == State.RESTING || pet.state == State.WANDERING)
                && EntityLinkCollisionRules.withinNpcTalkRange(entity, linkX, linkY, 0x14, 0x28)) {
            frame.reserveAForNpcTalk();
            if (TradeNpcSupport.talkButtonAvailable(frame)) {
                if (annex && trade == RIBBON) {
                    pet.state = State.OFFERING;
                    speak(frame, entity, 0x181);
                    return true;
                }
                speak(frame, entity, annex ? 0x180 : 0x023);
            }
        }

        switch (pet.state) {
            case RESTING -> {
                if (frame.slot().transitionCountdown(slot) == 0) startWandering(frame, pet, slot);
                pet.variant = (frame.inputs().frame() >> 3) & 1;
            }
            case WANDERING -> {
                slotFrame.updated(move(frame, pet, slotFrame.updated()));
                slotFrame.applyGenericGroundInteraction(true);
                if (landed) {
                    if (frame.slot().transitionCountdown(slot) == 0) {
                        frame.slot().setTransitionCountdown(slot, 0x30);
                        pet.state = State.RESTING;
                        break;
                    }
                    pet.speedZ = 8;
                    slotFrame.updated(EntitySnapshots.withZ(slotFrame.updated(), 1));
                }
                pet.variant = (frame.inputs().frame() >> 3) & 1;
            }
            case OFFERING -> {
                if (frame.link().dialogAskSelectionIndex() == 0) {
                    frame.story().writeTradeSequenceItem(slot, DOG_FOOD, true);
                    pet.state = State.THANKING;
                    speak(frame, entity, 0x183);
                } else {
                    pet.state = State.RESTING;
                    speak(frame, entity, 0x184);
                }
            }
            case THANKING -> {
                // CreateTradingItemEntity spawns at Link with a fresh Z table entry.
                frame.enemySpawns().spawnTradingItem(EntitySnapshots.withZ(entity, 0), linkX, linkY);
                pet.state = State.RESTING;
            }
        }
        return true;
    }

    private RoomEntity present(
            EntityFrameExecution frame, RoomEntity entity, boolean ribbon, int direction, int mouth) {
        if (plain == null) {
            plain = decode(frame, RomSymbols.YipYipSpriteVariants);
            withRibbon = decode(frame, RomSymbols.YipYipWithRibbonSpriteVariants);
        }
        int variant = mouth + (direction == 0 ? 2 : 0) + (frame.inputs().creditsGameplay() ? 4 : 0);
        return frame.sprites().present(entity, ribbon ? withRibbon : plain, variant);
    }

    private static EntitySpriteDefinition decode(EntityFrameExecution frame, RomAddress table) {
        return frame.sprites().decodePair(ENTITY_YIP_YIP, table.bank(), table.address(), 8);
    }

    private void startWandering(EntityFrameExecution frame, Pet pet, int slot) {
        var random = frame.inputs().randomByteSupplier();
        int xIndex = random.getAsInt() & 7;
        pet.speedX = speeds[xIndex];
        pet.direction = xIndex & 4;
        pet.speedY = speeds[random.getAsInt() & 7];
        frame.slot().setTransitionCountdown(slot, (random.getAsInt() & 0x1F) + 0x30);
        pet.state = State.WANDERING;
    }

    private RoomEntity move(EntityFrameExecution frame, Pet pet, RoomEntity entity) {
        int slot = entity.slot();
        int x = RomVectorMath.addSpeedToPosition(entity.x(), pet.speedX, fractionX, slot);
        int y = RomVectorMath.addSpeedToPosition(entity.y(), pet.speedY, fractionY, slot);
        var background = frame.inputs().backgroundCollision();
        if (x != entity.x() && background.blocks(entity, RomVectorMath.signedByte(pet.speedX) < 0 ? 1 : 0, x, y))
            x = entity.x();
        if (y != entity.y() && background.blocks(entity, RomVectorMath.signedByte(pet.speedY) < 0 ? 2 : 3, x, y))
            y = entity.y();
        return entity.withPosition(x, y);
    }

    private static void speak(EntityFrameExecution frame, RoomEntity entity, int dialog) {
        TradeNpcSupport.dialog(frame, dialog);
        frame.emit(new EntityCombatEvent(
                entity.slot(), ENTITY_YIP_YIP, 0, false, EntityCombatEvent.SoundChannel.WAVE, CHAIN_CHOMP_WAVE));
    }
}
