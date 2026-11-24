package me.srrapero720.chloride.forge.sodium.client.config.builder;

import me.jellysquid.mods.sodium.client.gui.options.Option;
import me.jellysquid.mods.sodium.client.gui.options.control.CyclingControl;
import me.srrapero720.chloride.forge.sodium.api.config.structure.EnumOptionBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

/** Option over the constants of an enum, realized with Embeddium's cycling control. */
public class EnumOptionBuilderImpl<E extends Enum<E>> extends StatefulOptionBuilderImpl<E, EnumOptionBuilder<E>> implements EnumOptionBuilder<E> {
    private final Class<E> enumClass;
    private Function<E, Component> names = constant -> Component.literal(constant.name());

    public EnumOptionBuilderImpl(final ResourceLocation id, final Class<E> enumClass) {
        super(id);
        this.enumClass = enumClass;
    }

    @Override
    public EnumOptionBuilder<E> setElementNameProvider(final Function<E, Component> provider) {
        this.names = provider;
        return this;
    }

    @Override
    public Option<E> build() {
        final E[] constants = this.enumClass.getEnumConstants();
        final Component[] names = new Component[constants.length];
        for (int i = 0; i < constants.length; i++) names[i] = this.names.apply(constants[i]);
        return this.build(this.enumClass, option -> new CyclingControl<>(option, this.enumClass, names));
    }
}
