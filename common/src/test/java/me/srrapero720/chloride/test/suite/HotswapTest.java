package me.srrapero720.chloride.test.suite;

import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.GraphicsEngine;
import me.srrapero720.chloride.test.Harness;
import me.srrapero720.chloride.test.Probes;
import me.srrapero720.chloride.test.Protocol;
import net.minecraft.client.Minecraft;
import net.minecraft.client.PreferredGraphicsApi;

/** Verifies that the graphics backend changes without a restart, and back, while a world is on screen. It rebuilds the window, so the farm only runs it with --window. */
public final class HotswapTest {
    private static final int SWAP_S = 60;
    private static final int FRAMES = 120;

    private HotswapTest() {}

    /** Registers the tests of this suite. */
    public static void register() {
        Harness.test("hotswap.world", Protocol.TAG_WORLD + " " + Protocol.TAG_WINDOW, "the graphics backend swaps to the other one and back while the world keeps drawing", () -> {
            final Minecraft mc = Minecraft.getInstance();
            final GraphicsEngine home = Harness.read(GraphicsEngine::active);
            final PreferredGraphicsApi saved = Harness.read(() -> mc.options.preferredGraphicsBackend().get());
            try {
                // IRIS ON OPENGL CANNOT FOLLOW A NEW CONTEXT AND THE MOD REFUSES THE SWAP. ON A VULKAN BOOT IRIS STAYS OUT OF THE WAY
                Harness.check(Harness.read(() -> {
                    ChlorideConfig.fullscreen.hotswap = true;
                    return GraphicsEngine.live();
                }), "the hotswap is refused because Iris runs on OpenGL, start the farm with --vulkan");
                final GraphicsEngine away = home == GraphicsEngine.VULKAN ? GraphicsEngine.OPENGL : GraphicsEngine.VULKAN;
                for (final GraphicsEngine target: new GraphicsEngine[] {away, home, away, home}) {
                    final long start = System.nanoTime();
                    Harness.render(SWAP_S, () -> mc.options.preferredGraphicsBackend().set(target == GraphicsEngine.VULKAN ? PreferredGraphicsApi.VULKAN : PreferredGraphicsApi.OPENGL));
                    Harness.await("the " + target + " backend", SWAP_S, () -> GraphicsEngine.active() == target && !GraphicsEngine.swapping());
                    Harness.note(target + " in " + (System.nanoTime() - start) / 1_000_000L + " ms");
                    final int before = Probes.fogs;
                    Harness.frames(FRAMES);
                    Harness.check(Probes.fogs - before >= FRAMES / 2 && Harness.read(() -> mc.level != null), "the world stopped drawing on " + target);
                }
            } finally {
                Harness.render(SWAP_S, () -> mc.options.preferredGraphicsBackend().set(saved));
            }
        });
    }
}
