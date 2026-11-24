package me.srrapero720.chloride.forge.sodium.client.config.builder;

import com.google.common.collect.ImmutableList;
import me.jellysquid.mods.sodium.client.gui.options.OptionGroup;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import me.srrapero720.chloride.forge.sodium.api.config.structure.ExternalPageBuilder;
import me.srrapero720.chloride.forge.sodium.client.config.ConfigManager;
import me.srrapero720.chloride.forge.sodium.client.config.NativeButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.apache.commons.lang3.Validate;

import java.util.function.Consumer;

/** Page that opens another screen, realized as an Embeddium page with a single button since those hold only options. */
public class ExternalPageBuilderImpl extends PageBuilderImpl implements ExternalPageBuilder {
    private Consumer<Screen> screen;

    @Override
    public ExternalPageBuilder setName(final Component name) {
        this.name = name;
        return this;
    }

    @Override
    public ExternalPageBuilder setScreenConsumer(final Consumer<Screen> currentScreenConsumer) {
        this.screen = currentScreenConsumer;
        return this;
    }

    @Override
    public OptionPage build(final String configId) {
        Validate.notNull(this.screen, "Screen consumer must be set");
        final OptionGroup group = ConfigManager.group(OptionGroup.createBuilder().add(new NativeButton(this.name, this.name, () -> true, this.screen)), null);
        final OptionPage page = new OptionPage(this.identifier(configId), this.name, ImmutableList.of(group));
        ConfigManager.external(page, this.screen);
        return page;
    }
}
