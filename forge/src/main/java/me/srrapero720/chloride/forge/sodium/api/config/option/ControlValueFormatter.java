package me.srrapero720.chloride.forge.sodium.api.config.option;

import net.minecraft.network.chat.Component;

/** Turns the value of an integer option into its label. */
@FunctionalInterface
public interface ControlValueFormatter {
    /** Returns the label shown for {@code value}. */
    Component format(int value);
}
