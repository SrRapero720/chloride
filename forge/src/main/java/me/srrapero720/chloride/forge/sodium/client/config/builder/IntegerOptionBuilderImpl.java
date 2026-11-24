package me.srrapero720.chloride.forge.sodium.client.config.builder;

import me.jellysquid.mods.sodium.client.gui.options.Option;
import me.jellysquid.mods.sodium.client.gui.options.control.SliderControl;
import me.srrapero720.chloride.forge.sodium.api.config.option.ControlValueFormatter;
import me.srrapero720.chloride.forge.sodium.api.config.structure.IntegerOptionBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.apache.commons.lang3.Validate;

/** Integer option over a stepped range, realized with Embeddium's slider. */
public class IntegerOptionBuilderImpl extends StatefulOptionBuilderImpl<Integer, IntegerOptionBuilder> implements IntegerOptionBuilder {
    private int min;
    private int max;
    private int step;
    private ControlValueFormatter formatter = value -> Component.literal(String.valueOf(value));

    public IntegerOptionBuilderImpl(final ResourceLocation id) {
        super(id);
    }

    @Override
    public IntegerOptionBuilder setRange(final int min, final int max, final int step) {
        this.min = min;
        this.max = max;
        this.step = step;
        return this;
    }

    @Override
    public IntegerOptionBuilder setValueFormatter(final ControlValueFormatter formatter) {
        this.formatter = formatter;
        return this;
    }

    @Override
    public Option<Integer> build() {
        // EMBEDDIUM'S SLIDER ALSO REFUSES A RANGE ITS STEP DOES NOT DIVIDE
        Validate.isTrue(this.step > 0, "Range must be set");
        final ControlValueFormatter formatter = this.formatter;
        return this.build(int.class, option -> new SliderControl(option, this.min, this.max, this.step, formatter::format));
    }
}
