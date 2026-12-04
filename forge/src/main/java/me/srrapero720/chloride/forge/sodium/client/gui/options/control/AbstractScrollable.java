package me.srrapero720.chloride.forge.sodium.client.gui.options.control;

import me.srrapero720.chloride.forge.sodium.client.gui.widgets.AbstractParentWidget;
import me.srrapero720.chloride.forge.sodium.client.gui.widgets.ScrollbarWidget;
import me.srrapero720.chloride.forge.sodium.client.util.Dim2i;

/** Parent widget whose content moves under a scrollbar the subclass creates. */
public abstract class AbstractScrollable extends AbstractParentWidget {
    private static final int SCROLL_STEP = 10;

    protected ScrollbarWidget scrollbar;

    protected AbstractScrollable(final Dim2i dim) {
        super(dim);
    }

    /** Returns how many pixels the content is scrolled. */
    public int getScrollAmount() {
        return this.scrollbar.getScrollAmount();
    }

    @Override
    public boolean mouseScrolled(final double mouseX, final double mouseY, final double horizontal, final double vertical) {
        this.scrollbar.scroll((int) (-vertical * SCROLL_STEP));
        return true;
    }
}
