package linksawakening.state;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class WalletTest {
    @Test
    void preservesOwnedBoundaryRules() {
        Wallet state = new Wallet(new PlayerSounds());
        state.setRupees(998);
        state.addRupeeBuffer = 64;
        state.tickRupeeBuffer();
        assertEquals(999, state.rupees());
        assertEquals(0, state.addRupeeBuffer());
        state.rupeeUpdateDelay = 1;
        state.addRupeeBuffer = 10;
        state.tickRupeeBuffer();
        assertEquals(10, state.addRupeeBuffer());
    }

    @Test
    void debitUsesEligibleEvenFramesAndTheWaveRupeeSound() {
        PlayerState player = new PlayerState();
        Wallet wallet = player.wallet();
        wallet.setRupees(100);
        wallet.queueRupeeDebit(256);
        wallet.queueRupeeDebit(44);
        wallet.rupeeUpdateDelay = 1;

        player.playerResources().tickResourceBuffers(1, false);
        player.playerResources().tickResourceBuffers(2, true);
        player.playerResources().tickResourceBuffers(4, false);
        assertEquals(100, wallet.rupees());
        assertEquals(300, wallet.subtractRupeeBuffer());
        assertNull(player.playerSounds().takeResourceSound());

        player.playerResources().tickResourceBuffers(6, false);
        assertEquals(91, wallet.rupees());
        assertEquals(291, wallet.subtractRupeeBuffer());
        assertEquals(ResourceSound.RUPEE, player.playerSounds().takeResourceSound());
    }

    @Test
    void zeroCountDrainsTheDebitWithoutUnderflowWhilePositiveUnderflowClearsIt() {
        Wallet wallet = new Wallet(new PlayerSounds());
        wallet.setRupees(3);
        wallet.queueRupeeDebit(64);
        wallet.tickRupeeBuffer();
        assertEquals(0, wallet.rupees());
        assertEquals(61, wallet.subtractRupeeBuffer());

        wallet.tickRupeeBuffer();
        assertEquals(0, wallet.rupees());
        assertEquals(59, wallet.subtractRupeeBuffer());

        wallet.setRupees(1);
        wallet.tickRupeeBuffer();
        assertEquals(0, wallet.rupees());
        assertEquals(0, wallet.subtractRupeeBuffer());
    }

    @Test
    void creditRunsBeforeDebitAndKeepsItsBufferOnExactlyReachingTheCap() {
        Wallet wallet = new Wallet(new PlayerSounds());
        wallet.setRupees(996);
        wallet.addRupeeBuffer = 64;
        wallet.queueRupeeDebit(3);

        wallet.tickRupeeBuffer();

        assertEquals(998, wallet.rupees());
        assertEquals(61, wallet.addRupeeBuffer());
        assertEquals(2, wallet.subtractRupeeBuffer());
    }

    @Test
    void stepUsesAnEightBitAccumulatorBeforeApplyingTheCap() {
        Wallet wallet = new Wallet(new PlayerSounds());
        wallet.setRupees(998);
        wallet.queueRupeeDebit(8192);

        wallet.tickRupeeBuffer();
        assertEquals(997, wallet.rupees());
        assertEquals(8191, wallet.subtractRupeeBuffer());

        wallet.tickRupeeBuffer();
        assertEquals(997, wallet.rupees());
        assertEquals(8191, wallet.subtractRupeeBuffer());
    }
}
