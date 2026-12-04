package me.srrapero720.chloride.forge.sodium.client.config.structure;

import me.srrapero720.chloride.forge.sodium.client.config.NativeOption;
import me.srrapero720.chloride.forge.sodium.client.gui.options.control.Control;
import me.srrapero720.chloride.forge.sodium.client.gui.options.control.ExternalButtonControl;
import net.minecraft.client.gui.screens.Screen;

import java.util.function.Consumer;

/** Option that opens another screen, Chloride's button stand-in inside Embeddium's model. */
public class ExternalButtonOption extends Option {
    ExternalButtonOption(final NativeOption<?> handle) {
        super(handle);
    }

    /** Returns the action that opens the screen, handed the screen the button was pressed on. */
    public Consumer<Screen> getCurrentScreenConsumer() {
        return this.handle.screen();
    }

    @Override
    public Control getControl() {
        return new ExternalButtonControl(this);
    }
}
