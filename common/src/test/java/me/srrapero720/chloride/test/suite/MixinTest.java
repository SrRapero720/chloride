package me.srrapero720.chloride.test.suite;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.mixins.MixinPlugin;
import me.srrapero720.chloride.test.Audit;
import me.srrapero720.chloride.test.Harness;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Verifies that every hook of the mod finds its target class and its injection points on this loader. */
public final class MixinTest {
    // THE HOOK OF THE TEST MOD THAT FAILS ON PURPOSE AND ITS TARGET. NAMED AS TEXT SO NOTHING LOADS THEM BEFORE THE TEST DOES
    private static final String CANARY = "CanaryMixin";
    private static final String DECOY = "me.srrapero720.chloride.test.Decoy";

    private MixinTest() {}

    /** Registers the tests of this suite. */
    public static void register() {
        Harness.test("mixin.canary", "", "a hook that matches nothing keeps its target from loading, so the audit is watching", () -> {
            Harness.check(Audit.broken() == null, "the audit is not watching: " + Audit.broken());
            String refused = null;
            try {
                Class.forName(DECOY, false, MixinTest.class.getClassLoader());
            } catch (final Throwable t) {
                refused = String.valueOf(root(t).getMessage());
            }
            Harness.check(refused != null, "the target of the hook that fails on purpose loaded, so a dead hook of the mod would go unseen");
            Harness.check(refused.contains(CANARY), "the target of the canary failed for another reason: " + refused);
            // THE CANARY LIVES IN THE CONFIG OF THE TESTS: THE CONFIGS OF THE MOD ARE READ BACK ONE BY ONE
            final Map<String, Integer> requires = Audit.requires();
            Harness.note("defaultRequire " + requires);
            Harness.check(requires.containsKey(Chloride.ID + ".mixin.json") && requires.containsKey(Chloride.ID + ".optional.mixin.json") && requires.size() >= 4, "the audit watches " + requires.keySet() + ", the configs of the mod are missing");
            for (final Map.Entry<String, Integer> require: requires.entrySet()) Harness.equal(1, require.getValue(), "defaultRequire of " + require.getKey());
            Harness.check(Audit.lenient().isEmpty(), "a failed mixin would be skipped unseen in " + Audit.lenient());
        });

        Harness.test("mixin.targets", "", "every mixin of the mod finds its target class, its injection points, and the class in time", () -> {
            Harness.check(Audit.broken() == null, "the audit is not watching: " + Audit.broken());
            final ClassLoader loader = MixinTest.class.getClassLoader();
            final MixinPlugin plugin = new MixinPlugin();
            final List<String> broken = new ArrayList<>();
            int mixins = 0;
            final Set<String> loaded = new HashSet<>();
            int skipped = 0;
            for (final String suffix: new String[] {".mixin.json", ".optional.mixin.json", ".neoforge.mixin.json", ".fabric.mixin.json"}) {
                final InputStream config = loader.getResourceAsStream(Chloride.ID + suffix);
                if (config == null) continue;
                final JsonObject json;
                try (final InputStreamReader reader = new InputStreamReader(config, StandardCharsets.UTF_8)) { json = JsonParser.parseReader(reader).getAsJsonObject(); }
                for (final String side: new String[] {"mixins", "client"}) {
                    if (!json.has(side)) continue;
                    for (final JsonElement entry: json.getAsJsonArray(side)) {
                        final String mixin = json.get("package").getAsString() + "." + entry.getAsString();
                        mixins++;
                        final ClassNode node = new ClassNode();
                        try (final InputStream bytes = loader.getResourceAsStream(mixin.replace('.', '/') + ".class")) {
                            if (bytes == null) {
                                broken.add(mixin + " has no class file");
                                continue;
                            }
                            new ClassReader(bytes).accept(node, ClassReader.SKIP_CODE);
                        }
                        // CLASS LITERALS SIT IN "value" AS TYPES AND TEXT TARGETS IN "targets" AS STRINGS
                        final List<String> targets = new ArrayList<>();
                        final List<AnnotationNode> annotations = new ArrayList<>();
                        if (node.visibleAnnotations != null) annotations.addAll(node.visibleAnnotations);
                        if (node.invisibleAnnotations != null) annotations.addAll(node.invisibleAnnotations);
                        for (final AnnotationNode annotation: annotations) {
                            if (!annotation.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;") || annotation.values == null) continue;
                            for (int i = 1; i < annotation.values.size(); i += 2) {
                                if (!(annotation.values.get(i) instanceof final List<?> items)) continue;
                                for (final Object item: items) {
                                    if (item instanceof final Type type) targets.add(type.getClassName());
                                    else if (item instanceof final String name) targets.add(name.replace('/', '.'));
                                }
                            }
                        }
                        if (targets.isEmpty()) broken.add(mixin + " names no target");
                        for (final String target: targets) {
                            // THE HOOKS OF A MOD THAT IS NOT INSTALLED ARE THE ONLY ONES ALLOWED TO MISS THEIR TARGET
                            if (!plugin.shouldApplyMixin(target, mixin)) {
                                skipped++;
                                continue;
                            }
                            try {
                                Class.forName(target, false, loader);
                                loaded.add(target);
                            } catch (final Throwable t) {
                                // A HOOK WITHOUT ITS INJECTION POINT MAKES MIXIN REFUSE THE WHOLE CLASS
                                broken.add(mixin + " -> " + target + ": " + root(t));
                            }
                        }
                    }
                }
            }
            // A CLASS LOADED BEFORE ITS MIXINS WERE READY NEVER GETS THEM, AND NOTHING ELSE TELLS
            final List<String> late = new ArrayList<>();
            Map<String, String> unapplied = null;
            // MIXIN MAY BE EDITING ITS SET WHILE ANOTHER THREAD LOADS A CLASS, THE READ IS REPEATED UNTIL IT GOES THROUGH
            for (int attempt = 0; unapplied == null; attempt++) {
                try {
                    unapplied = Audit.unapplied();
                } catch (final ConcurrentModificationException e) {
                    if (attempt >= 20) throw e;
                }
            }
            for (final Map.Entry<String, String> waiting: unapplied.entrySet()) {
                if (loaded.contains(waiting.getKey())) late.add(waiting.getKey() + " of " + waiting.getValue());
            }
            Harness.note(mixins + " mixins, " + loaded.size() + " targets loaded, " + skipped + " of mods that are not installed");
            Harness.check(mixins > 0, "no mixin config of the mod was found");
            Harness.check(broken.isEmpty(), broken.size() + " target(s) failed: " + String.join(" | ", broken));
            Harness.check(late.isEmpty(), late.size() + " target(s) were loaded before their mixins: " + String.join(" | ", late));
        });
    }

    // THE LOADER WRAPS WHAT MIXIN THREW, THE DEEPEST CAUSE IS THE ONE THAT NAMES THE HOOK
    private static Throwable root(final Throwable thrown) {
        Throwable root = thrown;
        while (root.getCause() != null) root = root.getCause();
        return root;
    }
}
