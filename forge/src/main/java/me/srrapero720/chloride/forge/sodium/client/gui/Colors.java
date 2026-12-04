package me.srrapero720.chloride.forge.sodium.client.gui;

import net.minecraft.util.Mth;

/** ARGB palette of the settings screens, the same values Sodium 0.8 paints its screen with. */
public final class Colors {
    // ==== THEME ====
    public static final int THEME = 0xFF94E4D3;
    public static final int THEME_LIGHTER = 0xFFCCFDEE;
    public static final int THEME_DARKER = 0xFF7A9E9E;

    // ==== TEXT ====
    public static final int FOREGROUND = 0xFFFFFFFF;
    public static final int FOREGROUND_DISABLED = 0xFFAAAAAA;

    // ==== FILLS ====
    public static final int BACKGROUND_LIGHT = 0x40000000;
    public static final int BACKGROUND_MEDIUM = 0x60000000;
    public static final int BACKGROUND_HOVER = 0xE0000000;
    public static final int BACKGROUND_OVERLAY = 0xEA000000;
    public static final int BACKGROUND_DEFAULT = 0x90000000;
    public static final int BACKGROUND_DARKER = 0xB0000000;
    public static final int BUTTON_BORDER = 0x8000FFEE;

    // HSV SHIFTS OF THE DERIVED SHADES: LIGHTER LOSES SATURATION AND GAINS VALUE, DARKER LOSES BOTH
    private static final float LIGHTEN = 0.3F;
    private static final float DARKEN = -0.23F;

    private Colors() {}

    /** Returns the ARGB {@code color} with less saturation and more value, keeping its hue and alpha. */
    public static int lighten(final int color) {
        return adjust(color, LIGHTEN);
    }

    /** Returns the ARGB {@code color} with less saturation and less value, keeping its hue and alpha. */
    public static int darken(final int color) {
        return adjust(color, DARKEN);
    }

    // SATURATION SHRINKS BY |factor| WHILE VALUE GROWS OR SHRINKS BY factor, THE HUE AND ALPHA STAY
    private static int adjust(final int color, final float factor) {
        final float r = (color >> 16 & 0xFF) / 255.0F;
        final float g = (color >> 8 & 0xFF) / 255.0F;
        final float b = (color & 0xFF) / 255.0F;
        final float max = Math.max(r, Math.max(g, b));
        final float min = Math.min(r, Math.min(g, b));
        final float chroma = max - min;
        float hue = 0.0F;
        if (chroma > 0.0F) {
            if (max == r) hue = ((g - b) / chroma % 6.0F + 6.0F) % 6.0F;
            else if (max == g) hue = (b - r) / chroma + 2.0F;
            else hue = (r - g) / chroma + 4.0F;
        }
        final float saturation = Mth.clamp((max == 0.0F ? 0.0F : chroma / max) * (1.0F - Math.abs(factor)), 0.0F, 1.0F);
        final float value = Mth.clamp(max * (1.0F + factor), 0.0F, 1.0F);
        return color & 0xFF000000 | Mth.hsvToRgb(hue / 6.0F, saturation, value) & 0xFFFFFF;
    }
}
