package me.srrapero720.chloride.impl.sodium;

import com.mojang.blaze3d.Blaze3D;
import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.api.config.ChoiceOptionBuilder;
import me.srrapero720.chloride.api.config.SaltyConfigBuilder;
import me.srrapero720.chloride.mixins.impl.iris.ShaderPackScreenAccessor;
import net.caffeinemc.mods.sodium.api.config.ConfigState;
import net.caffeinemc.mods.sodium.api.config.StorageEventHandler;
import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.irisshaders.iris.Iris;
import net.irisshaders.iris.gui.screen.ShaderPackScreen;
import net.irisshaders.iris.mixin.IrisMixinPlugin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.Path;
import java.util.List;

/**
 * Brings Iris' shader pack selection into the settings screen. Iris registers it as an external page that
 * jumps into its own screen. Here that page is swapped for one listing the packs as single-choice flags,
 * with the buttons of its screen on top and support for dropping packs onto the window.
 */
public final class IrisShaders {
    private static final Marker IT = MarkerManager.getMarker(IrisShaders.class.getSimpleName());
    private static final String DOWNLOAD_URL = "https://www.curseforge.com/minecraft/search?class=shaders&page=1&pageSize=50&sortBy=popularity";
    // THE BUTTON OF IRIS THAT JUMPS INTO ITS OWN SCREEN
    private static final Identifier IRIS_SETTINGS = Identifier.fromNamespaceAndPath("iris", "settings");
    private static final Identifier SHADERS_ENABLED = Chloride.id("shadersEnabled");
    private static final Component PAGE_NAME = Component.translatable("options.iris.shaderPackSelection.title");
    // THE PACK LIST IS A FOLDER LISTING ON THE RENDER THREAD AND EVERY REBUILD OF THE OPTION LIST ASKS FOR IT
    private static final long PACKS_TTL_MS = 1_000L;

    // THE BINDINGS ONLY SET IRIS' VALUES. SODIUM FLUSHES THIS BEFORE IT RUNS THE FLAGS, AND IRIS READS ITS FILE BACK ON RELOAD
    private static final StorageEventHandler STORAGE = () -> {
        try {
            Iris.getIrisConfig().save();
        } catch (final IOException e) {
            Chloride.LOGGER.warn(IT, "Failed to save the Iris config", e);
        }
    };

    private static List<String> listed = List.of();
    private static long listedAt;

    private IrisShaders() {}

    /** Called while Iris registers its own options, so the swap is in place before its pages are built. */
    public static void integrate(final ConfigBuilder builder) {
        // A GAME THAT BOOTED ON VULKAN LEAVES IRIS WITHOUT ITS SHADER CODE, ITS OWN PAGE ONLY SAYS SO
        if (!SaltyConfigBuilder.available() || IrisMixinPlugin.usingVulkan) return;
        final SaltyConfigBuilder salty = SaltyConfigBuilder.of(builder);

        // THE BUTTON THAT JUMPS INTO IRIS' SCREEN HAS NOTHING LEFT TO OPEN ONCE THE PAGE LIVES HERE
        salty.hideOption(IRIS_SETTINGS);
        salty.replacePage("iris", PAGE_NAME, builder.createOptionPage()
                .setName(PAGE_NAME)
                .addOptionGroup(builder.createOptionGroup()
                        .addOption(builder.createBooleanOption(SHADERS_ENABLED)
                                .setName(Component.translatable("chloride.iris.enabled.title"))
                                .setTooltip(Component.translatable("chloride.iris.enabled.desc"))
                                .setStorageHandler(STORAGE)
                                .setFlags(SodiumFeatures.IRIS_RELOAD)
                                .setDefaultValue(false)
                                .setBinding(value -> Iris.getIrisConfig().setShadersEnabled(value), () -> Iris.getIrisConfig().areShadersEnabled()))
                        .addOption(salty.createActionOption(Chloride.id("openShaderFolder"))
                                .setName(Component.translatable("options.iris.openShaderPackFolder"))
                                .setTooltip(Component.translatable("chloride.iris.folder.desc"))
                                .setLabel(Component.translatable("chloride.iris.folder.button"))
                                .setAction(() -> Blaze3D.openUri(Iris.getShaderpacksDirectoryManager().getDirectoryUri())))
                        .addOption(salty.createActionOption(Chloride.id("downloadShaders"))
                                .setName(Component.translatable("chloride.iris.download.title"))
                                .setTooltip(Component.translatable("chloride.iris.download.desc"))
                                .setLabel(Component.translatable("chloride.iris.download.button"))
                                .setAction(() -> Blaze3D.openUri(URI.create(DOWNLOAD_URL)))))
                .addOptionGroup(builder.createOptionGroup()
                        .setName(Component.translatable("chloride.iris.packs"))
                        // THE PACK OPTIONS ARE IRIS' OWN SCREEN, AND THERE IS NOTHING TO TUNE UNTIL A PACK IS LOADED
                        .addOption(builder.createExternalButtonOption(Chloride.id("shaderSettings"))
                                .setName(Component.translatable("options.iris.shaderPackSettings"))
                                .setTooltip(Component.translatable("chloride.iris.settings.desc"))
                                .setEnabledProvider(state -> Iris.getCurrentPack().isPresent(), SHADERS_ENABLED, ConfigState.UPDATE_ON_REBUILD)
                                .setScreenConsumer(IrisShaders::openPackSettings))
                        .addOption(salty.createChoiceOption(Chloride.id("shaderPack"))
                                .setStyle(ChoiceOptionBuilder.Style.RADIO)
                                .setName(Component.translatable("chloride.iris.packs"))
                                .setTooltip(Component.translatable("chloride.iris.packs.desc"))
                                .setStorageHandler(STORAGE)
                                .setFlags(SodiumFeatures.IRIS_RELOAD)
                                .setEntries(IrisShaders::packs)
                                .setFileDrop(IrisShaders::install)
                                .setDefaultValue("")
                                // A PACK THAT FAILED TO LOAD READS AS NOT PICKED, SO PICKING IT AGAIN APPLIES IT ONCE MORE
                                .setBinding(IrisShaders::select, () -> Iris.getIrisConfig().areShadersEnabled() && Iris.getCurrentPack().isEmpty()
                                        ? "" : Iris.getIrisConfig().getShaderPackName().orElse("")))));
    }

    /** Reloads Iris with what the options of the page wrote, once per Apply however many of them changed. */
    public static void reload() {
        try {
            Iris.reload();
        } catch (final IOException e) {
            Chloride.LOGGER.error(IT, "Failed to reload Iris", e);
        }
    }

    // IRIS HAS NO ENTRY POINT FOR THE OPTIONS OF THE ACTIVE PACK: ITS BUTTON FLIPS A PRIVATE FLAG, WHICH ONLY COUNTS
    // ONCE THE NAVIGATION CONTROLLER EXISTS. THE PUBLIC REFRESH SETS THAT UP BEFORE THE SCREEN IS LAID OUT
    private static void openPackSettings(final Screen parent) {
        final ShaderPackScreen screen = new ShaderPackScreen(parent);
        screen.refreshForChangedPack();
        // THE ACCESSOR IS AN OPTIONAL MIXIN: WHEN IRIS RENAMES THE FLAG THE SCREEN OPENS ON ITS PACK LIST
        if (screen instanceof final ShaderPackScreenAccessor accessor) accessor.chloride$optionMenuOpen(true);
        Minecraft.getInstance().gui.setScreen(screen);
    }

    private static List<String> packs() {
        final long now = Util.getMillis();
        if (now - listedAt < PACKS_TTL_MS) return listed;
        listedAt = now;
        try {
            return listed = Iris.getShaderpacksDirectoryManager().enumerate();
        } catch (final IOException e) {
            Chloride.LOGGER.warn(IT, "Failed to list the shaderpacks directory", e);
            return listed = List.of();
        }
    }

    // SAME SEQUENCE IRIS' OWN SCREEN APPLIES: THE PENDING PACK OPTIONS ARE DROPPED AND THE NAME SET. THE RELOAD COMES FROM THE FLAG
    private static void select(final String pack) {
        if (pack.isEmpty()) return;
        Iris.clearShaderPackOptionQueue();
        Iris.getIrisConfig().setShaderPackName(pack);
    }

    private static void install(final List<Path> paths) {
        for (final Path pack: paths) {
            // A DRIVE ROOT HAS NO NAME TO INSTALL UNDER
            final Path name = pack.getFileName();
            if (name == null) continue;
            try {
                // IRIS WALKS THE WHOLE DROPPED FOLDER, AND A FOLDER IT CANNOT READ INSIDE THROWS UNCHECKED
                if (Iris.isValidShaderpack(pack)) Iris.getShaderpacksDirectoryManager().copyPackIntoDirectory(name.toString(), pack);
            } catch (final IOException | UncheckedIOException e) {
                Chloride.LOGGER.warn(IT, "Failed to install the dropped shader pack {}", name, e);
            }
        }
        // THE LIST REBUILT AFTER THE DROP READS THE FOLDER AGAIN
        listedAt = 0L;
    }
}
