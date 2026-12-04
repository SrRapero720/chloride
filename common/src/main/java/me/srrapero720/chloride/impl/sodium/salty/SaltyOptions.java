package me.srrapero720.chloride.impl.sodium.salty;

import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.EntityCulling;
import me.srrapero720.chloride.mixins.impl.sodium.OptionAccessor;
import me.srrapero720.chloride.mixins.impl.sodium.OptionBuilderAccessor;
import me.srrapero720.chloride.forge.sodium.api.config.StorageEventHandler;
import me.srrapero720.chloride.forge.sodium.api.config.structure.OptionBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.PageBuilder;
import me.srrapero720.chloride.forge.sodium.client.config.structure.Option;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Everything Chloride keeps aside from Sodium's config: the values of its own option types, the enum options
 * drawn as dropdowns, the options hidden from other mods, the pages replaced on them and the locks of the config.
 */
public final class SaltyOptions {
    private static final Marker IT = MarkerManager.getMarker(SaltyOptions.class.getSimpleName());
    private static final Map<ResourceLocation, SaltyEntry> ENTRIES = new HashMap<>();
    private static final Set<ResourceLocation> DROPDOWNS = new HashSet<>();
    private static final Set<ResourceLocation> HIDDEN = new HashSet<>();
    private static final Map<PageKey, PageBuilder> PAGES = new HashMap<>();
    // OPTIONS THAT REPLACE A LOCKED ONE OF ANOTHER MOD, LOCKED WITH IT
    private static final Set<ResourceLocation> LOCKED = new HashSet<>();

    private SaltyOptions() {}

    static void register(final SaltyEntry entry) {
        ENTRIES.put(entry.id, entry);
    }

    /** Marks an enum option as drawn with the dropdown style instead of Sodium's cycling bars. */
    public static void markDropdown(final ResourceLocation id) {
        DROPDOWNS.add(id);
    }

    /** True for an enum option drawn as a dropdown. */
    public static boolean dropdown(final ResourceLocation id) {
        return DROPDOWNS.contains(id);
    }

    /** Hides an option of another mod. The group it belongs to is dropped as well when it ends up empty. */
    public static void hide(final ResourceLocation id) {
        HIDDEN.add(id);
    }

    /** True for an option hidden from its mod's page. */
    public static boolean hidden(final ResourceLocation id) {
        return HIDDEN.contains(id);
    }

    /** Returns the id of an option, which Sodium keeps package-private. */
    public static ResourceLocation id(final Option option) {
        return ((OptionAccessor) option).chloride$id();
    }

    /** True for an option the config locks: it is shown disabled and refuses every change. */
    public static boolean locked(final ResourceLocation id) {
        return LOCKED.contains(id) || EntityCulling.isWhitelisted(id, ChlorideConfig.lockedOptions);
    }

    /**
     * Returns the builder Sodium takes for {@code option}: its placeholder when it is one of Chloride's, disabled
     * when locked. An option that replaces or overlays the option {@code target} of another mod shares its lock.
     */
    public static OptionBuilder delegate(final OptionBuilder option, @Nullable final ResourceLocation target) {
        final ResourceLocation id = option instanceof final SaltyOptionBuilderImpl<?> salty ? salty.id
                : option instanceof final OptionBuilderAccessor built ? built.chloride$id() : null;
        // BEFORE THE VALUE IS REGISTERED, WHICH IS WHEN IT READS ITS LOCK
        if (id != null && target != null && locked(target)) LOCKED.add(id);

        final OptionBuilder sodium = option instanceof final SaltyOptionBuilderImpl<?> salty ? salty.delegate() : option;
        // A LOCKED OPTION STAYS IN THE STRUCTURE, SO THE OPTIONS DEPENDING ON IT REMAIN VALID
        if (id != null && locked(id)) {
            sodium.setEnabled(false);
            Chloride.LOGGER.debug(IT, "Locked option {}", id);
        }
        return sodium;
    }

    /** Swaps the page named {@code name} of the mod {@code configId} for one of Chloride's own. */
    public static void replacePage(final String configId, final Component name, final PageBuilder replacement) {
        PAGES.put(new PageKey(configId, name), replacement);
    }

    /** Returns the page that takes the place of the one named {@code name} of the mod {@code configId}, or {@code null}. */
    @Nullable
    public static PageBuilder replacement(final String configId, final Component name) {
        return PAGES.get(new PageKey(configId, name));
    }

    /** Drops every registration. The config structure is rebuilt whenever the active style changes. */
    public static void clear() {
        ENTRIES.clear();
        DROPDOWNS.clear();
        HIDDEN.clear();
        PAGES.clear();
        LOCKED.clear();
    }

    /** Returns what Chloride keeps for the option {@code id}, or {@code null} for a plain Sodium option. */
    @Nullable
    public static SaltyEntry get(final ResourceLocation id) {
        return ENTRIES.get(id);
    }

    /** True while some entry holds a value that was not applied. */
    public static boolean anyChanged() {
        for (final SaltyEntry entry: ENTRIES.values()) {
            if (entry.changed()) return true;
        }
        return false;
    }

    /** Writes every pending value through its binding and flushes the storage handlers involved. */
    public static void applyAll() {
        final Set<StorageEventHandler> handlers = new HashSet<>();
        for (final SaltyEntry entry: ENTRIES.values()) {
            final StorageEventHandler handler = entry.apply();
            if (handler != null) handlers.add(handler);
        }
        // ONE FLUSH PER HANDLER, HOWEVER MANY OPTIONS SHARE IT
        for (final StorageEventHandler handler: handlers) handler.afterSave();
    }

    /** Drops every pending value and reads the bindings again. */
    public static void undoAll() {
        for (final SaltyEntry entry: ENTRIES.values()) entry.undo();
    }

    private record PageKey(String configId, Component name) {}
}
