package me.srrapero720.chloride.forge.sodium.client.config.structure;

import com.google.common.collect.ImmutableList;
import me.jellysquid.mods.sodium.client.gui.options.storage.OptionStorage;
import me.srrapero720.chloride.forge.sodium.api.config.ConfigState;
import me.srrapero720.chloride.forge.sodium.api.config.StorageEventHandler;
import me.srrapero720.chloride.forge.sodium.client.config.ConfigManager;
import me.srrapero720.chloride.forge.sodium.client.config.NativeOption;
import me.srrapero720.chloride.impl.sodium.salty.SaltyOptions;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;

/** Every mod, page and option of one settings session, plus the actions that act on all of them at once. */
public final class Config {
    private final List<ModOptions> mods;
    private final List<NativeOption<?>> options;
    private final List<FlagHook> hooks;

    private Config(final List<ModOptions> mods, final List<NativeOption<?>> options, final List<FlagHook> hooks) {
        this.mods = mods;
        this.options = options;
        this.hooks = hooks;
    }

    /** Builds the settings model of the session out of the description of Embeddium's pages and the flag hooks of its mods. */
    @SuppressWarnings("unchecked")
    public static Config load(final List<ConfigManager.NativeMod> natives, final List<FlagHook> hooks) {
        final List<ModOptions> mods = new ArrayList<>(natives.size());
        final List<NativeOption<?>> options = new ArrayList<>();
        for (final ConfigManager.NativeMod mod: natives) {
            final ImmutableList.Builder<Page> pages = ImmutableList.builder();
            for (final ConfigManager.NativePage page: mod.pages()) {
                if (page.external() != null) {
                    pages.add(new ExternalPage(page.name(), page.external()));
                    continue;
                }
                final ImmutableList.Builder<OptionGroup> groups = ImmutableList.builder();
                for (final ConfigManager.NativeGroup group: page.groups()) {
                    final List<Option> entries = new ArrayList<>(group.options().size());
                    for (final NativeOption<?> handle: group.options()) {
                        options.add(handle);
                        // THE SHAPE OF EMBEDDIUM'S CONTROL PICKS THE OPTION TYPE THE SCREENS DISPATCH ON
                        entries.add(switch (handle.kind()) {
                            case TOGGLE -> new BooleanOption((NativeOption<Boolean>) handle);
                            case SLIDER -> new IntegerOption((NativeOption<Integer>) handle);
                            case CYCLER -> new EnumOption<>((NativeOption) handle);
                            case BUTTON -> new ExternalButtonOption(handle);
                            case OTHER -> new StatefulOption<>(handle);
                        });
                    }
                    groups.add(new OptionGroup(group.name(), List.copyOf(entries)));
                }
                pages.add(new OptionPage(page.name(), groups.build()));
            }
            mods.add(new ModOptions(mod.configId(), mod.name(), mod.version(), mod.theme(), mod.icon(), mod.monochrome(), pages.build()));
        }
        return new Config(List.copyOf(mods), List.copyOf(options), List.copyOf(hooks));
    }

    /** Returns the mods of the session, in the order their entry points registered them. */
    public List<ModOptions> getModOptions() {
        return this.mods;
    }

    /** Returns whether any option of the session holds a pending value. */
    public boolean anyOptionChanged() {
        for (final NativeOption<?> option: this.options) {
            if (option.changed()) return true;
        }
        return false;
    }

    /** Commits every changed option of the session, Chloride's option types first, and runs the reloads and flag hooks they ask for. */
    public void applyAllOptions() {
        // CHLORIDE'S VALUES GO FIRST LIKE ON SODIUM, AND THE HOOKS RUN AFTER EVERY STORAGE WAS SAVED ONCE
        final Set<StorageEventHandler> handlers = new HashSet<>();
        final Set<ResourceLocation> salty = SaltyOptions.applyAll(handlers);
        final Set<ResourceLocation> flags = salty == null ? new HashSet<>() : salty;
        final Set<OptionStorage<?>> storages = new HashSet<>();
        for (final StorageEventHandler handler: handlers) storages.add(new ConfigManager.Storage(handler));
        NativeOption.apply(this.options, storages, flags);

        // ONE RUN PER HOOK, HOWEVER MANY OF ITS TRIGGERS WERE RAISED
        final Set<ResourceLocation> raised = Collections.unmodifiableSet(flags);
        for (final FlagHook hook: this.hooks) if (!Collections.disjoint(hook.triggers(), flags)) hook.hook().accept(raised, ConfigManager.STATE);
        // THE HOOKS CAN CHANGE WHAT A BINDING READS, LIKE A SHADER PACK THAT FAILS TO LOAD
        SaltyOptions.undoAll();
    }

    /** Drops every pending value, reading each option back from its binding. */
    public void resetAllOptionsFromBindings() {
        for (final NativeOption<?> option: this.options) option.reset();
    }

    /** Does nothing: Embeddium polls the enabled state of its options on every frame, so no cached value can go stale. */
    public void invalidateGlobalRebuildDependents() {}

    /** A hook of a mod and the flags it runs after. */
    public record FlagHook(BiConsumer<Collection<ResourceLocation>, ConfigState> hook, Set<ResourceLocation> triggers) {}
}
