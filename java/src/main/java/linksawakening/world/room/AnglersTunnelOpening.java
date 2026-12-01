package linksawakening.world.room;

import linksawakening.gameplay.GameplaySoundEvent;
import linksawakening.rom.Rom;
import linksawakening.rom.RomSymbols;

/** Master Stalfos' overworld cascade branch ($07:696A), with CGB draw rows from $1A:7111. */
final class AnglersTunnelOpening implements DungeonOpening {
    private static final int START_DRAIN = 0x28 + 1 + 0x80;
    private int elapsed;

    @Override
    public int tick(RoomContents contents, RoomDoorInteractions.Dependencies dependencies, int frameCounter) {
        int frame = elapsed++;
        var outbox = dependencies.entityRuntimeState().outbox();
        if (frame == 0) dependencies.entityFrame().colorShellSoundSink().play(GameplaySoundEvent.DOOR_UNLOCKED);
        if (frame == 0x28) outbox.pendingRoomMusicTrack(0x4C);
        if (frame == 0x29)
            dependencies.entityFrame().colorShellSoundSink().play(GameplaySoundEvent.OPEN_ANGLERS_TUNNEL);
        if (frame <= 0x29) return 0;

        if (frame >= START_DRAIN) {
            int drainFrame = frame - START_DRAIN;
            int row = drainFrame / 32;
            if (row == 10) {
                outbox.pendingRoomMusicTrack(dependencies.puzzles().tailCaveResumeMusicTrack());
                contents.puzzles().dungeonOpening(null);
                contents.puzzles().tailCaveFinalMotionBlockPending(true);
                return 0;
            }
            drawRow(contents.room(), dependencies.romData(), row, (drainFrame & 1) == 0);
            if ((drainFrame & 63) == 0) {
                replaceObjectRow(contents.room(), dependencies.romData(), row / 2);
                dependencies.roomObjectMutations().refreshOverworldCollisionAfterObjectMutation(contents);
            }
        }
        return (frameCounter & 8) == 0 ? 0 : 2;
    }

    private static void drawRow(ActiveRoom room, Rom rom, int row, boolean firstFrame) {
        int y = rom.u8(RomSymbols.Data_007_695F.plus(row + 1)) / 8;
        int dest = y * RoomConstants.ROOM_TILE_WIDTH + 4;
        var tiles = rom.cursor((firstFrame ? RomSymbols.Data_01A_6FE5 : RomSymbols.Data_01A_6F81).plus(row * 10));
        var attrs = rom.cursor((firstFrame ? RomSymbols.Data_01A_70AD : RomSymbols.Data_01A_7049).plus(row * 10));
        for (int i = 0; i < 10; i++) {
            room.tileIds()[dest + i] = tiles.u8();
            room.tileAttrs()[dest + i] = attrs.u8();
        }
    }

    private static void replaceObjectRow(ActiveRoom room, Rom rom, int row) {
        // The fifth offset is the first byte of the adjacent Data_007_695F.
        int location = rom.u8(RomSymbols.Data_007_695B.plus(row));
        int area = RoomConstants.ROOM_OBJECTS_BASE + location;
        int overlay = (location >> 4) * RoomConstants.OBJECTS_PER_ROW + (location & 15);
        var objects = rom.cursor(RomSymbols.Data_007_6942.plus(row * 5));
        for (int i = 0; i < 5; i++) {
            int object = objects.u8();
            room.roomObjectsArea()[area + i] = object;
            room.renderValues()[area + i] = object;
            room.gbcOverlay()[overlay + i] = object;
        }
    }
}
