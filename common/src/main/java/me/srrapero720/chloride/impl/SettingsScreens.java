package me.srrapero720.chloride.impl;

import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.sodium.salty.SaltyOptions;
import me.srrapero720.chloride.impl.sodium.screens.ChlorideSettingsScreen;
import me.srrapero720.chloride.impl.sodium.screens.PopuliSettingsScreen;
import me.srrapero720.chloride.impl.sodium.screens.ReeseSettingsScreen;
import me.srrapero720.chloride.impl.sodium.screens.VanillaSettingsScreen;
import me.jellysquid.mods.sodium.client.SodiumClientMod;
import me.jellysquid.mods.sodium.client.gui.SodiumGameOptionPages;
import me.jellysquid.mods.sodium.client.gui.screen.ConfigCorruptedScreen;
import me.srrapero720.chloride.forge.mixins.EmbeddiumAccessors;
import me.srrapero720.chloride.forge.sodium.client.config.ConfigManager;
import me.srrapero720.chloride.forge.sodium.client.gui.VideoSettingsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** Settings screen styles for Sodium's video settings, all of them selectable from the style button of each screen. */
public final class SettingsScreens {
    private SettingsScreens() {}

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

    /** The looks of the video settings. {@code TEXTRUE} is the Reese style, under the name saved configs know it by. */
    public enum Style {
        SODIUM, CHLORIDE, VANILLA, TEXTRUE, POPULI;

        /** Creates this style's settings screen, {@code prev} is restored when it closes. */
        public Screen screen(final Screen prev) {
            // AN EMBEDDIUM CONFIG THAT FAILED TO LOAD IS READ-ONLY AND APPLYING INTO IT THROWS. EMBEDDIUM'S PROMPT RESETS THE FILE FIRST,
            // AND THE OPTIONS ARE BUILT AGAIN: THE ONES OF EMBEDDIUM KEEP WRITING INTO THE OBJECT THEY WERE BUILT WITH
            if (this != SODIUM && SodiumClientMod.options().isReadOnly()) return new ConfigCorruptedScreen(() -> {
                // EMBEDDIUM BUILDS ITS STORAGE ONCE, WITH THE CONFIG THE PROMPT JUST REPLACED
                ((EmbeddiumAccessors.StorageAccessor) SodiumGameOptionPages.getSodiumOpts()).chloride$options(SodiumClientMod.options());
                SaltyOptions.clear();
                ConfigManager.registerConfigsLate();
                return this.screen(prev);
            });
            return switch (this) {
                case SODIUM -> VideoSettingsScreen.createScreen(prev);
                case CHLORIDE -> new ChlorideSettingsScreen(prev);
                case VANILLA -> new VanillaSettingsScreen(prev);
                case TEXTRUE -> new ReeseSettingsScreen(prev);
                case POPULI -> new PopuliSettingsScreen(prev);
            };
        }

        /** Returns the name the style button shows for this style. */
        public Component title() {
            return Component.translatable("chloride.settings.design." + this.name().toLowerCase(Locale.ROOT));
        }
    }
}
