package me.srrapero720.chloride.forge.sodium.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import me.jellysquid.mods.sodium.client.gui.SodiumOptionsGUI;
import me.srrapero720.chloride.forge.sodium.client.util.Dim2i;
import me.srrapero720.chloride.impl.SettingsScreens;
import me.srrapero720.chloride.impl.sodium.controls.StyleSwitchButton;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;

/** Entry to Embeddium's settings screen plus the icon helper the settings screens draw with. */
public final class VideoSettingsScreen {
    private static final int ICON_TEXTURE_SIZE = 16;

    private VideoSettingsScreen() {}

    /** Creates Embeddium's settings screen, which opens the style picked in Chloride's config on its first init. */
    @SuppressWarnings("removal")
    public static Screen createScreen(final Screen prev) {
        return new SodiumOptionsGUI(prev);
    }

    /** Creates the style button Embeddium's own screen gets, a square slot at the left of its search bar. */
    public static StyleSwitchButton styleButton(final int x, final int y, final Screen prev) {
        return new StyleSwitchButton(new Dim2i(x, y, Layout.BUTTON_SHORT, Layout.BUTTON_SHORT), SettingsScreens.Style.SODIUM, prev);
    }

    /** Draws {@code icon} centered in a box {@code height} tall, inset by {@code margin}, and returns the width it took. */
    public static int renderIconWithSpacing(final GuiGraphics graphics, final ResourceLocation icon, final int color, final boolean monochrome,
                                            final int x, final int y, final int height, final int margin) {
        final int size = height - margin * 2;
        // A COLORED ICON KEEPS ITS OWN COLORS, ONLY A MONOCHROME ONE TAKES THE TINT
        final int tint = monochrome ? color : 0xFFFFFFFF;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor((tint >> 16 & 0xFF) / 255.0F, (tint >> 8 & 0xFF) / 255.0F, (tint & 0xFF) / 255.0F, (tint >>> 24) / 255.0F);
        graphics.blit(icon, x + margin, y + height / 2 - size / 2, size, size, 0.0F, 0.0F, ICON_TEXTURE_SIZE, ICON_TEXTURE_SIZE, ICON_TEXTURE_SIZE, ICON_TEXTURE_SIZE);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
        return size + margin * 2;
    }
}
