package linksawakening.app.screen;

import linksawakening.cutscene.FaceShrineMural;

/** The lifecycle instances retained by one session. */
public record ScreenSet(
        TitleScreen title,
        CutsceneScreen cutscene,
        FileMenuScreen fileMenu,
        FileSaveScreen fileSave,
        LetterPictureScreen letterPicture,
        WorldMapScreen worldMap,
        Cinematics cinematics,
        GameplayScreen gameplay) {
    public record Cinematics(EndingScreen ending, MarinBeachScreen beach, RoomPictureScreen<FaceShrineMural> mural) {}

    public Screen screen(ScreenKind kind) {
        return switch (kind) {
            case TITLE -> title;
            case CUTSCENE -> cutscene;
            case FILE_MENU -> fileMenu;
            case FILE_SAVE -> fileSave;
            case LETTER_PICTURE -> letterPicture;
            case WORLD_MAP -> worldMap;
            case MARIN_BEACH -> cinematics.beach();
            case FACE_SHRINE_MURAL -> cinematics.mural();
            case ENDING -> cinematics.ending();
            case GAMEPLAY -> gameplay;
        };
    }
}
