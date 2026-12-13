package me.srrapero720.chloride.impl.sodium;

import com.mojang.blaze3d.platform.Monitor;
import com.mojang.blaze3d.platform.Window;
import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.api.config.SaltyConfigBuilder;
import me.srrapero720.chloride.impl.AdaptiveSync;
import me.srrapero720.chloride.impl.Borderless;
import me.srrapero720.chloride.impl.SettingsScreens;
import me.srrapero720.chloride.impl.sodium.pages.*;
import net.caffeinemc.mods.sodium.api.config.ConfigEntryPoint;
import net.caffeinemc.mods.sodium.api.config.ConfigState;
import net.caffeinemc.mods.sodium.api.config.option.ControlValueFormatter;
import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.EnumOptionBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.ModOptionsBuilder;
import net.caffeinemc.mods.sodium.client.gui.options.control.ControlValueFormatterImpls;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static me.srrapero720.chloride.Chloride.id;
import static me.srrapero720.chloride.impl.sodium.SodiumFeatures.SALTY_STORAGE;
import static me.srrapero720.chloride.impl.sodium.SodiumFeatures.VANILLA_STORAGE;

/** Registers Chloride's options in Sodium. Each loader names this class as its {@code sodium:config_api_user} entry point. */
public final class ChlorideConfigIntegration implements ConfigEntryPoint {
    private static final Marker IT = MarkerManager.getMarker(ChlorideConfigIntegration.class.getSimpleName());
    private static final Identifier SODIUM_FULLSCREEN = Identifier.parse("sodium:general.fullscreen_mode");
    private static final Identifier SODIUM_FULLSCREEN_RESOLUTION = Identifier.parse("sodium:general.fullscreen_resolution");
    private static final Identifier SODIUM_VSYNC = Identifier.parse("sodium:general.vsync");
    private static final Identifier FULL_SCREEN = id("fullScreen");
    private static final int NEON_GREEN = 0x39FF14;

    @Override
    public void registerConfigLate(final ConfigBuilder builder) {
        // setIcon TINTS THE WHITE LOGO WITH THE THEME COLOR SET RIGHT AFTER, setNonTintedIcon WOULD NOT
        final ModOptionsBuilder mod = builder.registerOwnModOptions()
                .setIcon(SodiumFeatures.LOGO)
                .setColorTheme(builder.createColorTheme().setBaseThemeRGB(NEON_GREEN));

        // ONE IRIS RELOAD PER APPLY FOR THE SHADER PACK PAGE. THE LAMBDA ONLY LOADS IrisShaders ONCE AN OPTION RAISES THE FLAG
        mod.registerFlagHook((flags, state) -> IrisShaders.reload(), SodiumFeatures.IRIS_RELOAD);

        // SODIUM'S FULLSCREEN TOGGLE BECOMES THE FOUR WINDOW MODES
        mod.registerOptionReplacement(SODIUM_FULLSCREEN, builder.createEnumOption(FULL_SCREEN, Borderless.Mode.class)
                .setName(Component.translatable("options.fullscreen"))
                .setTooltip(Component.translatable("chloride.general.screen.desc"))
                .setElementNameProvider(EnumOptionBuilder.nameProviderFrom(
                        Component.translatable("chloride.general.screen.windowed"),
                        Component.translatable("chloride.general.screen.borderless"),
                        Component.translatable("chloride.general.screen.fullscreen"),
                        Component.translatable("chloride.general.screen.exclusive_fullscreen")))
                .setStorageHandler(SALTY_STORAGE)
                .setDefaultValue(Borderless.Mode.WINDOWED)
                .setBinding(mode -> Borderless.setFullScreenMode(mode, true), () -> ChlorideConfig.fullscreen.mode));

        // THE RESOLUTION DEPENDED ON SODIUM'S BOOLEAN, SO IT IS POINTED AT THE WINDOW MODE AND ONLY TRUE FULLSCREEN USES IT.
        // CHLORIDE'S SCREENS SWAP IT FOR A DROPDOWN OF THE VIDEO MODES, SODIUM'S KEEPS ITS SLIDER WITH THE NEW DEPENDENCY
        if (SaltyConfigBuilder.available()) {
            final List<String> resolutions = resolutions();
            mod.registerOptionReplacement(SODIUM_FULLSCREEN_RESOLUTION, SaltyConfigBuilder.of(builder)
                    .createChoiceOption(SODIUM_FULLSCREEN_RESOLUTION)
                    .setName(Component.translatable("options.fullscreen.resolution"))
                    .setTooltip(Component.translatable("sodium.options.fullscreen_resolution.tooltip"))
                    .setStorageHandler(VANILLA_STORAGE)
                    .setEntries(ChlorideConfigIntegration::resolutions)
                    .setDefaultValue(resolutions.isEmpty() ? "" : resolutions.getFirst())
                    .setBinding(ChlorideConfigIntegration::applyResolution, ChlorideConfigIntegration::currentResolution)
                    .setEnabledProvider(ChlorideConfigIntegration::fullscreenResolutionUsable, FULL_SCREEN));
        } else {
            mod.registerOptionOverlay(SODIUM_FULLSCREEN_RESOLUTION, builder.createIntegerOption(SODIUM_FULLSCREEN_RESOLUTION)
                    .setEnabledProvider(ChlorideConfigIntegration::fullscreenResolutionUsable, FULL_SCREEN));
        }

        // SODIUM'S V-SYNC TOGGLE GAINS ADAPTIVE SYNC, WHICH BEHAVES AS REGULAR V-SYNC WHERE THE DRIVER LACKS IT
        mod.registerOptionReplacement(SODIUM_VSYNC, builder.createEnumOption(id("vSync"), AdaptiveSync.Mode.class)
                .setName(Component.translatable("options.vsync"))
                .setTooltip(Component.translatable("chloride.general.vsync.desc"))
                .setElementNameProvider(EnumOptionBuilder.nameProviderFrom(
                        Component.translatable("options.off"),
                        Component.translatable("options.on"),
                        Component.translatable("chloride.general.vsync.adaptive")))
                .setStorageHandler(SALTY_STORAGE)
                .setDefaultValue(AdaptiveSync.Mode.ON)
                .setBinding(AdaptiveSync::mode, AdaptiveSync::mode));

        mod.addPage(OverlayPage.build(builder));
        mod.addPage(InterfacePage.build(builder));
        mod.addPage(WorldPage.build(builder));
        mod.addPage(DarknessPage.build(builder));
        mod.addPage(ParticlesPage.build(builder));
        // SODIUM'S SCREEN DRAWS EVERY ROW, SO IT GETS THE PER-PARTICLE TOGGLES AS AN EXTERNAL SCREEN (ISSUE #174).
        // CHLORIDE'S SCREENS LIST THEM INSIDE THE PARTICLES PAGE
        if (!SettingsScreens.extended()) {
            mod.addPage(builder.createExternalPage()
                    .setName(Component.translatable("chloride.particles.list"))
                    .setScreenConsumer(current -> Minecraft.getInstance().gui.setScreen(new ParticleListScreen(current))));
        }
        mod.addPage(EntitiesPage.build(builder));
        mod.addPage(PlayerPage.build(builder));
        mod.addPage(ZoomPage.build(builder));

        if (!ChlorideConfig.lockedOptions.isEmpty()) Chloride.LOGGER.info(IT, "Options locked by the config: {}", ChlorideConfig.lockedOptions);
    }

    // ONLY EXCLUSIVE FULLSCREEN PICKS A VIDEO MODE, AND ONLY WHERE THE PLATFORM LETS THE GAME CHANGE IT
    private static boolean fullscreenResolutionUsable(final ConfigState state) {
        final Monitor monitor = Minecraft.getInstance().getWindow().findBestMonitor();
        if (monitor == null || monitor.modeCount() <= 0) return false;
        final Util.OS os = Util.getPlatform();
        if (os != Util.OS.WINDOWS && os != Util.OS.OSX) return false;
        return state.readEnumOption(FULL_SCREEN, Borderless.Mode.class) == Borderless.Mode.EXCLUSIVE_FULLSCREEN;
    }

    // THE DROPDOWN ENTRIES ARE SODIUM'S OWN LABELS: THE CURRENT MODE FIRST, THEN EVERY MODE OF THE MONITOR
    private static List<String> resolutions() {
        final Monitor monitor = Minecraft.getInstance().getWindow().findBestMonitor();
        if (monitor == null) return List.of();
        final ControlValueFormatter formatter = ControlValueFormatterImpls.resolution();
        final List<String> entries = new ArrayList<>(monitor.modeCount() + 1);
        for (int mode = 0; mode <= monitor.modeCount(); mode++) entries.add(formatter.format(mode).getString());
        return entries;
    }

    private static void applyResolution(final String value) {
        final Window window = Minecraft.getInstance().getWindow();
        final Monitor monitor = window.findBestMonitor();
        if (monitor == null) return;
        final int index = resolutions().indexOf(value);
        window.setPreferredFullscreenVideoMode(index <= 0 ? Optional.empty() : Optional.of(monitor.mode(index - 1)));
        // SODIUM RELIES ON ITS REQUIRES_VIDEOMODE_RELOAD FLAG FOR THIS, WHICH RUNS AFTER THE WINDOW MODE OPTION. HERE IT RUNS BEFORE
        window.changeFullscreenVideoMode();
    }

    private static String currentResolution() {
        final List<String> entries = resolutions();
        if (entries.isEmpty()) return "";
        final Window window = Minecraft.getInstance().getWindow();
        final Monitor monitor = window.findBestMonitor();
        final int index = window.getPreferredFullscreenVideoMode().map(mode -> monitor.indexOfMode(mode) + 1).orElse(0);
        return entries.get(Math.min(index, entries.size() - 1));
    }
}
