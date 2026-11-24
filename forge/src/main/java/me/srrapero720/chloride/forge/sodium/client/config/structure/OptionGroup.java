package me.srrapero720.chloride.forge.sodium.client.config.structure;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Options shown together, titled only when the mod that built them named the group. */
public record OptionGroup(@Nullable Component name, List<Option> options) {}
