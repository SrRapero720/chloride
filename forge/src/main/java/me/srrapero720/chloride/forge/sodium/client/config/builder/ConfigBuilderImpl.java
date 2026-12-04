package me.srrapero720.chloride.forge.sodium.client.config.builder;

import me.srrapero720.chloride.forge.sodium.api.config.structure.BooleanOptionBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.ColorThemeBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.ConfigBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.EnumOptionBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.ExternalButtonOptionBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.ExternalPageBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.IntegerOptionBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.ModOptionsBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.OptionGroupBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.OptionPageBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/** Builder handed to one config entry point, which realizes every mod it registers into Embeddium's model. */
public class ConfigBuilderImpl implements ConfigBuilder {
    private final String configId;
    private final List<ModOptionsBuilderImpl> mods = new ArrayList<>(1);

    public ConfigBuilderImpl(final String configId) {
        this.configId = configId;
    }

    /** Returns the mods registered through this builder, in registration order. */
    public List<ModOptionsBuilderImpl> mods() {
        return this.mods;
    }

    @Override
    public ModOptionsBuilder registerOwnModOptions() {
        final ModOptionsBuilderImpl mod = new ModOptionsBuilderImpl(this.configId);
        this.mods.add(mod);
        return mod;
    }

    @Override
    public ColorThemeBuilder createColorTheme() {
        return new ColorThemeBuilderImpl();
    }

    @Override
    public OptionPageBuilder createOptionPage() {
        return new OptionPageBuilderImpl();
    }

    @Override
    public ExternalPageBuilder createExternalPage() {
        return new ExternalPageBuilderImpl();
    }

    @Override
    public OptionGroupBuilder createOptionGroup() {
        return new OptionGroupBuilderImpl();
    }

    @Override
    public BooleanOptionBuilder createBooleanOption(final ResourceLocation id) {
        return new BooleanOptionBuilderImpl(id);
    }

    @Override
    public IntegerOptionBuilder createIntegerOption(final ResourceLocation id) {
        return new IntegerOptionBuilderImpl(id);
    }

    @Override
    public <E extends Enum<E>> EnumOptionBuilder<E> createEnumOption(final ResourceLocation id, final Class<E> enumClass) {
        return new EnumOptionBuilderImpl<>(id, enumClass);
    }

    @Override
    public ExternalButtonOptionBuilder createExternalButtonOption(final ResourceLocation id) {
        return new ExternalButtonOptionBuilderImpl(id);
    }
}
