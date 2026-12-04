package me.srrapero720.chloride.test;

import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.SettingsScreens;
import me.srrapero720.chloride.impl.sodium.salty.SaltyOptions;
import me.srrapero720.chloride.impl.sodium.screens.SaltySettingsScreen;
import me.srrapero720.chloride.mixins.impl.sodium.OptionAccessor;
import me.srrapero720.chloride.forge.sodium.api.config.option.SteppedValidator;
import me.srrapero720.chloride.forge.sodium.client.config.ConfigManager;
import me.srrapero720.chloride.forge.sodium.client.config.structure.BooleanOption;
import me.srrapero720.chloride.forge.sodium.client.config.structure.EnumOption;
import me.srrapero720.chloride.forge.sodium.client.config.structure.IntegerOption;
import me.srrapero720.chloride.forge.sodium.client.config.structure.ModOptions;
import me.srrapero720.chloride.forge.sodium.client.config.structure.Option;
import me.srrapero720.chloride.forge.sodium.client.config.structure.OptionGroup;
import me.srrapero720.chloride.forge.sodium.client.config.structure.Page;
import me.srrapero720.chloride.forge.sodium.client.config.structure.StatefulOption;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Moves several tests share over the settings screens and the options behind them. Every method runs on the render thread. */
public final class Ui {
    // OPTIONS THAT MOVE OR RESIZE THE REAL WINDOW: ONLY THE WINDOW TEST TOUCHES THEM, AND THE FUZZERS LOCK THEM
    public static final Set<ResourceLocation> WINDOW = Set.of(ResourceLocation.parse("chloride:full_screen"), ResourceLocation.parse("sodium:general.fullscreen_resolution"));

    // THE SCREEN KEEPS ITS NAVIGATION FOR ITS STYLES, THE TESTS REACH IT THE WAY A TAB BUTTON DOES
    private static final Method SELECT;
    private static final Method RELAYOUT;
    private static final Method SEARCH;
    private static final Field PEEKING;

    static {
        try {
            SELECT = SaltySettingsScreen.class.getDeclaredMethod("selectPage", ModOptions.class, Page.class);
            RELAYOUT = SaltySettingsScreen.class.getDeclaredMethod("requestRelayout");
            SEARCH = SaltySettingsScreen.class.getDeclaredMethod("focusSearch");
            PEEKING = SaltySettingsScreen.class.getDeclaredField("peeking");
            SELECT.setAccessible(true);
            RELAYOUT.setAccessible(true);
            SEARCH.setAccessible(true);
            PEEKING.setAccessible(true);
        } catch (final ReflectiveOperationException e) {
            throw new IllegalStateException("The settings screen lost a member the tests drive it through", e);
        }
    }

    private Ui() {}

    /** Opens the settings screen of a style, rebuilding the options first when the style changes. */
    public static Screen open(final SettingsScreens.Style style) {
        final Minecraft mc = Minecraft.getInstance();
        if (ChlorideConfig.ui.settingsScreen != style) {
            ChlorideConfig.ui.settingsScreen = style;
            SaltyOptions.clear();
            ConfigManager.registerConfigsLate();
        }
        final Screen screen = style.screen(mc.level == null ? mc.screen : null);
        mc.setScreen(screen);
        // EMBEDDIUM SWAPS ITS OLD SCREEN FOR THE NEW ONE WHILE IT OPENS, THE ONE ON SHOW IS THE ONE UNDER TEST
        return mc.screen;
    }

    /** Shows a page of a mod, like pressing its tab. */
    public static void page(final SaltySettingsScreen screen, final ModOptions mod, final Page page) throws ReflectiveOperationException {
        if ((boolean) SELECT.invoke(screen, mod, page)) RELAYOUT.invoke(screen);
    }

    /** Puts the keyboard in the search box of the screen, whichever control the style uses for it. */
    public static void search(final SaltySettingsScreen screen) throws ReflectiveOperationException {
        SEARCH.invoke(screen);
    }

    /** Holds or releases the Hide UI button of the screen. */
    public static void peek(final SaltySettingsScreen screen, final boolean peeking) throws ReflectiveOperationException {
        PEEKING.setBoolean(screen, peeking);
    }

    /** Presses and releases the left button at a point of the screen. */
    public static void click(final Screen screen, final double x, final double y) {
        screen.mouseClicked(x, y, 0);
        screen.mouseReleased(x, y, 0);
    }

    /** Returns the id of an option. */
    public static ResourceLocation id(final Option option) {
        return ((OptionAccessor) option).chloride$id();
    }

    /** Returns the option with an id, or null. The mirror of this version keeps no table of them. */
    public static Option option(final ResourceLocation id) {
        for (final ModOptions mod: ConfigManager.CONFIG.getModOptions()) {
            for (final Page page: mod.pages()) {
                for (final OptionGroup group: page.groups()) {
                    for (final Option option: group.options()) if (id(option).equals(id)) return option;
                }
            }
        }
        return null;
    }

    /** Returns whether an enum option accepts a value. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static boolean allowed(final EnumOption<?> choice, final Object value) {
        return ((EnumOption) choice).isValueAllowed((Enum) value);
    }

    /** Returns the options that hold a value, of one mod namespace or of every mod when it is null, without the window ones. */
    public static List<StatefulOption<?>> options(final String namespace) {
        final List<StatefulOption<?>> options = new ArrayList<>();
        for (final ModOptions mod: ConfigManager.CONFIG.getModOptions()) {
            for (final Page page: mod.pages()) {
                for (final OptionGroup group: page.groups()) {
                    for (final Option option: group.options()) {
                        if (!(option instanceof final StatefulOption<?> stateful) || WINDOW.contains(id(option))) continue;
                        if (namespace == null || id(option).getNamespace().equals(namespace)) options.add(stateful);
                    }
                }
            }
        }
        return options;
    }

    /** Returns a value the option accepts other than the staged one: the next one, or a random one. Null when it has no other. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Object other(final StatefulOption<?> option, final Random random) {
        final Object current = option.getValidatedValue();
        if (option instanceof BooleanOption) return !(Boolean) current;
        if (option instanceof final IntegerOption integer) {
            final SteppedValidator range = integer.getSteppedValidator();
            final int step = Math.max(1, range.step());
            final int count = (range.max() - range.min()) / step + 1;
            if (count < 2) return null;
            final int index = Mth.clamp(((Integer) current - range.min()) / step, 0, count - 1);
            return range.min() + (index + 1 + (random == null ? 0 : random.nextInt(count - 1))) % count * step;
        }
        if (!(option instanceof final EnumOption<?> choice)) return null;
        final Object[] constants = choice.enumClass.getEnumConstants();
        final List<Object> values = new ArrayList<>();
        // STARTS AFTER THE CURRENT ONE SO THE FIRST VALUE IS THE ONE A CLICK ON THE OPTION GIVES
        for (int i = 1; i < constants.length; i++) {
            final Object value = constants[(((Enum<?>) current).ordinal() + i) % constants.length];
            if (((EnumOption) choice).isValueAllowed((Enum) value)) values.add(value);
        }
        return values.isEmpty() ? null : values.get(random == null ? 0 : random.nextInt(values.size()));
    }

    /** Stages a value on an option, whatever its type. */
    @SuppressWarnings("unchecked")
    public static void stage(final StatefulOption<?> option, final Object value) {
        ((StatefulOption<Object>) option).modifyValue(value);
    }
}
