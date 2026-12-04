package me.srrapero720.chloride.test.suite;

import com.google.gson.JsonParser;
import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.test.Harness;
import net.minecraft.resources.ResourceLocation;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Verifies that the config reaches its file and stays inside its limits, and that every language carries every text. */
public final class ConfigTest {
    private static final String REFERENCE = "en_us.json";
    private static final int SAVE_S = 15;
    // WHAT A TRANSLATION MUST KEEP FROM THE ORIGINAL: A WRONG PLACEHOLDER SHOWS THE RAW KEY INSTEAD OF THE TEXT
    private static final Pattern PLACEHOLDER = Pattern.compile("%(\\d+\\$)?[a-zA-Z%]");

    private ConfigTest() {}

    /** Registers the tests of this suite. */
    public static void register() {
        Harness.test("config.save", "", "a changed value reaches the config file", () -> {
            final Path file = Chloride.PLATFORM.gameDir().resolve("config").resolve("chloride-client.toml");
            Harness.render(() -> {
                ChlorideConfig.overlay.scale = 137;
                ChlorideConfig.write();
            });
            // THE CONFIG LIBRARY SAVES FROM A THREAD OF ITS OWN
            final Pattern saved = Pattern.compile("(?m)^\\s*scale\\s*=\\s*137\\s*$");
            final long limit = System.currentTimeMillis() + SAVE_S * 1_000L;
            boolean found = false;
            while (!found && System.currentTimeMillis() < limit) {
                found = Files.exists(file) && saved.matcher(Files.readString(file, StandardCharsets.UTF_8)).find();
                Thread.sleep(100L);
            }
            Harness.check(found, "scale = 137 did not reach " + file.getFileName() + " in " + SAVE_S + " s");
        });

        Harness.test("config.limits", "", "a value outside its limits is pulled back on write", () -> Harness.render(() -> {
            ChlorideConfig.overlay.scale = 9_999;
            ChlorideConfig.write();
            final int high = ChlorideConfig.overlay.scale;
            ChlorideConfig.overlay.scale = -5;
            ChlorideConfig.write();
            final int low = ChlorideConfig.overlay.scale;
            Harness.note("9999 became " + high + ", -5 became " + low);
            Harness.check(high >= 50 && high <= 200 && low >= 50 && low <= 200, "the overlay scale left its 50 to 200 range: " + high + " and " + low);
        }));

        Harness.test("config.ids", "", "option ids and id lists are written the way the config and the lang files expect", () -> {
            Harness.equal("chloride:fog_on_overworld", Chloride.id("fogOnOverworld").toString(), "the id of fogOnOverworld");
            Harness.equal("chloride:hide_jremi", Chloride.id("hideJREMI").toString(), "the id of hideJREMI");
            Harness.equal(List.of(ResourceLocation.parse("minecraft:all"), ResourceLocation.parse("minecraft:pig")), ChlorideConfig.toId("minecraft:*", "minecraft:pig"), "an id list with a wildcard");
        });

        Harness.test("lang.keys", "", "every language holds the keys of en_us in the same order with the same placeholders", () -> {
            final Map<String, Map<String, String>> languages = new LinkedHashMap<>();
            try (final Stream<Path> files = Files.list(Chloride.PLATFORM.resource("assets/" + Chloride.ID + "/lang"))) {
                for (final Path file: (Iterable<Path>) files::iterator) {
                    final Map<String, String> texts = new LinkedHashMap<>();
                    try (final Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                        JsonParser.parseReader(reader).getAsJsonObject().entrySet().forEach(entry -> texts.put(entry.getKey(), entry.getValue().getAsString()));
                    }
                    languages.put(file.getFileName().toString(), texts);
                }
            }
            final Map<String, String> reference = languages.get(REFERENCE);
            Harness.check(reference != null && !reference.isEmpty(), REFERENCE + " is missing or empty");
            final List<String> wrong = new ArrayList<>();
            for (final Map.Entry<String, Map<String, String>> language: languages.entrySet()) {
                final Map<String, String> texts = language.getValue();
                if (!new ArrayList<>(texts.keySet()).equals(new ArrayList<>(reference.keySet()))) {
                    final List<String> missing = new ArrayList<>(reference.keySet());
                    missing.removeAll(texts.keySet());
                    final List<String> extra = new ArrayList<>(texts.keySet());
                    extra.removeAll(reference.keySet());
                    wrong.add(language.getKey() + (missing.isEmpty() && extra.isEmpty() ? " has its keys in another order" : " misses " + missing + " and adds " + extra));
                }
                for (final Map.Entry<String, String> text: texts.entrySet()) {
                    if (!reference.containsKey(text.getKey())) continue;
                    final List<String> expected = new ArrayList<>();
                    final List<String> found = new ArrayList<>();
                    final Matcher original = PLACEHOLDER.matcher(reference.get(text.getKey()));
                    while (original.find()) expected.add(original.group());
                    final Matcher translated = PLACEHOLDER.matcher(text.getValue());
                    while (translated.find()) found.add(translated.group());
                    expected.sort(null);
                    found.sort(null);
                    if (!expected.equals(found)) wrong.add(language.getKey() + " " + text.getKey() + " has " + found + " for " + expected);
                }
            }
            Harness.note(languages.size() + " languages, " + reference.size() + " keys");
            Harness.check(wrong.isEmpty(), wrong.size() + " difference(s): " + String.join(" | ", wrong));
        });
    }
}
