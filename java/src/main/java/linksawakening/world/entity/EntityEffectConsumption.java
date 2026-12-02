package linksawakening.world.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import linksawakening.world.entity.event.BombExplosionEvent;
import linksawakening.world.entity.event.ChestRewardEvent;
import linksawakening.world.entity.event.DialogRequest;
import linksawakening.world.entity.event.DungeonWarpRequest;
import linksawakening.world.entity.event.EntityCombatEvent;
import linksawakening.world.entity.event.FacadeFloor;
import linksawakening.world.entity.event.GhostQuestEvent;
import linksawakening.world.entity.event.HeartContainerRewardEvent;
import linksawakening.world.entity.event.HeartPiecePickupUpdate;
import linksawakening.world.entity.event.HinoxLinkEffectRequest;
import linksawakening.world.entity.event.HoleFilled;
import linksawakening.world.entity.event.InstrumentCompletionEvent;
import linksawakening.world.entity.event.InstrumentRewardEvent;
import linksawakening.world.entity.event.KeyQuicksandEvent;
import linksawakening.world.entity.event.KeyRewardEvent;
import linksawakening.world.entity.event.KikiBridgePlank;
import linksawakening.world.entity.event.LikeLikeEvent;
import linksawakening.world.entity.event.LinkAttackClearRequest;
import linksawakening.world.entity.event.LinkAttackStepRequest;
import linksawakening.world.entity.event.LinkFacingRequest;
import linksawakening.world.entity.event.LinkFallenPoseRequest;
import linksawakening.world.entity.event.LinkFinalPositionRequest;
import linksawakening.world.entity.event.LinkHeldItemPoseRequest;
import linksawakening.world.entity.event.LinkMotionBlockRequest;
import linksawakening.world.entity.event.LinkSwordFinalPoseRequest;
import linksawakening.world.entity.event.LinkSwordSpinPoseRequest;
import linksawakening.world.entity.event.MadamMeowMeowFullHealRequest;
import linksawakening.world.entity.event.MamuStageCue;
import linksawakening.world.entity.event.OwlEventCompletion;
import linksawakening.world.entity.event.RichardProgressEvent;
import linksawakening.world.entity.event.RoomObjectChange;
import linksawakening.world.entity.event.RoomStatusPersistenceRequest;
import linksawakening.world.entity.event.RoosterLinkStateRequest;
import linksawakening.world.entity.event.ScreenShakeRequest;
import linksawakening.world.entity.event.SideViewPlatformLinkRequest;
import linksawakening.world.entity.event.SideViewPotLinkRequest;
import linksawakening.world.entity.event.SlimeKeyRewardEvent;
import linksawakening.world.entity.event.SwordPickupRewardEvent;
import linksawakening.world.entity.event.ThrownBackgroundCollisionEvent;
import linksawakening.world.entity.event.ToadstoolRewardEvent;
import linksawakening.world.entity.event.TractorPull;
import linksawakening.world.entity.event.TradeSequenceEvent;
import linksawakening.world.entity.event.WarpLinkStateRequest;
import linksawakening.world.entity.event.WeatherVaneShift;
import linksawakening.world.entity.event.WitchExchangeEvent;
import linksawakening.world.entity.event.WitchRewardEvent;

/** Typed outbox consumption preserving pre-tick staging and immutable snapshots. */
public final class EntityEffectConsumption {
    private final EntityEventChannels events;
    private final EntityPresentationState presentationState;
    private final EntityRoomVariables roomVariables;

    EntityEffectConsumption(
            EntityEventChannels events, EntityPresentationState presentationState, EntityRoomVariables roomVariables) {
        this.events = Objects.requireNonNull(events, "events");
        this.presentationState = Objects.requireNonNull(presentationState, "presentationState");
        this.roomVariables = Objects.requireNonNull(roomVariables, "roomVariables");
    }

    public boolean consumePendingSwitchBlockAnimationRequest() {
        boolean pending = roomVariables.readPendingSwitchBlockAnimationRequest();
        roomVariables.writePendingSwitchBlockAnimationRequest(false);
        return pending;
    }

    public int consumePendingClearedEntityMask() {
        int pending = roomVariables.readPendingClearedEntityMask();
        roomVariables.writePendingClearedEntityMask(0);
        return pending;
    }

    public int consumePendingRoomStatusMask() {
        int pending = roomVariables.readPendingRoomStatusMask();
        roomVariables.writePendingRoomStatusMask(0);
        return pending;
    }

    public List<EntityCombatEvent> consumePendingEntityEvents() {
        var first = this.events.pendingPreTickEntityEvents();
        var second = this.events.pendingEntityEvents();
        int size = first.size() + second.size();
        if (size == 0) return List.of();
        List<EntityCombatEvent> pending = new ArrayList<>(size);
        for (int i = 0; i < first.size(); i++) pending.add(first.get(i));
        for (int i = 0; i < second.size(); i++) pending.add(second.get(i));
        events.clearPendingPreTickEntityEvents();
        events.clearPendingEntityEvents();
        return List.copyOf(pending);
    }

    public List<ThrownBackgroundCollisionEvent> consumePendingThrownBackgroundCollisions() {
        return events.drainChannel(ThrownBackgroundCollisionEvent.class, "pendingThrownBackgroundCollisions");
    }

    public List<DungeonWarpRequest> consumePendingDungeonWarpRequests() {
        return events.drainChannel(DungeonWarpRequest.class, "pendingDungeonWarpRequests");
    }

    public List<WarpLinkStateRequest> consumePendingWarpLinkStateRequests() {
        return events.drainChannel(WarpLinkStateRequest.class, "pendingWarpLinkStateRequests");
    }

    public List<LinkFinalPositionRequest> consumePendingLinkFinalPositionRequests() {
        return events.drainChannel(LinkFinalPositionRequest.class, "pendingLinkFinalPositionRequests");
    }

    public List<RoosterLinkStateRequest> consumePendingRoosterLinkStateRequests() {
        return events.drainChannel(RoosterLinkStateRequest.class, "pendingRoosterLinkStateRequests");
    }

    public List<LinkMotionBlockRequest> consumePendingLinkMotionBlockRequests() {
        return events.drainChannel(LinkMotionBlockRequest.class, "pendingLinkMotionBlockRequests");
    }

    public List<SideViewPlatformLinkRequest> consumePendingSideViewPlatformLinkRequests() {
        return events.drainChannel(SideViewPlatformLinkRequest.class, "pendingSideViewPlatformLinkRequests");
    }

    public List<SideViewPotLinkRequest> consumePendingSideViewPotLinkRequests() {
        return events.drainChannel(SideViewPotLinkRequest.class, "pendingSideViewPotLinkRequests");
    }

    public List<HinoxLinkEffectRequest> consumePendingHinoxLinkEffectRequests() {
        return events.drainChannel(HinoxLinkEffectRequest.class, "pendingHinoxLinkEffectRequests");
    }

    public List<LinkFallenPoseRequest> consumePendingLinkFallenPoseRequests() {
        return events.drainChannel(LinkFallenPoseRequest.class, "pendingLinkFallenPoseRequests");
    }

    public List<TractorPull> consumePendingTractorPulls() {
        return events.drainChannel(TractorPull.class, "pendingTractorPulls");
    }

    public List<LinkFacingRequest> consumePendingLinkFacingRequests() {
        return events.drainChannel(LinkFacingRequest.class, "pendingLinkFacingRequests");
    }

    public List<LinkAttackClearRequest> consumePendingLinkAttackClearRequests() {
        return events.drainChannel(LinkAttackClearRequest.class, "pendingLinkAttackClearRequests");
    }

    public List<LinkAttackStepRequest> consumePendingLinkAttackStepRequests() {
        var first = this.events.pendingPreTickLinkAttackStepRequests();
        var second = this.events.pendingLinkAttackStepRequests();
        int size = first.size() + second.size();
        if (size == 0) return List.of();
        List<LinkAttackStepRequest> pending = new ArrayList<>(size);
        for (int i = 0; i < first.size(); i++) pending.add(first.get(i));
        for (int i = 0; i < second.size(); i++) pending.add(second.get(i));
        events.clearPendingPreTickLinkAttackStepRequests();
        events.clearPendingLinkAttackStepRequests();
        return List.copyOf(pending);
    }

    public List<FacadeFloor> consumeFacadeFloors() {
        return events.drainChannel(FacadeFloor.class, "facadeFloors");
    }

    public List<MamuStageCue> consumeMamuStageCues() {
        return events.drainChannel(MamuStageCue.class, "mamuStageCues");
    }

    public List<KikiBridgePlank> consumeBridgePlanks() {
        return events.drainChannel(KikiBridgePlank.class, "bridgePlanks");
    }

    public List<WeatherVaneShift> consumeWeatherVaneShifts() {
        return events.drainChannel(WeatherVaneShift.class, "weatherVaneShifts");
    }

    public List<GhostQuestEvent> consumeGhostQuestEvents() {
        return events.drainChannel(GhostQuestEvent.class, "ghostQuestEvents");
    }

    public List<RoomObjectChange> consumeRoomObjectChanges() {
        return events.drainChannel(RoomObjectChange.class, "roomObjectChanges");
    }

    public List<HoleFilled> consumeHolesFilled() {
        return events.drainChannel(HoleFilled.class, "holesFilled");
    }

    public List<RoomStatusPersistenceRequest> consumePendingRoomStatusPersistenceRequests() {
        return events.drainChannel(RoomStatusPersistenceRequest.class, "pendingRoomStatusPersistenceRequests");
    }

    public List<LinkHeldItemPoseRequest> consumePendingLinkHeldItemPoseRequests() {
        return events.drainChannel(LinkHeldItemPoseRequest.class, "pendingLinkHeldItemPoseRequests");
    }

    public List<LinkSwordSpinPoseRequest> consumePendingLinkSwordSpinPoseRequests() {
        return events.drainChannel(LinkSwordSpinPoseRequest.class, "pendingLinkSwordSpinPoseRequests");
    }

    public List<LinkSwordFinalPoseRequest> consumePendingLinkSwordFinalPoseRequests() {
        return events.drainChannel(LinkSwordFinalPoseRequest.class, "pendingLinkSwordFinalPoseRequests");
    }

    public List<ScreenShakeRequest> consumePendingScreenShakeRequests() {
        return events.drainChannel(ScreenShakeRequest.class, "pendingScreenShakeRequests");
    }

    public List<ChestRewardEvent> consumePendingChestRewardEvents() {
        return events.drainChannel(ChestRewardEvent.class, "pendingChestRewardEvents");
    }

    public List<KeyRewardEvent> consumePendingKeyRewardEvents() {
        return events.drainChannel(KeyRewardEvent.class, "pendingKeyRewardEvents");
    }

    public List<SlimeKeyRewardEvent> consumePendingSlimeKeyRewardEvents() {
        return events.drainChannel(SlimeKeyRewardEvent.class, "pendingSlimeKeyRewardEvents");
    }

    public List<KeyQuicksandEvent> consumePendingKeyQuicksandEvents() {
        return events.drainChannel(KeyQuicksandEvent.class, "pendingKeyQuicksandEvents");
    }

    public void applyPendingBackgroundPalettes(int[][] destination) {
        presentationState.applyPendingBackgroundPalettes(destination);
    }

    public int consumePendingMusicTrack() {
        int pending = presentationState.readPendingMusicTrack();
        presentationState.writePendingMusicTrack(-1);
        return pending;
    }

    public int consumePendingMusicFadeOutCountdown() {
        int pending = presentationState.readPendingMusicFadeOutCountdown();
        presentationState.writePendingMusicFadeOutCountdown(0);
        return pending;
    }

    public List<LikeLikeEvent> consumePendingLikeLikeEvents() {
        return events.drainChannel(LikeLikeEvent.class, "pendingLikeLikeEvents");
    }

    public List<DialogRequest> consumePendingDialogRequests() {
        return events.drainChannel(DialogRequest.class, "pendingDialogRequests");
    }

    public List<BombExplosionEvent> consumeBombExplosionEvents() {
        return events.drainChannel(BombExplosionEvent.class, "pendingBombExplosionEvents");
    }

    public List<HeartPiecePickupUpdate> consumeHeartPieceUpdates() {
        var result = List.copyOf(events.heartPieceUpdates());
        events.clearHeartPieceUpdates();
        return result;
    }

    public List<HeartContainerRewardEvent> consumePendingHeartContainerRewards() {
        List<HeartContainerRewardEvent> rewards = List.copyOf(this.events.pendingHeartContainerRewards());
        this.events.clearPendingHeartContainerRewards();
        return rewards;
    }

    public List<MadamMeowMeowFullHealRequest> consumePendingMadamMeowMeowFullHealRequests() {
        List<MadamMeowMeowFullHealRequest> requests = List.copyOf(this.events.pendingMadamMeowMeowFullHealRequests());
        this.events.clearPendingMadamMeowMeowFullHealRequests();
        return requests;
    }

    public List<SwordPickupRewardEvent> consumePendingSwordPickupRewards() {
        List<SwordPickupRewardEvent> rewards = List.copyOf(this.events.pendingSwordPickupRewards());
        this.events.clearPendingSwordPickupRewards();
        return rewards;
    }

    public List<ToadstoolRewardEvent> consumePendingToadstoolRewards() {
        List<ToadstoolRewardEvent> rewards = List.copyOf(this.events.pendingToadstoolRewards());
        this.events.clearPendingToadstoolRewards();
        return rewards;
    }

    public List<InstrumentRewardEvent> consumePendingInstrumentRewards() {
        List<InstrumentRewardEvent> rewards = List.copyOf(this.events.pendingInstrumentRewards());
        this.events.clearPendingInstrumentRewards();
        return rewards;
    }

    public List<InstrumentCompletionEvent> consumePendingInstrumentCompletions() {
        List<InstrumentCompletionEvent> completions = List.copyOf(this.events.pendingInstrumentCompletions());
        this.events.clearPendingInstrumentCompletions();
        return completions;
    }

    public List<RichardProgressEvent> consumePendingRichardProgressEvents() {
        List<RichardProgressEvent> events = List.copyOf(this.events.pendingRichardProgressEvents());
        this.events.clearPendingRichardProgressEvents();
        return events;
    }

    public List<WitchExchangeEvent> consumePendingWitchExchangeEvents() {
        List<WitchExchangeEvent> events = List.copyOf(this.events.pendingWitchExchangeEvents());
        this.events.clearPendingWitchExchangeEvents();
        return events;
    }

    public List<WitchRewardEvent> consumePendingWitchRewardEvents() {
        List<WitchRewardEvent> events = List.copyOf(this.events.pendingWitchRewardEvents());
        this.events.clearPendingWitchRewardEvents();
        return events;
    }

    public List<TradeSequenceEvent> consumePendingTradeSequenceEvents() {
        List<TradeSequenceEvent> events = List.copyOf(this.events.pendingTradeSequenceEvents());
        this.events.clearPendingTradeSequenceEvents();
        return events;
    }

    public List<OwlEventCompletion> consumePendingOwlEventCompletions() {
        List<OwlEventCompletion> completions = List.copyOf(this.events.pendingOwlEventCompletions());
        this.events.clearPendingOwlEventCompletions();
        return completions;
    }
}
