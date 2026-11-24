package me.srrapero720.chloride.forge.sodium.client.config.structure;

import me.srrapero720.chloride.forge.sodium.api.config.option.SteppedValidator;
import me.srrapero720.chloride.forge.sodium.client.config.NativeOption;
import net.minecraft.network.chat.Component;

/** Integer option over a stepped range, an Embeddium option with a slider control. */
public class IntegerOption extends StatefulOption<Integer> {
    private final SteppedValidator range;

    IntegerOption(final NativeOption<Integer> state) {
        super(state);
        // EMBEDDIUM'S SLIDERS ARE BUILT WITH A FIXED RANGE
        this.range = new SteppedValidator(state.min(), state.max(), state.step());
    }

    public SteppedValidator getSteppedValidator() {
        return this.range;
    }

    public Component formatValue(final int value) {
        return this.state.format(value);
    }
}
