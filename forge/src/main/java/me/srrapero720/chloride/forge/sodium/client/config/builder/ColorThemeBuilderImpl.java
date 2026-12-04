package me.srrapero720.chloride.forge.sodium.client.config.builder;

import me.srrapero720.chloride.forge.sodium.api.config.structure.ColorThemeBuilder;
import me.srrapero720.chloride.forge.sodium.client.gui.ColorTheme;
import org.apache.commons.lang3.Validate;

/** Accent picked by a mod, from one opaque RGB color. */
public class ColorThemeBuilderImpl implements ColorThemeBuilder {
    private int theme = -1;

    @Override
    public ColorThemeBuilder setBaseThemeRGB(final int theme) {
        this.theme = theme;
        return this;
    }

    /** Returns the opaque theme of the picked color, failing when none was picked. */
    public ColorTheme build() {
        Validate.isTrue(this.theme != -1, "Base theme must be set");
        return new ColorTheme(0xFF000000 | this.theme);
    }
}
