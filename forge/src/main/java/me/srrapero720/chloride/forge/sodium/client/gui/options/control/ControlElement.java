package me.srrapero720.chloride.forge.sodium.client.gui.options.control;

import me.srrapero720.chloride.forge.sodium.client.config.structure.Option;
import me.srrapero720.chloride.forge.sodium.client.gui.ColorTheme;
import me.srrapero720.chloride.forge.sodium.client.gui.widgets.AbstractWidget;
import me.srrapero720.chloride.forge.sodium.client.util.Dim2i;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import org.jetbrains.annotations.Nullable;

/** Row of one option inside an option list, which moves with the scroll of the list. */
public abstract class ControlElement extends AbstractWidget {
    protected final AbstractOptionList list;
    protected final ColorTheme theme;

    protected ControlElement(final AbstractOptionList list, final Dim2i dim, final ColorTheme theme) {
        super(dim);
        this.list = list;
        this.theme = theme;
    }

    /** Returns the option the row edits. */
    public abstract Option getOption();

    @Override
    public int getY() {
        return super.getY() - this.list.getScrollAmount();
    }

    @Nullable
    @Override
    public ComponentPath nextFocusPath(final FocusNavigationEvent event) {
        return this.getOption().isEnabled() ? super.nextFocusPath(event) : null;
    }
}
