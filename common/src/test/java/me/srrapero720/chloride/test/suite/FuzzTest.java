package me.srrapero720.chloride.test.suite;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.Borderless;
import me.srrapero720.chloride.impl.SettingsScreens;
import me.srrapero720.chloride.impl.sodium.ParticleListScreen;
import me.srrapero720.chloride.impl.sodium.controls.SettingsList;
import me.srrapero720.chloride.impl.sodium.salty.SaltyOptions;
import me.srrapero720.chloride.impl.sodium.screens.SaltySettingsScreen;
import me.srrapero720.chloride.test.Harness;
import me.srrapero720.chloride.test.Protocol;
import me.srrapero720.chloride.test.Ui;
import net.caffeinemc.mods.sodium.client.config.ConfigManager;
import net.caffeinemc.mods.sodium.client.config.structure.ExternalPage;
import net.caffeinemc.mods.sodium.client.config.structure.ModOptions;
import net.caffeinemc.mods.sodium.client.config.structure.Page;
import net.caffeinemc.mods.sodium.client.config.structure.StatefulOption;
import net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen;
import net.caffeinemc.mods.sodium.client.gui.widgets.AbstractWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.resources.Identifier;
import org.lwjgl.sdl.SDLKeyboard;
import org.lwjgl.sdl.SDLVideo;

import java.nio.file.FileSystemException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;

/** Verifies that random moves crash nothing: option values of every mod applied in bursts, and input thrown at the settings screens. */
public final class FuzzTest {
    // EACH MOVE IS WRITTEN DOWN BEFORE IT IS MADE AND THE SEED REPEATS A RUN
    private static final int OPTION_ROUNDS = 60;
    private static final int OPTION_BURST = 4;
    private static final int SCREEN_MOVES = 600;
    private static final int CHECK_EVERY = 20;
    // NO LETTER THE GAME READS WITH CONTROL: THE CLIPBOARD OF THE DESK STAYS OUT OF THE TESTS
    private static final int[] KEYS = {InputConstants.KEY_ESCAPE, InputConstants.KEY_RETURN, InputConstants.KEY_TAB, InputConstants.KEY_SPACE, InputConstants.KEY_BACKSPACE,
            InputConstants.KEY_DELETE, InputConstants.KEY_LEFT, InputConstants.KEY_RIGHT, InputConstants.KEY_UP, InputConstants.KEY_DOWN, InputConstants.KEY_HOME, InputConstants.KEY_END,
            InputConstants.KEY_PAGEUP, InputConstants.KEY_PAGEDOWN, InputConstants.KEY_U, InputConstants.KEY_A, InputConstants.KEY_D};
    private static final int[] MODIFIERS = {0, 0, 0, InputConstants.MOD_SHIFT, InputConstants.MOD_ALT};

    private FuzzTest() {}

    /** Registers the tests of this suite. */
    public static void register() {
        for (final String place: new String[] {"", Protocol.TAG_WORLD}) {
            final String suffix = place.isEmpty() ? "" : "." + place;
            final String tags = (Protocol.TAG_FUZZ + " " + place).trim();
            final String where = place.isEmpty() ? "on the title screen" : "inside a world";

            Harness.test("fuzz.options" + suffix, tags, "random option values of every mod are applied in bursts " + where, () -> {
                final Random random = new Random(Harness.SEED);
                final Map<Identifier, Object> before = Harness.read(FuzzTest::lock);
                try {
                    for (int round = 0; round < OPTION_ROUNDS; round++) {
                        final int number = round;
                        Harness.render(() -> {
                            final List<StatefulOption<?>> options = Ui.options(null);
                            final StringBuilder moves = new StringBuilder("options #").append(number);
                            for (int burst = 1 + random.nextInt(OPTION_BURST); burst > 0; burst--) {
                                final StatefulOption<?> option = options.get(random.nextInt(options.size()));
                                final Object value = option.isEnabled() ? Ui.other(option, random) : null;
                                if (value == null) continue;
                                moves.append(' ').append(Ui.id(option)).append('=').append(value);
                                Ui.stage(option, value);
                            }
                            Harness.action(moves.toString());
                            save(ConfigManager.CONFIG::applyAllOptions);
                        });
                        Harness.settle();
                        windowed("round " + number);
                    }
                } finally {
                    restore(before);
                }
                Harness.note(OPTION_ROUNDS + " rounds with seed " + Harness.SEED);
            });

            Harness.test("fuzz.screens" + suffix, tags, "random clicks, keys, scrolls, drags and resizes hit the settings screens " + where, () -> {
                final Minecraft mc = Minecraft.getInstance();
                final Random random = new Random(Harness.SEED);
                final SettingsScreens.Style[] styles = SettingsScreens.Style.values();
                final Map<Identifier, Object> before = Harness.read(FuzzTest::lock);
                try {
                    for (int move = 0; move < SCREEN_MOVES; move++) {
                        final int number = move;
                        Harness.render(() -> {
                            final Screen screen = mc.gui.screen();
                            // ONLY THE SCREENS UNDER TEST GET INPUT: A MOVE THAT LEFT THEM BRINGS A NEW ONE INSTEAD OF WALKING THE MENUS OF THE GAME
                            if (!(screen instanceof SaltySettingsScreen || screen instanceof VideoSettingsScreen || screen instanceof ParticleListScreen)) {
                                final SettingsScreens.Style style = styles[random.nextInt(styles.length)];
                                Harness.action("screens #" + number + " open " + style);
                                if (mc.level != null) mc.gui.setScreen(null);
                                else if (!(screen instanceof TitleScreen)) mc.gui.setScreen(new TitleScreen());
                                Ui.open(style);
                                return;
                            }
                            // HALF OF THE MOVES AIM AT A ROW OF THE OPTION LIST, A BLIND POINT RARELY HITS A CONTROL
                            final SettingsList list = screen instanceof final SaltySettingsScreen listed ? listed.settingsList() : null;
                            final AbstractWidget row = list != null && !list.rows().isEmpty() && random.nextBoolean() ? list.rows().get(random.nextInt(list.rows().size())) : null;
                            final double x = row == null ? random.nextInt(screen.width + 20) - 10 : row.getX() + random.nextInt(Math.max(1, row.getWidth()));
                            final double y = row == null ? random.nextInt(screen.height + 20) - 10 : row.getCenterY();
                            final int kind = random.nextInt(14);
                            if (kind < 5) {
                                final int button = kind == 4 ? InputConstants.MOUSE_BUTTON_RIGHT : InputConstants.MOUSE_BUTTON_LEFT;
                                Harness.action("screens #" + number + " click " + button + " at " + x + "," + y);
                                final MouseButtonEvent press = new MouseButtonEvent(x, y, new MouseButtonInfo(button, 0));
                                screen.mouseClicked(press, false);
                                screen.mouseReleased(press);
                            } else if (kind < 7) {
                                final double amount = random.nextInt(9) - 4;
                                Harness.action("screens #" + number + " scroll " + amount + " at " + x + "," + y);
                                screen.mouseScrolled(x, y, 0.0, amount);
                            } else if (kind < 9) {
                                final int key = KEYS[random.nextInt(KEYS.length)];
                                final int modifiers = MODIFIERS[random.nextInt(MODIFIERS.length)];
                                Harness.action("screens #" + number + " key " + key + " with " + modifiers);
                                // THE GAME MOVES THE FOCUS BY THE KEYCODE, WHICH SDL DERIVES FROM THE SCANCODE AS IT DOES FOR A REAL KEY
                                final KeyEvent event = new KeyEvent(key, SDLKeyboard.SDL_GetKeyFromScancode(key, (short) modifiers, true), modifiers, false);
                                screen.keyPressed(event);
                                screen.keyReleased(event);
                            } else if (kind == 9) {
                                final char letter = (char) ('a' + random.nextInt(26));
                                Harness.action("screens #" + number + " type " + letter);
                                screen.charTyped(new CharacterEvent(letter));
                            } else if (kind == 10) {
                                // ONLY SIZES A REAL WINDOW GIVES A SCREEN, FROM THE SMALLEST THE GAME ALLOWS UP TO THIS WINDOW. OUTSIDE OF THEM A BUTTON
                                // CLIPS ITS TEXT BEYOND THE WINDOW, AND THE RENDERER OF THIS VERSION THROWS ON SUCH A CLIP
                                final int width = Window.MIN_WINDOW_WIDTH + random.nextInt(Math.max(1, mc.getWindow().getGuiScaledWidth() - Window.MIN_WINDOW_WIDTH + 1));
                                final int height = Window.MIN_WINDOW_HEIGHT + random.nextInt(Math.max(1, mc.getWindow().getGuiScaledHeight() - Window.MIN_WINDOW_HEIGHT + 1));
                                Harness.action("screens #" + number + " resize " + width + "x" + height);
                                screen.resize(width, height);
                            } else if (kind == 11) {
                                final double toX = random.nextInt(screen.width + 20) - 10;
                                final double toY = random.nextInt(screen.height + 20) - 10;
                                Harness.action("screens #" + number + " drag " + x + "," + y + " to " + toX + "," + toY);
                                final MouseButtonInfo left = new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0);
                                screen.mouseClicked(new MouseButtonEvent(x, y, left), false);
                                screen.mouseDragged(new MouseButtonEvent(toX, toY, left), toX - x, toY - y);
                                screen.mouseReleased(new MouseButtonEvent(toX, toY, left));
                            } else if (!(screen instanceof final SaltySettingsScreen salty)) {
                                Harness.action("screens #" + number + " close");
                                screen.onClose();
                            } else if (kind == 12) {
                                final List<Page> pages = new ArrayList<>();
                                final ModOptions mod = salty.mods().get(random.nextInt(salty.mods().size()));
                                for (final Page page: mod.pages()) if (!(page instanceof ExternalPage)) pages.add(page);
                                if (pages.isEmpty()) return;
                                final Page page = pages.get(random.nextInt(pages.size()));
                                Harness.action("screens #" + number + " page " + page.name().getString() + " of " + mod.configId());
                                Ui.page(salty, mod, page);
                            } else {
                                final int button = random.nextInt(3);
                                Harness.action("screens #" + number + " " + (button == 0 ? "undo" : button == 1 ? "apply" : "reset all"));
                                if (button == 0) salty.undo();
                                else if (button == 1) save(salty::apply);
                                else salty.resetAll();
                            }
                        });
                        Harness.frames(1);
                        if (move % CHECK_EVERY != 0) continue;
                        Harness.settle();
                        windowed("move " + number);
                    }
                } finally {
                    restore(before);
                }
                Harness.note(SCREEN_MOVES + " moves with seed " + Harness.SEED);
            });
        }
    }

    // THE WINDOW OPTIONS ARE LOCKED, SO THIS NEVER HAPPENS. IF IT DOES, THE WINDOW GOES BACK BEFORE THE TEST FAILS
    private static void windowed(final String move) throws Exception {
        final Minecraft mc = Minecraft.getInstance();
        if ((Harness.read(() -> SDLVideo.SDL_GetWindowFlags(mc.getWindow().handle())) & (SDLVideo.SDL_WINDOW_FULLSCREEN | SDLVideo.SDL_WINDOW_BORDERLESS)) == 0L) return;
        Harness.render(() -> Borderless.setFullScreenMode(Borderless.Mode.WINDOWED));
        throw new AssertionError(move + " put the window in fullscreen although its options are locked");
    }

    // LOCKS THE OPTIONS THAT MOVE THE REAL WINDOW AND REMEMBERS THE VALUE OF EVERY OPTION OF EVERY MOD
    private static Map<Identifier, Object> lock() {
        ChlorideConfig.lockedOptions = List.copyOf(Ui.WINDOW);
        SaltyOptions.clear();
        ConfigManager.registerConfigsLate();
        final Map<Identifier, Object> before = new LinkedHashMap<>();
        for (final StatefulOption<?> option: Ui.options(null)) before.put(Ui.id(option), option.getAppliedValue());
        return before;
    }

    // SODIUM REPLACES ITS OPTIONS FILE ON EVERY SAVE, AND WINDOWS REFUSES THAT WHILE AN INDEXER OR AN ANTIVIRUS READS THE FILE.
    // SAVES THIS CLOSE TOGETHER ONLY HAPPEN HERE, SO ONE REFUSAL IS NOTED AND THE SAVE REPEATED INSTEAD OF BLAMED ON THE MOD
    private static void save(final Runnable apply) {
        try {
            apply.run();
        } catch (final RuntimeException e) {
            if (!(e.getCause() instanceof FileSystemException)) throw e;
            Harness.note("the file system refused a save once: " + e.getCause().getMessage());
            apply.run();
        }
    }

    // PUTS EVERY OPTION BACK. THE HARNESS ONLY RESTORES THE CONFIG OF THE MOD, AND A FUZZER ALSO CHANGES SODIUM AND THE GAME
    private static void restore(final Map<Identifier, Object> before) throws Exception {
        Harness.settle();
        Harness.render(() -> {
            ConfigManager.CONFIG.resetAllOptionsFromBindings();
            SaltyOptions.undoAll();
            for (final StatefulOption<?> option: Ui.options(null)) {
                final Object value = before.get(Ui.id(option));
                if (value != null && !Objects.equals(value, option.getAppliedValue())) Ui.stage(option, value);
            }
            save(ConfigManager.CONFIG::applyAllOptions);
        });
        Harness.settle();
    }
}
