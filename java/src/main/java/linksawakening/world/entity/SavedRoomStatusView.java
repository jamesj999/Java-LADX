package linksawakening.world.entity;

/**
 * Read-only access to the saved room-status tables ({@code wOverworldRoomStatus} $D800,
 * {@code wIndoorARoomStatus} $D900 and {@code wIndoorBRoomStatus} $DA00) for handlers that test
 * another room's flags. The view reads the live tables; writes go through entity events.
 */
public interface SavedRoomStatusView {
    /** No loaded save tables: every room reads as zero. */
    SavedRoomStatusView NONE = new SavedRoomStatusView() {
        @Override
        public int overworld(int roomId) {
            return 0;
        }

        @Override
        public int indoorA(int roomId) {
            return 0;
        }

        @Override
        public int indoorB(int roomId) {
            return 0;
        }
    };

    int overworld(int roomId);

    int indoorA(int roomId);

    int indoorB(int roomId);

    /** Live view over caller-owned tables of at least {@code $100} bytes each. */
    static SavedRoomStatusView of(byte[] overworld, byte[] indoorA, byte[] indoorB) {
        class LiveTables implements SavedRoomStatusView {
            private final byte[] overworld;
            private final byte[] indoorA;
            private final byte[] indoorB;

            LiveTables(byte[] overworld, byte[] indoorA, byte[] indoorB) {
                this.overworld = overworld;
                this.indoorA = indoorA;
                this.indoorB = indoorB;
            }

            @Override
            public int overworld(int roomId) {
                return Byte.toUnsignedInt(overworld[roomId & 0xFF]);
            }

            @Override
            public int indoorA(int roomId) {
                return Byte.toUnsignedInt(indoorA[roomId & 0xFF]);
            }

            @Override
            public int indoorB(int roomId) {
                return Byte.toUnsignedInt(indoorB[roomId & 0xFF]);
            }
        }
        return new LiveTables(overworld, indoorA, indoorB);
    }
}
