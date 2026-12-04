package me.srrapero720.chloride.test.suite;

import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.impl.Borderless;
import me.srrapero720.chloride.test.Harness;
import me.srrapero720.chloride.test.Protocol;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Verifies that a window mode change reaches the window, options.txt and the config file. It takes over the display, so the farm only runs it with --window. */
public final class WindowTest {
    private static final int SAVE_S = 15;
    private static final Pattern MODE = Pattern.compile("(?s)\\[fullscreen].*?mode = \"(\\w+)\"");

    private WindowTest() {}

    /** Registers the tests of this suite. */
    public static void register() {
        // EXCLUSIVE FULLSCREEN IS LEFT OUT ON PURPOSE: IT SWITCHES THE VIDEO MODE OF THE MONITOR
        Harness.test("window.modes", Protocol.TAG_WINDOW, "borderless and windowed reach the window, options.txt and the config file", () -> {
            try {
                Harness.render(() -> Borderless.setFullScreenMode(Borderless.Mode.BORDERLESS));
                saved(Borderless.Mode.BORDERLESS);
            } finally {
                Harness.render(() -> Borderless.setFullScreenMode(Borderless.Mode.WINDOWED));
            }
            saved(Borderless.Mode.WINDOWED);
        });
    }

    // WAITS UNTIL THE WINDOW AND BOTH FILES AGREE WITH A MODE: THE CONFIG IS SAVED FROM A THREAD OF ITS OWN
    private static void saved(final Borderless.Mode mode) throws Exception {
        final Minecraft mc = Minecraft.getInstance();
        final Path options = Chloride.PLATFORM.gameDir().resolve("options.txt");
        final Path config = Chloride.PLATFORM.gameDir().resolve("config").resolve("chloride-client.toml");
        final boolean fullscreen = mode != Borderless.Mode.WINDOWED;
        final long limit = System.currentTimeMillis() + SAVE_S * 1_000L;
        String state = "";
        while (System.currentTimeMillis() < limit) {
            Harness.frames(5);
            final Matcher stored = MODE.matcher(Files.exists(config) ? Files.readString(config, StandardCharsets.UTF_8) : "");
            String flag = "fullscreen:?";
            for (final String line: Files.readAllLines(options, StandardCharsets.UTF_8)) if (line.startsWith("fullscreen:")) flag = line;
            // BORDERLESS IS A WINDOW WITHOUT A FRAME THAT OWNS NO MONITOR. A WINDOW THAT OWNS ONE SWITCHED THE VIDEO MODE
            final boolean[] window = Harness.read(() -> new boolean[] {mc.getWindow().isFullscreen(), GLFW.glfwGetWindowMonitor(mc.getWindow().getWindow()) != 0L,
                    GLFW.glfwGetWindowAttrib(mc.getWindow().getWindow(), GLFW.GLFW_DECORATED) == GLFW.GLFW_TRUE});
            state = "window fullscreen " + window[0] + ", owns a monitor " + window[1] + ", framed " + window[2] + ", " + flag + ", config " + (stored.find() ? stored.group(1) : "?");
            if (state.equals("window fullscreen " + fullscreen + ", owns a monitor false, framed " + !fullscreen + ", fullscreen:" + fullscreen + ", config " + mode)) return;
        }
        throw new AssertionError(mode + " did not reach everything in " + SAVE_S + " s: " + state);
    }
}
