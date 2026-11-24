package me.srrapero720.chloride.impl;

import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.sodium.salty.SaltyOptions;
import me.srrapero720.chloride.impl.sodium.screens.ChlorideSettingsScreen;
import me.srrapero720.chloride.impl.sodium.screens.PopuliSettingsScreen;
import me.srrapero720.chloride.impl.sodium.screens.ReeseSettingsScreen;
import me.srrapero720.chloride.impl.sodium.screens.VanillaSettingsScreen;
import me.srrapero720.chloride.forge.sodium.client.config.ConfigManager;
import me.srrapero720.chloride.forge.sodium.client.gui.VideoSettingsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** Settings screen styles for Sodium's video settings, all of them selectable from the style button of each screen. */
public class SettingsScreens {
    /** True while the active style is one of Chloride's, the only ones that draw the extended option types. */
    public static boolean extended() {
        return ChlorideConfig.ui.settingsScreen != Style.SODIUM;
    }

    /**
     * Switches from the current settings screen style to the next one, persisting the choice and rebuilding
     * Sodium's config, since the pages a style gets are decided while they are being built.
     */
    public static void next(final Style current, final Screen prev) {
        final Style[] styles = Style.values();
        final Style next = styles[(current.ordinal() + 1) % styles.length];

        ChlorideConfig.ui.settingsScreen = next;
        ChlorideConfig.write();
        SaltyOptions.clear();
        ConfigManager.registerConfigsLate();
        Minecraft.getInstance().setScreen(next.screen(prev));
    }

    public enum Style {
        SODIUM, CHLORIDE, VANILLA, TEXTRUE, POPULI;

        /** Creates this style's settings screen; {@code prev} is restored when it closes. */
        public Screen screen(final Screen prev) {
            return switch (this) {
                case SODIUM -> VideoSettingsScreen.createScreen(prev);
                case CHLORIDE -> new ChlorideSettingsScreen(prev);
                case VANILLA -> new VanillaSettingsScreen(prev);
                case TEXTRUE -> new ReeseSettingsScreen(prev);
                case POPULI -> new PopuliSettingsScreen(prev);
            };
        }

        public Component title() {
            return Component.translatable("chloride.settings.design." + this.name().toLowerCase(Locale.ROOT));
        }
    }
}
