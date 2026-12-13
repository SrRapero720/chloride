package me.srrapero720.chloride.forge.sodium.api.config.structure;

import me.srrapero720.chloride.forge.sodium.api.config.ConfigState;
import me.srrapero720.chloride.forge.sodium.api.config.StorageEventHandler;
import me.srrapero720.chloride.forge.sodium.api.config.option.ControlValueFormatter;
import me.srrapero720.chloride.forge.sodium.api.config.option.OptionFlag;
import me.srrapero720.chloride.forge.sodium.api.config.option.OptionImpact;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/** Integer option over a stepped range, drawn as a slider. */
public interface IntegerOptionBuilder extends StatefulOptionBuilder<Integer> {
    @Override
    IntegerOptionBuilder setName(Component name);

    @Override
    IntegerOptionBuilder setTooltip(Component tooltip);

    @Override
    IntegerOptionBuilder setEnabled(boolean available);

    @Override
    IntegerOptionBuilder setEnabledProvider(Function<ConfigState, Boolean> provider, ResourceLocation... dependencies);

    @Override
    IntegerOptionBuilder setStorageHandler(StorageEventHandler storage);

    @Override
    IntegerOptionBuilder setImpact(OptionImpact impact);

    @Override
    IntegerOptionBuilder setFlags(OptionFlag... flags);

    @Override
    IntegerOptionBuilder setFlags(ResourceLocation... flags);

    @Override
    IntegerOptionBuilder setDefaultValue(Integer value);

    @Override
    IntegerOptionBuilder setBinding(Consumer<Integer> save, Supplier<Integer> load);

    /** Sets the range, where {@code max - min} must be a multiple of {@code step}. */
    IntegerOptionBuilder setRange(int min, int max, int step);

    /** Sets how the value is labeled on the slider. */
    IntegerOptionBuilder setValueFormatter(ControlValueFormatter formatter);
}
