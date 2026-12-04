package me.srrapero720.chloride.forge.sodium.api.config.structure;

import net.minecraft.resources.ResourceLocation;

/** Creates the mod options, pages, groups and options of one config entry point. */
public interface ConfigBuilder {
    /** Registers the mod that owns this entry point and returns its builder, to set its theme, icon and pages. */
    ModOptionsBuilder registerOwnModOptions();

    /** Creates a builder for the accent color of a mod. */
    ColorThemeBuilder createColorTheme();

    /** Creates a builder for a page made of option groups. */
    OptionPageBuilder createOptionPage();

    /** Creates a builder for a page that opens another screen. */
    ExternalPageBuilder createExternalPage();

    /** Creates a builder for a group of options. */
    OptionGroupBuilder createOptionGroup();

    /** Creates a builder for the on/off option {@code id}. */
    BooleanOptionBuilder createBooleanOption(ResourceLocation id);

    /** Creates a builder for the slider option {@code id}. */
    IntegerOptionBuilder createIntegerOption(ResourceLocation id);

    /** Creates a builder for the option {@code id} that cycles over the constants of {@code enumClass}. */
    <E extends Enum<E>> EnumOptionBuilder<E> createEnumOption(ResourceLocation id, Class<E> enumClass);

    /** Creates a builder for the option {@code id} that opens another screen. */
    ExternalButtonOptionBuilder createExternalButtonOption(ResourceLocation id);
}
