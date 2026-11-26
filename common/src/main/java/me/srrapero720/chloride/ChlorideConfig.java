package me.srrapero720.chloride;

import com.mojang.blaze3d.shaders.FogShape;
import me.srrapero720.chloride.impl.*;
import me.srrapero720.waterconfig.ConfigSpec;
import me.srrapero720.waterconfig.WaterConfig;
import me.srrapero720.waterconfig.api.annotations.Comment;
import me.srrapero720.waterconfig.api.annotations.NumberConditions;
import me.srrapero720.waterconfig.api.annotations.Spec;
import net.minecraft.resources.ResourceLocation;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static me.srrapero720.chloride.Chloride.LOGGER;

@Spec(value = Chloride.ID, suffix = "client", format = WaterConfig.FORMAT_TOML, old = WaterConfig.FORMAT_JSON)
@Comment("Chloride client settings, organized by feature")
public class ChlorideConfig {
    public static final Marker IT = MarkerManager.getMarker("Config");
    private static volatile ConfigSpec SPEC;

    // GENERAL (ROOT)
    @Spec.Field
    @Comment("Hides non-performance pages and options from the Sodium settings screen (for modpack makers)")
    public static boolean modpackMode = false;

    @Spec.Field
    @Comment("Option ids locked on the settings screen (for modpack makers), like 'chloride:fast_chests'; 'modid:all' locks a whole mod")
    public static List<ResourceLocation> lockedOptions = toId();

    // SECTIONS
    @Spec.Field public static final FullscreenConfig fullscreen = new FullscreenConfig();
    @Spec.Field public static final OverlayConfig overlay = new OverlayConfig();
    @Spec.Field public static final InterfaceConfig ui = new InterfaceConfig();
    @Spec.Field public static final WorldConfig world = new WorldConfig();
    @Spec.Field public static final PlayerConfig player = new PlayerConfig();
    @Spec.Field public static final DarknessConfig darkness = new DarknessConfig();
    @Spec.Field public static final ParticlesConfig particles = new ParticlesConfig();
    @Spec.Field public static final EntitiesConfig entities = new EntitiesConfig();
    @Spec.Field public static final FastBlocksConfig fastBlocks = new FastBlocksConfig();
    @Spec.Field public static final ZoomConfig zoom = new ZoomConfig();

    @Spec(value = "fullscreen", disableStatic = true)
    @Comment("Fullscreen and borderless window behavior")
    public static class FullscreenConfig {
        @Spec.Field
        @Comment("Window mode applied at boot and by the fullscreen option")
        public Borderless.Mode mode = Borderless.Mode.WINDOWED;

        @Spec.Field
        @Comment("Adds 1px to the borderless window height, avoiding driver-level exclusive fullscreen optimizations")
        public boolean disableBorderlessOptimizations = false;

        @Spec.Field
        @Comment("Which window modes the F11 key cycles through")
        public Borderless.AttachMode attachModeF11 = Borderless.AttachMode.ATTACH;

        @Spec.Field
        @Comment("With V-Sync on, allows the driver to tear instead of stalling when a frame arrives late")
        public boolean adaptiveSync = false;
    }

    @Spec(value = "overlay", disableStatic = true)
    @Comment("Chloride HUD overlays")
    public static class OverlayConfig {
        // GENERAL
        @Spec.Field public Overlay.Contrast contrast = Overlay.Contrast.SHADOW;
        @Spec.Field @NumberConditions(minInt = 50, maxInt = 200) public int scale = 100;

        // GROUPS
        @Spec.Field public final FpsConfig fps = new FpsConfig();
        @Spec.Field public final CoordsConfig coords = new CoordsConfig();
        @Spec.Field public final BiomeConfig biome = new BiomeConfig();
        @Spec.Field public final RunningConfig running = new RunningConfig();

        @Spec(value = "fps", disableStatic = true)
        @Comment("FPS and system stats overlay")
        public static class FpsConfig {
            @Spec.Field public Overlay.FPS mode = Overlay.FPS.ADVANCED;
            @Spec.Field public Overlay.FPSDetails systemDetails = Overlay.FPSDetails.OFF;

            @Spec.Field
            @Comment("Shows the active graphics engine next to the GPU usage")
            public boolean engine = false;

            @Spec.Field
            @Comment("Shows the JVM allocated memory (-Xmx) in GB next to the MEM usage")
            public boolean totalMemory = false;

            @Spec.Field public Overlay.FPSAlign align = Overlay.FPSAlign.LEFT;
            @Spec.Field public Overlay.FPSVAlign verticalAlign = Overlay.FPSVAlign.TOP;
            @Spec.Field @NumberConditions(minInt = 0) public int margin = 12;
            @Spec.Field @NumberConditions(minInt = 0) public int verticalMargin = 12;
            @Spec.Field @NumberConditions(minInt = 0, maxInt = 90) public int transparency = 0;
        }

        @Spec(value = "coords", disableStatic = true)
        @Comment("Coordinates, rotation and facing overlay")
        public static class CoordsConfig {
            @Spec.Field public Overlay.CoordsMode mode = Overlay.CoordsMode.SIMPLE;
            @Spec.Field public boolean colors = true;

            @Spec.Field
            @Comment("Renders rotation/facing on their own line under the coordinates")
            public boolean rotationNewLine = false;

            @Spec.Field @NumberConditions(minInt = 0, maxInt = 90) public int rotationTransparency = 75;
            @Spec.Field public Overlay.FPSAlign align = Overlay.FPSAlign.CENTER;
            @Spec.Field public Overlay.FPSVAlign verticalAlign = Overlay.FPSVAlign.BOTTOM;
            @Spec.Field @NumberConditions(minInt = 0) public int margin = 0;
            @Spec.Field @NumberConditions(minInt = 0) public int verticalMargin = 170;
            @Spec.Field @NumberConditions(minInt = 0, maxInt = 90) public int transparency = 75;
        }

        @Spec(value = "biome", disableStatic = true)
        @Comment("Current biome overlay")
        public static class BiomeConfig {
            @Spec.Field public boolean enabled = false;

            @Spec.Field
            @Comment("Tints the biome name by its category (cold, jungle, ocean, nether...)")
            public boolean colorByBiome = true;

            @Spec.Field public Overlay.FPSAlign align = Overlay.FPSAlign.RIGHT;
            @Spec.Field public Overlay.FPSVAlign verticalAlign = Overlay.FPSVAlign.TOP;
            @Spec.Field @NumberConditions(minInt = 0) public int margin = 12;
            @Spec.Field @NumberConditions(minInt = 0) public int verticalMargin = 12;
            @Spec.Field @NumberConditions(minInt = 0, maxInt = 90) public int transparency = 75;

            @Spec.Field
            @Comment("Drops transparency to 0 for 3 seconds when the value changes")
            public boolean lightOnChange = true;
        }

        @Spec(value = "running", disableStatic = true)
        @Comment("Sprint state overlay")
        public static class RunningConfig {
            @Spec.Field public boolean enabled = false;
            @Spec.Field public Overlay.FPSAlign align = Overlay.FPSAlign.RIGHT;
            @Spec.Field public Overlay.FPSVAlign verticalAlign = Overlay.FPSVAlign.BOTTOM;
            @Spec.Field @NumberConditions(minInt = 0) public int margin = 12;
            @Spec.Field @NumberConditions(minInt = 0) public int verticalMargin = 12;
            @Spec.Field @NumberConditions(minInt = 0, maxInt = 90) public int transparency = 75;

            @Spec.Field
            @Comment("Drops transparency to 0 for 3 seconds when the value changes")
            public boolean lightOnChange = true;
        }
    }

    @Spec(value = "interface", disableStatic = true)
    @Comment("Interface and HUD tweaks")
    public static class InterfaceConfig {
        @Spec.Field
        @Comment("Hides the JEI/REI/EMI ingredient overlay until the search field is focused")
        public boolean hideJREMI = false;

        @Spec.Field public boolean hideJREMIHint = false;
        @Spec.Field public boolean fontShadows = true;
        @Spec.Field public boolean fastLanguageReload = true;

        @Spec.Field
        @Comment("Settings screen style")
        public SettingsScreens.Style settingsScreen = SettingsScreens.Style.CHLORIDE;

        @Spec.Field
        @Comment("Shows item id and durability on tooltips without F3+H")
        public boolean advancedTooltips = false;

        @Spec.Field
        @Comment("Keeps the shift+F3 profiler pie chart always visible")
        public boolean profilerPie = false;

        @Spec.Field public final ToastsConfig toasts = new ToastsConfig();
        @Spec.Field public final DebugConfig debug = new DebugConfig();

        @Spec(value = "debug", disableStatic = true)
        @Comment("Debug screen (F3) tweaks")
        public static class DebugConfig {
            @Spec.Field
            @Comment("Rebuilds the F3 text on an interval instead of every frame")
            public boolean steady = false;

            @Spec.Field
            @Comment("Ticks between two rebuilds of the steady F3 text")
            @NumberConditions(minInt = 1, maxInt = 40)
            public int interval = 10;
        }

        @Spec(value = "toasts", disableStatic = true)
        @Comment("Toast popup toggles")
        public static class ToastsConfig {
            @Spec.Field public boolean enabled = true;
            @Spec.Field public boolean advancements = true;
            @Spec.Field public boolean recipes = true;
            @Spec.Field public boolean system = true;
            @Spec.Field public boolean tutorial = true;
        }
    }

    @Spec(value = "world", disableStatic = true)
    @Comment("World rendering tweaks")
    public static class WorldConfig {
        @Spec.Field @NumberConditions(minInt = 64, maxInt = 364) public int cloudsHeight = 192;
        @Spec.Field public ChunkFade.Speed chunkFadeSpeed = ChunkFade.Speed.SLOW;
        @Spec.Field public LeavesCulling.Mode leavesCulling = LeavesCulling.Mode.OFF;

        @Spec.Field
        @Comment("Y level where the dark below-horizon void plane starts rendering; 63 keeps vanilla behavior, lower it to remove the dark sky band at low heights")
        @NumberConditions(minInt = -64, maxInt = 256)
        public int lowerVoidHorizon = 63;

        @Spec.Field
        @Comment("Keeps the skybox from clipping on very low render distances by enforcing a minimum sky far-plane")
        public boolean farSkybox = true;

        @Spec.Field
        @Comment("Renders the piston push animation; disabled makes pistons snap to their final state")
        public boolean pistonPush = true;

        @Spec.Field
        @Comment("Brightness in percent beyond the vanilla slider. 100 keeps the vanilla setting and 1500 lights everything fully")
        @NumberConditions(minInt = 100, maxInt = 1500)
        public int brightness = 100;

        @Spec.Field
        @Comment("Client light updates; disabled freezes the lighting, meant for benchmarks and screenshots")
        public boolean lightUpdates = true;

        @Spec.Field
        @Comment("Shows a reminder on the debug screen while light updates are disabled")
        public boolean lightUpdatesWarning = true;

        @Spec.Field public final FogConfig fog = new FogConfig();
        @Spec.Field public final AnimationsConfig animations = new AnimationsConfig();
        @Spec.Field public final SkyConfig sky = new SkyConfig();
        @Spec.Field public final WeatherConfig weather = new WeatherConfig();

        @Spec(value = "weather", disableStatic = true)
        @Comment("Weather visuals and sound; rain rendering and splashes keep their own toggles under particles")
        public static class WeatherConfig {
            @Spec.Field
            @Comment("Disabled hides rain, snow, splashes, the rain sound, the darkening and the lightning flashes")
            public boolean enabled = true;

            @Spec.Field public boolean sound = true;

            @Spec.Field
            @Comment("Rain and thunder darkening of the sky, the clouds, the fog and the light")
            public boolean darkening = true;

            @Spec.Field public boolean flash = true;
        }

        @Spec.Field public final ShadingConfig shading = new ShadingConfig();

        @Spec(value = "shading", disableStatic = true)
        @Comment("Vanilla shadows for the faces Sodium's smooth lighting brightens, the ones that sit inside their block")
        public static class ShadingConfig {
            @Spec.Field
            @Comment("Percent of the vanilla shadow given back. 0 keeps Sodium's lighting and 100 matches vanilla")
            @NumberConditions(minInt = 0, maxInt = 100)
            public int shadowyness = 0;

            @Spec.Field
            @Comment("Limits the shadowyness to path blocks")
            public boolean onlyPaths = false;

            @Spec.Field
            @Comment("Lights path blocks with the vanilla algorithm instead of Sodium's, whatever the shadowyness is")
            public boolean vanillaPaths = false;
        }

        @Spec(value = "sky", disableStatic = true)
        @Comment("Sky rendering toggles")
        public static class SkyConfig {
            @Spec.Field
            @Comment("Sky dome, sunrise glow and the dark plane under the horizon")
            public boolean dome = true;

            @Spec.Field public boolean sun = true;
            @Spec.Field public boolean moon = true;
            @Spec.Field public boolean stars = true;

            @Spec.Field
            @Comment("Disabled gives the sky the same color in every biome")
            public boolean biomeColors = true;
        }

        @Spec(value = "animations", disableStatic = true)
        @Comment("Texture animations of the block atlas, grouped by texture name")
        public static class AnimationsConfig {
            @Spec.Field public boolean enabled = true;
            @Spec.Field public boolean water = true;
            @Spec.Field public boolean lava = true;

            @Spec.Field
            @Comment("Every texture with 'fire' in its name, campfires included")
            public boolean fire = true;

            @Spec.Field public boolean portal = true;
            @Spec.Field public boolean sculk = true;

            @Spec.Field
            @Comment("Every animated texture outside the groups above")
            public boolean other = true;
        }

        @Spec(value = "fog", disableStatic = true)
        @Comment("Fog rendering and the sky blue band")
        public static class FogConfig {
            @Spec.Field public boolean enabled = true;
            @Spec.Field public boolean onOverworld = true;
            @Spec.Field public boolean onNether = true;
            @Spec.Field public boolean onEnd = true;
            @Spec.Field public boolean blueBand = true;

            @Spec.Field
            @Comment("Overrides vanilla fog with the start/end/shape values below")
            public boolean custom = false;

            @Spec.Field @NumberConditions(minInt = -1000, maxInt = 1000) public int start = 0;
            @Spec.Field @NumberConditions(minInt = 100, maxInt = 10000) public int end = 192;
            @Spec.Field public FogShape shape = FogShape.CYLINDER;
        }
    }

    @Spec(value = "player", disableStatic = true)
    @Comment("Player camera and effect toggles")
    public static class PlayerConfig {
        @Spec.Field
        @Comment("Removes the camera height smoothing when sneaking")
        public boolean fastSneak = false;

        @Spec.Field
        @Comment("Blocks vanilla post-process shaders (creeper/enderman spectator effects)")
        public boolean clearSpectator = false;
    }

    @Spec(value = "darkness", disableStatic = true)
    @Comment("True darkness feature")
    public static class DarknessConfig {
        @Spec.Field public Darkness.DarkMode mode = Darkness.DarkMode.VANILLA;
        @Spec.Field public boolean onOverworld = true;
        @Spec.Field public boolean onNether = false;
        @Spec.Field @NumberConditions(minDouble = 0, maxDouble = 1) public double netherFogBright = 0.5;
        @Spec.Field public boolean onEnd = false;
        @Spec.Field @NumberConditions(minDouble = 0, maxDouble = 1) public double endFogBright = 0.5;

        @Spec.Field
        @Comment("Apply darkness on modded dimensions not present in the whitelist below")
        public boolean byDefault = false;

        @Spec.Field public List<ResourceLocation> dimensionWhitelist = toId();
        @Spec.Field public boolean onNoSkyLight = false;
        @Spec.Field public boolean blockLightOnly = false;
        @Spec.Field public boolean affectedByMoonPhase = true;
        @Spec.Field @NumberConditions(minDouble = 0, maxDouble = 1) public double newMoonBright = 0.0;
        @Spec.Field @NumberConditions(minDouble = 0, maxDouble = 1) public double fullMoonBright = 0.25;
    }

    @Spec(value = "particles", disableStatic = true)
    @Comment("Particle toggles")
    public static class ParticlesConfig {
        @Spec.Field public boolean rain = true;
        @Spec.Field public boolean rainDrops = true;
        @Spec.Field public boolean blockCracking = true;
        @Spec.Field public boolean blockDestroyed = true;

        @Spec.Field
        @Comment("Particle ids fully disabled; 'modid:all' disables a whole namespace")
        public List<ResourceLocation> disabled = toId();
    }

    @Spec(value = "entities", disableStatic = true)
    @Comment("Entity rendering tweaks")
    public static class EntitiesConfig {
        @Spec.Field public final NametagsConfig nametags = new NametagsConfig();
        @Spec.Field public final DetailsConfig details = new DetailsConfig();
        @Spec.Field public final CullingConfig culling = new CullingConfig();

        @Spec(value = "details", disableStatic = true)
        @Comment("Render toggles for decorative entities and block entities")
        public static class DetailsConfig {
            @Spec.Field
            @Comment("Armor stands showing a custom name keep rendering, servers use them as floating text")
            public boolean armorStands = true;

            @Spec.Field public boolean paintings = true;

            @Spec.Field
            @Comment("Item frames holding a map keep rendering")
            public boolean itemFrames = true;

            @Spec.Field public boolean enchantingBook = true;
            @Spec.Field public boolean beaconBeam = true;

            @Spec.Field
            @Comment("Ends the beacon beam at the top of the world instead of 1024 blocks above it")
            public boolean beaconBeamLimit = false;
        }

        @Spec(value = "nametags", disableStatic = true)
        @Comment("Nametag rendering toggles")
        public static class NametagsConfig {
            @Spec.Field public boolean entities = true;
            @Spec.Field public boolean players = true;
            @Spec.Field public boolean items = true;
        }

        @Spec(value = "culling", disableStatic = true)
        @Comment("Entity and tile-entity distance culling")
        public static class CullingConfig {
            @Spec.Field public boolean tileEntities = true;

            @Spec.Field
            @Comment("Squared horizontal distance in blocks")
            @NumberConditions(minInt = 0, maxInt = 16384)
            public int tileEntityDistanceX = 4096;

            @Spec.Field @NumberConditions(minInt = 0, maxInt = 256) public int tileEntityDistanceY = 32;
            @Spec.Field public boolean entities = true;

            @Spec.Field
            @Comment("Maximum rendered entities; 512 disables the limit")
            @NumberConditions(minInt = 0, maxInt = 512)
            public int entityLimit = 512;

            @Spec.Field
            @Comment("Squared horizontal distance in blocks")
            @NumberConditions(minInt = 0, maxInt = 16384)
            public int entityDistanceX = 4096;

            @Spec.Field @NumberConditions(minInt = 0, maxInt = 256) public int entityDistanceY = 32;
            @Spec.Field public boolean monsters = false;

            @Spec.Field
            @Comment("Squared horizontal distance in blocks")
            @NumberConditions(minInt = 0, maxInt = 16384)
            public int monsterDistanceX = 16384;

            @Spec.Field @NumberConditions(minInt = 0, maxInt = 256) public int monsterDistanceY = 64;

            @Spec.Field
            @Comment("Entities never culled; 'modid:all' matches a whole namespace")
            public List<ResourceLocation> entityWhitelist = toId("iceandfire:all", "create:all");

            // GHASTS AND THE DRAGON ARE MONSTERS BY CATEGORY, THE ENTITY LIST NEVER REACHED THEM
            @Spec.Field public List<ResourceLocation> monsterWhitelist = toId("minecraft:ghast", "minecraft:ender_dragon");
            @Spec.Field public List<ResourceLocation> tileEntityWhitelist = toId("waterframes:all");
        }
    }

    @Spec(value = "fastBlocks", disableStatic = true)
    @Comment("Renders chests and beds as simple static block models")
    public static class FastBlocksConfig {
        @Spec.Field public boolean chests = false;
        @Spec.Field public boolean beds = false;
    }

    @Spec(value = "zoom", disableStatic = true)
    @Comment("Zoom keybind")
    public static class ZoomConfig {
        @Spec.Field public boolean enabled = true;
        @Spec.Field public boolean smooth = true;
        @Spec.Field @NumberConditions(minDouble = 1, maxDouble = 100) public double max = 50;
    }

    /** Creates a list of ids from their text, where {@code modid:*} reads as {@code modid:all}. */
    public static List<ResourceLocation> toId(final String... ids) {
        final List<ResourceLocation> result = new ArrayList<>();
        for (String id: ids) {
            if (id.endsWith(":*")) id = id.replace(":*", ":all");
            result.add(ResourceLocation.tryParse(id));
        }

        return result;
    }

    static void load(final Path configPath) {
        try {
            WaterConfig.setPath(configPath);
            WaterConfig.init();
            SPEC = WaterConfig.registerBlocking(ChlorideConfig.class);
        } catch (final Exception e) {
            LOGGER.error(IT, "Cannot load config, running with default values", e);
        }
    }

    /** Validates the values again and queues the config file to be saved. */
    public static void write() {
        final ConfigSpec spec = SPEC;
        if (spec == null) return;
        spec.refresh();      // RE-VALIDATES DIRECT (REFLECT-MODE) FIELD MUTATIONS THE SPEC CANNOT SEE
        spec.setDirty(true); // THE WATERCONFIG WORKER PERSISTS ASYNC; ITS SHUTDOWN HOOK COVERS GAME EXIT
    }
}
