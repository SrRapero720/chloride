package me.srrapero720.chloride.test.suite;

import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.GraphicsEngine;
import me.srrapero720.chloride.impl.Overlay;
import me.srrapero720.chloride.test.Harness;
import me.srrapero720.chloride.test.Protocol;
import net.minecraft.client.Minecraft;

/** Verifies the values the overlay shows on the backends of this version. */
public final class OverlayTest {
    // THE OVERLAY PUBLISHES THE GPU USAGE ONCE PER SECOND, FROM THE LAST THREE TIMED FRAMES
    private static final int SAMPLE_FRAMES = 180;
    // THE FLAT TEST WORLD KEEPS ANY GPU FAR BELOW THIS, A TIMER THAT ALSO COUNTS THE WAIT FOR V-SYNC READS ABOUT 100%
    private static final double BUSY_PERCENT = 90.0;

    private OverlayTest() {}

    /** Registers the tests of this suite. */
    public static void register() {
        Harness.test("overlay.gpu", Protocol.TAG_WORLD, "the GPU usage of the overlay counts the rendering, not the wait for V-Sync", () -> {
            final Minecraft mc = Minecraft.getInstance();
            final boolean vsync = Harness.read(() -> mc.options.enableVsync().get());
            try {
                Harness.render(() -> {
                    ChlorideConfig.overlay.fps.systemDetails = Overlay.FPSDetails.ALL;
                    mc.options.enableVsync().set(true);
                });
                Harness.frames(SAMPLE_FRAMES);
                final double usage = Harness.read(mc::getGpuUtilization);
                Harness.note(Harness.read(GraphicsEngine::active) + " " + Math.round(usage) + "%");
                Harness.check(usage > 0.0, "the GPU usage was never measured");
                Harness.check(usage < BUSY_PERCENT, "the GPU usage reads " + usage + "% in the flat test world");
            } finally {
                Harness.render(() -> mc.options.enableVsync().set(vsync));
            }
        });
    }
}
