package me.srrapero720.chloride.forge.sodium.client.config.builder;

import me.jellysquid.mods.sodium.client.gui.options.Option;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpl;
import me.jellysquid.mods.sodium.client.gui.options.control.Control;
import me.srrapero720.chloride.forge.sodium.api.config.StorageEventHandler;
import me.srrapero720.chloride.forge.sodium.api.config.option.OptionFlag;
import me.srrapero720.chloride.forge.sodium.api.config.option.OptionImpact;
import me.srrapero720.chloride.forge.sodium.api.config.structure.StatefulOptionBuilder;
import me.srrapero720.chloride.forge.sodium.client.config.ConfigManager;
import net.minecraft.resources.ResourceLocation;
import org.apache.commons.lang3.Validate;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/** Settings of the options holding a value, realized into Embeddium's {@link OptionImpl}. */
public abstract class StatefulOptionBuilderImpl<V, B extends StatefulOptionBuilder<V>> extends OptionBuilderImpl<B> implements StatefulOptionBuilder<V> {
    private static final StorageEventHandler NO_STORAGE = () -> {};

    @Nullable
    private StorageEventHandler storage;
    @Nullable
    private OptionImpact impact;
    private OptionFlag[] flags = new OptionFlag[0];
    private Set<ResourceLocation> flagIds = Set.of();
    protected V defaultValue;
    private Consumer<V> save;
    private Supplier<V> load;

    protected StatefulOptionBuilderImpl(final ResourceLocation id) {
        super(id);
    }

    @Override
    public B setStorageHandler(final StorageEventHandler storage) {
        this.storage = storage;
        return this.self();
    }

    @Override
    public B setImpact(final OptionImpact impact) {
        this.impact = impact;
        return this.self();
    }

    @Override
    public B setFlags(final OptionFlag... flags) {
        this.flags = flags;
        return this.self();
    }

    @Override
    public B setFlags(final ResourceLocation... flags) {
        this.flagIds = Set.copyOf(Arrays.asList(flags));
        return this.self();
    }

    @Override
    public B setDefaultValue(final V value) {
        this.defaultValue = value;
        return this.self();
    }

    @Override
    public B setBinding(final Consumer<V> save, final Supplier<V> load) {
        this.save = save;
        this.load = load;
        return this.self();
    }

    /** Realizes an Embeddium option of {@code type} drawn by {@code control}, and registers it in the session. */
    protected final Option<V> build(final Class<V> type, final Function<OptionImpl<StorageEventHandler, V>, Control<V>> control) {
        Validate.notNull(this.save, "Binding must be set");
        Validate.notNull(this.defaultValue, "Default value must be set");
        final OptionImpl.Builder<StorageEventHandler, V> builder = OptionImpl.createBuilder(type, new ConfigManager.Storage(this.storage == null ? NO_STORAGE : this.storage))
                .setName(this.name)
                .setTooltip(this.tooltip)
                .setBinding((data, value) -> this.save.accept(value), data -> this.load.get())
                .setControl(control)
                .setImpact(ConfigManager.impact(this.impact))
                .setFlags(ConfigManager.flags(this.flags))
                .setEnabledPredicate(this.enabled());
        // AN ID ANOTHER MOD ALREADY CREATED WITH ANOTHER VALUE TYPE IS REFUSED: THE SESSION KEEPS THE ID INSTEAD
        try { builder.setId(this.id); }
        catch (final IllegalArgumentException ignored) {}
        final Option<V> option = builder.build();
        ConfigManager.track(option, this.id, this.defaultValue, this.flagIds);
        return option;
    }
}
