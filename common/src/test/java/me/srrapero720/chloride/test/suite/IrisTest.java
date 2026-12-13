package me.srrapero720.chloride.test.suite;

import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.impl.SettingsScreens;
import me.srrapero720.chloride.impl.sodium.controls.SettingsList;
import me.srrapero720.chloride.impl.sodium.salty.SaltyOption;
import me.srrapero720.chloride.impl.sodium.salty.SaltyOptions;
import me.srrapero720.chloride.impl.sodium.screens.SaltySettingsScreen;
import me.srrapero720.chloride.test.Harness;
import me.srrapero720.chloride.test.Probes;
import me.srrapero720.chloride.test.Ui;
import net.caffeinemc.mods.sodium.client.config.ConfigManager;
import net.caffeinemc.mods.sodium.client.config.structure.ExternalPage;
import net.caffeinemc.mods.sodium.client.config.structure.ModOptions;
import net.caffeinemc.mods.sodium.client.config.structure.Page;
import net.caffeinemc.mods.sodium.client.config.structure.StatefulOption;
import net.irisshaders.iris.Iris;
import net.irisshaders.iris.api.v0.IrisApi;
import net.irisshaders.iris.config.IrisConfig;
import net.irisshaders.iris.mixin.IrisMixinPlugin;
import net.minecraft.resources.Identifier;

import java.nio.file.Path;
import java.util.List;

/** Verifies the shader pack page the mod builds for Iris. Registered only where Iris is installed. */
public final class IrisTest {
    private static final String IRIS = "iris";
    // THE PAGE THAT REPLACES THE ONE OF IRIS HOLDS TWO GROUPS: THE SWITCH WITH ITS ACTIONS, AND THE PACKS
    private static final int GROUPS = 2;
    private static final Identifier SHADERS_ENABLED = Chloride.id("shadersEnabled");
    private static final Identifier SHADER_PACK = Chloride.id("shaderPack");
    private static final Identifier HARMLESS = Chloride.id("fontShadows");
    // NO SUCH FOLDER IN THE SHADERPACKS FOLDER, SO IRIS FAILS TO LOAD IT
    private static final String MISSING_PACK = "chloride-test-missing-pack";

    private IrisTest() {}

    /** Registers the tests of this suite. */
    public static void register() {
        Harness.test("screen.iris", "", "the shader pack page shows and its list takes a dropped file", () -> {
            // IRIS SLEEPS ON A VULKAN BOOT AND THE MOD LEAVES ITS PAGE ALONE THERE
            if (IrisMixinPlugin.usingVulkan) {
                Harness.note("Iris sleeps on Vulkan, its page is left alone");
                return;
            }
            final SaltySettingsScreen screen = (SaltySettingsScreen) Harness.read(() -> Ui.open(SettingsScreens.Style.CHLORIDE));
            Harness.frames(2);
            boolean shown = false;
            for (final ModOptions mod: screen.mods()) {
                if (!mod.configId().equals(IRIS)) continue;
                for (final Page page: mod.pages()) {
                    if (shown || page instanceof ExternalPage || page.groups().size() != GROUPS) continue;
                    Harness.render(() -> Ui.page(screen, mod, page));
                    shown = true;
                }
            }
            Harness.check(shown, "Iris has no page with " + GROUPS + " groups, its page was not replaced");
            Harness.frames(5);
            Harness.render(() -> {
                final SettingsList list = screen.settingsList();
                final int packs = Iris.getShaderpacksDirectoryManager().enumerate().size();
                Harness.note(packs + " packs in the folder");
                // THE LIST HAS NO ROW WHILE THE FOLDER IS EMPTY, AND IT STILL HAS TO TAKE THE DROP
                Harness.check(list != null && list.dropFiles(List.of(Path.of("not-a-shader-pack.zip"))), "the shader pack list ignored a dropped file");
            });
            Harness.frames(5);
        });

        Harness.test("screen.iris.apply", "", "an apply that changes the toggle, the pack or both reloads Iris once, one without them never, and a failed pack reads as not picked", () -> {
            if (IrisMixinPlugin.usingVulkan) {
                Harness.note("Iris sleeps on Vulkan, its page is left alone");
                return;
            }
            final SaltySettingsScreen screen = (SaltySettingsScreen) Harness.read(() -> Ui.open(SettingsScreens.Style.CHLORIDE));
            Harness.frames(2);
            final IrisConfig config = Iris.getIrisConfig();
            final boolean enabled = Harness.read(config::areShadersEnabled);
            final String pack = Harness.read(() -> config.getShaderPackName().orElse(null));
            try {
                Harness.render(() -> {
                    final StatefulOption<?> toggle = (StatefulOption<?>) ConfigManager.CONFIG.getOption(SHADERS_ENABLED);
                    final SaltyOption.Choices packs = (SaltyOption.Choices) SaltyOptions.get(SHADER_PACK);
                    clear(config);
                    Ui.stage(toggle, true);
                    Harness.equal(1, reloads(screen), "Iris reloads for an apply that only turns shaders on");

                    clear(config);
                    packs.value(MISSING_PACK);
                    Harness.equal(1, reloads(screen), "Iris reloads for an apply that only picks a pack");

                    clear(config);
                    Ui.stage(toggle, true);
                    packs.value(MISSING_PACK);
                    Harness.equal(1, reloads(screen), "Iris reloads for an apply that turns shaders on and picks a pack");
                    Harness.equal("", packs.value(), "the pick of a pack that failed to load");

                    // AN OPTION OF THE MOD WITHOUT FLAGS, THE HARNESS PUTS ITS CONFIG BACK
                    final StatefulOption<?> other = (StatefulOption<?>) ConfigManager.CONFIG.getOption(HARMLESS);
                    Ui.stage(other, !(Boolean) other.getAppliedValue());
                    Harness.equal(0, reloads(screen), "Iris reloads for an apply that changes no Iris option");
                });
            } finally {
                Harness.render(() -> {
                    config.setShaderPackName(pack);
                    IrisApi.getInstance().getConfig().setShadersEnabledAndApply(enabled);
                });
            }
        });
    }

    // SHADERS OFF AND NO PACK, AWAY FROM WHAT EVERY PHASE STAGES
    private static void clear(final IrisConfig config) {
        config.setShadersEnabled(false);
        config.setShaderPackName(null);
        ConfigManager.CONFIG.resetAllOptionsFromBindings();
        SaltyOptions.undoAll();
    }

    // APPLIES WHAT THE PHASE STAGED, LIKE THE BUTTON, AND COUNTS THE RELOADS OF IRIS IT CAUSED
    private static int reloads(final SaltySettingsScreen screen) {
        final int before = Probes.irisReloads;
        screen.apply();
        return Probes.irisReloads - before;
    }
}
