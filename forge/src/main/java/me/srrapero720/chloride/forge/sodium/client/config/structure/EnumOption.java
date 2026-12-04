package me.srrapero720.chloride.forge.sodium.client.config.structure;

import me.srrapero720.chloride.forge.sodium.client.config.NativeOption;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Option over the constants of an enum, an Embeddium option with a cycling control. */
public class EnumOption<E extends Enum<E>> extends StatefulOption<E> {
    public final Class<E> enumClass;
    private final List<Enum<?>> allowed;

    @SuppressWarnings("unchecked")
    EnumOption(final NativeOption<E> state) {
        super(state);
        this.enumClass = (Class<E>) state.enumClass();
        this.allowed = List.of(state.allowed());
    }

    /** Returns whether the selector cycles through {@code value}. */
    public boolean isValueAllowed(final E value) {
        return this.allowed.contains(value);
    }

    /** Returns the label the selector shows for {@code value}. */
    public Component getElementName(final E value) {
        return this.state.label(value);
    }
}
