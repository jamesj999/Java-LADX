package linksawakening.world.room;

public record UiInputs(
        boolean dialogActive,
        boolean inventoryAppearing,
        int dialogCooldown,
        int windowY,
        int selectionIndex,
        boolean musicActive,
        int romDialogId,
        int dialogCharacterIndex) {
    public UiInputs(
            boolean dialogActive,
            boolean inventoryAppearing,
            int dialogCooldown,
            int windowY,
            int selectionIndex,
            boolean musicActive) {
        this(dialogActive, inventoryAppearing, dialogCooldown, windowY, selectionIndex, musicActive, -1, 0);
    }
}
