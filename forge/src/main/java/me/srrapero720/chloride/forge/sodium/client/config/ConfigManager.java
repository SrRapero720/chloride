package me.srrapero720.chloride.forge.sodium.client.config;

import me.jellysquid.mods.sodium.client.gui.SodiumGameOptions;
import me.jellysquid.mods.sodium.client.gui.SodiumOptionsGUI;
import me.jellysquid.mods.sodium.client.gui.options.Option;
import me.jellysquid.mods.sodium.client.gui.options.OptionFlag;
import me.jellysquid.mods.sodium.client.gui.options.OptionGroup;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpact;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import me.jellysquid.mods.sodium.client.gui.options.storage.OptionStorage;
import me.jellysquid.mods.sodium.client.gui.options.storage.SodiumOptionsStorage;
import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.api.IOptionOverride;
import me.srrapero720.chloride.forge.mixins.EmbeddiumAccessors;
import me.srrapero720.chloride.forge.sodium.api.config.ConfigState;
import me.srrapero720.chloride.forge.sodium.api.config.StorageEventHandler;
import me.srrapero720.chloride.forge.sodium.api.config.structure.OptionBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.PageBuilder;
import me.srrapero720.chloride.forge.sodium.client.config.builder.ConfigBuilderImpl;
import me.srrapero720.chloride.forge.sodium.client.config.builder.ModOptionsBuilderImpl;
import me.srrapero720.chloride.forge.sodium.client.config.builder.OptionBuilderImpl;
import me.srrapero720.chloride.forge.sodium.client.config.builder.OptionPageBuilderImpl;
import me.srrapero720.chloride.forge.sodium.client.config.builder.PageBuilderImpl;
import me.srrapero720.chloride.forge.sodium.client.config.structure.Config;
import me.srrapero720.chloride.forge.sodium.client.gui.ColorTheme;
import me.srrapero720.chloride.forge.sodium.client.gui.SodiumConfigBuilder;
import me.srrapero720.chloride.impl.sodium.ChlorideConfigIntegration;
import me.srrapero720.chloride.impl.sodium.IrisShaders;
import me.srrapero720.chloride.impl.sodium.OptionInsertions;
import me.srrapero720.chloride.impl.sodium.salty.SaltyOptions;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModList;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;
import org.embeddedt.embeddium.api.OptionGUIConstructionEvent;
import org.embeddedt.embeddium.api.OptionGroupConstructionEvent;
import org.embeddedt.embeddium.api.OptionPageConstructionEvent;
import org.embeddedt.embeddium.client.gui.options.OptionIdentifier;
import org.embeddedt.embeddium.client.gui.options.StandardOptions;
import org.embeddedt.embeddium.gui.theme.DefaultColors;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** Runs one settings session each time Embeddium builds its screen and describes the result as {@link #CONFIG}. */
@SuppressWarnings("removal")
public final class ConfigManager {
    private static final Marker IT = MarkerManager.getMarker(ConfigManager.class.getSimpleName());

    // EMBEDDIUM OPTIONS UNDER THE SODIUM 0.8 IDS THE SHARED CODE NAMES THEM BY
    private static final Map<ResourceLocation, ResourceLocation> ALIASES = Map.of(
            StandardOptions.Option.FULLSCREEN, ResourceLocation.parse("sodium:general.fullscreen"),
            StandardOptions.Option.FULLSCREEN_RESOLUTION, ResourceLocation.parse("sodium:general.fullscreen_resolution"),
            StandardOptions.Option.VSYNC, ResourceLocation.parse("sodium:general.vsync"),
            StandardOptions.Option.BRIGHTNESS, ResourceLocation.parse("sodium:general.gamma"));
    // OCULUS ADDS AN EMPTY PAGE THAT STANDS FOR ITS SCREEN: THE SHARED CODE REPLACES IT UNDER IRIS' OWN KEY
    private static final String OCULUS_PAGE = "options.iris.shaderPackSelection";
    private static final Component IRIS_PAGE = Component.translatable("options.iris.shaderPackSelection.title");
    private static final String EMBEDDIUM = "embeddium";
    private static final ResourceLocation EMBEDDIUM_ICON = ResourceLocation.fromNamespaceAndPath(EMBEDDIUM, "textures/embeddium/gui/logo_transparent.png");
    private static final ColorTheme EMBEDDIUM_THEME = new ColorTheme(DefaultColors.ELEMENT_ACTIVATED);
    // EMBEDDIUM'S OWN OPTIONS READ THEIR DEFAULT FROM A PRISTINE COPY OF ITS CONFIG
    private static final SodiumGameOptions SODIUM_DEFAULTS = SodiumGameOptions.defaults();
    // EMBEDDIUM'S FLAGS AND IMPACTS IN THE ORDER THE SETTINGS MODEL DECLARES ITS OWN, READ BY ORDINAL. A LOOKUP BY NAME READS
    // THE VALUES OF EMBEDDIUM'S ENUM, WHERE A MOD THAT ADDS A FLAG CAN LEAVE A NULL (ACEDIUM, ISSUE #200)
    private static final OptionFlag[] FLAGS = {OptionFlag.REQUIRES_RENDERER_RELOAD, OptionFlag.REQUIRES_RENDERER_UPDATE, OptionFlag.REQUIRES_ASSET_RELOAD, OptionFlag.REQUIRES_GAME_RESTART};
    private static final OptionImpact[] IMPACTS = {OptionImpact.LOW, OptionImpact.MEDIUM, OptionImpact.HIGH, OptionImpact.VARIES};

    /** Options of the last session as the settings screens read them. */
    public static Config CONFIG;
    /** Pending values of the options of the session, as the enabled providers read them. */
    public static final ConfigState STATE = new ConfigState() {
        @Override
        public boolean readBooleanOption(final ResourceLocation id) {
            return (Boolean) value(id);
        }

        @Override
        public int readIntOption(final ResourceLocation id) {
            return (Integer) value(id);
        }

        @Override
        public <E extends Enum<E>> E readEnumOption(final ResourceLocation id, final Class<E> enumClass) {
            return enumClass.cast(value(id));
        }
    };

    private static final Map<Option<?>, ResourceLocation> IDS = new IdentityHashMap<>();
    private static final Map<Option<?>, Object> DEFAULTS = new IdentityHashMap<>();
    private static final Map<Option<?>, Set<ResourceLocation>> FLAG_IDS = new IdentityHashMap<>();
    private static final Map<ResourceLocation, Option<?>> OPTIONS = new HashMap<>();
    private static final Map<OptionGroup, Component> NAMES = new IdentityHashMap<>();
    private static final Map<OptionPage, Consumer<Screen>> EXTERNAL = new IdentityHashMap<>();
    private static final List<OptionGroup> GENERAL = new ArrayList<>();
    private static final List<OptionGroup> PERFORMANCE = new ArrayList<>();
    private static final List<ModOptionsBuilderImpl> MODS = new ArrayList<>();
    private static boolean realizing;
    private static boolean irisWarned;
    // EMBEDDIUM POSTS ITS CONSTRUCTION EVENTS FOR ANY GROUP OR PAGE, THE LISTENERS ONLY ACT WHILE A SESSION IS BUILT
    private static boolean active;

    static {
        OptionGroupConstructionEvent.BUS.addListener(ConfigManager::group);
        OptionPageConstructionEvent.BUS.addListener(ConfigManager::page);
        OptionGUIConstructionEvent.BUS.addListener(event -> {
            if (!active) return;
            for (final ModOptionsBuilderImpl mod: MODS) {
                for (final OptionPage page: mod.pages()) event.addPage(page);
            }
        });
    }

    private ConfigManager() {}

    /** Rebuilds {@link #CONFIG}: a session runs every time Embeddium's settings screen is constructed. */
    public static void registerConfigsLate() {
        new SodiumOptionsGUI(null);
    }

    /** Starts a session, before Embeddium builds its first page: registers and realizes Chloride's options. */
    public static void begin() {
        // THE OPTIONS ARE REALIZED AS EMBEDDIUM OPTIONS AND SLOTTED INTO ITS PAGES THROUGH ITS CONSTRUCTION EVENTS.
        // EVERY SESSION REBUILDS THE OPTIONS FROM SCRATCH, SO NOTHING OF THE PREVIOUS ONE MAY LEAK INTO IT
        active = true;
        SaltyOptions.clear();
        IDS.clear();
        DEFAULTS.clear();
        FLAG_IDS.clear();
        OPTIONS.clear();
        NAMES.clear();
        EXTERNAL.clear();
        GENERAL.clear();
        PERFORMANCE.clear();
        MODS.clear();

        final ConfigBuilderImpl builder = new ConfigBuilderImpl(Chloride.ID);
        new ChlorideConfigIntegration().registerConfigLate(builder);
        // THE GROUPS CHLORIDE ADDS TO EMBEDDIUM'S OWN PAGES, BUILT THROUGH THE SAME HOOKS SODIUM'S PAGES GET
        final SodiumConfigBuilder sodium = new SodiumConfigBuilder();
        GENERAL.addAll(((OptionPageBuilderImpl) sodium.buildGeneralPage(builder)).groups());
        PERFORMANCE.addAll(((OptionPageBuilderImpl) sodium.buildPerformancePage(builder)).groups());
        // AN OCULUS THAT LOST A MEMBER THE SHADER PAGE READS KEEPS ITS OWN PAGE INSTEAD OF BREAKING THE SCREEN (ISSUE #199)
        try {
            if (Chloride.installed("iris")) IrisShaders.integrate(builder);
        } catch (final LinkageError e) {
            if (!irisWarned) Chloride.LOGGER.warn(IT, "Oculus lacks a member the shader pack page reads, its own page stays", e);
            irisWarned = true;
        }
        MODS.addAll(builder.mods());
    }

    /** Ends a session once every mod added its pages: swaps the replaced pages and describes the result. */
    @SuppressWarnings("unchecked")
    public static void finish(final List<OptionPage> pages) {
        // EMBEDDIUM BUILT ALL OF ITS PAGES BY NOW. THE REPLACEMENT PAGES BELOW NEED NO LISTENER, AND A FAILURE LEAVES THEM OFF
        active = false;
        for (int i = 0; i < pages.size(); i++) {
            final OptionPage page = pages.get(i);
            final boolean oculus = page.getName().getContents() instanceof final TranslatableContents name && name.getKey().equals(OCULUS_PAGE);
            final PageBuilder replacement = SaltyOptions.replacement(oculus ? "iris" : page.getId().getModId(), oculus ? IRIS_PAGE : page.getName());
            if (replacement != null) pages.set(i, ((PageBuilderImpl) replacement).build(oculus ? "oculus" : page.getId().getModId()));
        }

        final Map<String, List<NativePage>> owners = new LinkedHashMap<>();
        // ONE COUNTER PER MOD, SO TWO PAGES OF IT NEVER NUMBER TWO OPTIONS ALIKE
        final Map<String, Integer> unnamed = new HashMap<>();
        for (final OptionPage page: pages) {
            // EMBEDDIUM NAMES AN ID-LESS PAGE AFTER THE FIRST MOD ON THE STACK, CHLORIDE WHEN ITS CODE OPENS THE SCREEN. OCULUS'
            // PLACEHOLDER KEEPS ITS INSTANCE, WHICH OCULUS COMPARES IN setPage, AND IS ONLY FILED UNDER OCULUS HERE
            final String owner = page.getName().getContents() instanceof final TranslatableContents key && key.getKey().equals(OCULUS_PAGE) ? "oculus" : mod(page.getId().getModId());
            final List<NativeGroup> groups = new ArrayList<>();
            for (final OptionGroup group: page.getGroups()) {
                final List<NativeOption<?>> options = new ArrayList<>();
                for (final Option<?> option: group.getOptions()) {
                    // CHLORIDE'S OWN OPTIONS KEEP THEIR ID, THE REST GET EMBEDDIUM'S OR ONE MADE UP AFTER THEIR MOD
                    ResourceLocation id = IDS.get(option);
                    if (id == null) id = id(option.getId());
                    if (id == null) {
                        final int index = unnamed.merge(owner, 1, Integer::sum) - 1;
                        final ResourceLocation made = ResourceLocation.tryBuild(owner, "unnamed/" + index);
                        // A MOD ID THAT IS NO VALID NAMESPACE NUMBERS ITS OPTIONS UNDER EMBEDDIUM'S, IN A COUNTER OF THEIR OWN
                        id = made != null ? made : ResourceLocation.fromNamespaceAndPath(EMBEDDIUM, "unnamed/invalid/" + (unnamed.merge("", 1, Integer::sum) - 1));
                    }
                    OPTIONS.putIfAbsent(id, option);
                    // EMBEDDIUM'S OWN OPTIONS READ THEIR DEFAULT OUT OF A PRISTINE CONFIG, NO OTHER MOD'S CAN BE RECOVERED
                    final Object fallback = DEFAULTS.containsKey(option) ? DEFAULTS.get(option)
                            : option.getStorage() instanceof SodiumOptionsStorage && option instanceof final EmbeddiumAccessors.OptionImplAccessor impl
                            ? impl.chloride$binding().getValue(SODIUM_DEFAULTS) : null;
                    options.add(new NativeOption<>((Option<Object>) option, id, fallback, FLAG_IDS.getOrDefault(option, Set.of())));
                }
                groups.add(new NativeGroup(NAMES.get(group), options));
            }
            owners.computeIfAbsent(owner, key -> new ArrayList<>()).add(new NativePage(page.getName(), EXTERNAL.get(page), groups));
        }

        final List<NativeMod> mods = new ArrayList<>(owners.size());
        for (final Map.Entry<String, List<NativePage>> entry: owners.entrySet()) {
            final String configId = entry.getKey();
            ModOptionsBuilderImpl registered = null;
            for (final ModOptionsBuilderImpl mod: MODS) {
                if (mod.configId().equals(configId)) registered = mod;
            }
            final String name = Chloride.PLATFORM.modName(configId);
            final String version = ModList.get().getModContainerById(configId).map(mod -> mod.getModInfo().getVersion().toString()).orElse("");
            final boolean embeddium = configId.equals(EMBEDDIUM);
            final ColorTheme theme = registered != null && registered.theme() != null ? registered.theme()
                    : embeddium ? EMBEDDIUM_THEME : ColorTheme.PRESETS[Math.abs(configId.hashCode()) % ColorTheme.PRESETS.length];
            final ResourceLocation icon = registered != null && registered.icon() != null ? registered.icon() : embeddium ? EMBEDDIUM_ICON : null;
            mods.add(new NativeMod(configId, name == null ? configId : name, version, theme, icon, !embeddium, entry.getValue()));
        }
        // EMBEDDIUM LEADS LIKE SODIUM DOES ON ITS OWN SCREEN, THE REST FOLLOW BY NAME
        mods.sort(Comparator.comparing((final NativeMod mod) -> !mod.configId().equals(EMBEDDIUM)).thenComparing(NativeMod::name));
        final List<Config.FlagHook> hooks = new ArrayList<>();
        for (final ModOptionsBuilderImpl mod: MODS) hooks.addAll(mod.hooks());
        CONFIG = Config.load(mods, hooks);
        Chloride.LOGGER.debug(IT, "Settings session described {} mods and {} options", mods.size(), OPTIONS.size());
    }

    /** Remembers the id, the default and the flag ids of an option Chloride realized, which Embeddium's model has no slot for. */
    public static void track(final Option<?> option, final ResourceLocation id, @Nullable final Object fallback, final Set<ResourceLocation> flagIds) {
        IDS.put(option, id);
        DEFAULTS.put(option, fallback);
        FLAG_IDS.put(option, flagIds);
        OPTIONS.put(id, option);
    }

    /** Builds a group Chloride realized, out of the reach of its own group listener, and keeps its title. */
    public static OptionGroup group(final OptionGroup.Builder builder, @Nullable final Component name) {
        realizing = true;
        final OptionGroup group;
        try {
            group = builder.build();
        } finally {
            realizing = false;
        }
        if (name != null) NAMES.put(group, name);
        return group;
    }

    /** Marks a realized page as the stand-in of a page that opens {@code screen} instead of showing options. */
    public static void external(final OptionPage page, final Consumer<Screen> screen) {
        EXTERNAL.put(page, screen);
    }

    /** Converts flags of the settings model to Embeddium's, which share their constant names and order. */
    public static OptionFlag[] flags(final Enum<?>[] flags) {
        final OptionFlag[] converted = new OptionFlag[flags.length];
        for (int i = 0; i < flags.length; i++) converted[i] = FLAGS[flags[i].ordinal()];
        return converted;
    }

    /** Converts an impact of the settings model to Embeddium's, which shares its constant names and order. */
    @Nullable
    public static OptionImpact impact(@Nullable final Enum<?> impact) {
        return impact == null ? null : IMPACTS[impact.ordinal()];
    }

    /** Returns the id the screens know an Embeddium option by, or null. Embeddium's own {@code minecraft} reads as {@code embeddium}. */
    @Nullable
    public static ResourceLocation id(@Nullable final OptionIdentifier<?> id) {
        return OptionIdentifier.isPresent(id) ? ResourceLocation.tryBuild(mod(id.getModId()), id.getPath()) : null;
    }

    // REPLACES, HIDES, OVERLAYS AND APPENDS NEXT TO THE OPTIONS OF EVERY GROUP OTHER MODS BUILD DURING A SESSION
    private static void group(final OptionGroupConstructionEvent event) {
        if (realizing || !active) return;
        final List<Option<?>> options = event.getOptions();
        for (int i = 0; i < options.size(); i++) {
            final Option<?> option = options.get(i);
            final ResourceLocation id = id(option.getId());
            if (id == null) continue;
            // THE SHARED CODE ANCHORS ON SODIUM'S IDS, ANY OTHER OPTION IS ADDRESSED BY ITS OWN
            final ResourceLocation alias = ALIASES.get(ResourceLocation.fromNamespaceAndPath(option.getId().getModId(), option.getId().getPath()));
            final ResourceLocation key = alias == null ? id : alias;
            if (SaltyOptions.hidden(id) || SaltyOptions.hidden(key)) {
                options.remove(i--);
                // WHAT WAS QUEUED AFTER THE HIDDEN OPTION STILL TAKES ITS PLACE
                final OptionBuilder queued = OptionInsertions.take(key);
                if (queued != null) options.add(++i, ((OptionBuilderImpl<?>) queued).build());
                continue;
            }
            for (final ModOptionsBuilderImpl mod: MODS) {
                final OptionBuilder replacement = mod.replacements().get(key);
                if (replacement != null) options.set(i, ((OptionBuilderImpl<?>) replacement).build());
                final OptionBuilder overlay = mod.overlays().get(key);
                if (overlay != null && options.get(i) instanceof final IOptionOverride override) override.chloride$enabled(((OptionBuilderImpl<?>) overlay).enabled());
            }
            final OptionBuilder inserted = OptionInsertions.take(key);
            if (inserted != null) options.add(++i, ((OptionBuilderImpl<?>) inserted).build());
        }
    }

    private static void page(final OptionPageConstructionEvent event) {
        if (!active) return;
        final List<OptionGroup> groups = event.getId().matches(StandardOptions.Pages.GENERAL) ? GENERAL
                : event.getId().matches(StandardOptions.Pages.PERFORMANCE) ? PERFORMANCE : List.of();
        for (final OptionGroup group: groups) event.addGroup(group);
    }

    // UTILITY
    private static String mod(final String namespace) {
        return namespace.equals("minecraft") ? EMBEDDIUM : namespace;
    }

    private static Object value(final ResourceLocation id) {
        final Option<?> option = OPTIONS.get(id);
        if (option == null) throw new IllegalArgumentException("No option " + id + " in this settings session");
        return option.getValue();
    }


    /** Storage of the options Chloride realizes: saving it flushes the handler of the settings model. */
    public record Storage(StorageEventHandler handler) implements OptionStorage<StorageEventHandler> {
        @Override
        public StorageEventHandler getData() {
            return this.handler;
        }

        @Override
        public void save() {
            this.handler.afterSave();
        }
    }

    /** A mod and its pages, as the settings model describes it. */
    public record NativeMod(String configId, String name, String version, ColorTheme theme, @Nullable ResourceLocation icon,
                            boolean monochrome, List<NativePage> pages) {}

    /** A page: its groups, or the screen it opens instead when {@code external} is set. */
    public record NativePage(Component name, @Nullable Consumer<Screen> external, List<NativeGroup> groups) {}

    /** A group of options, titled when Chloride built it with a name. */
    public record NativeGroup(@Nullable Component name, List<NativeOption<?>> options) {}
}
