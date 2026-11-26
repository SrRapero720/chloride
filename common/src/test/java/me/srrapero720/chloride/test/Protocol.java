package me.srrapero720.chloride.test;

/** Names the farm and the game agree on: system properties, report files and result words. Plain Java, no game class. */
public final class Protocol {
    // SYSTEM PROPERTIES THE FARM PUTS ON THE GAME JVM
    public static final String DIR = "chloride.test.dir";
    public static final String SELECT = "chloride.test.select";
    public static final String SKIP = "chloride.test.skip";
    public static final String SEED = "chloride.test.seed";
    public static final String BOOT = "chloride.test.boot";
    public static final String WINDOW = "chloride.test.window";
    public static final String LIST = "chloride.test.list";
    public static final String KEEP = "chloride.test.keep";
    public static final String RUN = "chloride.test.run";
    public static final String FARM = "chloride.test.farm";

    // FILES OF THE REPORT DIRECTORY
    public static final String CATALOGUE = "catalogue.tsv";
    public static final String RESULTS = "results.tsv";
    public static final String RUNNING = "running.txt";
    public static final String HEARTBEAT = "heartbeat.txt";
    public static final String ACTIONS = "actions.log";
    public static final String DONE = "done.txt";
    public static final String THREADS = "threads.txt";

    // RESULT WORDS. A LINE OF THE RESULTS FILE HOLDS THE WORD, THE TEST ID, THE MILLISECONDS AND THE DETAIL
    public static final String PASS = "PASS";
    public static final String FAIL = "FAIL";
    public static final String ERROR = "ERROR";
    public static final String SKIPPED = "SKIP";

    // WHAT FOLLOWS THE TEST ID IN THE RUNNING FILE WHILE THE GAME IS STILL ON ITS WAY TO WHERE THE TEST STARTS
    public static final String SETUP = " setup";

    // TAGS A SELECTOR NAMES WITH A LEADING @
    public static final String TAG_WORLD = "world";
    public static final String TAG_WINDOW = "window";
    public static final String TAG_FUZZ = "fuzz";
    public static final String TAG_SELF = "self";

    // EXIT CODES OF A GAME THE TEST THREADS HALTED: THE RENDER THREAD STOPPED ANSWERING, OR THE FARM IS GONE
    public static final int EXIT_HANG = 86;
    public static final int EXIT_ORPHAN = 87;

    // NAME PREFIX OF THE MIXIN CONFIGS THE AUDIT WATCHES: THE ONES OF THE MOD AND THE ONE OF ITS TESTS
    public static final String CONFIGS = "chloride";

    private Protocol() {}

    /** Returns whether a space separated tag list holds a tag. */
    public static boolean tagged(final String tags, final String tag) {
        return (" " + tags + " ").contains(" " + tag + " ");
    }

    /** Returns whether a test passes a selector list like {@code screen.*,@world,!fog.custom}. Without a positive selector every test passes but the ones tagged fuzz or self. */
    public static boolean selected(final String selectors, final String id, final String tags) {
        boolean chosen = false;
        boolean positive = false;
        for (final String raw: selectors.split(",")) {
            final String selector = raw.trim();
            if (selector.isEmpty()) continue;
            final boolean negative = selector.startsWith("!");
            final String body = negative ? selector.substring(1) : selector;
            final boolean match = body.startsWith("@") ? tagged(tags, body.substring(1)) : body.endsWith("*") ? id.startsWith(body.substring(0, body.length() - 1)) : id.equals(body);
            if (negative) {
                if (match) return false;
            } else {
                positive = true;
                chosen |= match;
            }
        }
        return positive ? chosen : !tagged(tags, TAG_FUZZ) && !tagged(tags, TAG_SELF);
    }
}
