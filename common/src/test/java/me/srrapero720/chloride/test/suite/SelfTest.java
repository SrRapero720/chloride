package me.srrapero720.chloride.test.suite;

import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.test.Harness;
import me.srrapero720.chloride.test.Protocol;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Verifies the farm itself, mostly with tests that go wrong on purpose. Only {@code @self} runs the ones that do. */
public final class SelfTest {
    // A HEALTHY FARM REPORTS FAIL, ERROR, CRASH, HANG AND PASS FOR THE TESTS TAGGED self, IN THAT ORDER
    private static final long FOREVER_MS = 3_600_000L;

    private SelfTest() {}

    /** Registers the tests of this suite. */
    public static void register() {
        Harness.test("self.watcher", "", "an error the mod logs reaches the test that is running, so a pass means a quiet log", () -> {
            Chloride.LOGGER.error(Chloride.IT, "The watcher test asked for this error");
            final List<String> errors = Harness.errors();
            Harness.check(errors.size() == 1 && errors.getFirst().contains("asked for this error"), "the log watcher caught " + errors);
        });

        Harness.test("self.fail", Protocol.TAG_SELF, "a failed check is reported as FAIL and the next test still runs", () -> Harness.check(false, "the farm asked for this failure"));

        Harness.test("self.error", Protocol.TAG_SELF, "a test that throws is reported as ERROR and the next test still runs", () -> Harness.render(() -> {
            throw new IllegalStateException("the farm asked for this error");
        }));

        Harness.test("self.crash", Protocol.TAG_SELF, "a crash of the game is blamed on this test and the farm starts the game again for the rest", () -> {
            final Minecraft mc = Minecraft.getInstance();
            // A SCREEN THAT THROWS WHILE IT DRAWS TAKES THE GAME DOWN THE WAY A BROKEN WIDGET DOES
            Harness.render(() -> mc.gui.setScreen(new Screen(Component.literal("crash")) {
                @Override
                public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float delta) {
                    throw new IllegalStateException("the farm asked for this crash");
                }
            }));
            Harness.frames(600);
        });

        Harness.test("self.hang", Protocol.TAG_SELF, "a render thread that stops is reported as HANG and the farm starts the game again for the rest", () -> Harness.render(() -> Thread.sleep(FOREVER_MS)));

        Harness.test("self.after", Protocol.TAG_SELF, "a test after the ones that take the game down still runs and passes", () -> Harness.frames(5));
    }
}
