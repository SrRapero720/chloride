package me.srrapero720.chloride.impl.sodium.controls;

import com.mojang.blaze3d.platform.InputConstants;
import me.srrapero720.chloride.forge.sodium.client.config.structure.ModOptions;
import me.srrapero720.chloride.forge.sodium.client.gui.ColorTheme;
import me.srrapero720.chloride.forge.sodium.client.gui.Colors;
import me.srrapero720.chloride.forge.sodium.client.gui.Layout;
import me.srrapero720.chloride.forge.sodium.client.gui.VideoSettingsScreen;
import me.srrapero720.chloride.forge.sodium.client.gui.widgets.AbstractWidget;
import me.srrapero720.chloride.forge.sodium.client.util.Dim2i;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.CommonInputs;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/** Shared state, interaction and drawing of the navigation tabs of every settings style. */
public abstract class TabButton extends AbstractWidget {
    // PAGE ENTRIES OF THE VERTICAL RAILS: TEXT INDENT AND THE ACCENT THUMB OF THE SELECTED ONE
    protected static final int PAGE_TEXT_X = 10;
    private static final int SELECTION_WIDTH = 2;

    /** Amount of mod identity kept when fitting mod tabs into a row. */
    public enum Detail {
        FULL, NAME, ICON
    }

    protected final ColorTheme theme;
    private Component tooltip;
    private final IntSupplier y;
    private final BooleanSupplier selected;
    private final Runnable action;

    protected TabButton(final Dim2i dim, final ColorTheme theme, @Nullable final Component tooltip,
                        @Nullable final IntSupplier y, final BooleanSupplier selected, final Runnable action) {
        super(dim);
        this.theme = theme;
        this.tooltip = tooltip;
        this.y = y;
        this.selected = selected;
        this.action = action;
    }

    /** Returns the width a mod tab needs at the requested detail level. */
    public static int modWidth(final Font font, final ModOptions mod, final Detail detail) {
        return switch (detail) {
            case FULL -> Layout.BUTTON_SHORT + font.width(mod.name()) + Layout.OPTION_TEXT_SIDE_PADDING * 2 + font.width(mod.version());
            case NAME -> Layout.BUTTON_SHORT + font.width(mod.name()) + Layout.OPTION_TEXT_SIDE_PADDING;
            case ICON -> Layout.BUTTON_SHORT;
        };
    }

    /** Returns what a mod tab shows at the requested detail level. */
    public static ModContent modContent(final ModOptions mod, final Detail detail) {
        final boolean iconOnly = detail == Detail.ICON;
        final String name = mod.name();
        final Component label = iconOnly
                ? mod.icon() == null ? Component.literal(name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT)) : null
                : Component.literal(name);
        final Component version = detail == Detail.FULL ? Component.literal(mod.version()) : null;
        return new ModContent(label, version, modTooltip(mod), iconOnly);
    }

    /** Returns the tooltip of a mod tab: its name over its version. */
    public static Component modTooltip(final ModOptions mod) {
        return Component.literal(mod.name()).append("\n").append(Component.literal(mod.version()).withStyle(ChatFormatting.GRAY));
    }

    /** Returns the text shown while the tab is hovered, or {@code null} when it has none. */
    @Nullable
    public final Component tooltip() {
        return this.tooltip;
    }

    protected final void tooltip(final Component tooltip) {
        this.tooltip = tooltip;
    }

    /** Returns the accent color of the mod the tab belongs to. */
    public final int accent() {
        return this.theme.theme;
    }

    /** True while the tab stands for the mod or page on show. */
    public final boolean selected() {
        return this.selected.getAsBoolean();
    }

    @Override
    public int getY() {
        return this.y == null ? super.getY() : this.y.getAsInt();
    }

    // A LABEL CUT TO WHAT THE TAB LEAVES FREE AFTER reserved PIXELS, DONE ONCE INSTEAD OF EVERY FRAME
    @Nullable
    protected final Component fit(@Nullable final Component label, final int reserved) {
        return label == null ? null : Component.literal(this.truncateTextToFit(label.getString(), this.getWidth() - reserved));
    }

    // BRIGHTER THE CLOSER THE TAB IS TO THE USER: SELECTED, THEN HOVERED, THEN IDLE
    protected final int color(final boolean selected) {
        return selected ? this.theme.themeLighter : this.hovered ? this.theme.theme : this.theme.themeDarker;
    }

    // ICON, LABEL AND VERSION OF A MOD TAB. THE LABEL IS CENTERED WHEN NOTHING ELSE SHARES THE TAB WITH IT
    protected final void drawMod(final GuiGraphics graphics, @Nullable final ResourceLocation icon, final boolean monochrome,
                                 @Nullable final Component label, @Nullable final Component version, final boolean centered,
                                 final int color, final int versionColor) {
        int offset = Layout.OPTION_TEXT_SIDE_PADDING;
        if (icon != null)
            offset = VideoSettingsScreen.renderIconWithSpacing(graphics, icon, color, monochrome, this.getX(), this.getY(), this.getHeight(), Layout.ICON_MARGIN);
        final int baseline = this.getCenterY() + (icon == null ? Layout.REGULAR_TEXT_BASELINE_OFFSET : Layout.ICON_TEXT_BASELINE_OFFSET);
        if (label != null) {
            if (centered) this.drawCenteredString(graphics, label, this.getCenterX(), baseline, color);
            else this.drawString(graphics, label, this.getX() + offset, baseline, color);
        }
        if (version != null)
            this.drawString(graphics, version, this.getLimitX() - Layout.OPTION_TEXT_SIDE_PADDING - this.font.width(version), baseline, versionColor);
    }

    // PAGE ENTRY OF A VERTICAL RAIL: AN ACCENT THUMB ON THE LEFT EDGE WHILE SELECTED, THEN THE NAME
    protected final void drawPage(final GuiGraphics graphics, final Component label, final boolean selected) {
        this.drawSelection(graphics, selected);
        this.drawString(graphics, label, this.getX() + PAGE_TEXT_X, this.getCenterY() + Layout.REGULAR_TEXT_BASELINE_OFFSET, this.color(selected));
    }

    protected final void drawSelection(final GuiGraphics graphics, final boolean selected) {
        if (selected) this.drawRect(graphics, this.getX(), this.getY(), this.getX() + SELECTION_WIDTH, this.getLimitY(), this.accent());
    }

    protected final void drawFocus(final GuiGraphics graphics) {
        if (this.isFocused()) this.drawBorder(graphics, this.getX(), this.getY(), this.getLimitX(), this.getLimitY(), Colors.BUTTON_BORDER);
    }

    @Override
    public final boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT || !this.isMouseOver(mouseX, mouseY)) return false;
        this.activate();
        return true;
    }

    @Override
    public final boolean keyPressed(final int keyCode, final int scanCode, final int modifiers) {
        if (!this.isFocused() || !CommonInputs.selected(keyCode)) return false;
        this.activate();
        return true;
    }

    private void activate() {
        this.action.run();
        this.playClickSound();
    }

    /** What a mod tab shows at one detail level. The label is {@code null} when the icon stands alone. */
    public record ModContent(@Nullable Component label, @Nullable Component version, Component tooltip, boolean iconOnly) {}
}
