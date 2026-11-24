package me.srrapero720.chloride.forge.sodium.api.config.structure;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/** Page that opens another screen, handed the settings screen it was opened from. */
public interface ExternalPageBuilder extends PageBuilder {
    ExternalPageBuilder setName(Component name);

    ExternalPageBuilder setScreenConsumer(Consumer<Screen> currentScreenConsumer);
}
