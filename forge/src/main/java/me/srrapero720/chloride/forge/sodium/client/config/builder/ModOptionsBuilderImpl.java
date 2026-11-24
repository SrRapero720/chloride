package me.srrapero720.chloride.forge.sodium.client.config.builder;

import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import me.srrapero720.chloride.forge.sodium.api.config.structure.ColorThemeBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.ModOptionsBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.OptionBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.PageBuilder;
import me.srrapero720.chloride.forge.sodium.client.gui.ColorTheme;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Pages and cross-mod changes of one mod, whose pages are realized as soon as they are added. */
public class ModOptionsBuilderImpl implements ModOptionsBuilder {
    private final String configId;
    private final List<OptionPage> pages = new ArrayList<>();
    private final Map<ResourceLocation, OptionBuilder> replacements = new HashMap<>();
    private final Map<ResourceLocation, OptionBuilder> overlays = new HashMap<>();
    @Nullable
    private ColorTheme theme;
    @Nullable
    private ResourceLocation icon;

    public ModOptionsBuilderImpl(final String configId) {
        this.configId = configId;
    }

    public String configId() {
        return this.configId;
    }

    public List<OptionPage> pages() {
        return this.pages;
    }

    public Map<ResourceLocation, OptionBuilder> replacements() {
        return this.replacements;
    }

    public Map<ResourceLocation, OptionBuilder> overlays() {
        return this.overlays;
    }

    @Nullable
    public ColorTheme theme() {
        return this.theme;
    }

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
}
