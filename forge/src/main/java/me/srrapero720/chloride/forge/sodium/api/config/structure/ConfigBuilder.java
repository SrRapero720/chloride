package me.srrapero720.chloride.forge.sodium.api.config.structure;

import net.minecraft.resources.ResourceLocation;

/** Creates the mod options, pages, groups and options of one config entry point. */
public interface ConfigBuilder {
    ModOptionsBuilder registerOwnModOptions();

    ColorThemeBuilder createColorTheme();

    OptionPageBuilder createOptionPage();

    ExternalPageBuilder createExternalPage();

    OptionGroupBuilder createOptionGroup();

    BooleanOptionBuilder createBooleanOption(ResourceLocation id);

    IntegerOptionBuilder createIntegerOption(ResourceLocation id);

    <E extends Enum<E>> EnumOptionBuilder<E> createEnumOption(ResourceLocation id, Class<E> enumClass);

    ExternalButtonOptionBuilder createExternalButtonOption(ResourceLocation id);
}
