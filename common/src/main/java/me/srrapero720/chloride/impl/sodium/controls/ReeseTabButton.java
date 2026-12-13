package me.srrapero720.chloride.impl.sodium.controls;

import net.caffeinemc.mods.sodium.client.config.structure.ModOptions;
import net.caffeinemc.mods.sodium.client.gui.Colors;
import net.caffeinemc.mods.sodium.client.gui.Layout;
import net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen;
import net.caffeinemc.mods.sodium.client.util.Dim2i;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/** Tab of the Reese style rail: the header of a mod, or a page entry under it. */
public final class ReeseTabButton extends TabButton {
    private static final int HEADER_BACKGROUND = 0xBE000000;
    private static final int HEADER_HOVERED = 0xE0000000;
    // THE HEADER STACKS THE NAME OVER THE VERSION
    private static final int NAME_Y = 2;
    private static final int VERSION_Y = 12;

    private final ModOptions mod;
    private final Component label;
    private final boolean header;

    private ReeseTabButton(final Dim2i dim, final ModOptions mod, final Component label, final Component tooltip,
                           final IntSupplier y, final BooleanSupplier selected, final Runnable action, final boolean header) {
        super(dim, mod.theme(), tooltip, y, selected, action);
        this.mod = mod;
        this.label = header ? label : this.fit(label, PAGE_TEXT_X + Layout.OPTION_TEXT_SIDE_PADDING);
        this.header = header;
    }

    /** Creates the header of a mod, which folds and unfolds the pages under it. */
    public static ReeseTabButton header(final Dim2i dim, final ModOptions mod, final IntSupplier y,
                                        final BooleanSupplier selected, final Runnable action) {
        return new ReeseTabButton(dim, mod, Component.literal(mod.name()), modTooltip(mod), y, selected, action, true);
    }

    /** Creates the entry of a page. */
    public static ReeseTabButton page(final Dim2i dim, final ModOptions mod, final Component label, final IntSupplier y,
                                      final BooleanSupplier selected, final Runnable action) {
        return new ReeseTabButton(dim, mod, label, label, y, selected, action, false);
    }

    @Override
    public void extractRenderState(final GuiGraphicsExtractor graphics) {
        final int mouseX = graphics.mouseX();
        final int mouseY = graphics.mouseY();
        this.hovered = this.isMouseOver(mouseX, mouseY);
        final boolean selected = this.selected();
        this.drawRect(graphics, this.getX(), this.getY(), this.getLimitX(), this.getLimitY(), this.header
                ? this.hovered ? HEADER_HOVERED : HEADER_BACKGROUND
                : this.hovered ? Colors.BACKGROUND_HOVER : Colors.BACKGROUND_LIGHT);

        if (this.header) {
            this.drawSelection(graphics, selected);
            final int color = selected ? this.theme.themeLighter : Colors.FOREGROUND;
            final int offset = this.mod.icon() == null ? Layout.OPTION_TEXT_SIDE_PADDING
                    : VideoSettingsScreen.renderIconWithSpacing(graphics, this.mod.icon(), color, this.mod.iconMonochrome(),
                            this.getX(), this.getY(), this.getHeight(), Layout.ICON_MARGIN);
            final int textX = this.getX() + offset;
            final int available = this.getLimitX() - textX - Layout.OPTION_TEXT_SIDE_PADDING;
            this.drawString(graphics, this.truncateTextToFit(this.mod.name(), available), textX, this.getY() + NAME_Y, color);
            this.drawString(graphics, this.truncateTextToFit(this.mod.version(), available), textX, this.getY() + VERSION_Y, this.theme.themeDarker);
        } else {
            this.drawPage(graphics, this.label, selected);
        }
        this.drawFocus(graphics);
    }
}
