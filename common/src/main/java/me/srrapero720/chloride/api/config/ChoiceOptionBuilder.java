package me.srrapero720.chloride.api.config;

import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Builder of an option that takes one string out of a set. It is drawn either as a dropdown, with the active
 * value on the row and the choices floating over the body, or as one single-choice flag row per value.
 */
public interface ChoiceOptionBuilder extends SaltyOptionBuilder<ChoiceOptionBuilder> {
    /** How the values are laid out. */
    enum Style {
        /** The active value on the row, the rest in a floating list. */
        DROPDOWN,
        /** One flag row per value, where ticking one unticks the others. */
        RADIO
    }

    /** Sets how the values are drawn. Defaults to {@link Style#DROPDOWN}. */
    ChoiceOptionBuilder setStyle(Style style);

    /** Sets the values this option can take. The supplier is polled every time the rows are rebuilt. */
    ChoiceOptionBuilder setEntries(Supplier<List<String>> entries);

    /** Sets the value this option falls back to when reset. Required. */
    ChoiceOptionBuilder setDefaultValue(String value);

    /** Sets how the value is written to and read from the mod's config. Required. */
    ChoiceOptionBuilder setBinding(Consumer<String> save, Supplier<String> load);

    /** Sets the flags a saved change raises, Sodium's {@code OptionFlag} ids or a flag hook's own, joined with those of the whole Apply. */
    ChoiceOptionBuilder setFlags(ResourceLocation... flags);
}
