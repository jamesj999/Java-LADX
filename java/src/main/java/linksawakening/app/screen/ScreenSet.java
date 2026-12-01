package linksawakening.app.screen;

/** The lifecycle instances retained by one session. */
public record ScreenSet(
        TitleScreen title,
        CutsceneScreen cutscene,
        FileMenuScreen fileMenu,
        FileSaveScreen fileSave,
        LetterPictureScreen letterPicture,
        WorldMapScreen worldMap,
        EndingScreen ending,
        MarinBeachScreen beach,
        GameplayScreen gameplay) {
    public Screen screen(ScreenKind kind) {
        return switch (kind) {
            case TITLE -> title;
            case CUTSCENE -> cutscene;
            case FILE_MENU -> fileMenu;
            case FILE_SAVE -> fileSave;
            case LETTER_PICTURE -> letterPicture;
            case WORLD_MAP -> worldMap;
            case MARIN_BEACH -> beach;
            case ENDING -> ending;
            case GAMEPLAY -> gameplay;
        };
    }
}
