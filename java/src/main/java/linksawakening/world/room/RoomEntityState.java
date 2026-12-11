package linksawakening.world.room;

import java.util.List;
import linksawakening.gameplay.GameplaySoundSink;
import linksawakening.state.OcarinaLessons;
import linksawakening.state.PlayerRewards;
import linksawakening.state.PlayerState;
import linksawakening.state.ShopPurchases;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.LinkAttackClearRequest;
import linksawakening.world.entity.event.SwordPickupRewardEvent;

public interface RoomEntityState {
    void resetGuardianAcornCounterOnHurt();

    void setEntityActionButtonsHeld(boolean actionButtonsHeld);

    boolean gelClingingToLink();

    boolean npcTalkReservesA();

    void setEntityDialogActive(boolean active);

    void setEntityTalkState(boolean inventoryAppearing, int dialogCooldown, int windowY);

    void setEntityActionButtonsHeld(boolean actionButtonAHeld, boolean actionButtonBHeld);

    void setToadstoolPlayerState(boolean hasToadstool, int magicPowderCount);

    void setEntityScreenShakeCountdown(int countdown);

    void setSecretSeashellPegasusCollisionState(
            boolean screenShakeActive, boolean collisionActive, int collisionX, int collisionY);

    void setEntityPowerBraceletButtonHeld(boolean buttonHeld);

    void setEntityBombButtonHeld(boolean buttonHeld);

    void setEntityAttackStepAnimationCountdown(int countdown);

    void advanceBoomerangSoundClock(boolean worldGameplay);

    boolean deferContactRecoil(int slot, int linkX, int linkY);

    List<LinkAttackClearRequest> consumeLinkAttackClearRequests();

    boolean gotItemPresentationActive();

    boolean saleTradeInProgress();

    boolean powerUpPickupSequenceActive();

    boolean swordPickupSequenceActive();

    List<SwordPickupRewardEvent> consumeSwordPickupRewards();

    List<DialogRequest> consumeEntityDialogRequests();

    /** Advances world tile transfers and returns whether Link can upload his body tiles. */
    boolean tickGameplayVBlank();

    int clearEntity(int slot);

    int entityDefaultMusicTrack();

    int entityHealth(int slot);

    void setOcarinaLessons(OcarinaLessons lesson);

    void setSeashellMansionRewards(PlayerRewards rewards);

    void setMinigamePlayer(PlayerState player);

    boolean raftMounted();

    boolean nearRaft();

    void resetRaftRide();

    void setShopPurchases(ShopPurchases purchases);

    void setColorShellSoundSink(GameplaySoundSink soundSink);
}
