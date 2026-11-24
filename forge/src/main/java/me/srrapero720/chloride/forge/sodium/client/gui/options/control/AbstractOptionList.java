package me.srrapero720.chloride.forge.sodium.client.gui.options.control;

import me.srrapero720.chloride.forge.sodium.client.util.Dim2i;

/** Scrollable list of option rows, the one every {@link ControlElement} lives inside. */
public abstract class AbstractOptionList extends AbstractScrollable {
    protected AbstractOptionList(final Dim2i dim) {
        super(dim);
    }
}
