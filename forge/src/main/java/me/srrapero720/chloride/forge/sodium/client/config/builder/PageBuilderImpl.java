package me.srrapero720.chloride.forge.sodium.client.config.builder;

import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import me.srrapero720.chloride.forge.sodium.api.config.structure.PageBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.apache.commons.lang3.Validate;
import org.embeddedt.embeddium.client.gui.options.OptionIdentifier;

import java.util.Locale;

/** Named page, realized into an Embeddium page owned by the mod that adds it. */
public abstract class PageBuilderImpl implements PageBuilder {
    protected Component name;

    /** Realizes the page under {@code configId}, the mod Embeddium's screen files it under. */
    public abstract OptionPage build(String configId);

    // THE TRANSLATION KEY NAMES THE PAGE, WHICH NEVER COLLIDES WITH THE SNAKE CASE IDS OF THE OPTIONS
    protected OptionIdentifier<Void> identifier(final String configId) {
        Validate.notNull(this.name, "Name must be set");
        return OptionIdentifier.create(configId, this.name.getContents() instanceof final TranslatableContents key
                ? key.getKey() : this.name.getString().toLowerCase(Locale.ROOT));
    }
}
