package linksawakening.state;

import java.util.Objects;

/** Player inventory and wallet writes made by Mamu in bank $18. */
public final class MamuLesson {
    private final PlayerState player;

    public MamuLesson(PlayerState player) {
        this.player = Objects.requireNonNull(player);
    }

    public boolean hasOcarina() {
        return player.inventory().owns(InventoryItem.OCARINA.romValue());
    }

    public boolean learned() {
        return (player.progression().ocarinaSongFlags() & OcarinaSong.FROGS_SONG_OF_THE_SOUL.romValue()) != 0;
    }

    public boolean pay() {
        if (player.wallet().rupees() < 300) return false;
        player.wallet().queueRupeeDebit(300);
        return true;
    }

    public void learn() {
        var song = OcarinaSong.FROGS_SONG_OF_THE_SOUL;
        var progression = player.progression();
        progression.setSelectedSongIndex(song.selectionIndex());
        progression.setOcarinaSongFlags(progression.ocarinaSongFlags() | song.romValue());
    }
}
