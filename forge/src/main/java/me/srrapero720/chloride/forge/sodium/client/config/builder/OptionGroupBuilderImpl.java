package me.srrapero720.chloride.forge.sodium.client.config.builder;

import me.jellysquid.mods.sodium.client.gui.options.OptionGroup;
import me.srrapero720.chloride.forge.sodium.api.config.structure.OptionBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.OptionGroupBuilder;
import me.srrapero720.chloride.forge.sodium.client.config.ConfigManager;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Group of options realized into an Embeddium group. Those carry no title, so the session keeps it. */
class OptionGroupBuilderImpl implements OptionGroupBuilder {
    // SODIUM BUILDS ITS OPTIONS HERE ON ADD. THE MIRROR READS ITS OPTIONS FROM EMBEDDIUM'S FINAL PAGES, SO IT KEEPS THE BUILDERS
    private final List<OptionBuilder> options = new ArrayList<>();
    @Nullable
    private Component name;

    @Override
    public OptionGroupBuilder setName(final Component name) {
        this.name = name;
        return this;
    }

    @Override
    public OptionGroupBuilder addOption(final OptionBuilder option) {
        this.options.add(option);
        return this;
    }

    public OptionGroup build() {
        final OptionGroup.Builder group = OptionGroup.createBuilder();
        for (final OptionBuilder option: this.options) group.add(((OptionBuilderImpl<?>) option).build());
        return ConfigManager.group(group, this.name);
    }
}
