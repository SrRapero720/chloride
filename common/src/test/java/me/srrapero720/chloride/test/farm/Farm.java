package me.srrapero720.chloride.test.farm;

import me.srrapero720.chloride.test.Protocol;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/** Runs the in-game tests of one loader from outside the game: starts the client, watches it and starts it again after a crash or a hang. */
public final class Farm {
    // IT SEEDS A RUN DIRECTORY OF ITS OWN, LAUNCHES FROM THE FILE GRADLE EXPORTED AND ONLY EVER STOPS THE PROCESS IT STARTED.
    // IT NEVER RUNS WHERE THERE IS NO DISPLAY

    // LIMITS
    private static final int BOOT_S = 300;
    private static final int STALL_S = 90;
    private static final int LAUNCH_S = 1_800;
    private static final int CLOSE_S = 45;
    private static final int QUEUE_S = 900;
    private static final int HELPER_S = 30;
    private static final int MAX_LAUNCHES = 12;
    private static final int MAX_SETUP_DEATHS = 2;
    private static final long POLL_MS = 500L;

    // EXIT CODES OF THE FARM
    private static final int EXIT_OK = 0;
    private static final int EXIT_TESTS = 1;
    private static final int EXIT_INCOMPLETE = 2;

    // OPTIONS OF THE COMMAND LINE: THE ONES THAT STAND ALONE AND THE ONES THAT TAKE A VALUE
    private static final Set<String> FLAGS = Set.of("window", "vulkan", "keep", "list", "force", "help");
    private static final Set<String> VALUED = Set.of("tests", "skip", "repeat", "seed", "boot", "stall", "timeout");

    // TOUCHING A FILE WITH THIS NAME NEXT TO THE REPORTS ENDS EVERY FARM THAT IS RUNNING OR QUEUED, WITH ITS GAME
    private static final String STOP = "stop";
    private static final String STOPPED = "stopped on request";

    // WORDS THE FARM ADDS TO THE ONES THE GAME REPORTS
    private static final String CRASH = "CRASH";
    private static final String HANG = "HANG";
    private static final String LOST = "LOST";

    // THE GAME DIRECTORY THE FARM WIPES ENDS LIKE THIS, SO A RUN POINTED AT THE DIRECTORY OF A PLAYER IS REFUSED
    private static final String DIRECTORY_SUFFIX = "-test";
    // DATA VERSION OF THE MINECRAFT OF THIS BRANCH: THE GAME RUNS EVERY OPTIONS FIX ON A FILE THAT NAMES NONE
    private static final String OPTIONS_VERSION = "5136";

    // WHAT A DEV CLIENT OF ANY PROJECT CARRIES IN ITS COMMAND LINE, STARTED BY GRADLE OR BY A FARM. THE GRADLE DAEMONS CARRY NONE OF THEM
    private static final String[] GAME_MARKS = {"-Dfabric.dli.config=", "net.fabricmc.devlaunchinjector", "-Dfml.modFolders=", "net.neoforged.devlaunch",
            "net.minecraftforge.launcher.Main", "mixin.env.refMapRemappingFile="};

    private Farm() {}

    /** Runs the farm with the options of the command line and exits with its result code. */
    public static void main(final String[] args) throws Exception {
        final Map<String, String> options = new LinkedHashMap<>();
        String refused = null;
        for (int i = 0; i < args.length && refused == null; i++) {
            final String name = args[i].startsWith("--") ? args[i].substring(2) : "";
            if (FLAGS.contains(name)) options.put(name, "true");
            else if (!VALUED.contains(name)) refused = "unknown option " + args[i];
            else if (i + 1 >= args.length) refused = "--" + name + " needs a value";
            else options.put(name, args[++i]);
        }
        // A NUMBER THAT IS NOT ONE IS REFUSED HERE, BEFORE ANY GAME EXISTS
        final Map<String, Long> numbers = new LinkedHashMap<>(Map.of("repeat", 1L, "seed", System.currentTimeMillis() % 1_000_000_000L, "boot", (long) BOOT_S, "stall", (long) STALL_S, "timeout", (long) LAUNCH_S));
        for (final String name: List.copyOf(numbers.keySet())) {
            if (!options.containsKey(name) || refused != null) continue;
            try {
                numbers.put(name, Long.parseLong(options.get(name)));
                if (!name.equals("seed") && numbers.get(name) < 1L) refused = "--" + name + " must be 1 or more";
            } catch (final NumberFormatException e) {
                refused = "--" + name + " takes a number, not " + options.get(name);
            }
        }
        if (refused != null) {
            System.out.println("[farm] " + refused + ", --help lists the options");
            System.exit(EXIT_INCOMPLETE);
        }
        if (options.containsKey("help")) {
            System.out.println("""
                    --tests <selectors>  ids, prefixes ending in *, @tags, !exclusions, comma separated (default: all but @fuzz and @self)
                    --skip <ids>         test ids to leave out
                    --repeat <n>         whole passes over the selection, each one in a new game with the next seed (default 1)
                    --seed <n>           seed of the randomized tests (default: the clock)
                    --window             lets the tests tagged @window change the window mode
                    --vulkan             boots the game on Vulkan instead of the backend it picks by itself
                    --list               writes the catalogue of tests and ends
                    --keep               leaves the game open when the tests end
                    --force              skips the checks of the display session and of other games
                    --boot / --stall / --timeout <seconds>  limits of one launch
                    Touching the file runs/testfarm/stop ends every running or queued farm, with its game.""");
            return;
        }
        // THE WORKFLOWS HAVE NO DISPLAY: A CLIENT CANNOT OPEN ITS WINDOW THERE
        if (System.getenv("CI") != null || System.getenv("GITHUB_ACTIONS") != null) {
            System.out.println("[farm] no display on CI, nothing runs here");
            System.exit(EXIT_INCOMPLETE);
        }

        final String loader = System.getProperty("testfarm.loader", "game");
        final Launch launch = Launch.read(Path.of(System.getProperty("testfarm.launch")));
        if (!launch.dir.getFileName().toString().endsWith(DIRECTORY_SUFFIX)) {
            System.out.println("[farm] the test client runs in " + launch.dir + ", the farm only wipes a directory that ends in " + DIRECTORY_SUFFIX);
            System.exit(EXIT_INCOMPLETE);
        }
        final Path reports = Files.createDirectories(Path.of(System.getProperty("testfarm.root", ".")).toAbsolutePath().normalize().resolve("runs").resolve("testfarm"));
        final Plan plan = new Plan(launch, reports.resolve(STOP), System.currentTimeMillis(), options, numbers.get("boot").intValue(), numbers.get("stall").intValue(), numbers.get("timeout").intValue());

        // ONE GAME ON THE DISPLAY AT A TIME, WHATEVER THE CHECKOUT: THE SYSTEM DROPS THE LOCK WHEN THIS PROCESS ENDS
        final Path lockFile = Path.of(System.getProperty("java.io.tmpdir"), "chloride-testfarm.lock");
        try (final FileChannel channel = FileChannel.open(lockFile, StandardOpenOption.CREATE, StandardOpenOption.WRITE)) {
            FileLock lock = channel.tryLock();
            for (int waited = 0; lock == null && waited < QUEUE_S && !plan.stopped(); waited++) {
                if (waited == 0) System.out.println("[farm] another farm holds the display, waiting for it");
                Thread.sleep(1_000L);
                lock = channel.tryLock();
            }
            if (lock == null) {
                System.out.println("[farm] " + (plan.stopped() ? STOPPED + " while waiting for the other farm" : "the other farm did not end in " + QUEUE_S + " s"));
                System.exit(EXIT_INCOMPLETE);
            }

            if (!options.containsKey("force")) {
                final String display = display();
                if (display != null) {
                    System.out.println("[farm] " + display + " (--force skips this check)");
                    System.exit(EXIT_INCOMPLETE);
                }
                final int games = games();
                if (games > 0) {
                    System.out.println("[farm] " + games + " development game(s) already running on this machine, close them first (--force skips this check)");
                    System.exit(EXIT_INCOMPLETE);
                }
            }

            // NAMED UNDER THE LOCK, SO TWO FARMS STARTED IN THE SAME SECOND NEVER SHARE THEIR REPORTS
            final String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + "-" + loader;
            String name = stamp;
            for (int twin = 2; Files.exists(reports.resolve(name)); twin++) name = stamp + "-" + twin;
            final Path session = Files.createDirectories(reports.resolve(name));

            final List<String[]> results = new ArrayList<>();
            boolean aborted = false;
            try {
                int launches = 0;
                int setupDeaths = 0;
                for (int pass = 0; pass < numbers.get("repeat") && !aborted; pass++) {
                    final long seed = numbers.get("seed") + pass;
                    final Set<String> skip = new LinkedHashSet<>();
                    for (final String id: options.getOrDefault("skip", "").split(",")) if (!id.isBlank()) skip.add(id.trim());
                    boolean finished = false;
                    for (int attempt = 0; attempt < MAX_LAUNCHES && !finished && !aborted; attempt++) {
                        if (plan.stopped()) {
                            System.out.println("[farm] " + STOPPED);
                            aborted = true;
                            break;
                        }
                        final Path report = session.resolve("launch-" + (++launches));
                        final Run run = new Run(plan, report, seed, skip, loader + "-" + session.getFileName() + "-" + launches);
                        final String end = run.play();
                        // A LINE CUT SHORT BY A GAME THAT DIED WHILE WRITING IT IS NOT A RESULT
                        final List<String[]> lines = new ArrayList<>();
                        if (Files.exists(report.resolve(Protocol.RESULTS)))
                            for (final String line: new String(Files.readAllBytes(report.resolve(Protocol.RESULTS)), StandardCharsets.UTF_8).split("\\R")) {
                                final String[] parts = line.split("\t", 4);
                                if (parts.length == 4) lines.add(parts);
                            }
                        results.addAll(lines);
                        for (final String[] line: lines) skip.add(line[1]);
                        // THE LIST OF TESTS OF THE LAST LAUNCH STAYS WHERE IT CAN BE READ WITHOUT STARTING A GAME
                        final Path catalogue = report.resolve(Protocol.CATALOGUE);
                        if (Files.exists(catalogue)) {
                            Files.copy(catalogue, reports.resolve(loader + "-catalogue.tsv"), StandardCopyOption.REPLACE_EXISTING);
                            if (options.containsKey("list")) Files.readAllLines(catalogue, StandardCharsets.UTF_8).forEach(System.out::println);
                        }
                        System.out.println("[farm] launch " + launches + " (seed " + seed + "): " + end + ", " + lines.size() + " result(s)" + (run.running == null ? "" : ", was running " + run.running));
                        finished = end.equals("finished");
                        if (finished) continue;
                        if (end.equals(STOPPED) || options.containsKey("list") || options.containsKey("keep")) aborted = true;
                        else if (run.running != null) {
                            // THE TEST THAT WAS RUNNING TAKES THE BLAME AND IS LEFT OUT OF THE NEXT LAUNCH
                            final boolean setup = run.running.endsWith(Protocol.SETUP);
                            final String blamed = setup ? run.running.substring(0, run.running.length() - Protocol.SETUP.length()) : run.running;
                            results.add(new String[] {end.startsWith("hang") ? HANG : CRASH, blamed, "", (setup ? "before the test started: " : "") + end + ", see " + report});
                            skip.add(blamed);
                            // A GAME THAT DIES ON THE WAY TO THE TESTS WOULD TAKE ONE TEST DOWN PER LAUNCH, SO THE FARM GIVES UP INSTEAD
                            setupDeaths = setup ? setupDeaths + 1 : 0;
                            if (setupDeaths >= MAX_SETUP_DEATHS) {
                                results.add(new String[] {LOST, "(setup)", "", "the game died " + setupDeaths + " times in a row before a test could start"});
                                aborted = true;
                            }
                        } else if (lines.isEmpty()) {
                            // NOTHING RAN AT ALL: THE GAME NEVER REACHED THE TESTS, ANOTHER LAUNCH WOULD END THE SAME WAY
                            results.add(new String[] {LOST, "(boot)", "", end + ", see " + report});
                            aborted = true;
                        }
                    }
                    if (!finished && !aborted) {
                        results.add(new String[] {LOST, "(farm)", "", "gave up after " + MAX_LAUNCHES + " launches, the tests that are missing here did not run"});
                        aborted = true;
                    }
                }
            } catch (final IOException | RuntimeException e) {
                // WHATEVER BROKE, THE RESULTS GATHERED SO FAR STILL GET THEIR SUMMARY. THE SHUTDOWN HOOK STOPS A GAME LEFT RUNNING
                results.add(new String[] {LOST, "(farm)", "", "the farm broke: " + e});
                aborted = true;
            }
            // A SELECTION THAT MATCHES NOTHING IS A TYPO, NOT A CLEAN RUN
            if (results.isEmpty() && !aborted && !options.containsKey("list")) {
                results.add(new String[] {LOST, "(selection)", "", "no test matches '" + options.getOrDefault("tests", "") + "'"});
                aborted = true;
            }

            final Map<String, Integer> counts = new LinkedHashMap<>();
            final List<String> lines = new ArrayList<>();
            final List<String> bad = new ArrayList<>();
            for (final String[] result: results) {
                counts.merge(result[0], 1, Integer::sum);
                lines.add(String.join("\t", result));
                if (!result[0].equals(Protocol.PASS) && !result[0].equals(Protocol.SKIPPED)) bad.add(result[0] + " " + result[1] + (result[3].isEmpty() ? "" : ": " + result[3]));
            }
            Files.write(session.resolve("summary.tsv"), lines, StandardCharsets.UTF_8);
            System.out.println("[farm] " + (counts.isEmpty() ? "no results" : counts) + ", reports in " + session);
            for (final String line: bad) System.out.println("[farm]   " + line);
            System.exit(aborted ? EXIT_INCOMPLETE : bad.isEmpty() ? EXIT_OK : EXIT_TESTS);
        }
    }

    // RETURNS WHY THE DISPLAY CANNOT SHOW A GAME, null WHEN IT CAN OR WHEN THIS SYSTEM HAS NO WAY TO TELL
    private static String display() {
        if (!System.getProperty("os.name", "").toLowerCase().contains("win")) return null;
        final String sessions = output(List.of("query", "user"));
        if (sessions == null) return null;
        for (final String line: sessions.split("\\R")) {
            if (!line.startsWith(">")) continue;
            // A CONNECTED SESSION HAS A NAME BETWEEN THE USER AND ITS NUMBER, IN EVERY LANGUAGE OF WINDOWS. WITHOUT A DISPLAY THE GAME STOPS AT A DIALOG NOBODY SEES
            final String[] fields = line.substring(1).trim().split("\\s+");
            return fields.length > 2 && !fields[1].matches("\\d+") ? null : "the Windows session of this user is not connected to a display";
        }
        return null;
    }

    // COUNTS THE DEVELOPMENT GAMES OF ANY PROJECT. COMMAND LINES ARE READ BY THE SHELL AND NEVER PRINTED
    private static int games() {
        final StringBuilder marks = new StringBuilder();
        for (final String mark: GAME_MARKS) marks.append(marks.isEmpty() ? "" : " -or ").append("$_.CommandLine -like '*").append(mark).append("*'");
        final String script = "@(Get-CimInstance Win32_Process | Where-Object { ($_.Name -eq 'java.exe' -or $_.Name -eq 'javaw.exe') -and (" + marks + ") }).Count";
        for (final String shell: new String[] {"pwsh", "powershell"}) {
            final String count = output(List.of(shell, "-NoProfile", "-NonInteractive", "-Command", script));
            if (count != null && count.trim().matches("\\d+")) return Integer.parseInt(count.trim());
        }
        return 0;
    }

    // RUNS A HELPER OF THE SYSTEM AND RETURNS WHAT IT PRINTED, null WHEN IT IS MISSING OR DOES NOT END IN TIME
    private static String output(final List<String> command) {
        Path printed = null;
        try {
            printed = Files.createTempFile("chloride-testfarm", ".txt");
            final Process helper = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(printed.toFile()).start();
            if (helper.waitFor(HELPER_S, TimeUnit.SECONDS)) return new String(Files.readAllBytes(printed), StandardCharsets.ISO_8859_1);
            helper.destroyForcibly();
            return null;
        } catch (final IOException e) {
            return null;
        } catch (final InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } finally {
            try { if (printed != null) Files.deleteIfExists(printed); }
            catch (final IOException e) { System.out.println("[farm] a temporary file stays behind: " + printed); }
        }
    }

    // HOW THE CLIENT STARTS, AS THE exportTestLaunch TASK OF THE LOADER WROTE IT
    record Launch(String java, Path dir, String main, List<String> jvm, List<String> classpath, List<String> args, Map<String, String> environment) {
        static Launch read(final Path file) throws IOException {
            final Map<String, String> single = new LinkedHashMap<>();
            final List<String> jvm = new ArrayList<>();
            final List<String> classpath = new ArrayList<>();
            final List<String> args = new ArrayList<>();
            final Map<String, String> environment = new LinkedHashMap<>();
            for (final String line: Files.readAllLines(file, StandardCharsets.UTF_8)) {
                final int split = line.indexOf('=');
                if (split < 0) continue;
                final String key = line.substring(0, split);
                final String value = line.substring(split + 1);
                switch (key) {
                    case "jvm" -> jvm.add(value);
                    case "cp" -> classpath.add(value);
                    case "arg" -> args.add(value);
                    case "env" -> environment.put(value.substring(0, value.indexOf('=')), value.substring(value.indexOf('=') + 1));
                    default -> single.put(key, value);
                }
            }
            if (!single.containsKey("java") || !single.containsKey("dir") || !single.containsKey("main")) throw new IOException("Incomplete launch file " + file);
            return new Launch(single.get("java"), Path.of(single.get("dir")), single.get("main"), jvm, classpath, args, environment);
        }
    }

    // WHAT EVERY LAUNCH OF A SESSION SHARES: HOW THE GAME STARTS, THE STOP FILE, THE OPTIONS AND THE LIMITS IN SECONDS
    record Plan(Launch launch, Path stop, long since, Map<String, String> options, int boot, int stall, int timeout) {
        // A STOP FILE OLDER THAN THIS FARM WAS MEANT FOR AN EARLIER ONE. NOBODY DELETES IT, SO EVERY FARM ALIVE SEES THE SAME REQUEST
        boolean stopped() {
            try {
                return Files.exists(this.stop) && Files.getLastModifiedTime(this.stop).toMillis() >= this.since;
            } catch (final IOException e) {
                return false;
            }
        }
    }

    // ONE LAUNCH OF THE GAME: SEEDS THE RUN DIRECTORY, STARTS THE PROCESS, WATCHES IT AND STOPS IT
    private static final class Run {
        private final Plan plan;
        private final Path report;
        private final long seed;
        private final Set<String> skip;
        private final String id;
        private String running;

        private Run(final Plan plan, final Path report, final long seed, final Set<String> skip, final String id) {
            this.plan = plan;
            this.report = report;
            this.seed = seed;
            this.skip = skip;
            this.id = id;
        }

        // RETURNS "finished" OR THE REASON THE GAME ENDED WITHOUT FINISHING
        private String play() throws IOException, InterruptedException {
            final Launch launch = this.plan.launch;
            final Map<String, String> options = this.plan.options;
            Files.createDirectories(this.report);

            // EVERY LAUNCH STARTS FROM THE SAME STATE: NO CONFIG OF THE MOD OR OF SODIUM, SHADERS OFF, AND AN OPTIONS FILE
            // WRITTEN FROM NOTHING, SO WHAT A TEST LEFT BEHIND WHEN THE GAME DIED NEVER REACHES THE NEXT ONE
            final Path config = launch.dir.resolve("config");
            Files.createDirectories(config);
            Files.deleteIfExists(config.resolve("chloride-client.toml"));
            // A FIRST RUN OF SODIUM TURNS EXCLUSIVE FULLSCREEN ON AND THE WINDOW WOULD TAKE THE DISPLAY. THIS FLAG SAYS THE PLAYER CHOSE ALREADY
            Files.writeString(config.resolve("sodium-options.json"), "{\"notifications\": {\"has_edited_fullscreen_option\": true}}\n", StandardCharsets.UTF_8);
            Files.writeString(config.resolve("iris.properties"), "enableShaders=false\n", StandardCharsets.UTF_8);
            // NEOFORGE VALIDATES EVERY BLAZE3D CALL IN DEV BY WRAPPING THE DEVICE, WHICH SODIUM AND IRIS CAST AND CRASH ON
            Files.writeString(config.resolve("neoforge-client.toml"), "enableB3DValidationLayer = false\n", StandardCharsets.UTF_8);
            final List<String> seeded = new ArrayList<>(List.of("version:" + OPTIONS_VERSION, "onboardAccessibility:false", "fullscreen:false", "exclusiveFullscreen:false", "pauseOnLostFocus:false",
                    "soundCategory_master:0.0", "skipMultiplayerWarning:true", "tutorialStep:none", "narrator:0", "autoJump:false"));
            // THE GAME PICKS ITS BACKEND WHILE IT BOOTS, FROM THIS FILE
            if (options.containsKey("vulkan")) seeded.add("preferredGraphicsBackend:\"vulkan\"");
            Files.write(launch.dir.resolve("options.txt"), seeded, StandardCharsets.UTF_8);

            // THE CLASSPATH ALONE OUTGROWS THE COMMAND LINE WINDOWS ALLOWS, SO THE JVM ARGUMENTS TRAVEL IN A FILE
            final List<String> jvm = new ArrayList<>();
            final List<String> command = new ArrayList<>();
            command.add(launch.java);
            for (final String argument: launch.jvm) {
                // AN ARGUMENT FILE CANNOT NAME ANOTHER ONE, THOSE OF THE LOADER STAY ON THE COMMAND LINE
                if (argument.startsWith("@")) command.add(argument);
                else jvm.add(argument);
            }
            if (!launch.classpath.isEmpty()) {
                jvm.add("-cp");
                jvm.add(String.join(File.pathSeparator, launch.classpath));
            }
            // AFTER THE ARGUMENTS OF THE LAUNCH FILE, SO THESE WIN OVER ANY VALUE IT CARRIES
            jvm.add("-D" + Protocol.RUN + "=" + this.id);
            jvm.add("-D" + Protocol.FARM + "=" + ProcessHandle.current().pid());
            jvm.add("-D" + Protocol.DIR + "=" + this.report);
            jvm.add("-D" + Protocol.SELECT + "=" + options.getOrDefault("tests", ""));
            jvm.add("-D" + Protocol.SKIP + "=" + String.join(",", this.skip));
            jvm.add("-D" + Protocol.SEED + "=" + this.seed);
            jvm.add("-D" + Protocol.BOOT + "=" + this.plan.boot);
            jvm.add("-D" + Protocol.WINDOW + "=" + options.containsKey("window"));
            jvm.add("-D" + Protocol.LIST + "=" + options.containsKey("list"));
            jvm.add("-D" + Protocol.KEEP + "=" + options.containsKey("keep"));
            final List<String> quoted = new ArrayList<>();
            for (final String argument: jvm) quoted.add('"' + argument.replace("\\", "\\\\").replace("\"", "\\\"") + '"');
            final Path arguments = this.report.resolve("jvm.args");
            // THE JAVA LAUNCHER READS ITS ARGUMENT FILES IN THE ENCODING OF THE SYSTEM, NOT IN UTF-8
            Files.write(arguments, quoted, Charset.forName(System.getProperty("native.encoding", Charset.defaultCharset().name())));
            command.add("@" + arguments);
            command.add(launch.main);
            command.addAll(launch.args);

            final Path log = this.report.resolve("game.log");
            final ProcessBuilder builder = new ProcessBuilder(command).directory(launch.dir.toFile()).redirectErrorStream(true).redirectOutput(log.toFile());
            builder.environment().putAll(launch.environment);
            final long started = System.currentTimeMillis();
            final Process process = builder.start();
            // A FARM THAT IS CANCELLED TAKES ITS GAME WITH IT
            final Thread hook = new Thread(() -> stop(process), "farm-stop");
            Runtime.getRuntime().addShutdownHook(hook);

            final boolean keep = options.containsKey("keep");
            String killed = null;
            String frames = "";
            long progress = started;
            long done = 0L;
            long scanned = 0L;
            boolean booted = false;
            try {
                while (process.isAlive() && killed == null) {
                    Thread.sleep(POLL_MS);
                    final long now = System.currentTimeMillis();
                    final String beat = read(this.report.resolve(Protocol.HEARTBEAT));
                    // AN EMPTY READ IS THE GAME IN THE MIDDLE OF WRITING THE FILE, NOT A NEW FRAME
                    if (beat != null && !beat.isEmpty() && !beat.equals(frames)) {
                        frames = beat;
                        progress = now;
                        // THE COUNT STAYS AT ZERO FROM THE START OF THE TEST MOD UNTIL THE GAME DRAWS ITS FIRST FRAME
                        booted |= !beat.equals("0");
                    }
                    if (this.plan.stopped()) killed = STOPPED;
                    else if (Files.exists(this.report.resolve(Protocol.DONE))) {
                        if (done == 0L) done = now;
                        else if (!keep && now - done > CLOSE_S * 1_000L) killed = "the game did not close by itself";
                    } else if (!booted && now - started > this.plan.boot * 1_000L) killed = "the game did not reach the tests in " + this.plan.boot + " s";
                    else if (booted && now - progress > this.plan.stall * 1_000L) killed = "hang: no frame in " + this.plan.stall + " s";
                    else if (now - started > this.plan.timeout * 1_000L) killed = "the launch took more than " + this.plan.timeout + " s";

                    // THE LOG IS READ AS IT GROWS: A GAME WITHOUT A MONITOR STOPS AT A DIALOG AND NEVER ENDS BY ITSELF
                    final long size = Files.size(log);
                    if (killed == null && size > scanned)
                        try (final RandomAccessFile file = new RandomAccessFile(log.toFile(), "r")) {
                            final byte[] chunk = new byte[(int) Math.min(size - scanned, 1 << 20)];
                            file.seek(scanned);
                            file.readFully(chunk);
                            scanned += chunk.length;
                            if (new String(chunk, StandardCharsets.ISO_8859_1).contains("Failed to find a primary monitor")) killed = "no display: the game found no monitor";
                        }
                }
                if (killed != null && killed.startsWith("hang")) this.threads(process.pid());
            } finally {
                stop(process);
                Runtime.getRuntime().removeShutdownHook(hook);
            }

            this.running = read(this.report.resolve(Protocol.RUNNING));
            // WHAT EXPLAINS A FAILURE STAYS NEXT TO THE REPORT: THE CRASH REPORTS AND JVM ERROR FILES OF THIS LAUNCH
            for (final Path source: new Path[] {launch.dir.resolve("crash-reports"), launch.dir}) {
                if (!Files.isDirectory(source)) continue;
                try (final Stream<Path> files = Files.list(source)) {
                    for (final Path file: (Iterable<Path>) files::iterator) {
                        final String name = file.getFileName().toString();
                        final boolean crash = source != launch.dir ? name.endsWith(".txt") : name.startsWith("hs_err_pid");
                        if (crash && Files.isRegularFile(file) && Files.getLastModifiedTime(file).toMillis() >= started) Files.copy(file, this.report.resolve(name), StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }
            if (STOPPED.equals(killed)) return STOPPED;
            if (Files.exists(this.report.resolve(Protocol.DONE))) {
                if (killed != null) System.out.println("[farm] the tests ended but " + killed + ", it was stopped");
                return "finished";
            }
            if (killed != null) return killed;
            // A GAME THAT HALTS ITSELF LEAVES ITS THREADS WRITTEN DOWN. ITS EXIT CODE TELLS NOTHING, THE GRAPHICS DRIVER MAY REPLACE IT ON THE WAY OUT
            final Path threads = this.report.resolve(Protocol.THREADS);
            if (Files.exists(threads)) return "hang: " + Files.readAllLines(threads, StandardCharsets.UTF_8).getFirst();
            // THE LINE OF THE LOG THAT NAMES THE CAUSE: A HOOK WITHOUT ITS INJECTION POINT, ELSE WHAT THE CRASH REPORT SAYS, ELSE THE DEEPEST CAUSE
            String cause = "";
            for (final String line: Files.readAllLines(log, StandardCharsets.ISO_8859_1)) {
                final String text = line.replaceAll("\u001B\\[[0-9;]*m", "").trim();
                if (text.contains("Critical injection failure")) {
                    cause = text;
                    break;
                }
                if (text.startsWith("Description: ") && !cause.startsWith("Description: ")) cause = text;
                else if (text.startsWith("Caused by: ") && !cause.startsWith("Description: ")) cause = text;
            }
            return "the game ended with exit code " + process.exitValue() + (cause.isEmpty() ? "" : ": " + (cause.length() > 400 ? cause.substring(0, 400) : cause));
        }

        // THE THREADS OF A HUNG GAME, TAKEN BEFORE IT IS STOPPED
        private void threads(final long pid) {
            final Path tool = Path.of(this.plan.launch.java).resolveSibling(System.getProperty("os.name", "").toLowerCase().contains("win") ? "jstack.exe" : "jstack");
            if (!Files.exists(tool)) return;
            try {
                final Process dump = new ProcessBuilder(tool.toString(), String.valueOf(pid)).redirectErrorStream(true).redirectOutput(this.report.resolve(Protocol.THREADS).toFile()).start();
                if (!dump.waitFor(HELPER_S, TimeUnit.SECONDS)) dump.destroyForcibly();
            } catch (final IOException e) {
                System.out.println("[farm] no thread dump: " + e.getMessage());
            } catch (final InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        // ONLY THE PROCESS THIS FARM STARTED AND WHAT IT SPAWNED, NEVER A PROCESS FOUND BY NAME
        private static void stop(final Process process) {
            process.descendants().forEach(ProcessHandle::destroyForcibly);
            process.destroyForcibly();
            try {
                process.waitFor(20, TimeUnit.SECONDS);
            } catch (final InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        private static String read(final Path file) {
            try {
                return Files.exists(file) ? Files.readString(file, StandardCharsets.UTF_8).trim() : null;
            } catch (final IOException e) {
                // THE GAME IS WRITING IT RIGHT NOW, THE NEXT POLL READS IT
                return null;
            }
        }
    }
}
