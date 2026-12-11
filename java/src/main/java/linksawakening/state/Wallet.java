package linksawakening.state;

import static linksawakening.state.PlayerNumbers.clamp;
import static linksawakening.state.PlayerState.MAX_RUPEES;

import java.util.Objects;

/** Wallet owns its player-state fields and their update rules. */
public final class Wallet {
    int rupees = 0;
    int addRupeeBuffer;
    int rupeeUpdateDelay;
    private int subtractRupeeBuffer;
    private final PlayerSounds playerSounds;

    Wallet(PlayerSounds playerSounds) {
        this.playerSounds = Objects.requireNonNull(playerSounds);
    }

    public int rupees() {
        return rupees;
    }

    public void setRupees(int value) {
        rupees = clamp(value, 0, MAX_RUPEES);
    }

    public int addRupeeBuffer() {
        return addRupeeBuffer;
    }

    /** Replaces the pending binary credit with the buffer written by a ROM reward. */
    public void setRupeeCredit(int amount) {
        addRupeeBuffer = amount & 0xFFFF;
    }

    public int subtractRupeeBuffer() {
        return subtractRupeeBuffer;
    }

    /** Queues a binary amount for the next eligible HUD updates. */
    public void queueRupeeDebit(int amount) {
        if (amount < 0 || amount > 0xFFFF) {
            throw new IllegalArgumentException("Rupee debit must be an unsigned 16-bit amount");
        }
        subtractRupeeBuffer = (subtractRupeeBuffer + amount) & 0xFFFF;
    }

    void clearPendingRupeeChanges() {
        addRupeeBuffer = 0;
        subtractRupeeBuffer = 0;
        rupeeUpdateDelay = 0;
    }

    public void tickRupeeBuffer() {
        if (rupeeUpdateDelay != 0) {
            rupeeUpdateDelay--;
            return;
        }
        if (addRupeeBuffer != 0) {
            playerSounds.write(ResourceSound.RUPEE);
            int step = countStep(addRupeeBuffer);
            addRupeeBuffer -= step;
            rupees += step;
            if (rupees > MAX_RUPEES) {
                rupees = MAX_RUPEES;
                addRupeeBuffer = 0;
            }
        }
        if (subtractRupeeBuffer == 0) {
            return;
        }
        // NOISE_SFX_CUT_GRASS and WAVE_SFX_RUPEE share value $05. The write is to hWaveSfx.
        playerSounds.write(ResourceSound.RUPEE);
        int step = countStep(subtractRupeeBuffer);
        subtractRupeeBuffer -= step;
        if (rupees == 0) {
            return;
        }
        rupees -= step;
        if (rupees < 0) {
            rupees = 0;
            subtractRupeeBuffer = 0;
        }
    }

    private static int countStep(int buffer) {
        // The shift and increment use the 8-bit accumulator before the cap check.
        return Math.min(9, ((buffer >> 5) + 1) & 0xFF);
    }
}
