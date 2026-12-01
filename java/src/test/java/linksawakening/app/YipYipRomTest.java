package linksawakening.app;

import static linksawakening.world.entity.EntityRomConstants.ENTITY_TRADING_ITEM;
import static linksawakening.world.entity.EntityRomConstants.ENTITY_YIP_YIP;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;
import linksawakening.state.Direction;
import linksawakening.state.InventoryItem;
import linksawakening.testing.RequiresRom;
import org.junit.jupiter.api.Test;

@RequiresRom
final class YipYipRomTest {
    @Test
    void annexTradesOnlyOnAcceptanceThenPresentsDogFoodAndKeepsTheRibbonOnReentry() throws Exception {
        var h = TradeSequenceHarness.start();
        var game = h.game;
        try (game) {
            var player = h.d().playerState().progression();
            h.d().playerState().inventory().setItemA(InventoryItem.ROCS_FEATHER.romValue());
            var rooms = h.d().roomSession().rooms();
            player.setTradeSequenceItem(1);
            rooms.loadIndoorFromSavedPosition(0x12, 0xB2, 0);
            h.frames(16);
            expectSprite(h, RomSymbols.YipYipSpriteVariants);
            talkFacingAway(h);
            expectDialog(h, 0x180);
            assertFalse(h.d().link().airborne().isAirborne());
            h.finishDialog(0);

            player.setTradeSequenceItem(2);
            talkFacingAway(h);
            expectDialog(h, 0x181);
            h.finishDialog(1);
            expectDialog(h, 0x184);
            assertEquals(2, player.tradeSequenceItem());
            assertNull(h.entity(ENTITY_TRADING_ITEM));
            h.finishDialog(0);

            talkFacingAway(h);
            expectDialog(h, 0x181);
            h.finishDialog(0);
            expectDialog(h, 0x183);
            assertEquals(3, player.tradeSequenceItem());
            assertEquals(0, player.exchangingTradeSequenceItem());
            assertNull(h.entity(ENTITY_TRADING_ITEM));
            h.frames(1);
            expectSprite(h, RomSymbols.YipYipWithRibbonSpriteVariants);
            h.finishDialog(0);
            for (int i = 0; i < 8 && h.entity(ENTITY_TRADING_ITEM) == null; i++) h.frames(1);
            var item = h.entity(ENTITY_TRADING_ITEM);
            assertNotNull(item);
            assertEquals(h.d().link().position().romEntityX(), item.x());
            assertEquals(h.d().link().position().romEntityY(), item.y());
            assertEquals(0, item.z());

            expectDialog(h, 0x182);
            assertEquals(2, h.entity(ENTITY_TRADING_ITEM).spriteVariant());
            assertEquals(0x6C, h.d().link().animation().romAnimationState());
            int petVariant = h.entity(ENTITY_YIP_YIP).spriteVariant();
            h.frames(24);
            assertEquals(
                    petVariant, h.entity(ENTITY_YIP_YIP).spriteVariant(), "Reward text leaves the pet's mouth idle");
            h.finishDialog(0);
            h.frames(24);
            assertNull(h.entity(ENTITY_TRADING_ITEM));
            assertEquals(0x20, h.d().roomSession().dungeon().indoorBRoomStatusSnapshot()[0xB2] & 0x20);

            player.setTradeSequenceItem(4);
            rooms.loadIndoorFromSavedPosition(0x12, 0xB2, 0);
            talkFacingAway(h);
            expectDialog(h, 0x180);
            expectSprite(h, RomSymbols.YipYipWithRibbonSpriteVariants);
            assertNull(h.entity(ENTITY_TRADING_ITEM));
            assertEquals(4, player.tradeSequenceItem());
        }
    }

    @Test
    void madamsHousePetHopsAndBarksEvenWhenLinkHasTheRibbon() throws Exception {
        var h = TradeSequenceHarness.start();
        var game = h.game;
        try (game) {
            var player = h.d().playerState().progression();
            player.setTradeSequenceItem(2);
            h.d().roomSession().rooms().loadIndoorFromSavedPosition(0x10, 0xA7, 0);
            boolean hopped = false;
            for (int i = 0; i < 80; i++) {
                h.frames(1);
                var pet = h.entity(ENTITY_YIP_YIP);
                hopped |= pet != null && pet.z() > 0;
            }
            assertTrue(hopped);
            talkFacingAway(h);
            expectDialog(h, 0x023);
            h.frames(16);
            var pet = h.entity(ENTITY_YIP_YIP);
            assertTrue(pet.spriteVariant() >= 2, "Pet turns toward Link on its right");
            boolean changedMouth = false;
            for (int i = 0; i < 16; i++) {
                h.frames(1);
                var speaking = h.entity(ENTITY_YIP_YIP);
                assertEquals(pet.x(), speaking.x());
                assertEquals(pet.y(), speaking.y());
                assertEquals(pet.z(), speaking.z());
                changedMouth |= pet.spriteVariant() != speaking.spriteVariant();
            }
            assertTrue(changedMouth);
            assertFalse(h.d().dialogController().isChoicePrompt());
            assertEquals(2, player.tradeSequenceItem());
            expectSprite(h, RomSymbols.YipYipSpriteVariants);
        }
    }

    private static void expectDialog(TradeSequenceHarness h, int id) {
        assertTrue(h.runUntilDialog(140), () -> "Missing dialog " + Integer.toHexString(id));
        assertEquals(id, h.d().dialogController().romDialogId());
    }

    private static void expectSprite(TradeSequenceHarness h, RomAddress address) {
        var sprite = h.entity(ENTITY_YIP_YIP).spriteDefinition();
        assertTrue(sprite.supported());
        assertEquals(address.bank(), sprite.bank());
        assertEquals(address.address(), sprite.address());
    }

    private static void talkFacingAway(TradeSequenceHarness h) {
        h.frames(24);
        var pet = h.entity(ENTITY_YIP_YIP);
        assertNotNull(pet);
        h.d().link().position().setRoomEntryRomPosition(pet.x() + 11, pet.y() + 11);
        h.d().link().animation().setDirection(Direction.RIGHT.javaIndex());
        h.frames(2);
        h.press("a");
    }
}
