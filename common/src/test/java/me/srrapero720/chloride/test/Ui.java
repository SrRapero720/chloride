package me.srrapero720.chloride.test;

import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.SettingsScreens;
import me.srrapero720.chloride.impl.sodium.salty.SaltyOptions;
import me.srrapero720.chloride.impl.sodium.screens.SaltySettingsScreen;
import me.srrapero720.chloride.mixins.impl.sodium.OptionAccessor;
import net.caffeinemc.mods.sodium.api.config.option.SteppedValidator;
import net.caffeinemc.mods.sodium.client.config.ConfigManager;
import net.caffeinemc.mods.sodium.client.config.structure.BooleanOption;
import net.caffeinemc.mods.sodium.client.config.structure.EnumOption;
import net.caffeinemc.mods.sodium.client.config.structure.IntegerOption;
import net.caffeinemc.mods.sodium.client.config.structure.ModOptions;
import net.caffeinemc.mods.sodium.client.config.structure.Option;
import net.caffeinemc.mods.sodium.client.config.structure.OptionGroup;
import net.caffeinemc.mods.sodium.client.config.structure.Page;
import net.caffeinemc.mods.sodium.client.config.structure.StatefulOption;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.resources.Identifier;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Moves several tests share over the settings screens and the options behind them. Every method runs on the render thread. */
public final class Ui {
    // OPTIONS THAT MOVE, RESIZE OR REBUILD THE REAL WINDOW: ONLY THE WINDOW AND HOTSWAP TESTS TOUCH THEM, AND THE FUZZERS LOCK THEM
    public static final Set<Identifier> WINDOW = Set.of(Identifier.parse("chloride:full_screen"), Identifier.parse("sodium:general.fullscreen_resolution"),
            Identifier.parse("chloride:hotswap"), Identifier.parse("sodium:general.graphics_api"));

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
        final Screen screen = style.screen(mc.level == null ? mc.gui.screen() : null);
        mc.gui.setScreen(screen);
        return screen;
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
        final MouseButtonEvent press = new MouseButtonEvent(x, y, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0));
        screen.mouseClicked(press, false);
        screen.mouseReleased(press);
    }

    /** Returns the id of an option. */
    public static Identifier id(final Option option) {
        return ((OptionAccessor) option).chloride$id();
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
            final int index = Math.clamp(((Integer) current - range.min()) / step, 0, count - 1);
            return range.min() + (index + 1 + (random == null ? 0 : random.nextInt(count - 1))) % count * step;
        }
        if (!(option instanceof final EnumOption<?> choice)) return null;
        final Object[] constants = choice.getEnumClass().getEnumConstants();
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
