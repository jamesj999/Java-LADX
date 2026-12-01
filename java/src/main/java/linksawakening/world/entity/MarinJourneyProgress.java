package linksawakening.world.entity;

/** Room-side inputs and story writes exchanged with the shore and walrus actors. */
public interface MarinJourneyProgress {
    enum Handoff {
        NONE,
        BEACH,
        ARRIVE,
        LEAVE
    }

    void startJoining();

    void setInVillage(boolean present);

    Handoff consumeHandoff();
}
