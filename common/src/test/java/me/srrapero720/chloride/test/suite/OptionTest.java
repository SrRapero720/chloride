package me.srrapero720.chloride.test.suite;

import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.Particles;
import me.srrapero720.chloride.impl.SettingsScreens;
import me.srrapero720.chloride.impl.sodium.salty.SaltyOptions;
import me.srrapero720.chloride.test.Harness;
import me.srrapero720.chloride.test.Protocol;
import me.srrapero720.chloride.test.Ui;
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
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Verifies the options the mod gives to Sodium: ids, texts, defaults, locks, their list in SETTINGS.md and the trip of every value to the config and back. */
public final class OptionTest {
    private OptionTest() {}

    /** Registers the tests of this suite. */
    public static void register() {
        Harness.test("option.ids", "", "no two options of any mod share an id", () -> Harness.render(() -> {
            final Set<ResourceLocation> seen = new HashSet<>();
            final List<String> twice = new ArrayList<>();
            for (final ModOptions mod: ConfigManager.CONFIG.getModOptions()) {
                for (final Page page: mod.pages()) {
                    for (final OptionGroup group: page.groups()) {
                        for (final Option option: group.options()) {
                            if (!seen.add(Ui.id(option))) twice.add(Ui.id(option) + " on " + page.name().getString() + " of " + mod.configId());
                        }
                    }
                }
            }
            Harness.note(seen.size() + " options");
            Harness.check(twice.isEmpty(), twice.size() + " id(s) used twice: " + String.join(" | ", twice));
        }));

        Harness.test("option.texts", "", "every page, group, option name and tooltip of the mod has its text in the lang file", () -> Harness.render(() -> {
            final Map<String, Component> texts = new LinkedHashMap<>();
            for (final ModOptions mod: ConfigManager.CONFIG.getModOptions()) {
                for (final Page page: mod.pages()) {
                    if (mod.configId().equals(Chloride.ID)) texts.put("page " + page.name().getString(), page.name());
                    for (final OptionGroup group: page.groups()) {
                        if (mod.configId().equals(Chloride.ID) && group.name() != null) texts.put("group " + group.name().getString(), group.name());
                        for (final Option option: group.options()) {
                            // THE OPTIONS THE MOD PUTS ON THE PAGES OF SODIUM COUNT TOO
                            if (!Ui.id(option).getNamespace().equals(Chloride.ID)) continue;
                            texts.put("name of " + Ui.id(option), option.getName());
                            texts.put("tooltip of " + Ui.id(option), option.getTooltip());
                        }
                    }
                }
            }
            final List<String> missing = new ArrayList<>();
            for (final Map.Entry<String, Component> text: texts.entrySet()) {
                if (text.getValue() == null) missing.add(text.getKey() + " is null");
                else if (text.getValue().getContents() instanceof final TranslatableContents key && !Language.getInstance().has(key.getKey())) missing.add(text.getKey() + " (" + key.getKey() + ")");
            }
            Harness.note(texts.size() + " texts");
            Harness.check(!texts.isEmpty(), "the mod registered no page");
            Harness.check(missing.isEmpty(), missing.size() + " text(s) without translation: " + String.join(" | ", missing));
        }));

        Harness.test("option.defaults", "", "every default of the mod is a value its option accepts, and a fresh config shows nothing to reset", () -> Harness.render(() -> {
            final List<String> wrong = new ArrayList<>();
            final List<StatefulOption<?>> options = Ui.options(Chloride.ID);
            for (final StatefulOption<?> option: options) {
                final Object value = option.getDefaultValue().get(ConfigManager.CONFIG);
                if (value == null) wrong.add(Ui.id(option) + " has no default");
                else if (option instanceof final IntegerOption integer) {
                    final SteppedValidator range = integer.getSteppedValidator();
                    if ((Integer) value < range.min() || (Integer) value > range.max()) wrong.add(Ui.id(option) + " defaults to " + value + " outside " + range.min() + " to " + range.max());
                } else if (option instanceof final EnumOption<?> choice && !Ui.allowed(choice, value)) wrong.add(Ui.id(option) + " defaults to " + value + ", which it does not allow");
                // THE FARM STARTS EVERY GAME WITHOUT A CONFIG FILE, SO EACH OPTION HOLDS WHAT THE CONFIG CLASS DECLARES
                if (value != null && !Objects.equals(value, option.getAppliedValue())) wrong.add(Ui.id(option) + " shows " + option.getAppliedValue() + " on a fresh config and resets to " + value);
            }
            Harness.note(options.size() + " options");
            Harness.check(!options.isEmpty(), "the mod registered no option");
            Harness.check(wrong.isEmpty(), wrong.size() + " default(s) off: " + String.join(" | ", wrong));
        }));

        Harness.test("option.locked", "", "an option listed in lockedOptions shows disabled and refuses every change", () -> Harness.render(() -> {
            final ResourceLocation locked = Chloride.id("fontShadows");
            final ResourceLocation free = Chloride.id("fastLanguageReload");
            ChlorideConfig.lockedOptions = ChlorideConfig.toId(locked.toString());
            SaltyOptions.clear();
            ConfigManager.registerConfigsLate();
            Harness.check(Ui.option(locked) instanceof BooleanOption && Ui.option(free) instanceof BooleanOption, locked + " or " + free + " is no longer a toggle");
            final BooleanOption refused = (BooleanOption) Ui.option(locked);
            final BooleanOption accepted = (BooleanOption) Ui.option(free);
            final boolean value = refused.getValidatedValue();
            refused.modifyValue(!value);
            refused.resetToDefault();
            accepted.modifyValue(!accepted.getValidatedValue());
            Harness.check(!refused.isEnabled(), "the locked option still shows enabled");
            Harness.check(refused.getValidatedValue() == value && !refused.hasChanged(), "the locked option took a change");
            Harness.check(accepted.isEnabled() && accepted.hasChanged(), "an option outside the list was locked too");
            ConfigManager.CONFIG.resetAllOptionsFromBindings();
        }));

        Harness.test("option.documented", "", "every option of the mod is listed in SETTINGS.md with its id", () -> {
            // THE GAME OF THE FARM RUNS IN runs/<loader>-test, TWO FOLDERS BELOW THE FILE
            final String settings = Files.readString(Chloride.PLATFORM.gameDir().toAbsolutePath().resolve("../../SETTINGS.md").normalize(), StandardCharsets.UTF_8);
            final Set<ResourceLocation> seen = new HashSet<>();
            final List<String> missing = new ArrayList<>();
            Harness.render(() -> {
                // CHLORIDE'S OWN STYLE ALSO REGISTERS WHAT SODIUM'S SCREEN CANNOT DRAW: THE LISTS OF IDS AND THE SHADER PACKS PAGE
                ChlorideConfig.ui.settingsScreen = SettingsScreens.Style.CHLORIDE;
                SaltyOptions.clear();
                ConfigManager.registerConfigsLate();
                for (final ModOptions mod: ConfigManager.CONFIG.getModOptions()) {
                    for (final Page page: mod.pages()) {
                        for (final OptionGroup group: page.groups()) {
                            for (final Option option: group.options()) {
                                final ResourceLocation id = Ui.id(option);
                                // THE PARTICLE TOGGLES ARE DOCUMENTED AS A PATTERN, THERE IS ONE FOR EVERY PARTICLE OF EVERY MOD
                                if (!id.getNamespace().equals(Chloride.ID) || id.getPath().startsWith(Particles.OPTION + "/")) continue;
                                if (seen.add(id) && !settings.contains("`" + id + "`")) missing.add(id + " on " + page.name().getString());
                            }
                        }
                    }
                }
            });
            Harness.note(seen.size() + " options");
            Harness.check(!seen.isEmpty(), "the mod registered no option");
            Harness.check(missing.isEmpty(), missing.size() + " option(s) missing in SETTINGS.md: " + String.join(" | ", missing));
        });

        for (final String tags: new String[] {"", Protocol.TAG_WORLD}) {
            final String where = tags.isEmpty() ? "on the title screen" : "inside a world";
            Harness.test(tags.isEmpty() ? "option.roundtrip" : "option.roundtrip.world", tags, "every option of the mod stores another value and its own one back, " + where, () -> {
                final Map<ResourceLocation, Object> before = new LinkedHashMap<>();
                final Map<ResourceLocation, Object> staged = new LinkedHashMap<>();
                Harness.render(() -> {
                    ConfigManager.CONFIG.resetAllOptionsFromBindings();
                    for (final StatefulOption<?> option: Ui.options(Chloride.ID)) {
                        final Object other = option.isEnabled() ? Ui.other(option, null) : null;
                        if (other == null) continue;
                        before.put(Ui.id(option), option.getAppliedValue());
                        Ui.stage(option, other);
                        staged.put(Ui.id(option), option.getValidatedValue());
                    }
                    ConfigManager.CONFIG.applyAllOptions();
                });
                // SOME OPTIONS RELOAD THE RESOURCES OR THE RENDERER WHEN THEY CHANGE, AND THE GAME DRAWS WITH ALL OF THEM FLIPPED
                Harness.settle();
                Harness.frames(20);
                final List<String> wrong = new ArrayList<>();
                Harness.render(() -> {
                    // AN OPTION OF EMBEDDIUM ONLY READS ITS BINDING ON A RESET, SO THE PENDING ONES ARE NOTED BEFORE IT
                    for (final StatefulOption<?> option: Ui.options(Chloride.ID)) {
                        if (staged.containsKey(Ui.id(option)) && option.hasChanged()) wrong.add(Ui.id(option) + " still shows a pending change after apply");
                    }
                    ConfigManager.CONFIG.resetAllOptionsFromBindings();
                    for (final StatefulOption<?> option: Ui.options(Chloride.ID)) {
                        final ResourceLocation id = Ui.id(option);
                        if (!staged.containsKey(id)) continue;
                        final Object stored = option.getAppliedValue();
                        if (!Objects.equals(stored, staged.get(id))) wrong.add(id + " was given " + staged.get(id) + " and holds " + stored);
                        Ui.stage(option, before.get(id));
                    }
                    ConfigManager.CONFIG.applyAllOptions();
                });
                Harness.settle();
                Harness.frames(20);
                Harness.render(() -> {
                    ConfigManager.CONFIG.resetAllOptionsFromBindings();
                    for (final StatefulOption<?> option: Ui.options(Chloride.ID)) {
                        final ResourceLocation id = Ui.id(option);
                        if (before.containsKey(id) && !Objects.equals(option.getAppliedValue(), before.get(id))) wrong.add(id + " did not go back to " + before.get(id) + ", it holds " + option.getAppliedValue());
                    }
                });
                Harness.note(staged.size() + " options changed and restored");
                Harness.check(!staged.isEmpty(), "no option of the mod could be changed");
                Harness.check(wrong.isEmpty(), wrong.size() + " option(s) lost a value: " + String.join(" | ", wrong));
            });
        }
    }
}
