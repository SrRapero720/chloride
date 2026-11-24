package me.srrapero720.chloride.forge.sodium.api.config.structure;

import net.minecraft.network.chat.Component;

/** Group of options, optionally titled. */
public interface OptionGroupBuilder {
    OptionGroupBuilder setName(Component name);

    OptionGroupBuilder addOption(OptionBuilder option);
}
