package me.srrapero720.chloride.forge.sodium.api.config.structure;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/** Page that opens another screen, handed the settings screen it was opened from. */
public interface ExternalPageBuilder extends PageBuilder {
    /** Sets the name of the page shown in the page list. */
    ExternalPageBuilder setName(Component name);

    /** Sets the action run when the page is picked, handed the settings screen it was picked on. */
    ExternalPageBuilder setScreenConsumer(Consumer<Screen> currentScreenConsumer);
}
