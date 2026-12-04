package me.srrapero720.chloride.forge.sodium.api.config.structure;

import net.minecraft.resources.ResourceLocation;

/** Pages and cross-mod changes of one mod. */
public interface ModOptionsBuilder {
    /** Sets the accent color of the mod, built from {@code theme}. */
    ModOptionsBuilder setColorTheme(ColorThemeBuilder theme);

    /** Sets the icon of the mod to {@code texture}. */
    ModOptionsBuilder setIcon(ResourceLocation texture);

    /** Appends {@code page} to the pages of the mod. */
    ModOptionsBuilder addPage(PageBuilder page);

    /** Swaps the option {@code target} of another mod for {@code replacement}, in the same slot. */
    ModOptionsBuilder registerOptionReplacement(ResourceLocation target, OptionBuilder replacement);

    /** Takes over the enabled state of the option {@code target} of another mod from {@code overlay}. */
    ModOptionsBuilder registerOptionOverlay(ResourceLocation target, OptionBuilder overlay);
}
