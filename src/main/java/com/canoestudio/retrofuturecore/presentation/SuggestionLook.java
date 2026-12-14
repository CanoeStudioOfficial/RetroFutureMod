package com.canoestudio.retrofuturecore.presentation;

public final class SuggestionLook {

    public static final SuggestionLook V1_13 = new SuggestionLook(10, 12, 0xD0000000, 0xFFFFFF00, 0xFFAAAAAA, 0xFF808080,
            0xFFFFFFFF, 0xFF000000, 0xFFAAAAAA);

    public final int rows;
    public final int rowHeight;
    public final int background;
    public final int selected;
    public final int unselected;
    public final int preview;
    public final int scrollDots;
    public final int usageBackground;
    public final int usageText;

    public SuggestionLook(int rows, int rowHeight, int background, int selected, int unselected, int preview, int scrollDots,
            int usageBackground, int usageText) {
        this.rows = rows;
        this.rowHeight = rowHeight;
        this.background = background;
        this.selected = selected;
        this.unselected = unselected;
        this.preview = preview;
        this.scrollDots = scrollDots;
        this.usageBackground = usageBackground;
        this.usageText = usageText;
    }
}
