package me.srrapero720.chloride.test;

import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.sodium.salty.SaltyOptions;
import me.srrapero720.chloride.test.suite.ConfigTest;
import me.srrapero720.chloride.test.suite.EffectTest;
import me.srrapero720.chloride.test.suite.FuzzTest;
import me.srrapero720.chloride.test.suite.HotswapTest;
import me.srrapero720.chloride.test.suite.IrisTest;
import me.srrapero720.chloride.test.suite.MixinTest;
import me.srrapero720.chloride.test.suite.OptionTest;
import me.srrapero720.chloride.test.suite.OverlayTest;
import me.srrapero720.chloride.test.suite.ScreenTest;
import me.srrapero720.chloride.test.suite.SelfTest;
import me.srrapero720.chloride.test.suite.WindowTest;
import net.caffeinemc.mods.sodium.client.config.ConfigManager;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;
import org.apache.logging.log4j.core.Appender;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Runs the selected tests inside the game from a thread of its own and writes each result where the farm reads it. */
public final class Harness {
    // A TEST IS A STEP THAT DRIVES THE GAME THROUGH render, read, frames AND await, AND FAILS BY THROWING:
    // AN AssertionError IS A FAILED CHECK, ANYTHING ELSE A BROKEN TEST
    private static final Marker IT = MarkerManager.getMarker(Harness.class.getSimpleName());

    // LIMITS
    private static final int STEP_S = 30;
    private static final int WORLD_S = 180;
    // THE FARM OWNS THE BOOT LIMIT AND HANDS IT OVER
    private static final int BOOT_S = Integer.getInteger(Protocol.BOOT, 300);
    private static final long POLL_MS = 50L;
    private static final long BEAT_MS = 500L;

    // FLAT WORLD OF THE TESTS: THE GRASS IS AT Y -61 AND THE PLAYER STANDS ON IT LOOKING EAST
    private static final String WORLD = "chloride-test";
    private static final long WORLD_SEED = 20_261_125L;
    private static final String[] WORLD_RESET = {"gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false", "gamerule mob_drops false",
            "time set noon", "weather clear", "kill @e[type=!minecraft:player]", "execute in minecraft:overworld run tp @p 0.5 -60 0.5 -90 0"};

    /** True when the farm launched this game. Without a farm the test mod loads and stays idle. */
    public static final boolean ACTIVE = System.getProperty(Protocol.DIR) != null;
    /** Seed of the randomized tests. The farm prints it, so a run that found something can be repeated. */
    public static final long SEED = Long.getLong(Protocol.SEED, 0L);

    private static final List<Test> TESTS = new ArrayList<>();
    private static final List<Saved> CONFIG = new ArrayList<>();
    private static final StringBuilder NOTES = new StringBuilder();
    private static final List<String> ERRORS = new ArrayList<>();
    private static Path dir;
    private static volatile long frames;
    private static volatile boolean deaf;
    private static boolean stale; // RENDER THREAD ONLY

    private Harness() {}

    /** Starts the test thread when the farm launched this game. Called once by the entrypoint of each loader. */
    public static void start() {
        if (!ACTIVE) {
            Chloride.LOGGER.info(IT, "No farm behind this game, the tests stay idle");
            return;
        }
        dir = Path.of(System.getProperty(Protocol.DIR));
        deaf = true;
        MixinTest.register();
        ConfigTest.register();
        OptionTest.register();
        ScreenTest.register();
        EffectTest.register();
        WindowTest.register();
        HotswapTest.register();
        OverlayTest.register();
        FuzzTest.register();
        SelfTest.register();
        // ITS OWN CLASS, SO THE CLASSES OF IRIS ARE ONLY NAMED WHERE IRIS IS INSTALLED
        if (Chloride.installed("iris")) IrisTest.register();

        // AN ERROR THE MOD LOGS, OR ONE THE GAME CATCHES COMING OUT OF IT, CRASHES NOTHING: THIS IS HOW A TEST GETS TO KNOW
        final String code = Chloride.class.getPackageName();
        final Appender watcher = new AbstractAppender("chloride-tests", null, null, true, Property.EMPTY_ARRAY) {
            @Override
            public void append(final LogEvent event) {
                boolean ours = event.getLoggerName().equals(Chloride.LOGGER.getName()) && (event.getMarker() == null || !event.getMarker().getName().equals(IT.getName()));
                for (Throwable cause = event.getThrown(); cause != null && !ours; cause = cause.getCause()) {
                    for (final StackTraceElement frame: cause.getStackTrace()) {
                        // A HOOK MERGED INTO A CLASS OF THE GAME KEEPS THE MOD ID IN ITS METHOD NAME
                        ours |= frame.getClassName().startsWith(code) && !frame.getClassName().startsWith(Harness.class.getPackageName()) || frame.getMethodName().contains(Chloride.ID);
                    }
                }
                if (!ours) return;
                synchronized (ERRORS) { ERRORS.add(event.getMessage().getFormattedMessage() + (event.getThrown() == null ? "" : " (" + event.getThrown() + ")")); }
            }
        };
        watcher.start();
        // THE CONTEXT OF THE LOGGER OF THE MOD, WHICHEVER ONE THE LOADER GAVE IT
        final LoggerContext logging = ((Logger) Chloride.LOGGER).getContext();
        logging.getConfiguration().getRootLogger().addAppender(watcher, Level.ERROR, null);
        logging.updateLoggers();

        final Thread tests = new Thread(Harness::run, "chloride-tests");
        tests.setDaemon(true);
        tests.start();

        // THE HANDLE IS TAKEN ONCE, SO IT NAMES THE FARM AND NOT WHOEVER GETS ITS PROCESS NUMBER LATER
        final long pid = Long.getLong(Protocol.FARM, -1L);
        final ProcessHandle farm = pid > 0L ? ProcessHandle.of(pid).orElse(null) : null;
        final Thread beat = new Thread(() -> {
            while (true) {
                try {
                    Files.writeString(dir.resolve(Protocol.HEARTBEAT), Long.toString(frames), StandardCharsets.UTF_8);
                } catch (final IOException e) {
                    // THE FARM IS READING THE FILE, THE NEXT BEAT WRITES IT
                }
                // A KILLED FARM CANNOT STOP ITS GAME, SO THE GAME LEAVES WITH IT
                if (pid > 0L && (farm == null || !farm.isAlive())) Runtime.getRuntime().halt(Protocol.EXIT_ORPHAN);
                try { Thread.sleep(BEAT_MS); }
                catch (final InterruptedException e) { return; }
            }
        }, "chloride-tests-beat");
        beat.setDaemon(true);
        beat.start();
    }

    /** Registers a test. Tags are space separated: {@code world} puts it inside the test world, {@code window}, {@code fuzz} and {@code self} make it opt-in. */
    public static void test(final String id, final String tags, final String title, final Step body) {
        TESTS.add(new Test(id, tags, title, body));
    }

    /** Counts a frame. Called by the frame hook at the end of each one. */
    public static void frame() {
        frames++;
    }

    /** True while the tests own the game: real keyboard and mouse input is dropped so nobody at the desk changes a result. */
    public static boolean deaf() {
        return deaf;
    }

    /** Runs a step on the render thread and returns once it ended. Whatever the step throws fails the test. */
    public static void render(final Step step) throws Exception {
        render(STEP_S, step);
    }

    /** Same as {@link #render(Step)} for steps that block the game for long, like loading a world. */
    public static void render(final int seconds, final Step step) throws Exception {
        read(seconds, () -> {
            step.run();
            return null;
        });
    }

    /** Presses and releases a key through the keyboard handler, past the guard that drops the real keys. */
    public static void press(final int key) throws Exception {
        render(() -> {
            final Minecraft mc = Minecraft.getInstance();
            final long window = mc.getWindow().handle();
            final KeyEvent event = new KeyEvent(key, GLFW.glfwGetKeyScancode(key), 0);
            // PRIVATE ON THIS VERSION
            final Method keyPress = KeyboardHandler.class.getDeclaredMethod("keyPress", long.class, int.class, KeyEvent.class);
            keyPress.setAccessible(true);
            // REAL KEYS ONLY ARRIVE WHILE THIS THREAD POLLS THE EVENTS, SO NONE SLIPS IN WHILE THE GUARD IS OPEN
            deaf = false;
            try {
                keyPress.invoke(mc.keyboardHandler, window, GLFW.GLFW_PRESS, event);
                keyPress.invoke(mc.keyboardHandler, window, GLFW.GLFW_RELEASE, event);
            } finally {
                deaf = true;
            }
        });
    }

    /** Reads a value on the render thread. */
    public static <T> T read(final Callable<T> step) throws Exception {
        return read(STEP_S, step);
    }

    private static <T> T read(final int seconds, final Callable<T> step) throws Exception {
        final CompletableFuture<T> done = new CompletableFuture<>();
        Minecraft.getInstance().execute(() -> {
            try {
                done.complete(step.call());
            } catch (final Throwable t) {
                done.completeExceptionally(t);
            }
        });
        try {
            return done.get(seconds, TimeUnit.SECONDS);
        } catch (final ExecutionException e) {
            if (e.getCause() instanceof final Error error) throw error;
            throw (Exception) e.getCause();
        } catch (final TimeoutException e) {
            throw hang("The render thread did not run a step in " + seconds + " s");
        }
    }

    /** Waits until the game drew that many frames, the way a change reaches the screen. */
    public static void frames(final int count) throws InterruptedException {
        final long target = frames + count;
        // THE LIMIT IS TIME WITHOUT A NEW FRAME, NOT TIME IN TOTAL: A SLOW MACHINE IS NOT A HUNG GAME
        long seen = frames;
        long limit = System.currentTimeMillis() + STEP_S * 1_000L;
        while (frames < target) {
            if (frames != seen) {
                seen = frames;
                limit = System.currentTimeMillis() + STEP_S * 1_000L;
            } else if (System.currentTimeMillis() > limit) throw hang("The game drew no frame in " + STEP_S + " s");
            Thread.sleep(5L);
        }
    }

    /** Waits until a condition read on the render thread holds, failing the test after the given seconds. */
    public static void await(final String what, final int seconds, final Callable<Boolean> condition) throws Exception {
        final long limit = System.currentTimeMillis() + seconds * 1_000L;
        while (!read(condition)) {
            if (System.currentTimeMillis() > limit) throw new AssertionError("Still waiting for " + what + " after " + seconds + " s");
            Thread.sleep(POLL_MS);
        }
    }

    /** Waits until no resource reload is running and its result reached the screen. */
    public static void settle() throws Exception {
        final Minecraft mc = Minecraft.getInstance();
        await("the resource reload", WORLD_S, () -> mc.gui.overlay() == null);
        frames(3);
    }

    /** Fails the test unless the condition holds. */
    public static void check(final boolean ok, final String what) {
        if (!ok) throw new AssertionError(what);
    }

    /** Fails the test unless both values are equal. */
    public static void equal(final Object expected, final Object actual, final String what) {
        if (!Objects.equals(expected, actual)) throw new AssertionError(what + ": expected " + expected + ", got " + actual);
    }

    /** Adds a measured value to the result line of the running test. */
    public static void note(final String text) {
        synchronized (NOTES) {
            if (!NOTES.isEmpty()) NOTES.append(", ");
            NOTES.append(text);
        }
    }

    /** Writes down a move of a randomized test before it is made, so a crash leaves the trail that led to it. */
    public static void action(final String text) throws IOException {
        Files.writeString(dir.resolve(Protocol.ACTIONS), text + System.lineSeparator(), StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    /** Returns the errors the mod logged since the last call and forgets them, for a test that expects one. */
    public static List<String> errors() {
        synchronized (ERRORS) {
            final List<String> errors = List.copyOf(ERRORS);
            ERRORS.clear();
            return errors;
        }
    }

    /** Runs a command on the integrated server and returns whether it ran and succeeded. */
    public static boolean command(final String command) throws Exception {
        final MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server == null) throw new IllegalStateException("No world to run '" + command + "' in");
        final CompletableFuture<Boolean> done = new CompletableFuture<>();
        server.execute(() -> {
            try {
                // A COMMAND THE GAME CANNOT PARSE NEVER REACHES THE CALLBACK, SO SILENCE IS A FAILURE TOO
                final boolean[] called = new boolean[1];
                final boolean[] failed = new boolean[1];
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput().withCallback((success, result) -> {
                    called[0] = true;
                    failed[0] |= !success;
                }), command);
                done.complete(called[0] && !failed[0]);
            } catch (final Throwable t) {
                done.completeExceptionally(t);
            }
        });
        return done.get(STEP_S, TimeUnit.SECONDS);
    }

    /** Puts the game inside the test world, at noon with clear weather, no entities and the player back at its spot. */
    public static void world() throws Exception {
        final Minecraft mc = Minecraft.getInstance();
        if (!read(() -> mc.level != null && mc.player != null)) {
            render(WORLD_S, () -> {
                if (mc.getLevelSource().levelExists(WORLD)) {
                    mc.createWorldOpenFlows().openWorld(WORLD, () -> mc.gui.setScreen(new TitleScreen()));
                    return;
                }
                final LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE, new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(WORLD_SEED, false, false),
                        registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen());
            });
            await("the test world", WORLD_S, () -> mc.level != null && mc.player != null && mc.gui.screen() == null && mc.gui.overlay() == null);
        }
        render(() -> mc.gui.setScreen(null));
        // AN EMPTY WORLD HAS NOTHING TO KILL, EVERY OTHER COMMAND OF THE RESET HAS TO WORK
        for (final String command: WORLD_RESET) {
            if (!command(command) && !command.startsWith("kill ")) throw new IllegalStateException("The world reset command '" + command + "' failed");
        }
        // THE CLIENT LEARNS ABOUT THE RESET A FEW TICKS AFTER THE SERVER RAN IT
        await("the player at its spot", STEP_S, () -> mc.player != null && mc.player.getY() < -58.0 && Math.abs(mc.player.getX() - 0.5) < 0.1 && Math.abs(mc.player.getYRot() + 90.0F) < 0.5F);
        frames(10);
    }

    /** Puts the game on the title screen, leaving the test world when it is inside. */
    public static void title() throws Exception {
        final Minecraft mc = Minecraft.getInstance();
        render(WORLD_S, () -> {
            if (mc.level != null) mc.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE);
            if (!(mc.gui.screen() instanceof TitleScreen)) mc.gui.setScreen(new TitleScreen());
        });
        await("the title screen", WORLD_S, () -> mc.level == null && mc.gui.screen() instanceof TitleScreen && mc.gui.overlay() == null);
    }

    // ==== RUNNER ====
    private static void run() {
        boolean complete;
        try {
            final long boot = System.currentTimeMillis() + BOOT_S * 1_000L;
            while (frames == 0L) {
                if (System.currentTimeMillis() > boot) throw new IllegalStateException("The game drew no frame in " + BOOT_S + " s");
                Thread.sleep(POLL_MS);
            }
            final Minecraft mc = Minecraft.getInstance();
            // A FRESH GAME DIRECTORY OPENS ON THE ACCESSIBILITY SCREEN, SO ANY SCREEN ENDS THE WAIT AND THE TITLE IS FORCED
            await("the first screen", BOOT_S, () -> mc.gui.screen() != null && mc.gui.overlay() == null);
            render(() -> {
                // A WORLD LEFT BY AN EARLIER LAUNCH CARRIES WHATEVER ITS TESTS DID TO IT
                if (mc.getLevelSource().levelExists(WORLD))
                    try (final LevelStorageSource.LevelStorageAccess access = mc.getLevelSource().createAccess(WORLD)) { access.deleteLevel(); }
                    catch (final IOException e) { Chloride.LOGGER.warn(IT, "The test world of an earlier launch could not be deleted and is used again", e); }
                snapshot(null, ChlorideConfig.class);
            });
            title();

            final List<String> catalogue = new ArrayList<>();
            for (final Test test: TESTS) catalogue.add(test.id + "\t" + test.tags + "\t" + test.title);
            Files.write(dir.resolve(Protocol.CATALOGUE), catalogue, StandardCharsets.UTF_8);
            final String select = System.getProperty(Protocol.SELECT, "");
            final List<String> skip = List.of(System.getProperty(Protocol.SKIP, "").split(","));
            final boolean window = Boolean.getBoolean(Protocol.WINDOW);
            Chloride.LOGGER.info(IT, "Running the tests selected by '{}' with seed {}", select, SEED);
            // THE TESTS OF THE TITLE SCREEN RUN FIRST AND THE ONES OF THE WORLD AFTER THEM, SO THE WORLD IS ENTERED ONCE.
            // A FARM THAT ONLY WANTS THE CATALOGUE GETS NO TEST AT ALL
            final boolean list = Boolean.getBoolean(Protocol.LIST);
            final List<Test> ordered = new ArrayList<>();
            for (final boolean worldly: new boolean[] {false, true}) {
                for (final Test test: TESTS) {
                    if (!list && worldly == Protocol.tagged(test.tags, Protocol.TAG_WORLD) && Protocol.selected(select, test.id, test.tags) && !skip.contains(test.id)) ordered.add(test);
                }
            }
            for (final Test test: ordered) {
                final boolean worldly = Protocol.tagged(test.tags, Protocol.TAG_WORLD);
                String word = Protocol.PASS;
                String detail = "";
                final long start = System.nanoTime();
                if (Protocol.tagged(test.tags, Protocol.TAG_WINDOW) && !window) {
                    word = Protocol.SKIPPED;
                    detail = "changes the window mode, the farm needs --window to allow it";
                } else {
                    // WHAT STAYS IN THIS FILE NAMES THE TEST THAT WAS RUNNING WHEN THE GAME DIED, AND WHETHER IT HAD STARTED
                    Files.writeString(dir.resolve(Protocol.RUNNING), test.id + Protocol.SETUP, StandardCharsets.UTF_8);
                    synchronized (NOTES) { NOTES.setLength(0); }
                    synchronized (ERRORS) { ERRORS.clear(); }
                    Chloride.LOGGER.info(IT, "TEST {} ({})", test.id, test.title);
                    try {
                        if (worldly) world();
                        else title();
                        Files.writeString(dir.resolve(Protocol.RUNNING), test.id, StandardCharsets.UTF_8);
                        test.body.run();
                    } catch (final AssertionError failure) {
                        word = Protocol.FAIL;
                        detail = String.valueOf(failure.getMessage());
                    } catch (final Throwable error) {
                        word = Protocol.ERROR;
                        detail = error.toString();
                        Chloride.LOGGER.error(IT, "Test {} broke", test.id, error);
                    }
                    // EVERY TEST STARTS FROM THE CONFIG OF THE BOOT AND FROM A GAME WITHOUT SCREENS, WHATEVER THE LAST ONE LEFT
                    try {
                        settle();
                        render(() -> {
                            for (final Saved saved: CONFIG) {
                                stale |= !Objects.equals(saved.field.get(saved.holder), saved.value);
                                saved.field.set(saved.holder, saved.value);
                            }
                            // THE OPTIONS OF SODIUM ARE BUILT FROM THE CONFIG, THEY STAY STALE UNTIL A REBUILD GOES THROUGH
                            if (stale) {
                                ChlorideConfig.write();
                                SaltyOptions.clear();
                                ConfigManager.registerConfigsLate();
                                stale = false;
                            }
                            ConfigManager.CONFIG.resetAllOptionsFromBindings();
                            SaltyOptions.undoAll();
                            if (mc.level != null) mc.gui.setScreen(null);
                            else if (!(mc.gui.screen() instanceof TitleScreen)) mc.gui.setScreen(new TitleScreen());
                        });
                        frames(2);
                    } catch (final Throwable error) {
                        if (word.equals(Protocol.PASS)) {
                            word = Protocol.ERROR;
                            detail = "restoring the game after the test: " + error;
                        }
                        Chloride.LOGGER.error(IT, "The game could not be restored after {}", test.id, error);
                    }
                    synchronized (ERRORS) {
                        if (word.equals(Protocol.PASS) && !ERRORS.isEmpty()) {
                            word = Protocol.FAIL;
                            detail = "the mod logged " + ERRORS.size() + " error(s), the first one: " + ERRORS.getFirst();
                        }
                    }
                    synchronized (NOTES) {
                        if (word.equals(Protocol.PASS)) detail = NOTES.toString();
                        else if (!NOTES.isEmpty()) detail += " [" + NOTES + "]";
                    }
                }
                final long took = (System.nanoTime() - start) / 1_000_000L;
                final String line = word + "\t" + test.id + "\t" + took + "\t" + detail.replaceAll("\\s+", " ");
                if (word.equals(Protocol.PASS) || word.equals(Protocol.SKIPPED)) Chloride.LOGGER.info(IT, "{}", line);
                else Chloride.LOGGER.error(IT, "{}", line);
                // THE NAME GOES FIRST: A GAME THAT DIES BETWEEN BOTH LINES LEAVES A TEST TO RUN AGAIN, NOT A TEST WITH TWO RESULTS
                Files.deleteIfExists(dir.resolve(Protocol.RUNNING));
                Files.writeString(dir.resolve(Protocol.RESULTS), line + "\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            }
            complete = true;
        } catch (final Throwable t) {
            Chloride.LOGGER.error(IT, "The test thread broke", t);
            complete = false;
        }
        try {
            // WITHOUT THIS FILE THE FARM TAKES THE LAUNCH FOR A CRASH
            if (complete) Files.writeString(dir.resolve(Protocol.DONE), "done", StandardCharsets.UTF_8);
        } catch (final IOException e) {
            Chloride.LOGGER.error(IT, "The end of the tests could not be written", e);
        }
        deaf = false;
        if (!Boolean.getBoolean(Protocol.KEEP)) Minecraft.getInstance().execute(Minecraft.getInstance()::stop);
    }

    // REMEMBERS EVERY VALUE OF THE CONFIG TREE: THE SECTIONS ARE FINAL OBJECTS, THEIR VALUES ARE THE FIELDS THAT ARE NOT
    private static void snapshot(final Object holder, final Class<?> type) throws IllegalAccessException {
        for (final Field field: type.getDeclaredFields()) {
            final int modifiers = field.getModifiers();
            if (!Modifier.isPublic(modifiers) || Modifier.isStatic(modifiers) != (holder == null)) continue;
            final Object value = field.get(holder);
            if (!Modifier.isFinal(modifiers)) CONFIG.add(new Saved(holder, field, value));
            else if (value != null && value.getClass().getName().startsWith(ChlorideConfig.class.getName() + "$")) snapshot(value, value.getClass());
        }
    }

    // A GAME THAT STOPPED DRAWING NEVER ENDS BY ITSELF: ITS THREADS ARE WRITTEN DOWN AND THE PROCESS HALTS
    private static IllegalStateException hang(final String reason) {
        Chloride.LOGGER.error(IT, "{}, halting the game", reason);
        final StringBuilder dump = new StringBuilder(reason).append("\n\n");
        for (final Map.Entry<Thread, StackTraceElement[]> thread: Thread.getAllStackTraces().entrySet()) {
            dump.append('"').append(thread.getKey().getName()).append("\" ").append(thread.getKey().getState()).append('\n');
            for (final StackTraceElement frame: thread.getValue()) dump.append("    at ").append(frame).append('\n');
            dump.append('\n');
        }
        try { Files.writeString(dir.resolve(Protocol.THREADS), dump, StandardCharsets.UTF_8); }
        catch (final IOException e) { Chloride.LOGGER.error(IT, "The thread dump could not be written", e); }
        Runtime.getRuntime().halt(Protocol.EXIT_HANG);
        return new IllegalStateException(reason);
    }

    /** The body of a test, or a part of it that runs on the render thread. */
    public interface Step {
        /** Runs the step. */
        void run() throws Exception;
    }

    private record Test(String id, String tags, String title, Step body) {}

    private record Saved(Object holder, Field field, Object value) {}
}
