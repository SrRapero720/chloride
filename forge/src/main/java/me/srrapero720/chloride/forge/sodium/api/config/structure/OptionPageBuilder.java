package me.srrapero720.chloride.forge.sodium.api.config.structure;

import net.minecraft.network.chat.Component;

/** Page made of option groups. */
public interface OptionPageBuilder extends PageBuilder {
    OptionPageBuilder setName(Component name);

    OptionPageBuilder addOptionGroup(OptionGroupBuilder group);
}
