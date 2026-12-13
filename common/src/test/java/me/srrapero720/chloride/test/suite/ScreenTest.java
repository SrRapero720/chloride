package me.srrapero720.chloride.test.suite;

import com.mojang.blaze3d.platform.InputConstants;
import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.SettingsScreens;
import me.srrapero720.chloride.impl.sodium.ParticleListScreen;
import me.srrapero720.chloride.impl.sodium.controls.OptionRows;
import me.srrapero720.chloride.impl.sodium.controls.SettingsList;
import me.srrapero720.chloride.impl.sodium.screens.SaltySettingsScreen;
import me.srrapero720.chloride.test.Harness;
import me.srrapero720.chloride.test.Probes;
import me.srrapero720.chloride.test.Protocol;
import me.srrapero720.chloride.test.Ui;
import net.caffeinemc.mods.sodium.client.config.ConfigManager;
import net.caffeinemc.mods.sodium.client.config.structure.BooleanOption;
import net.caffeinemc.mods.sodium.client.config.structure.ExternalPage;
import net.caffeinemc.mods.sodium.client.config.structure.ModOptions;
import net.caffeinemc.mods.sodium.client.config.structure.Page;
import net.caffeinemc.mods.sodium.client.gui.widgets.AbstractWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.resources.Identifier;

import java.util.Locale;

/** Verifies the settings screens of every style: opening, every page, tiny windows, search, clicks, apply, undo and reset. */
public final class ScreenTest {
    // WINDOW SIZES NO LAYOUT WAS DRAWN FOR, IN GUI PIXELS
    private static final int[][] SIZES = {{320, 240}, {200, 150}, {64, 240}, {40, 100}, {10, 10}, {1, 1}, {2_000, 30}, {30, 2_000}};
    private static final int SCROLLS = 12;
    private static final int PEEK_FRAMES = 10;

    private ScreenTest() {}

    /** Registers the tests of this suite. */
    public static void register() {
        // A HARMLESS TOGGLE THAT EVERY STYLE SHOWS, USED WHEREVER A TEST NEEDS A CHANGE TO STAGE
        final Identifier harmless = Chloride.id("fontShadows");

        for (final SettingsScreens.Style style: SettingsScreens.Style.values()) {
            final String name = style.name().toLowerCase(Locale.ROOT);
            final boolean salty = style != SettingsScreens.Style.SODIUM;

            // SODIUM'S OWN SCREEN KEEPS ITS PAGES TO ITSELF, SO ITS STYLE IS ONLY OPENED AND DRAWN
            final String drawn = salty ? "draws every page of every mod" : "opens and draws its first page";
            Harness.test("screen." + name + ".pages", "", "the " + name + " settings screen " + drawn, () -> pages(style));
            Harness.test("screen." + name + ".pages.world", Protocol.TAG_WORLD, "the " + name + " settings screen " + drawn + " over a world", () -> pages(style));

            Harness.test("screen." + name + ".narrow", "", "the " + name + " settings screen survives windows of any size", () -> {
                final Minecraft mc = Minecraft.getInstance();
                final Screen screen = Harness.read(() -> Ui.open(style));
                Harness.frames(2);
                for (final int[] size: SIZES) {
                    Harness.render(() -> screen.resize(size[0], size[1]));
                    Harness.frames(2);
                }
                Harness.render(() -> screen.resize(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight()));
                Harness.frames(2);
                Harness.check(Harness.read(() -> mc.gui.screen() == screen), "the screen closed while it was resized");
            });
            if (!salty) continue;

            Harness.test("screen." + name + ".search", "", "the " + name + " settings screen finds options and clears its search with escape", () -> {
                final Minecraft mc = Minecraft.getInstance();
                final SaltySettingsScreen screen = (SaltySettingsScreen) Harness.read(() -> Ui.open(style));
                Harness.frames(2);
                Harness.render(() -> {
                    Ui.search(screen);
                    for (final char letter: "fog".toCharArray()) screen.charTyped(new CharacterEvent(letter));
                });
                Harness.frames(3);
                final int hits = Harness.read(() -> screen.searchHits().size());
                Harness.note(hits + " hits for fog");
                Harness.equal("fog", Harness.read(screen::query), "the query after typing");
                Harness.check(hits > 0, "searching fog found nothing");
                // THE FIRST ESCAPE CLEARS THE SEARCH, ONLY THE NEXT ONE MAY CLOSE THE SCREEN
                Harness.check(Harness.read(() -> screen.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE, 0, 0, false))), "escape was not taken by the search");
                Harness.frames(3);
                Harness.check(Harness.read(() -> mc.gui.screen() == screen && screen.query().isEmpty() && screen.searchHits().isEmpty()), "escape did not clear the search");
            });

            Harness.test("screen." + name + ".apply", "", "the " + name + " settings screen stages, applies and undoes a change", () -> {
                final SaltySettingsScreen screen = (SaltySettingsScreen) Harness.read(() -> Ui.open(style));
                Harness.frames(2);
                Harness.render(() -> {
                    final BooleanOption option = (BooleanOption) ConfigManager.CONFIG.getOption(harmless);
                    final boolean before = ChlorideConfig.ui.fontShadows;
                    option.modifyValue(!before);
                    Harness.check(screen.hasPendingChanges(), "a staged change is not pending");
                    Harness.check(!screen.shouldCloseOnEsc(), "escape would close the screen over a pending change");
                    Harness.equal(before, ChlorideConfig.ui.fontShadows, "the config before apply");
                    screen.apply();
                    Harness.equal(!before, ChlorideConfig.ui.fontShadows, "the config after apply");
                    Harness.check(!screen.hasPendingChanges() && screen.shouldCloseOnEsc(), "the screen still reports changes after apply");
                    option.modifyValue(before);
                    screen.undo();
                    Harness.check(!screen.hasPendingChanges(), "undo left a change pending");
                    Harness.equal(!before, ChlorideConfig.ui.fontShadows, "undo must leave what was applied");
                    option.modifyValue(before);
                    screen.apply();
                    Harness.equal(before, ChlorideConfig.ui.fontShadows, "the config after applying the old value back");
                });
                Harness.frames(3);
            });
            if (style == SettingsScreens.Style.VANILLA) continue;

            Harness.test("screen." + name + ".click", "", "a click on a toggle row of the " + name + " settings screen stages its change", () -> {
                final SaltySettingsScreen screen = (SaltySettingsScreen) Harness.read(() -> Ui.open(style));
                Harness.frames(2);
                boolean clicked = false;
                for (final ModOptions mod: screen.mods()) {
                    if (clicked || !mod.configId().equals(Chloride.ID)) continue;
                    for (final Page page: mod.pages()) {
                        if (clicked || page instanceof ExternalPage) continue;
                        Harness.render(() -> Ui.page(screen, mod, page));
                        Harness.frames(2);
                        clicked = Harness.read(() -> {
                            final SettingsList list = screen.settingsList();
                            if (list == null) return false;
                            for (final AbstractWidget row: list.rows()) {
                                // ROWS BELOW THE FOLD TAKE NO CLICKS UNTIL THEY ARE SCROLLED INTO THE BODY
                                if (!(row instanceof final OptionRows.Toggle toggle) || !toggle.booleanOption().isEnabled()) continue;
                                if (toggle.getCenterY() <= list.getY() || toggle.getCenterY() >= list.getLimitY()) continue;
                                final boolean before = toggle.booleanOption().getValidatedValue();
                                Ui.click(screen, toggle.fieldX() + 4, toggle.getCenterY());
                                Harness.equal(!before, toggle.booleanOption().getValidatedValue(), "the value of " + Ui.id(toggle.booleanOption()) + " after a click");
                                Harness.check(screen.hasPendingChanges(), "the click staged nothing");
                                screen.undo();
                                Harness.check(!screen.hasPendingChanges(), "undo left the click pending");
                                return true;
                            }
                            return false;
                        });
                    }
                }
                Harness.check(clicked, "no page of the mod shows an enabled toggle to click");
            });
        }

        Harness.test("screen.reset", "", "reset all stages the defaults, undo takes them back and apply saves them", () -> {
            final SaltySettingsScreen screen = (SaltySettingsScreen) Harness.read(() -> Ui.open(SettingsScreens.Style.CHLORIDE));
            Harness.frames(2);
            final boolean changed = Harness.read(() -> {
                final BooleanOption option = (BooleanOption) ConfigManager.CONFIG.getOption(harmless);
                option.modifyValue(!option.getAppliedValue());
                screen.apply();
                return ChlorideConfig.ui.fontShadows;
            });
            Harness.frames(3);
            Harness.render(() -> {
                screen.resetAll();
                Harness.check(screen.hasPendingChanges(), "reset all staged nothing with an option away from its default");
                Harness.equal(changed, ChlorideConfig.ui.fontShadows, "reset all must not write before apply");
                screen.undo();
                Harness.check(!screen.hasPendingChanges(), "undo left the reset pending");
                screen.resetAll();
                screen.apply();
                Harness.equal(!changed, ChlorideConfig.ui.fontShadows, "the default after reset all and apply");
            });
            Harness.settle();
            Harness.render(() -> {
                screen.resetAll();
                Harness.check(!screen.hasPendingChanges(), "reset all finds something to reset right after resetting everything");
            });
        });

        Harness.test("screen.switch", "", "the style button walks every style and saves the choice", () -> {
            final Minecraft mc = Minecraft.getInstance();
            Harness.render(() -> Ui.open(SettingsScreens.Style.CHLORIDE));
            Harness.frames(2);
            final SettingsScreens.Style[] styles = SettingsScreens.Style.values();
            for (int i = 1; i <= styles.length; i++) {
                final SettingsScreens.Style expected = styles[(SettingsScreens.Style.CHLORIDE.ordinal() + i) % styles.length];
                Harness.render(() -> SettingsScreens.next(ChlorideConfig.ui.settingsScreen, null));
                Harness.frames(3);
                Harness.render(() -> {
                    Harness.equal(expected, ChlorideConfig.ui.settingsScreen, "the saved style");
                    Harness.check(mc.gui.screen() != null && (mc.gui.screen() instanceof final SaltySettingsScreen screen ? screen.style() == expected : expected == SettingsScreens.Style.SODIUM),
                            "the screen of " + expected + " is " + (mc.gui.screen() == null ? "none" : mc.gui.screen().getClass().getSimpleName()));
                });
            }
        });

        Harness.test("screen.dropdown", "", "the list of a dropdown draws over the screen and a click elsewhere dismisses it", () -> {
            final Minecraft mc = Minecraft.getInstance();
            final SaltySettingsScreen screen = (SaltySettingsScreen) Harness.read(() -> Ui.open(SettingsScreens.Style.CHLORIDE));
            Harness.frames(2);
            boolean opened = false;
            for (final ModOptions mod: screen.mods()) {
                for (final Page page: mod.pages()) {
                    if (opened || page instanceof ExternalPage) continue;
                    Harness.render(() -> Ui.page(screen, mod, page));
                    Harness.frames(2);
                    opened = Harness.read(() -> {
                        final SettingsList list = screen.settingsList();
                        if (list == null) return false;
                        for (final AbstractWidget row: list.rows()) {
                            if (!(row instanceof final OptionRows.Dropdown dropdown)) continue;
                            // A DISABLED ROW IGNORES ITS CLICK, SO THE LIST IS OPENED THE WAY THE ROW WOULD
                            screen.openDropdown(dropdown, dropdown.id(), dropdown.choices());
                            return true;
                        }
                        return false;
                    });
                }
            }
            Harness.check(opened, "no page shows a dropdown row");
            Harness.frames(3);
            Harness.check(Harness.read(() -> screen.dropdown() != null), "the dropdown did not open");
            Harness.render(() -> Ui.click(screen, 2, 2));
            Harness.frames(2);
            Harness.check(Harness.read(() -> screen.dropdown() == null && mc.gui.screen() == screen), "a click outside did not dismiss the dropdown");
        });

        Harness.test("screen.particles", "", "the particle list opens, scrolls, resizes and returns to the screen behind it", () -> {
            final Minecraft mc = Minecraft.getInstance();
            final Screen parent = Harness.read(() -> mc.gui.screen());
            final ParticleListScreen screen = Harness.read(() -> {
                final ParticleListScreen list = new ParticleListScreen(parent);
                mc.gui.setScreen(list);
                return list;
            });
            Harness.frames(3);
            for (int i = 0; i < SCROLLS; i++) {
                Harness.render(() -> screen.mouseScrolled(screen.width / 2.0, screen.height / 2.0, 0.0, -3.0));
                Harness.frames(1);
            }
            for (final int[] size: SIZES) {
                Harness.render(() -> screen.resize(size[0], size[1]));
                Harness.frames(1);
            }
            Harness.render(() -> screen.resize(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight()));
            Harness.frames(2);
            Harness.render(screen::onClose);
            Harness.frames(2);
            Harness.check(Harness.read(() -> mc.gui.screen() == parent), "closing the particle list did not return to the screen behind it");
        });

        Harness.test("screen.peek", Protocol.TAG_WORLD, "holding Hide UI stops drawing the settings screen over the world", () -> {
            final SaltySettingsScreen screen = (SaltySettingsScreen) Harness.read(() -> Ui.open(SettingsScreens.Style.CHLORIDE));
            Harness.frames(3);
            final int shown = Probes.backgrounds;
            Harness.frames(PEEK_FRAMES);
            final int drawn = Probes.backgrounds - shown;
            Harness.render(() -> Ui.peek(screen, true));
            Harness.frames(2);
            final int hidden = Probes.backgrounds;
            Harness.frames(PEEK_FRAMES);
            final int peeked = Probes.backgrounds - hidden;
            Harness.render(() -> Ui.peek(screen, false));
            Harness.note("backgrounds in " + PEEK_FRAMES + " frames: " + drawn + " shown, " + peeked + " while peeking");
            Harness.check(drawn > 0, "the screen draws no background, so the probe measures nothing");
            Harness.equal(0, peeked, "backgrounds drawn while peeking");
        });
    }

    // OPENS A STYLE, SHOWS EVERY PAGE OF EVERY MOD AND SCROLLS EACH ONE TO ITS END, SINCE ONLY THE ROWS ON SHOW ARE DRAWN
    private static void pages(final SettingsScreens.Style style) throws Exception {
        final Minecraft mc = Minecraft.getInstance();
        final Screen screen = Harness.read(() -> Ui.open(style));
        Harness.frames(3);
        if (!(screen instanceof final SaltySettingsScreen salty)) {
            Harness.check(style == SettingsScreens.Style.SODIUM, "the " + style + " style opened " + screen.getClass().getSimpleName());
            Harness.frames(10);
        } else {
            Harness.equal(style, salty.style(), "the style of the opened screen");
            int pages = 0;
            for (final ModOptions mod: salty.mods()) {
                for (final Page page: mod.pages()) {
                    if (page instanceof ExternalPage) continue;
                    Harness.render(() -> Ui.page(salty, mod, page));
                    Harness.frames(2);
                    for (int i = 0; i < SCROLLS; i++) {
                        Harness.render(() -> salty.mouseScrolled(salty.width / 2.0, salty.height / 2.0, 0.0, -2.0));
                        Harness.frames(1);
                    }
                    Harness.check(Harness.read(() -> mc.gui.screen() == salty && salty.page() == page), "page " + page.name().getString() + " of " + mod.configId() + " did not stay on show");
                    pages++;
                }
            }
            Harness.note(pages + " pages of " + salty.mods().size() + " mods");
            Harness.check(pages > 0, "the screen lists no page");
        }
        Harness.render(screen::onClose);
        Harness.frames(2);
        Harness.check(Harness.read(() -> mc.gui.screen() != screen), "the screen did not close");
    }
}
