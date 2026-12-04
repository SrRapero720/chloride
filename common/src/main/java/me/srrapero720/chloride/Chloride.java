package me.srrapero720.chloride;

import me.srrapero720.chloride.impl.Borderless;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;

import java.util.Locale;
import java.util.ServiceLoader;

public class Chloride {
    public static final String ID = "chloride";
    public static final Logger LOGGER = LogManager.getLogger("chloride");
    public static final Marker IT = MarkerManager.getMarker("Main");

    // THE LOADER PROJECT DECLARES ITS IMPLEMENTATION UNDER META-INF/services. THE MIXIN PLUGIN ASKS FOR
    // INSTALLED MODS BEFORE ANY LOADER ENTRYPOINT RUNS, SO IT CANNOT BE HANDED OVER FROM THERE
    public static final Platform PLATFORM = ServiceLoader.load(Platform.class, Chloride.class.getClassLoader()).findFirst()
            .orElseThrow(() -> new IllegalStateException("No Chloride platform for this loader"));

    /** Runs once the window exists, called by the client setup hook of each loader. */
    public static void load() {
        LOGGER.info(IT, "LOADED CHLORIDE");
        final Minecraft mc = Minecraft.getInstance();

        // THE WINDOW IS BUILT FROM options.fullscreen AND options.exclusiveFullscreen
        // A MANUAL CONFIG EDIT OR AN EXISTING options.txt CAN DISAGREE WITH THE CHLORIDE MODE AND START THE WINDOW IN THE WRONG ONE
        final boolean optsFullscreen = mc.options.fullscreen().get();
        final boolean configFullscreen = ChlorideConfig.fullscreen.mode != Borderless.Mode.WINDOWED;
        final boolean configExclusive = ChlorideConfig.fullscreen.mode == Borderless.Mode.EXCLUSIVE_FULLSCREEN;
        if (optsFullscreen != configFullscreen || configFullscreen && mc.options.exclusiveFullscreen().get() != configExclusive) Borderless.setFullScreenMode(ChlorideConfig.fullscreen.mode);

        // MC NEVER PERSISTS ADVANCED TOOLTIPS (F3+H IS SESSION-ONLY).
        mc.options.advancedItemTooltips = ChlorideConfig.ui.advancedTooltips;
    }

    /** Loads the config. {@code MinecraftMixin} calls it at the start of the client constructor, before anything reads an option. */
    public static void earlyLoad() {
        ChlorideConfig.load(PLATFORM.gameDir().resolve("config"));
    }

    /** True when the mod {@code modid} is installed. */
    public static boolean installed(final String modid) {
        return PLATFORM.installed(modid);
    }

    /** Builds a stable, unique option id from a config field name (camelCase -&gt; chloride:snake_case). */
    public static Identifier id(final String field) {
        final String path = field.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
        return Identifier.fromNamespaceAndPath(ID, path);
    }

    /** Builds a unique option id for a per-registry-entry option (e.g. one toggle per particle type). */
    public static Identifier id(final String prefix, final Identifier key) {
        return Identifier.fromNamespaceAndPath(ID, prefix + "/" + key.getNamespace() + "/" + key.getPath());
    }
}
