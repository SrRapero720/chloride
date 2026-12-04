package me.srrapero720.chloride.forge.sodium.client.config.structure;

import com.google.common.collect.ImmutableList;
import net.minecraft.network.chat.Component;

/** A page of a mod: either option groups or a screen of its own. */
public interface Page {
    /** Returns the name of the page shown in the page list. */
    Component name();

    /** Returns the option groups of the page, which are empty for a page that opens a screen. */
    ImmutableList<OptionGroup> groups();
}
