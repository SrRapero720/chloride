package me.srrapero720.chloride.impl.sodium.controls;

import net.caffeinemc.mods.sodium.client.config.structure.ModOptions;
import net.caffeinemc.mods.sodium.client.gui.Colors;
import net.caffeinemc.mods.sodium.client.gui.Layout;
import net.caffeinemc.mods.sodium.client.util.Dim2i;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.function.BooleanSupplier;

/** Tab of the Populi style: a mod category of its top bar, or a page entry of its vertical rail. */
public final class PopuliTabButton extends TabButton {
    private final Component label;
    private final Component version;
    private final Identifier icon;
    private final boolean monochrome;
    private final boolean page;
    private final boolean iconOnly;

    private PopuliTabButton(final Dim2i dim, final ModOptions mod, @Nullable final Component label,
                            @Nullable final Component version, @Nullable final Identifier icon,
                            final Component tooltip, final BooleanSupplier selected, final Runnable action,
                            final boolean page, final boolean iconOnly) {
        super(dim, mod.theme(), tooltip, null, selected, action);
        this.version = version;
        this.icon = icon;
        this.monochrome = mod.iconMonochrome();
        this.page = page;
        this.iconOnly = iconOnly;
        this.label = this.fit(label, page ? PAGE_TEXT_X + Layout.OPTION_TEXT_SIDE_PADDING
                : (icon == null ? Layout.OPTION_TEXT_SIDE_PADDING : Layout.BUTTON_SHORT) + Layout.OPTION_TEXT_SIDE_PADDING
                + (version == null ? 0 : this.font.width(version) + Layout.OPTION_TEXT_SIDE_PADDING));
    }

    /** Creates the category of a mod, with as much of its icon, name and version as the bar has room for. */
    public static PopuliTabButton mod(final Dim2i dim, final ModOptions mod, final Detail detail,
                                      final BooleanSupplier selected, final Runnable action) {
        final ModContent content = modContent(mod, detail);
        return new PopuliTabButton(dim, mod, content.label(), content.version(), mod.icon(), content.tooltip(), selected, action,
                false, content.iconOnly());
    }

    /** Creates the entry of a page, marked with an accent thumb while selected. */
    public static PopuliTabButton page(final Dim2i dim, final ModOptions mod, final Component label,
                                       final BooleanSupplier selected, final Runnable action) {
        return new PopuliTabButton(dim, mod, label, null, null, label, selected, action, true, false);
    }

    @Override
    public void extractRenderState(final GuiGraphicsExtractor graphics) {
        final int mouseX = graphics.mouseX();
        final int mouseY = graphics.mouseY();
        this.hovered = this.isMouseOver(mouseX, mouseY);
        final boolean selected = this.selected();
        this.drawRect(graphics, this.getX(), this.getY(), this.getLimitX(), this.getLimitY(),
                this.hovered ? Colors.BACKGROUND_HOVER : selected ? Colors.BACKGROUND_DARKER : Colors.BACKGROUND_LIGHT);

        if (this.page) this.drawPage(graphics, this.label, selected);
        else this.drawMod(graphics, this.icon, this.monochrome, this.label, this.version, this.iconOnly, this.color(selected), this.theme.themeDarker);
        this.drawFocus(graphics);
    }
}
