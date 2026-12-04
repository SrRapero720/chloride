package me.srrapero720.chloride.test.suite;

import me.jellysquid.mods.sodium.client.SodiumClientMod;
import me.jellysquid.mods.sodium.client.gui.screen.ConfigCorruptedScreen;
import me.srrapero720.chloride.forge.sodium.client.config.ConfigManager;
import me.srrapero720.chloride.forge.sodium.client.config.structure.StatefulOption;
import me.srrapero720.chloride.impl.SettingsScreens;
import me.srrapero720.chloride.impl.sodium.screens.SaltySettingsScreen;
import me.srrapero720.chloride.test.Harness;
import me.srrapero720.chloride.test.Ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import org.embeddedt.embeddium.client.gui.options.StandardOptions;

/** Verifies what only this version has: the settings screens over the config of Embeddium. */
public final class EmbeddiumTest {
    private EmbeddiumTest() {}

    /** Registers the tests of this suite. */
    public static void register() {
        Harness.test("screen.corrupt", "", "a config that failed to load is reset by the prompt and takes changes again", () -> {
            final Minecraft mc = Minecraft.getInstance();
            // WHAT EMBEDDIUM DOES TO ITS CONFIG WHEN THE FILE CANNOT BE READ
            Harness.render(() -> SodiumClientMod.options().setReadOnly());
            final Screen prompt = Harness.read(() -> Ui.open(SettingsScreens.Style.CHLORIDE));
            Harness.check(prompt instanceof ConfigCorruptedScreen, "a read-only config opened " + prompt.getClass().getSimpleName());
            Harness.frames(3);
            Harness.render(() -> {
                // THE FIRST BUTTON RESTORES THE DEFAULTS, THE OTHER ONE CLOSES THE GAME
                for (final GuiEventListener child: prompt.children()) {
                    if (!(child instanceof final Button restore)) continue;
                    restore.onPress();
                    break;
                }
            });
            Harness.frames(3);
            Harness.check(Harness.read(() -> mc.screen instanceof SaltySettingsScreen), "the prompt did not hand over to the settings screen");
            Harness.check(!Harness.read(() -> SodiumClientMod.options().isReadOnly()), "the config is still read-only");
            Harness.render(() -> {
                // AN OPTION OF EMBEDDIUM ITSELF: THEY WRITE THROUGH THE STORAGE EMBEDDIUM BUILT BEFORE THE PROMPT
                final StatefulOption<?> option = (StatefulOption<?>) Ui.option(StandardOptions.Option.ANIMATE_VISIBLE_TEXTURES);
                Harness.check(option != null, "the model has no " + StandardOptions.Option.ANIMATE_VISIBLE_TEXTURES);
                ConfigManager.CONFIG.resetAllOptionsFromBindings();
                final boolean before = (Boolean) option.getAppliedValue();
                Ui.stage(option, !before);
                ConfigManager.CONFIG.applyAllOptions();
                ConfigManager.CONFIG.resetAllOptionsFromBindings();
                Harness.equal(!before, option.getAppliedValue(), "the value Embeddium stored after the reset");
                Ui.stage(option, before);
                ConfigManager.CONFIG.applyAllOptions();
            });
            Harness.frames(3);
        });
    }
}
