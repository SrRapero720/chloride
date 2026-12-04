package me.srrapero720.chloride.forge.sodium.api.config.structure;

import me.srrapero720.chloride.forge.sodium.api.config.ConfigState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

/** Settings shared by every option type. */
public interface OptionBuilder {
    /** Sets the label of the option. */
    OptionBuilder setName(Component name);

    /** Sets the text shown when hovering the option. */
    OptionBuilder setTooltip(Component tooltip);

    /** Sets a fixed enabled state, where a disabled option cannot be changed. */
    OptionBuilder setEnabled(boolean available);

    /** Polls {@code provider} for the enabled state. The dependencies only document what it reads. */
    OptionBuilder setEnabledProvider(Function<ConfigState, Boolean> provider, ResourceLocation... dependencies);
}
