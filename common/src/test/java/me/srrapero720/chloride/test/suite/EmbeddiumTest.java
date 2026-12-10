package me.srrapero720.chloride.test.suite;

import me.jellysquid.mods.sodium.client.SodiumClientMod;
import me.jellysquid.mods.sodium.client.gui.screen.ConfigCorruptedScreen;
import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.forge.sodium.api.config.option.OptionFlag;
import me.srrapero720.chloride.forge.sodium.api.config.option.OptionImpact;
import me.srrapero720.chloride.forge.sodium.client.config.ConfigManager;
import me.srrapero720.chloride.forge.sodium.client.config.structure.StatefulOption;
import me.srrapero720.chloride.impl.SettingsScreens;
import me.srrapero720.chloride.impl.sodium.screens.SaltySettingsScreen;
import me.srrapero720.chloride.test.Harness;
import me.srrapero720.chloride.test.Ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import org.embeddedt.embeddium.client.gui.options.StandardOptions;
import sun.misc.Unsafe;

import java.lang.reflect.Field;
import java.util.Arrays;

/** Verifies what only this version has: the settings screens over the config of Embeddium. */
public final class EmbeddiumTest {
    private EmbeddiumTest() {}

    /** Registers the tests of this suite. */
    public static void register() {
        Harness.test("screen.corrupt", "", "a config that failed to load is reset by the prompt and takes changes again", () -> {
            final Minecraft mc = Minecraft.getInstance();
            // WHAT EMBEDDIUM DOES TO ITS CONFIG WHEN THE FILE CANNOT BE READ
            Harness.render(() -> SodiumClientMod.options().setReadOnly());
            final Screen prompt = Harness.read(() -> Ui.open(SettingsScreens.Style.CHLORIDE));
            Harness.check(prompt instanceof ConfigCorruptedScreen, "a read-only config opened " + prompt.getClass().getSimpleName());
            Harness.frames(3);
            Harness.render(() -> {
                // THE FIRST BUTTON RESTORES THE DEFAULTS, THE OTHER ONE CLOSES THE GAME
                for (final GuiEventListener child: prompt.children()) {
                    if (!(child instanceof final Button restore)) continue;
                    restore.onPress();
                    break;
                }
            });
            Harness.frames(3);
            Harness.check(Harness.read(() -> mc.screen instanceof SaltySettingsScreen), "the prompt did not hand over to the settings screen");
            Harness.check(!Harness.read(() -> SodiumClientMod.options().isReadOnly()), "the config is still read-only");
            Harness.render(() -> {
                // AN OPTION OF EMBEDDIUM ITSELF: THEY WRITE THROUGH THE STORAGE EMBEDDIUM BUILT BEFORE THE PROMPT
                final StatefulOption<?> option = (StatefulOption<?>) Ui.option(StandardOptions.Option.ANIMATE_VISIBLE_TEXTURES);
                Harness.check(option != null, "the model has no " + StandardOptions.Option.ANIMATE_VISIBLE_TEXTURES);
                ConfigManager.CONFIG.resetAllOptionsFromBindings();
                final boolean before = (Boolean) option.getAppliedValue();
                Ui.stage(option, !before);
                ConfigManager.CONFIG.applyAllOptions();
                ConfigManager.CONFIG.resetAllOptionsFromBindings();
                Harness.equal(!before, option.getAppliedValue(), "the value Embeddium stored after the reset");
                Ui.stage(option, before);
                ConfigManager.CONFIG.applyAllOptions();
            });
            Harness.frames(3);
        });

        Harness.test("screen.flags", "", "the settings open and apply while another mod left a null among Embeddium's flags", () -> {
            // EMBEDDIUM GETS ITS CONSTANT OF THE SAME NAME FOR EVERY FLAG AND IMPACT
            final Enum<?>[] converted = ConfigManager.flags(OptionFlag.values());
            for (final OptionFlag flag: OptionFlag.values()) Harness.equal(flag.name(), converted[flag.ordinal()].name(), "the flag Embeddium gets");
            for (final OptionImpact impact: OptionImpact.values()) Harness.equal(impact.name(), ConfigManager.impact(impact).name(), "the impact Embeddium gets");

            // WHAT ACEDIUM 0.2.7 LEAVES IN EMBEDDIUM'S FLAGS: ITS OWN FLAG JOINS THE VALUES BEFORE IT EXISTS, AS A NULL (ISSUE #200).
            // THE JDK CACHES THE VALUES AND THEIR NAMES PER CLASS, BOTH GO SO THE NEXT LOOKUP READS THE BROKEN ARRAY
            final Field theUnsafe = Unsafe.class.getDeclaredField("theUnsafe");
            theUnsafe.setAccessible(true);
            final Unsafe unsafe = (Unsafe) theUnsafe.get(null);
            final Class<?> embeddium = converted[0].getDeclaringClass();
            final Field field = embeddium.getDeclaredField("$VALUES");
            final Object base = unsafe.staticFieldBase(field);
            final long offset = unsafe.staticFieldOffset(field);
            final long constants = unsafe.objectFieldOffset(Class.class.getDeclaredField("enumConstants"));
            final long directory = unsafe.objectFieldOffset(Class.class.getDeclaredField("enumConstantDirectory"));
            final Object[] values = (Object[]) unsafe.getObjectVolatile(base, offset);
            unsafe.putObjectVolatile(base, offset, Arrays.copyOf(values, values.length + 1));
            unsafe.putObjectVolatile(embeddium, constants, null);
            unsafe.putObjectVolatile(embeddium, directory, null);
            try {
                // A SESSION BUILDS EVERY OPTION, LIKE OPENING THE VIDEO SETTINGS
                Harness.render(ConfigManager::registerConfigsLate);
                final Screen screen = Harness.read(() -> Ui.open(SettingsScreens.Style.CHLORIDE));
                Harness.check(screen instanceof SaltySettingsScreen, "the settings opened " + screen.getClass().getSimpleName());
                Harness.render(() -> {
                    // EMBEDDIUM SIZES THE SET OF FLAGS THE APPLIED OPTIONS ASK FOR FROM THE SAME VALUES
                    final StatefulOption<?> option = (StatefulOption<?>) Ui.option(Chloride.id("leavesCulling"));
                    Harness.check(option != null, "the model has no leaves culling");
                    Ui.stage(option, Ui.other(option, null));
                    ConfigManager.CONFIG.applyAllOptions();
                });
            } finally {
                unsafe.putObjectVolatile(base, offset, values);
                unsafe.putObjectVolatile(embeddium, constants, null);
                unsafe.putObjectVolatile(embeddium, directory, null);
            }
        });
    }
}
