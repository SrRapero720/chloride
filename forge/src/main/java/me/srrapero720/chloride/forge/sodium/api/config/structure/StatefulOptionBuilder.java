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

/** Settings of the options that hold a value. */
public interface StatefulOptionBuilder<V> extends OptionBuilder {
    @Override
    StatefulOptionBuilder<V> setName(Component name);

    @Override
    StatefulOptionBuilder<V> setTooltip(Component tooltip);

    @Override
    StatefulOptionBuilder<V> setEnabled(boolean available);

    @Override
    StatefulOptionBuilder<V> setEnabledProvider(Function<ConfigState, Boolean> provider, ResourceLocation... dependencies);

    StatefulOptionBuilder<V> setStorageHandler(StorageEventHandler storage);

    StatefulOptionBuilder<V> setImpact(OptionImpact impact);

    StatefulOptionBuilder<V> setFlags(OptionFlag... flags);

    StatefulOptionBuilder<V> setDefaultValue(V value);

    StatefulOptionBuilder<V> setBinding(Consumer<V> save, Supplier<V> load);
}
