package me.srrapero720.chloride.test.suite;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.Borderless;
import me.srrapero720.chloride.test.Harness;
import me.srrapero720.chloride.test.Protocol;
import me.srrapero720.chloride.test.Ui;
import net.caffeinemc.mods.sodium.client.config.ConfigManager;
import net.caffeinemc.mods.sodium.client.config.structure.StatefulOption;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.sdl.SDLVideo;
import org.lwjgl.sdl.SDL_Rect;
import org.lwjgl.system.MemoryStack;

import java.io.IOException;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Verifies that a window mode change reaches the window and the config file, and that the mod saves options.txt on F11 and from the settings, never on the switch itself. It takes over the display, so the farm only runs it with --window. */
public final class WindowTest {
    private static final int SAVE_S = 15;
    private static final Pattern MODE = Pattern.compile("(?s)\\[fullscreen].*?mode = \"(\\w+)\"");

    private WindowTest() {}

    /** Registers the tests of this suite. */
    public static void register() {
        // EXCLUSIVE FULLSCREEN IS LEFT OUT ON PURPOSE: IT SWITCHES THE VIDEO MODE OF THE MONITOR
        // THE BOOT SWITCHES THE MODE TOO, A SWITCH BETWEEN WINDOWED AND BORDERLESS LEAVES options.txt TO F11 AND THE SETTINGS
        Harness.test("window.modes", Protocol.TAG_WINDOW, "borderless and windowed reach the window and the config file, options.txt stays", () -> {
            final String flag = flag();
            try {
                Harness.render(() -> Borderless.setFullScreenMode(Borderless.Mode.BORDERLESS));
                saved(Borderless.Mode.BORDERLESS, flag);
                // WITH ITS OPTIMIZATIONS ON, BORDERLESS COVERS THE MONITOR TO THE PIXEL
                final int[] widths = Harness.read(() -> {
                    final Window window = Minecraft.getInstance().getWindow();
                    try (final MemoryStack stack = MemoryStack.stackPush()) {
                        final IntBuffer width = stack.mallocInt(1);
                        final IntBuffer height = stack.mallocInt(1);
                        final SDL_Rect bounds = SDL_Rect.malloc(stack);
                        Harness.check(SDLVideo.SDL_GetWindowSize(window.handle(), width, height) && SDLVideo.SDL_GetDisplayBounds(window.findBestMonitor().id(), bounds), "SDL could not report the window or its monitor");
                        return new int[] {width.get(0), bounds.w()};
                    }
                });
                Harness.equal(widths[1], widths[0], "width of the borderless window against its monitor");
            } finally {
                Harness.render(() -> Borderless.setFullScreenMode(Borderless.Mode.WINDOWED));
            }
            saved(Borderless.Mode.WINDOWED, flag);
        });

        Harness.test("window.f11", Protocol.TAG_WINDOW, "F11 reaches the window, the config file and options.txt", () -> {
            // F11 BETWEEN WINDOWED AND BORDERLESS ONLY
            ChlorideConfig.fullscreen.attachModeF11 = Borderless.AttachMode.REPLACE;
            try {
                Harness.press(InputConstants.KEY_F11);
                saved(Borderless.Mode.BORDERLESS, "fullscreen:true");
            } finally {
                if (Harness.read(() -> ChlorideConfig.fullscreen.mode) != Borderless.Mode.WINDOWED) Harness.press(InputConstants.KEY_F11);
            }
            saved(Borderless.Mode.WINDOWED, "fullscreen:false");
        });

        // STAGED AND APPLIED THE WAY THE APPLY BUTTON OF EVERY SETTINGS SCREEN DOES
        Harness.test("window.screen", Protocol.TAG_WINDOW, "the window mode of the settings reaches the window, the config file and options.txt", () -> {
            final Identifier id = Chloride.id("fullScreen");
            try {
                Harness.render(() -> {
                    ConfigManager.CONFIG.resetAllOptionsFromBindings();
                    Ui.stage((StatefulOption<?>) ConfigManager.CONFIG.getOption(id), Borderless.Mode.BORDERLESS);
                    ConfigManager.CONFIG.applyAllOptions();
                });
                saved(Borderless.Mode.BORDERLESS, "fullscreen:true");
            } finally {
                Harness.render(() -> {
                    Ui.stage((StatefulOption<?>) ConfigManager.CONFIG.getOption(id), Borderless.Mode.WINDOWED);
                    ConfigManager.CONFIG.applyAllOptions();
                });
            }
            saved(Borderless.Mode.WINDOWED, "fullscreen:false");
        });
    }

    // WAITS UNTIL THE WINDOW AND BOTH FILES AGREE WITH A MODE AND A FLAG: THE CONFIG IS SAVED FROM A THREAD OF ITS OWN
    private static void saved(final Borderless.Mode mode, final String flag) throws Exception {
        final Minecraft mc = Minecraft.getInstance();
        final Path config = Chloride.PLATFORM.gameDir().resolve("config").resolve("chloride-client.toml");
        final boolean fullscreen = mode != Borderless.Mode.WINDOWED;
        final long limit = System.currentTimeMillis() + SAVE_S * 1_000L;
        String state = "";
        while (System.currentTimeMillis() < limit) {
            Harness.frames(5);
            final Matcher stored = MODE.matcher(Files.exists(config) ? Files.readString(config, StandardCharsets.UTF_8) : "");
            // BORDERLESS IS THE WINDOW WITHOUT A FRAME OF THE GAME, WHICH SDL DOES NOT COUNT AS FULLSCREEN. ONE THAT SDL DOES SWITCHED THE VIDEO MODE
            final long flags = Harness.read(() -> SDLVideo.SDL_GetWindowFlags(mc.getWindow().handle()));
            state = "sdl fullscreen " + ((flags & SDLVideo.SDL_WINDOW_FULLSCREEN) != 0L) + ", framed " + ((flags & SDLVideo.SDL_WINDOW_BORDERLESS) == 0L) + ", " + flag() + ", config " + (stored.find() ? stored.group(1) : "?");
            if (state.equals("sdl fullscreen false, framed " + !fullscreen + ", " + flag + ", config " + mode)) return;
        }
        throw new AssertionError(mode + " with " + flag + " did not reach everything in " + SAVE_S + " s: " + state);
    }

    // THE FULLSCREEN LINE OF options.txt
    private static String flag() throws IOException {
        String flag = "fullscreen:?";
        for (final String line: Files.readAllLines(Chloride.PLATFORM.gameDir().resolve("options.txt"), StandardCharsets.UTF_8))
            if (line.startsWith("fullscreen:")) flag = line;
        return flag;
    }
}
