package me.srrapero720.chloride.forge.sodium.api.config.structure;

import net.minecraft.network.chat.Component;

/** Page made of option groups. */
public interface OptionPageBuilder extends PageBuilder {
    /** Sets the name of the page shown in the page list. */
    OptionPageBuilder setName(Component name);

    /** Appends {@code group} to the groups of the page. */
    OptionPageBuilder addOptionGroup(OptionGroupBuilder group);
}
