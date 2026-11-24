package me.srrapero720.chloride.forge.sodium.client.config.structure;

import me.srrapero720.chloride.forge.sodium.client.config.NativeOption;

/** On/off option, an Embeddium option with a tick box control. */
public class BooleanOption extends StatefulOption<Boolean> {
    BooleanOption(final NativeOption<Boolean> state) {
        super(state);
    }
}
