package me.srrapero720.chloride.forge.sodium.api.config.structure;

import net.minecraft.network.chat.Component;

/** Group of options, optionally titled. */
public interface OptionGroupBuilder {
    /** Sets the title of the group. */
    OptionGroupBuilder setName(Component name);

    /** Appends {@code option} to the group. */
    OptionGroupBuilder addOption(OptionBuilder option);
}
