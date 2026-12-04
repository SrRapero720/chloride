package me.srrapero720.chloride.forge.sodium.client.config;

import me.jellysquid.mods.sodium.client.gui.console.Console;
import me.jellysquid.mods.sodium.client.gui.console.message.MessageLevel;
import me.jellysquid.mods.sodium.client.gui.options.Option;
import me.jellysquid.mods.sodium.client.gui.options.OptionFlag;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpl;
import me.jellysquid.mods.sodium.client.gui.options.control.Control;
import me.jellysquid.mods.sodium.client.gui.options.control.CyclingControl;
import me.jellysquid.mods.sodium.client.gui.options.control.SliderControl;
import me.jellysquid.mods.sodium.client.gui.options.control.TickBoxControl;
import me.jellysquid.mods.sodium.client.gui.options.storage.OptionStorage;
import me.jellysquid.mods.sodium.client.util.Dim2i;
import me.srrapero720.chloride.forge.mixins.EmbeddiumAccessors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** Handle over one option of Embeddium's model, which keeps its values. The handle adds the id, the default and the shape. */
public final class NativeOption<V> {
    /** Shape of the control Embeddium built for the option, which decides the row a settings screen draws. */
    public enum Kind {
        TOGGLE, SLIDER, CYCLER, BUTTON, OTHER
    }

    private final Option<V> option;
    private final ResourceLocation id;
    @Nullable
    private final V fallback;
    private final Kind kind;
    // ONLY EMBEDDIUM'S OptionImpl EXPOSES ITS APPLIED VALUE, ANY OTHER OPTION IS SNAPSHOTTED ON EVERY RELOAD
    private Object snapshot;

    NativeOption(final Option<V> option, final ResourceLocation id, @Nullable final V fallback) {
        this.option = option;
        this.id = id;
        this.fallback = fallback;
        this.snapshot = option.getValue();
        final Control<V> control = option.getControl();
        this.kind = option instanceof NativeButton ? Kind.BUTTON
                : control instanceof TickBoxControl ? Kind.TOGGLE
                : control instanceof SliderControl ? Kind.SLIDER
                : control instanceof CyclingControl<?> ? Kind.CYCLER
                : Kind.OTHER;
    }

    /** Returns the id the option is registered under. */
    public ResourceLocation id() {
        return this.id;
    }

    /** Returns the shape of the control of the option. */
    public Kind kind() {
        return this.kind;
    }

    /** Returns the label of the option in Embeddium's model. */
    public Component name() {
        return this.option.getName();
    }

    /** Returns the hover text of the option in Embeddium's model. */
    public Component tooltip() {
        return this.option.getTooltip();
    }

    /** Returns the constant name of the impact, the same in Embeddium and in the settings screens, or null. */
    @Nullable
    public String impact() {
        return this.option.getImpact() == null ? null : this.option.getImpact().name();
    }

    /** Returns whether the option can be changed right now, which Embeddium polls on every call. */
    public boolean available() {
        return this.option.isAvailable();
    }

    /** Returns whether the pending value differs from the applied one. */
    public boolean changed() {
        return this.option.hasChanged();
    }

    /** Returns the pending value, which is not applied until the session commits. */
    public V value() {
        return this.option.getValue();
    }

    /** Sets the pending value, which is not applied until the session commits. */
    public void value(final V value) {
        this.option.setValue(value);
    }

    /** Returns the value last committed, or the one read when the option was loaded. */
    @SuppressWarnings("unchecked")
    public V applied() {
        return this.option instanceof final EmbeddiumAccessors.OptionImplAccessor impl ? (V) impl.chloride$applied() : (V) this.snapshot;
    }

    /** Returns the value the option ships with, or null when it cannot be recovered. */
    @Nullable
    public V fallback() {
        return this.fallback;
    }

    /** Drops the pending value, reading the option back from its binding. */
    public void reset() {
        this.option.reset();
        this.snapshot = this.option.getValue();
    }

    // ==== SLIDER ====
    /** Returns the lowest value of the slider. */
    public int min() {
        return ((EmbeddiumAccessors.SliderAccessor) this.option.getControl()).chloride$min();
    }

    /** Returns the highest value of the slider. */
    public int max() {
        return ((EmbeddiumAccessors.SliderAccessor) this.option.getControl()).chloride$max();
    }

    /** Returns the distance between two consecutive values of the slider. */
    public int step() {
        return ((EmbeddiumAccessors.SliderAccessor) this.option.getControl()).chloride$step();
    }

    /** Returns the label the slider shows for {@code value}. */
    public Component format(final int value) {
        return ((EmbeddiumAccessors.SliderAccessor) this.option.getControl()).chloride$formatter().format(value);
    }

    // ==== CYCLER ====
    /** Returns the constants the selector cycles through, in cycling order. */
    public Enum<?>[] allowed() {
        return ((EmbeddiumAccessors.CyclingAccessor) this.option.getControl()).chloride$allowed();
    }

    /** Returns the enum the option cycles over, read from its value since the control keeps no class. */
    public Class<?> enumClass() {
        final Object value = this.option.getValue();
        return value instanceof final Enum<?> constant ? constant.getDeclaringClass() : this.allowed().getClass().getComponentType();
    }

    /** Returns the label of {@code constant}, which the control names by ordinal. */
    public Component label(final Enum<?> constant) {
        return ((CyclingControl<?>) this.option.getControl()).getNames()[constant.ordinal()];
    }

    // ==== BUTTON ====
    /** Returns the action of the button option that opens its screen, handed the screen it was pressed on. */
    public Consumer<Screen> screen() {
        return ((NativeButton) this.option).screen();
    }

    // ==== OTHER ====
    /** Creates Embeddium's own element for the option, laid out at an absolute position. */
    public GuiEventListener element(final int x, final int y, final int width, final int height) {
        return this.option.getControl().createElement(new Dim2i(x, y, width, height));
    }

    /** Commits every changed option, runs the reloads they ask for and saves each storage they share once. */
    public static void apply(final Collection<NativeOption<?>> options) {
        final List<NativeOption<?>> committed = new ArrayList<>();
        for (final NativeOption<?> handle: options) {
            if (!handle.option.hasChanged()) continue;
            handle.option.applyChanges();
            handle.snapshot = handle.option.getValue();
            committed.add(handle);
        }
        if (committed.isEmpty()) return;

        final Set<OptionFlag> asked = committed.stream().flatMap(handle -> handle.option.getFlags().stream())
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(OptionFlag.class)));
        final Minecraft minecraft = Minecraft.getInstance();
        // THE RENDERER ONLY HAS SOMETHING TO REDO WITH A WORLD LOADED, AND A FULL RELOAD ALREADY COVERS AN UPDATE
        final boolean world = minecraft.level != null;
        if (world && asked.contains(OptionFlag.REQUIRES_RENDERER_RELOAD)) minecraft.levelRenderer.allChanged();
        else if (world && asked.contains(OptionFlag.REQUIRES_RENDERER_UPDATE)) minecraft.levelRenderer.needsUpdate();
        if (asked.contains(OptionFlag.REQUIRES_ASSET_RELOAD)) {
            minecraft.updateMaxMipLevel(minecraft.options.mipmapLevels().get());
            minecraft.delayTextureReload();
        }
        // EMBEDDIUM'S CONSOLE KEY, SO THE RESTART NOTICE READS THE SAME AS ON ITS OWN SCREEN
        if (asked.contains(OptionFlag.REQUIRES_GAME_RESTART))
            Console.instance().logMessage(MessageLevel.WARN, Component.translatable("sodium.console.game_restart"), 10.0);
        // MANY OPTIONS SHARE ONE STORAGE, WHICH IS WRITTEN ONCE AFTER ALL OF THEM COMMITTED
        committed.stream().map(handle -> handle.option.getStorage()).distinct().forEach(OptionStorage::save);
    }
}
