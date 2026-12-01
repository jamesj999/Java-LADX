package linksawakening.state;

import java.util.Objects;

/** Player inventory and wallet writes made by the song teachers in bank $18. */
public final class OcarinaLessons {
    private final PlayerState player;

    public OcarinaLessons(PlayerState player) {
        this.player = Objects.requireNonNull(player);
    }

    public boolean marinInAnimalVillage() {
        return player.progression().marinInAnimalVillage();
    }

    public boolean hasOcarina() {
        return player.inventory().owns(InventoryItem.OCARINA.romValue());
    }

    public boolean learned(OcarinaSong song) {
        return (player.progression().ocarinaSongFlags() & song.romValue()) != 0;
    }

    public boolean payMamu() {
        if (player.wallet().rupees() < 300) return false;
        player.wallet().queueRupeeDebit(300);
        return true;
    }

    public void learn(OcarinaSong song) {
        var progression = player.progression();
        progression.setSelectedSongIndex(song.selectionIndex());
        progression.setOcarinaSongFlags(progression.ocarinaSongFlags() | song.romValue());
    }
}
