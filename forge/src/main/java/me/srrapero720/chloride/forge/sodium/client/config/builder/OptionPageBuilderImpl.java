package me.srrapero720.chloride.forge.sodium.client.config.builder;

import com.google.common.collect.ImmutableList;
import me.jellysquid.mods.sodium.client.gui.options.OptionGroup;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import me.srrapero720.chloride.forge.sodium.api.config.structure.OptionGroupBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.OptionPageBuilder;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Page of option groups. */
public class OptionPageBuilderImpl extends PageBuilderImpl implements OptionPageBuilder {
    private final List<OptionGroupBuilder> groups = new ArrayList<>();

    @Override
    public OptionPageBuilder setName(final Component name) {
        this.name = name;
        return this;
    }

    @Override
    public OptionPageBuilder addOptionGroup(final OptionGroupBuilder group) {
        this.groups.add(group);
        return this;
    }

    /** Realizes the groups alone, for the pages whose groups land on a page of another mod. */
    public List<OptionGroup> groups() {
        final List<OptionGroup> groups = new ArrayList<>(this.groups.size());
        for (final OptionGroupBuilder group: this.groups) groups.add(((OptionGroupBuilderImpl) group).build());
        return groups;
    }

    @Override
    public OptionPage build(final String configId) {
        return new OptionPage(this.identifier(configId), this.name, ImmutableList.copyOf(this.groups()));
    }
}
