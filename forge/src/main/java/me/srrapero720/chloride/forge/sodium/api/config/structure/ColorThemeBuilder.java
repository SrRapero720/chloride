package me.srrapero720.chloride.forge.sodium.api.config.structure;

/** Accent of a mod in the settings screens. */
public interface ColorThemeBuilder {
    /** Derives the lighter and darker shades from {@code theme}, an RGB color. */
    ColorThemeBuilder setBaseThemeRGB(int theme);
}
