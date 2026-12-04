package me.srrapero720.chloride.forge.sodium.client.gui.options.control;

import me.srrapero720.chloride.forge.sodium.client.config.structure.Option;
import me.srrapero720.chloride.forge.sodium.client.gui.ColorTheme;
import me.srrapero720.chloride.forge.sodium.client.util.Dim2i;
import net.minecraft.client.gui.screens.Screen;

/** Builds the row element of an option inside an option list. */
public interface Control {
    /** Returns the option the control edits. */
    Option getOption();

    /** Creates the row of the option over {@code dim}, drawn with {@code theme} inside {@code list} of {@code screen}. */
    ControlElement createElement(Screen screen, AbstractOptionList list, Dim2i dim, ColorTheme theme);
}
