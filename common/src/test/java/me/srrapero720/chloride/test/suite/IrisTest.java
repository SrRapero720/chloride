package me.srrapero720.chloride.test.suite;

import me.srrapero720.chloride.impl.SettingsScreens;
import me.srrapero720.chloride.impl.sodium.controls.SettingsList;
import me.srrapero720.chloride.impl.sodium.screens.SaltySettingsScreen;
import me.srrapero720.chloride.test.Harness;
import me.srrapero720.chloride.test.Ui;
import me.srrapero720.chloride.forge.sodium.client.config.structure.ExternalPage;
import me.srrapero720.chloride.forge.sodium.client.config.structure.ModOptions;
import me.srrapero720.chloride.forge.sodium.client.config.structure.Page;
import net.irisshaders.iris.Iris;

import java.nio.file.Path;
import java.util.List;

/** Verifies the shader pack page the mod builds for Iris. Registered only where Iris is installed. */
public final class IrisTest {
    // OCULUS OWNS THE PAGE ON THIS VERSION
    private static final String IRIS = "oculus";
    // THE PAGE THAT REPLACES THE ONE OF IRIS HOLDS TWO GROUPS: THE SWITCH WITH ITS ACTIONS, AND THE PACKS
    private static final int GROUPS = 2;

    private IrisTest() {}

    /** Registers the tests of this suite. */
    public static void register() {
        Harness.test("screen.iris", "", "the shader pack page shows and its list takes a dropped file", () -> {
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
    }
}
