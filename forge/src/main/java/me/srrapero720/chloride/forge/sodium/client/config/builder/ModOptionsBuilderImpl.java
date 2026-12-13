package me.srrapero720.chloride.forge.sodium.client.config.builder;

import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import me.srrapero720.chloride.forge.sodium.api.config.ConfigState;
import me.srrapero720.chloride.forge.sodium.api.config.structure.ColorThemeBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.ModOptionsBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.OptionBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.PageBuilder;
import me.srrapero720.chloride.forge.sodium.client.config.structure.Config;
import me.srrapero720.chloride.forge.sodium.client.gui.ColorTheme;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;

/** Pages and cross-mod changes of one mod, whose pages are realized as soon as they are added. */
public class ModOptionsBuilderImpl implements ModOptionsBuilder {
    private final String configId;
    private final List<OptionPage> pages = new ArrayList<>();
    private final Map<ResourceLocation, OptionBuilder> replacements = new HashMap<>();
    private final Map<ResourceLocation, OptionBuilder> overlays = new HashMap<>();
    private final List<Config.FlagHook> hooks = new ArrayList<>();
    @Nullable
    private ColorTheme theme;
    @Nullable
    private ResourceLocation icon;

    public ModOptionsBuilderImpl(final String configId) {
        this.configId = configId;
    }

    /** Returns the id of the config entry point that registered the mod. */
    public String configId() {
        return this.configId;
    }

    /** Returns the Embeddium pages built from the pages added so far. */
    public List<OptionPage> pages() {
        return this.pages;
    }

    /** Returns the replacement builders by the id of the option of another mod they swap in. */
    public Map<ResourceLocation, OptionBuilder> replacements() {
        return this.replacements;
    }

    /** Returns the overlay builders by the id of the option of another mod whose enabled state they take over. */
    public Map<ResourceLocation, OptionBuilder> overlays() {
        return this.overlays;
    }

    /** Returns the flag hooks of the mod, in registration order. */
    public List<Config.FlagHook> hooks() {
        return this.hooks;
    }

    /** Returns the accent of the mod, or null when none was set. */
    @Nullable
    public ColorTheme theme() {
        return this.theme;
    }

    /** Returns the icon texture of the mod, or null when none was set. */
    @Nullable
    public ResourceLocation icon() {
        return this.icon;
    }

    @Override
    public ModOptionsBuilder setColorTheme(final ColorThemeBuilder theme) {
        this.theme = ((ColorThemeBuilderImpl) theme).build();
        return this;
    }

    @Override
    public ModOptionsBuilder setIcon(final ResourceLocation texture) {
        this.icon = texture;
        return this;
    }

    @Override
    public ModOptionsBuilder addPage(final PageBuilder page) {
        this.pages.add(((PageBuilderImpl) page).build(this.configId));
        return this;
    }

    @Override
    public ModOptionsBuilder registerOptionReplacement(final ResourceLocation target, final OptionBuilder replacement) {
        this.replacements.put(target, replacement);
        return this;
    }

    @Override
    public ModOptionsBuilder registerOptionOverlay(final ResourceLocation target, final OptionBuilder overlay) {
        this.overlays.put(target, overlay);
        return this;
    }

    @Override
    public ModOptionsBuilder registerFlagHook(final BiConsumer<Collection<ResourceLocation>, ConfigState> hook, final ResourceLocation... triggers) {
        this.hooks.add(new Config.FlagHook(hook, Set.copyOf(Arrays.asList(triggers))));
        return this;
    }
}
