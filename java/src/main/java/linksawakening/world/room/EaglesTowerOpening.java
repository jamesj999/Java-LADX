package linksawakening.world.room;

import linksawakening.gameplay.GameplaySoundEvent;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;

/** AnimateEaglesTowerOpening ($19:61F8). Each turn draws three groups of vertical strips. */
final class EaglesTowerOpening implements DungeonOpening {
    private static final RomAddress[] STRIPS = {
        RomSymbols.Data_019_61EC, RomSymbols.Data_019_61F0, RomSymbols.Data_019_61F4
    };

    private int frame;
    private int turn;
    private int group;

    @Override
    public int tick(RoomContents contents, RoomDoorInteractions.Dependencies dependencies, int frameCounter) {
        var sound = dependencies.entityFrame().colorShellSoundSink();
        var room = contents.room();
        int elapsed = frame++;
        if (elapsed == 0) sound.play(GameplaySoundEvent.DOOR_UNLOCKED);
        if (elapsed == 0x5F) sound.play(GameplaySoundEvent.OPEN_ANGLERS_TUNNEL);
        if (elapsed < 0xFF) return elapsed <= 0x5F ? 0 : ((0xFF - elapsed) & 4) == 0 ? 1 : -2;
        if (elapsed == 0xFF) sound.play(GameplaySoundEvent.EAGLES_TOWER_ROTATE);

        if (turn == 12) {
            for (int row = 2; row <= 4; row++) {
                int location = row * 16 + 5;
                int object = row == 2 ? 0xE1 : 0x77;
                int index = RoomConstants.ROOM_OBJECTS_BASE + location;
                room.roomObjectsArea()[index] = object;
                room.renderValues()[index] = object;
                room.gbcOverlay()[row * RoomConstants.OBJECTS_PER_ROW + 5] = object;
            }
            drawColumns(room.tileIds(), dependencies.romData(), RomSymbols.Data_019_6334, 4);
            drawColumns(room.tileAttrs(), dependencies.romData(), RomSymbols.Data_019_63A3, 1);
            dependencies.roomObjectMutations().refreshOverworldCollisionAfterObjectMutation(contents);
            contents.puzzles().dungeonOpening(null);
            contents.puzzles().tailCaveFinalMotionBlockPending(true);
            sound.play(GameplaySoundEvent.PUZZLE_SOLVED);
            return 0;
        }
        // State 2 waits for the transition timer, then states 3..5 each draw once.
        if (elapsed < 0x101 || (elapsed - 0x101) % 27 >= 3) return 0;
        var rom = dependencies.romData();
        var pointer = STRIPS[group].plus((turn & 1) * 2);
        drawColumns(room.tileIds(), rom, rom.pointer(pointer, pointer.bank()), 4);
        if (++group == 3) {
            group = 0;
            if (++turn == 12) {
                dependencies
                        .entityRuntimeState()
                        .outbox()
                        .pendingRoomMusicTrack(dependencies.puzzles().tailCaveResumeMusicTrack());
                // State 6 runs on the next frame.
            }
        }
        return 0;
    }

    private static void drawColumns(int[] tiles, Rom rom, RomAddress commands, int columns) {
        var cursor = rom.cursor(commands);
        for (int column = 0; column < columns; column++) {
            int offset = ((cursor.u8() << 8) | cursor.u8()) - 0x9800;
            int dest = offset / 32 * RoomConstants.ROOM_TILE_WIDTH + offset % 32;
            int length = (cursor.u8() & 0x3F) + 1;
            for (int i = 0; i < length; i++, dest += RoomConstants.ROOM_TILE_WIDTH) tiles[dest] = cursor.u8();
        }
    }
}
