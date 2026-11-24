package me.srrapero720.chloride.forge.sodium.client.config.structure;

import com.google.common.collect.ImmutableList;
import net.minecraft.network.chat.Component;

/** Page made of option groups. */
public record OptionPage(Component name, ImmutableList<OptionGroup> groups) implements Page {}
