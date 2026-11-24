package me.srrapero720.chloride.forge.sodium.client.config.structure;

import com.google.common.collect.ImmutableList;
import net.minecraft.network.chat.Component;

/** A page of a mod: either option groups or a screen of its own. */
public interface Page {
    Component name();

    ImmutableList<OptionGroup> groups();
}
