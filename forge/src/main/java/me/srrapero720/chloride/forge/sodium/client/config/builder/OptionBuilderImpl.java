package me.srrapero720.chloride.forge.sodium.client.config.builder;

import me.jellysquid.mods.sodium.client.gui.options.Option;
import me.srrapero720.chloride.forge.sodium.api.config.ConfigState;
import me.srrapero720.chloride.forge.sodium.api.config.structure.OptionBuilder;
import me.srrapero720.chloride.forge.sodium.client.config.ConfigManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.function.BooleanSupplier;
import java.util.function.Function;

/** Settings shared by every option type, realized into an Embeddium option by {@link #build()}. */
public abstract class OptionBuilderImpl<B extends OptionBuilder> implements OptionBuilder {
    protected final ResourceLocation id;
    protected Component name;
    protected Component tooltip;
    @Nullable
    private Function<ConfigState, Boolean> enabled;

    protected OptionBuilderImpl(final ResourceLocation id) {
        this.id = id;
    }

    /** Realizes the option and registers it in the session under its id. */
    public abstract Option<?> build();

    /** Returns the enabled state as Embeddium polls it, read from the pending values of the session. */
    public BooleanSupplier enabled() {
        final Function<ConfigState, Boolean> provider = this.enabled;
        return provider == null ? () -> true : () -> provider.apply(ConfigManager.STATE);
    }

    @Override
    public B setName(final Component name) {
        this.name = name;
        return this.self();
    }

    @Override
    public B setTooltip(final Component tooltip) {
        this.tooltip = tooltip;
        return this.self();
    }

    @Override
    public B setEnabled(final boolean available) {
        this.enabled = state -> available;
        return this.self();
    }

    @Override
    public B setEnabledProvider(final Function<ConfigState, Boolean> provider, final ResourceLocation... dependencies) {
        this.enabled = provider;
        return this.self();
    }

    @SuppressWarnings("unchecked")
    protected final B self() {
        return (B) this;
    }
}
