package me.srrapero720.chloride.forge.sodium.client.gui;

/** Text shades of a button plus its highlighted, idle and inactive fills. */
public class ButtonTheme extends ColorTheme {
    public final int bgHighlight;
    public final int bgDefault;
    public final int bgInactive;

    public ButtonTheme(final int theme, final int themeLighter, final int themeDarker, final int bgHighlight, final int bgDefault, final int bgInactive) {
        super(theme, themeLighter, themeDarker);
        this.bgHighlight = bgHighlight;
        this.bgDefault = bgDefault;
        this.bgInactive = bgInactive;
    }
}
