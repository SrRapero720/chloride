package me.srrapero720.chloride.forge.sodium.client.gui;

import me.srrapero720.chloride.forge.sodium.api.config.structure.ConfigBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.OptionPageBuilder;

/** Stand-in for the builder of Sodium's pages. These start empty and their groups go to Embeddium's General and Performance. */
public class SodiumConfigBuilder {
    public OptionPageBuilder buildGeneralPage(final ConfigBuilder builder) {
        return builder.createOptionPage();
    }

    public OptionPageBuilder buildPerformancePage(final ConfigBuilder builder) {
        return builder.createOptionPage();
    }
}
