package me.srrapero720.chloride.forge.sodium.client.gui;

/** Accent of a mod: the base ARGB color plus a lighter and a darker shade. */
public class ColorTheme {
    /** Accents handed out to the mods that pick none, by the hash of their config id. */
    public static final ColorTheme[] PRESETS = {
            new ColorTheme(0xFFE494A5), new ColorTheme(0xFFAB94E4), new ColorTheme(0xFFCDE494),
            new ColorTheme(0xFFD394E4), new ColorTheme(0xFFE4D394)
    };

    public final int theme;
    public final int themeLighter;
    public final int themeDarker;

    public ColorTheme(final int theme, final int themeLighter, final int themeDarker) {
        this.theme = theme;
        this.themeLighter = themeLighter;
        this.themeDarker = themeDarker;
    }

    public ColorTheme(final int theme) {
        this(theme, Colors.lighten(theme), Colors.darken(theme));
    }
}
