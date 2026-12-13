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

    /** Sets the handler that saves the storage once the options sharing it have been written. */
    StatefulOptionBuilder<V> setStorageHandler(StorageEventHandler storage);

    /** Sets the performance cost advertised next to the option. */
    StatefulOptionBuilder<V> setImpact(OptionImpact impact);

    /** Sets the reloads or restarts that applying a change of the option asks for. */
    StatefulOptionBuilder<V> setFlags(OptionFlag... flags);

    /** Sets the flags applying a change of the option raises, which run the flag hooks listening to them. */
    StatefulOptionBuilder<V> setFlags(ResourceLocation... flags);

    /** Sets the value the option goes back to when reset. */
    StatefulOptionBuilder<V> setDefaultValue(V value);

    /** Sets where the value is written on apply through {@code save} and read back through {@code load}. */
    StatefulOptionBuilder<V> setBinding(Consumer<V> save, Supplier<V> load);
}
