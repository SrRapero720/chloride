package me.srrapero720.chloride.forge.sodium.client.config.builder;

import me.jellysquid.mods.sodium.client.gui.options.Option;
import me.jellysquid.mods.sodium.client.gui.options.control.TickBoxControl;
import me.srrapero720.chloride.forge.sodium.api.config.structure.BooleanOptionBuilder;
import net.minecraft.resources.ResourceLocation;

/** On/off option, realized with Embeddium's tick box. */
public class BooleanOptionBuilderImpl extends StatefulOptionBuilderImpl<Boolean, BooleanOptionBuilder> implements BooleanOptionBuilder {
    public BooleanOptionBuilderImpl(final ResourceLocation id) {
        super(id);
    }

    @Override
    public Option<Boolean> build() {
        return this.build(boolean.class, TickBoxControl::new);
    }
}
