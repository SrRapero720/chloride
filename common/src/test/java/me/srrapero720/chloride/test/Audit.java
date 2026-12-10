package me.srrapero720.chloride.test;

import me.srrapero720.chloride.Chloride;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfig;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import sun.misc.Unsafe;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Makes a hook of the mod that matches nothing fail while the tests run: the class it targets refuses to load. */
public final class Audit implements IMixinConfigPlugin {
    // THE MIXIN CONFIGS OF THE MOD SET NO defaultRequire, SO A DEAD HOOK IS SILENT IN A NORMAL GAME. THIS PLUGIN OF
    // THE TEST CONFIG RAISES IT TO 1 IN MEMORY, THE SHIPPED FILES ARE NEVER EDITED
    // THE CONFIG OBJECTS OF THE MOD AND OF ITS TESTS, AS MIXIN HOLDS THEM
    private static final List<IMixinConfig> CONFIGS = new ArrayList<>();
    private static Unsafe unsafe;
    private static volatile String broken = "the plugin of the test mixin config was never loaded";

    /** Returns why the audit is not watching, or null when it is. */
    public static String broken() {
        return broken;
    }

    /** Returns the target classes Mixin is still waiting to transform, each with the config that targets it. A loaded class among them never got its mixins. */
    public static Map<String, String> unapplied() throws ReflectiveOperationException {
        final Map<String, String> unapplied = new HashMap<>();
        for (final IMixinConfig config: CONFIGS) {
            final Object targets = unsafe.getObject(config, unsafe.objectFieldOffset(config.getClass().getDeclaredField("unhandledTargets")));
            for (final Object target: List.copyOf((Set<?>) targets)) unapplied.put((String) target, config.getName());
        }
        return unapplied;
    }

    /** Returns the {@code defaultRequire} each watched config holds right now, by config name. The audit only sees a config that holds 1. */
    public static Map<String, Integer> requires() throws ReflectiveOperationException {
        final Map<String, Integer> requires = new HashMap<>();
        for (final IMixinConfig config: CONFIGS) {
            final Object injectors = unsafe.getObject(config, unsafe.objectFieldOffset(config.getClass().getDeclaredField("injectorOptions")));
            requires.put(config.getName(), unsafe.getInt(injectors, unsafe.objectFieldOffset(injectors.getClass().getDeclaredField("defaultRequireValue"))));
        }
        return requires;
    }

    /** Returns the watched configs that would still skip a failed mixin instead of refusing its class. */
    public static List<String> lenient() {
        final List<String> lenient = new ArrayList<>();
        for (final IMixinConfig config: CONFIGS) if (!config.isRequired()) lenient.add(config.getName());
        return lenient;
    }

    @Override
    public void onLoad(final String mixinPackage) {
        if (System.getProperty(Protocol.DIR) == null) {
            broken = "no farm launched this game";
            return;
        }
        try {
            // MIXIN KEEPS THESE CLASSES IN A PACKAGE ITS MODULE OPENS TO NOBODY, SO PLAIN REFLECTION CANNOT REACH THEM
            final Field theUnsafe = Unsafe.class.getDeclaredField("theUnsafe");
            theUnsafe.setAccessible(true);
            unsafe = (Unsafe) theUnsafe.get(null);
            final Class<?> handle = Class.forName("org.spongepowered.asm.mixin.transformer.Config");
            final Field all = handle.getDeclaredField("allConfigs");
            final Field held = handle.getDeclaredField("config");
            for (final Map.Entry<?, ?> entry: ((Map<?, ?>) unsafe.getObject(unsafe.staticFieldBase(all), unsafe.staticFieldOffset(all))).entrySet()) {
                if (!((String) entry.getKey()).startsWith(Protocol.CONFIGS)) continue;
                final Object config = unsafe.getObject(entry.getValue(), unsafe.objectFieldOffset(held));
                final Object injectors = unsafe.getObject(config, unsafe.objectFieldOffset(config.getClass().getDeclaredField("injectorOptions")));
                unsafe.putInt(injectors, unsafe.objectFieldOffset(injectors.getClass().getDeclaredField("defaultRequireValue")), 1);
                // THE CONFIG OF THE OPTIONAL MODS SKIPS A FAILED MIXIN IN A NORMAL GAME, HERE IT REFUSES THE CLASS LIKE THE REST
                unsafe.putBoolean(config, unsafe.objectFieldOffset(config.getClass().getDeclaredField("required")), true);
                CONFIGS.add((IMixinConfig) config);
            }
            broken = CONFIGS.isEmpty() ? "Mixin lists no config of the mod" : null;
        } catch (final ReflectiveOperationException | RuntimeException e) {
            broken = e.toString();
        }
    }

    @Override public String getRefMapperConfig() { return null; }
    // THE PROBES OF AN OPTIONAL MOD TARGET CLASSES THAT ONLY EXIST WITH IT
    @Override public boolean shouldApplyMixin(final String targetClassName, final String mixinClassName) { return !mixinClassName.endsWith("$IrisMixin") || Chloride.installed("iris"); }
    @Override public void acceptTargets(final Set<String> myTargets, final Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(final String targetClassName, final ClassNode targetClass, final String mixinClassName, final IMixinInfo mixinInfo) {}
    @Override public void postApply(final String targetClassName, final ClassNode targetClass, final String mixinClassName, final IMixinInfo mixinInfo) {}
}
