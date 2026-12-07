package linksawakening.world.room;

import java.util.Arrays;
import linksawakening.gameplay.GameplaySoundEvent;
import linksawakening.rom.Rom;
import linksawakening.rom.RomAddress;
import linksawakening.rom.RomSymbols;
import linksawakening.world.entity.EntityPlayerSpawns;

/** Room $8C branch of AnimateDungeonDoorOpening ($19:6841). */
final class FaceShrineOpening implements DungeonOpening {
    private enum Phase {
        UNLOCK,
        SHAKE,
        DRAW_TOP,
        DRAW_BOTTOM
    }

    private final EntityPlayerSpawns spawns;
    private Phase phase = Phase.UNLOCK;
    private int countdown;
    private int stage;

    FaceShrineOpening(EntityPlayerSpawns spawns) {
        this.spawns = spawns;
    }

    @Override
    public int tick(RoomContents contents, RoomDoorInteractions.Dependencies dependencies, int frameCounter) {
        var sound = dependencies.entityFrame().colorShellSoundSink();
        switch (phase) {
            case UNLOCK -> {
                sound.play(GameplaySoundEvent.DOOR_UNLOCKED);
                phase = Phase.SHAKE;
                countdown = 0xAC;
                return -2;
            }
            case SHAKE -> {
                --countdown;
                if (countdown == 0xA0) sound.play(GameplaySoundEvent.OPEN_FACE_SHRINE);
                if (countdown == 0) {
                    sound.play(GameplaySoundEvent.MAGIC_POWDER_POOF);
                    phase = Phase.DRAW_TOP;
                }
                // $19:688D: the initial private timer expires at the first draw.
                // Later rise stages reset only the transition timer.
                if ((stage != 0 || countdown == 0) && (frameCounter & 3) == 0) {
                    spawns.spawnFaceShrineDust(dependencies.romData());
                }
            }
            case DRAW_TOP -> {
                draw(contents.room(), dependencies.romData(), true);
                if (stage == 3)
                    dependencies
                            .entityRuntimeState()
                            .outbox()
                            .pendingRoomMusicTrack(dependencies.puzzles().tailCaveResumeMusicTrack());
                phase = Phase.DRAW_BOTTOM;
            }
            case DRAW_BOTTOM -> {
                draw(contents.room(), dependencies.romData(), false);
                if (++stage == 4) {
                    dependencies.roomState()
                                    .overworldRoomStatus()[contents.room().roomId()] |=
                            RoomSessionRules.ROOM_STATUS_EVENT_2;
                    openDoor(contents, dependencies);
                    sound.play(GameplaySoundEvent.PUZZLE_SOLVED);
                    contents.puzzles().dungeonOpening(null);
                    contents.puzzles().tailCaveFinalMotionBlockPending(true);
                    return 0;
                }
                phase = Phase.SHAKE;
                countdown = 0x30;
                return 1;
            }
        }
        return (countdown & 4) == 0 ? 1 : -2;
    }

    private void draw(ActiveRoom room, Rom rom, boolean top) {
        drawRows(room.tileIds(), rom, top ? RomSymbols.Data_019_6821 : RomSymbols.Data_019_6829);
        drawRows(room.tileAttrs(), rom, top ? RomSymbols.Data_019_6831 : RomSymbols.Data_019_6839);
    }

    private void drawRows(int[] tiles, Rom rom, RomAddress pointers) {
        var commands = rom.cursor(rom.pointer(pointers.plus(stage * 2), pointers.bank()));
        for (int row = 0; row < 4; row++) {
            int bgOffset = ((commands.u8() << 8) | commands.u8()) - 0x9800;
            int dest = (bgOffset / 32) * RoomConstants.ROOM_TILE_WIDTH + bgOffset % 32;
            int header = commands.u8();
            int length = (header & 0x3F) + 1;
            if ((header & 0x40) != 0) Arrays.fill(tiles, dest, dest + length, commands.u8());
            else for (int i = 0; i < length; i++) tiles[dest + i] = commands.u8();
        }
    }

    private static void openDoor(RoomContents contents, RoomDoorInteractions.Dependencies dependencies) {
        ActiveRoom room = contents.room();
        LoadedRoom raised = dependencies
                .roomLoader()
                .loadOverworld(room.roomId(), 0, dependencies.roomState().overworldRoomStatus());
        int[] objects = raised.roomObjectsArea();
        int[] overlay = raised.gbcOverlay();
        int[] renderValues = raised.renderValues();
        // $19:6961 updates just the five shrine columns in rows 0 through 3.
        for (int row = 0; row < 4; row++) {
            int pos = RoomConstants.ROOM_OBJECTS_BASE + row * RoomConstants.ROOM_OBJECT_ROW_STRIDE + 1;
            int overlayPos = row * RoomConstants.OBJECTS_PER_ROW + 1;
            System.arraycopy(objects, pos, room.roomObjectsArea(), pos, 5);
            System.arraycopy(renderValues, pos, room.renderValues(), pos, 5);
            System.arraycopy(overlay, overlayPos, room.gbcOverlay(), overlayPos, 5);
        }
        room.warps().addAll(raised.warps());
        dependencies.roomObjectMutations().refreshOverworldCollisionAfterObjectMutation(contents);
    }
}
