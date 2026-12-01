package linksawakening.dialog;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** DialogDrawNextCharacterHandler: ordered opening, reveal, paging, choice and closing transitions. */
public final class DialogController {

    private static final int LINK_Y_BOX_THRESHOLD = 0x48;
    private static final int DIALOG_COOLDOWN = 0x18;
    private static final char ASK_MARKER = '\u00FE';

    private static final List<SoundEvent> TEXT_PRINT = List.of(SoundEvent.TEXT_PRINT);
    private static final List<SoundEvent> DIALOG_BREAK = List.of(SoundEvent.DIALOG_BREAK);
    private static final List<SoundEvent> MOVE_SELECTION = List.of(SoundEvent.MOVE_SELECTION);

    private final int lineWidth;
    private boolean romTimed;
    private int openingAge;
    private int closingAge = -1;
    private int scrollAge = -1;
    private int scrollBase;
    private String scrollPrevious = "";
    private String retainedLine = "";
    private boolean shiftedPage;
    private String text = "";
    private final DialogTextLayout renderLayout = new DialogTextLayout();
    private String cachedSource;
    private String cachedRetainedLine;
    private String cachedVisibleText;
    private int cachedPageStart, cachedEnd, cachedScrollBase;
    private boolean cachedShiftedPage;
    private int pageStart;
    private int pageCharacterStart;
    private int visibleCharactersOnPage;
    private int visibleNonSpaceCharactersOnPage;
    private int revealTicks;
    private int dialogCooldown;
    private int romDialogId = -1;
    private boolean active;
    private boolean tileTransferPending;
    private boolean interactionLocked;
    private boolean waitingForPageAdvance;
    private int pageWaitAge;
    private boolean choicePrompt;
    private int choiceSelectionIndex;
    private BoxPosition boxPosition = BoxPosition.BOTTOM;
    private final List<SoundEvent> soundEvents = new ArrayList<>();

    private final DialogText textPreparation;

    public DialogController(int lineWidth) {
        if (lineWidth <= 0) {
            throw new IllegalArgumentException("lineWidth must be positive");
        }
        this.lineWidth = lineWidth;
        this.textPreparation = new DialogText(lineWidth);
    }

    /** Gameplay timing includes the source BG save/setup and five row writes. */
    public static DialogController forGameplay() {
        DialogController dialog = new DialogController(16);
        dialog.romTimed = true;
        return dialog;
    }

    public boolean isBoxRowVisible(int row) {
        if (!romTimed) return true;
        if (closingAge >= 0 && closingAge >= DialogRomLayout.closingFrameForRow(row)) return false;
        return openingAge >= DialogRomLayout.openingFrameForRow(row);
    }

    public void open(String text) {
        open(text, BoxPosition.BOTTOM, false);
    }

    public void open(String text, BoxPosition boxPosition) {
        open(text, boxPosition, false);
    }

    public void openPreformatted(String text) {
        open(text, BoxPosition.BOTTOM, true);
    }

    public void openPreformatted(String text, BoxPosition boxPosition) {
        open(text, boxPosition, true);
    }

    public void openPreformatted(String text, BoxPosition boxPosition, int romDialogId) {
        openPreformatted(text, boxPosition);
        this.romDialogId = romDialogId;
    }

    public void openPreformattedForLinkY(String text, int linkY) {
        openPreformatted(text, linkY < LINK_Y_BOX_THRESHOLD ? BoxPosition.BOTTOM : BoxPosition.TOP);
    }

    public void openPreformattedForLinkY(String text, int linkY, int romDialogId) {
        openPreformatted(text, linkY < LINK_Y_BOX_THRESHOLD ? BoxPosition.BOTTOM : BoxPosition.TOP, romDialogId);
    }

    public int romDialogId() {
        return active ? romDialogId : -1;
    }

    /** True while this frame is using the world draw-command buffer for dialog tiles. */
    public boolean tileTransferPending() {
        return tileTransferPending;
    }

    public void tick() {
        tileTransferPending = false;
        if (active && closingAge >= 0) {
            closingAge++;
            tileTransferPending = closingAge >= 2 && closingAge <= 6;
            if (closingAge >= 8) finishClosing();
            return;
        }
        if (active && romTimed && openingAge < 10) {
            openingAge++;
            tileTransferPending = openingAge >= 5 && openingAge <= 9;
            return;
        }
        // DialogBeginScrolling shifts eight pixels; DialogFinishScrolling
        // waits eight frames, then shifts the remaining eight pixels.
        if (active && scrollAge >= 0) {
            scrollAge++;
            tileTransferPending = scrollAge == 1 || scrollAge == 10;
            if (scrollAge >= 10) scrollAge = -1;
            return;
        }
        if (active && waitingForPageAdvance) pageWaitAge++;
        if (!active || waitingForPageAdvance || choicePrompt) {
            return;
        }
        if (visibleCharactersOnPage >= currentPageLength()) {
            if (isAtChoicePromptMarker()) {
                enterChoicePrompt();
            }
            return;
        }
        // ClearLetterPixels and DialogDrawNextCharacterHandler occupy successive VBlanks.
        tileTransferPending = romTimed;
        revealTicks++;
        if (revealTicks % 2 != 0) {
            return;
        }
        char revealed = charAtVisibleCell(pageStart, visibleCharactersOnPage);
        if (revealed == ASK_MARKER) {
            tileTransferPending = false;
            enterChoicePrompt();
            return;
        }
        visibleCharactersOnPage++;
        if (!Character.isWhitespace(revealed)) {
            visibleNonSpaceCharactersOnPage++;
            int soundClock = romTimed ? visibleCharactersOnPage : visibleNonSpaceCharactersOnPage;
            if ((soundClock & 0x01) == 1) {
                soundEvents.add(SoundEvent.TEXT_PRINT);
            }
        }
        // The ROM also scrolls a full odd final line before checking its terminator.
        if (romTimed && shiftedPage && visibleCharactersOnPage == lineWidth && currentPageLength() >= lineWidth) {
            beginScroll(visibleText());
            scrollBase = lineWidth;
        }
        enterPageWaitIfNeeded();
    }

    public int textScrollOffset() {
        return scrollAge > 0 ? 8 : 0;
    }

    public int characterIndex() {
        return pageStart + visibleCharactersOnPage;
    }

    /** ROM text has no layout newlines between 16-character rows. */
    public int romCharacterIndex() {
        return active ? pageCharacterStart + visibleCharactersOnPage : 0;
    }

    public void setInteractionLocked(boolean locked) {
        interactionLocked = locked;
    }

    public void advance() {
        if (interactionLocked) return;
        if (romTimed && (openingAge < 10 || scrollAge >= 0 || closingAge >= 0)) return;
        if (!active) {
            return;
        }
        if (choicePrompt) {
            closeDialog();
            return;
        }
        if (waitingForPageAdvance) {
            if (romTimed) {
                beginScroll(visibleText());
                shiftedPage = true;
                scrollBase = 0;
            }
            pageStart = nextPageStart();
            pageCharacterStart += visibleCharactersOnPage;
            visibleCharactersOnPage = 0;
            visibleNonSpaceCharactersOnPage = 0;
            revealTicks = 0;
            waitingForPageAdvance = false;
        } else if (visibleCharactersOnPage < currentPageLength()) {
            if (romTimed) return;
            visibleCharactersOnPage = currentPageLength();
            enterPageWaitIfNeeded();
        } else if (isAtChoicePromptMarker()) {
            enterChoicePrompt();
        } else {
            closeDialog();
        }
    }

    public boolean isActive() {
        return active;
    }

    public boolean isWaitingForPageAdvance() {
        return waitingForPageAdvance && (!romTimed || pageWaitAge > 0);
    }

    public boolean allowsResourceUpdates() {
        return !active
                || choicePrompt
                || (closingAge < 0
                        && !waitingForPageAdvance
                        && !hasNextPage()
                        && visibleCharactersOnPage >= currentPageLength()
                        && !isAtChoicePromptMarker());
    }

    public boolean isChoicePrompt() {
        return choicePrompt;
    }

    public int choiceSelectionIndex() {
        return choiceSelectionIndex;
    }

    public void moveChoiceSelection(int delta) {
        if (!choicePrompt || closingAge >= 0 || delta == 0) {
            return;
        }
        choiceSelectionIndex ^= 0x01;
        soundEvents.add(SoundEvent.MOVE_SELECTION);
    }

    public int dialogCooldown() {
        return dialogCooldown;
    }

    public void tickGameplayFrameCooldown() {
        if (dialogCooldown > 0) {
            dialogCooldown--;
        }
    }

    public void openForLinkY(String text, int linkY) {
        open(text, linkY < LINK_Y_BOX_THRESHOLD ? BoxPosition.BOTTOM : BoxPosition.TOP);
    }

    public BoxPosition boxPosition() {
        return boxPosition;
    }

    public int boxY() {
        return boxPosition.y();
    }

    public List<SoundEvent> consumeSoundEvents() {
        List<SoundEvent> events = soundEvents.size() == 1
                ? switch (soundEvents.getFirst()) {
                    case TEXT_PRINT -> TEXT_PRINT;
                    case DIALOG_BREAK -> DIALOG_BREAK;
                    case MOVE_SELECTION -> MOVE_SELECTION;
                }
                : List.copyOf(soundEvents);
        soundEvents.clear();
        return events;
    }

    // Identity distinguishes cache generations or explicit sentinels; equal payloads must not coalesce.
    @SuppressWarnings("ReferenceEquality")
    public String visibleText() {
        if (scrollAge >= 0) return scrollAge == 0 ? scrollPrevious : retainedLine;
        int end = visibleEnd();
        if (cachedSource == text
                && cachedPageStart == pageStart
                && cachedEnd == end
                && cachedShiftedPage == shiftedPage
                && cachedRetainedLine == retainedLine
                && cachedScrollBase == scrollBase) return cachedVisibleText;
        cachedSource = text;
        cachedPageStart = pageStart;
        cachedEnd = end;
        cachedShiftedPage = shiftedPage;
        cachedRetainedLine = retainedLine;
        cachedScrollBase = scrollBase;
        if (romTimed && shiftedPage) {
            String revealed = text.substring(pageStart, end).replace("\n", "");
            cachedVisibleText = retainedLine + "\n" + revealed.substring(Math.min(scrollBase, revealed.length()));
        } else {
            cachedVisibleText = pageStart >= end ? "" : text.substring(pageStart, end);
        }
        return cachedVisibleText;
    }

    public void setThiefName(String name, java.util.function.BooleanSupplier isThief) {
        textPreparation.setThiefName(name, isThief);
    }

    public void setPlayerName(String playerName) {
        textPreparation.setPlayerName(playerName);
    }

    /** Borrowed cell layout, refreshed only when the visible text changes. */
    DialogTextLayout renderLayout() {
        renderLayout.update(visibleText());
        return renderLayout;
    }

    private void open(String text, BoxPosition boxPosition, boolean preformatted) {
        romDialogId = -1;
        DialogText.ParsedText parsedText = textPreparation.parse(Objects.requireNonNullElse(text, ""));
        this.text = preformatted
                ? textPreparation.formatPreformatted(parsedText.text())
                : textPreparation.wrap(parsedText.text());
        this.choicePrompt = false;
        this.choiceSelectionIndex = 0;
        this.boxPosition = Objects.requireNonNullElse(boxPosition, BoxPosition.BOTTOM);
        openingAge = 0;
        closingAge = -1;
        scrollAge = -1;
        scrollBase = 0;
        shiftedPage = false;
        retainedLine = "";
        pageStart = 0;
        pageCharacterStart = 0;
        visibleCharactersOnPage = 0;
        visibleNonSpaceCharactersOnPage = 0;
        revealTicks = 0;
        waitingForPageAdvance = false;
        soundEvents.clear();
        active = true;
    }

    private void beginScroll(String previous) {
        scrollPrevious = previous;
        retainedLine = previous.substring(previous.lastIndexOf('\n') + 1);
        scrollAge = 0;
        revealTicks = 0;
    }

    private void enterPageWaitIfNeeded() {
        if (!choicePrompt && visibleCharactersOnPage >= currentPageLength() && hasNextPage()) {
            waitingForPageAdvance = true;
            pageWaitAge = 0;
            soundEvents.add(SoundEvent.DIALOG_BREAK);
        }
    }

    private int currentPageLength() {
        int end = pageEnd(pageStart);
        int visibleCells = 0;
        for (int i = pageStart; i < end; i++) {
            char current = text.charAt(i);
            if (current == ASK_MARKER) {
                return visibleCells;
            }
            if (current != '\n') {
                visibleCells++;
            }
        }
        return visibleCells;
    }

    private boolean hasNextPage() {
        int next = nextPageStart();
        return next < text.length() && text.charAt(next) != ASK_MARKER;
    }

    private int visibleEnd() {
        int pageEnd = pageEnd(pageStart);
        int visibleCells = 0;
        int index = pageStart;
        while (index < pageEnd && visibleCells < visibleCharactersOnPage) {
            char current = text.charAt(index);
            if (current == ASK_MARKER) {
                break;
            }
            if (current != '\n') {
                visibleCells++;
            }
            index++;
        }
        return index;
    }

    private char charAtVisibleCell(int start, int cellOffset) {
        int cell = 0;
        int end = pageEnd(start);
        for (int i = start; i < end; i++) {
            char current = text.charAt(i);
            if (current == '\n') {
                continue;
            }
            if (cell == cellOffset) {
                return current;
            }
            cell++;
        }
        return ' ';
    }

    private boolean isAtChoicePromptMarker() {
        int end = pageEnd(pageStart);
        int visibleCells = 0;
        for (int i = pageStart; i < end; i++) {
            char current = text.charAt(i);
            if (current == ASK_MARKER) {
                return visibleCells == visibleCharactersOnPage;
            }
            if (current != '\n') {
                visibleCells++;
            }
        }
        return false;
    }

    private void enterChoicePrompt() {
        choicePrompt = true;
        waitingForPageAdvance = false;
        soundEvents.add(SoundEvent.DIALOG_BREAK);
    }

    private void closeDialog() {
        // State $0E stops choice input and marker drawing, retaining the selected index.
        choicePrompt = false;
        if (romTimed) {
            closingAge = 0;
            return;
        }
        finishClosing();
    }

    private void finishClosing() {
        active = false;
        dialogCooldown = DIALOG_COOLDOWN;
    }

    private int nextPageStart() {
        int next = pageEnd(pageStart);
        while (next < text.length() && text.charAt(next) == '\n') {
            next++;
        }
        return next;
    }

    private int pageEnd(int start) {
        int lines = 1;
        for (int i = start; i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                lines++;
                if (lines > 2) {
                    return i;
                }
            }
        }
        return text.length();
    }
    /** Named sound event values. */
    public enum SoundEvent {
        TEXT_PRINT(0x0F),
        DIALOG_BREAK(0x15),
        MOVE_SELECTION(0x0A);

        private final int code;

        SoundEvent(int code) {
            this.code = code;
        }

        public int code() {
            return code;
        }
    }
    /** Named box position values. */
    public enum BoxPosition {
        TOP(8),
        // DialogOpenAnimationEnd writes rows $0A..$0E, above the HUD.
        BOTTOM(80);

        private final int y;

        BoxPosition(int y) {
            this.y = y;
        }

        public int y() {
            return y;
        }
    }
}
