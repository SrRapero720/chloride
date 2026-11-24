package me.srrapero720.chloride.forge.sodium.client.config.structure;

import com.google.common.collect.ImmutableList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/** Page that opens another screen, handed the settings screen it was opened from. */
public record ExternalPage(Component name, Consumer<Screen> currentScreenConsumer) implements Page {
    @Override
    public ImmutableList<OptionGroup> groups() {
        return ImmutableList.of();
    }
}
