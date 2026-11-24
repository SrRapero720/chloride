package me.srrapero720.chloride.forge.sodium.client.config.structure;

import com.google.common.collect.ImmutableList;
import me.srrapero720.chloride.forge.sodium.client.gui.ColorTheme;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** A mod in the settings screens: its identity, accent and pages. */
public record ModOptions(String configId, String name, String version, ColorTheme theme, @Nullable ResourceLocation icon,
                         boolean iconMonochrome, ImmutableList<Page> pages) {}
