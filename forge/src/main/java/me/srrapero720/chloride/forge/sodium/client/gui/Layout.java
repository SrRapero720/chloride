package me.srrapero720.chloride.forge.sodium.client.gui;

import net.minecraft.client.gui.Font;

/** Metrics of the settings screens, the same values Sodium 0.8 lays its screen out with. */
public final class Layout {
    // ==== CONTROLS ====
    public static final int BUTTON_SHORT = 20;
    public static final int BUTTON_LONG = 65;
    public static final int INNER_MARGIN = 5;
    public static final int SCROLLBAR_WIDTH = 7;
    public static final int CONTROL_ICON_SIZE = 10;
    public static final int ICON_MARGIN = 4;

    // ==== TEXT ====
    public static final int OPTION_TEXT_SIDE_PADDING = 6;
    public static final int OPTION_LABEL_END_PADDING = 20;
    public static final int OPTION_GROUP_MARGIN = 3;
    public static final int TEXT_LINE_SPACING = 2;
    public static final int REGULAR_TEXT_BASELINE_OFFSET = -4;
    public static final int ICON_TEXT_BASELINE_OFFSET = -3;

    // ==== TOOLTIPS ====
    public static final int MAX_TOOLTIP_WIDTH = 200;
    public static final int TOOLTIP_OUTER_MARGIN = 3;

    // ==== FRAME ====
    public static final int CONTENT_BORDER_MIN_WIDTH = 100;
    public static final int CONTENT_BORDER_HEIGHT = 12;
    public static final int CONTENT_MIN_HEIGHT = 300;

    private Layout() {}

    /** Returns the height of one option row, two lines of text. */
    public static int entryHeight(final Font font) {
        return font.lineHeight * 2;
    }
}
