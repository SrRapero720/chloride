package me.srrapero720.chloride.forge.sodium.client.config.structure;

import com.google.common.collect.ImmutableList;
import me.srrapero720.chloride.forge.sodium.client.config.ConfigManager;
import me.srrapero720.chloride.forge.sodium.client.config.NativeOption;

import java.util.ArrayList;
import java.util.List;

/** Every mod, page and option of one settings session, plus the actions that act on all of them at once. */
public final class Config {
    private final List<ModOptions> mods;
    private final List<NativeOption<?>> options;

    private Config(final List<ModOptions> mods, final List<NativeOption<?>> options) {
        this.mods = mods;
        this.options = options;
    }

    /** Builds the settings model of the session out of the description of Embeddium's pages. */
    @SuppressWarnings("unchecked")
    public static Config load(final List<ConfigManager.NativeMod> natives) {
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
        return new Config(List.copyOf(mods), List.copyOf(options));
    }

    public List<ModOptions> getModOptions() {
        return this.mods;
    }

    public boolean anyOptionChanged() {
        for (final NativeOption<?> option: this.options) {
            if (option.changed()) return true;
        }
        return false;
    }

    public void applyAllOptions() {
        NativeOption.apply(this.options);
    }

    /** Drops every pending value, reading each option back from its binding. */
    public void resetAllOptionsFromBindings() {
        for (final NativeOption<?> option: this.options) option.reset();
    }

    // EMBEDDIUM POLLS THE ENABLED STATE OF ITS OPTIONS ON EVERY FRAME, SO NO CACHED VALUE CAN GO STALE
    public void invalidateGlobalRebuildDependents() {}
}
