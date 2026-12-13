package me.srrapero720.chloride.forge.sodium.api.config.structure;

import me.srrapero720.chloride.forge.sodium.api.config.ConfigState;
import me.srrapero720.chloride.forge.sodium.api.config.StorageEventHandler;
import me.srrapero720.chloride.forge.sodium.api.config.option.OptionFlag;
import me.srrapero720.chloride.forge.sodium.api.config.option.OptionImpact;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/** Option over the constants of an enum, drawn as a cycling selector. */
public interface EnumOptionBuilder<E extends Enum<E>> extends StatefulOptionBuilder<E> {
    /** Names each constant by its ordinal in {@code names}. */
    static <E extends Enum<E>> Function<E, Component> nameProviderFrom(final Component... names) {
        return constant -> names[constant.ordinal()];
    }

    @Override
    EnumOptionBuilder<E> setName(Component name);

    @Override
    EnumOptionBuilder<E> setTooltip(Component tooltip);

    @Override
    EnumOptionBuilder<E> setEnabled(boolean available);

    @Override
    EnumOptionBuilder<E> setEnabledProvider(Function<ConfigState, Boolean> provider, ResourceLocation... dependencies);

    @Override
    EnumOptionBuilder<E> setStorageHandler(StorageEventHandler storage);

    @Override
    EnumOptionBuilder<E> setImpact(OptionImpact impact);

    @Override
    EnumOptionBuilder<E> setFlags(OptionFlag... flags);

    @Override
    EnumOptionBuilder<E> setFlags(ResourceLocation... flags);

    @Override
    EnumOptionBuilder<E> setDefaultValue(E value);

    @Override
    EnumOptionBuilder<E> setBinding(Consumer<E> save, Supplier<E> load);

    /** Names each constant with {@code provider}, in place of the ordinal-based names. */
    EnumOptionBuilder<E> setElementNameProvider(Function<E, Component> provider);
}
