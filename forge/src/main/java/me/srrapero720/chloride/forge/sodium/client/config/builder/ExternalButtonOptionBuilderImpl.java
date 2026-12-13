package me.srrapero720.chloride.forge.sodium.client.config.builder;

import me.jellysquid.mods.sodium.client.gui.options.Option;
import me.srrapero720.chloride.forge.sodium.api.config.structure.ExternalButtonOptionBuilder;
import me.srrapero720.chloride.forge.sodium.client.config.ConfigManager;
import me.srrapero720.chloride.forge.sodium.client.config.NativeButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;
import org.apache.commons.lang3.Validate;

import java.util.Set;
import java.util.function.Consumer;

/** Option that opens another screen, realized as Chloride's button stand-in. */
public class ExternalButtonOptionBuilderImpl extends OptionBuilderImpl<ExternalButtonOptionBuilder> implements ExternalButtonOptionBuilder {
    private Consumer<Screen> screen;

    public ExternalButtonOptionBuilderImpl(final ResourceLocation id) {
        super(id);
    }

    @Override
    public ExternalButtonOptionBuilder setScreenConsumer(final Consumer<Screen> currentScreenConsumer) {
        this.screen = currentScreenConsumer;
        return this;
    }

    @Override
    public Option<Void> build() {
        Validate.notNull(this.name, "Name must be set");
        Validate.notNull(this.tooltip, "Tooltip must be set");
        Validate.notNull(this.screen, "Screen consumer must be set");
        final NativeButton button = new NativeButton(this.name, this.tooltip, this.enabled(), this.screen);
        ConfigManager.track(button, this.id, null, Set.of());
        return button;
    }
}
