package me.srrapero720.chloride.impl.sodium;

import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.forge.sodium.api.config.StorageEventHandler;
import me.srrapero720.chloride.forge.sodium.api.config.option.ControlValueFormatter;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.Locale;
import java.util.function.Function;

/** Pieces the option pages share: the mod logo, the storage handlers, the flags and the value formatters. */
public final class SodiumFeatures {
    public static final ResourceLocation LOGO = ResourceLocation.fromNamespaceAndPath(Chloride.ID, "textures/gui/logo.png");

    // STORAGE
    public static final StorageEventHandler STORAGE = ChlorideConfig::write;
    public static final StorageEventHandler VANILLA_STORAGE = () -> Minecraft.getInstance().options.save();
    public static final StorageEventHandler SALTY_STORAGE = () -> { STORAGE.afterSave(); VANILLA_STORAGE.afterSave(); }; // OPTIONS KEPT IN THE CONFIG AND IN options.txt

    // FLAGS
    // RAISED BY THE OPTIONS OF THE SHADER PACK PAGE. NOT IN IrisShaders, SO NAMING IT NEVER LOADS A CLASS THAT LINKS IRIS
    public static final ResourceLocation IRIS_RELOAD = Chloride.id("irisReload");

    // FORMATTERS
    public static final ControlValueFormatter VOID_HORIZON = v -> v == 63.0f ? Component.translatable("chloride.world.void_horizon.vanilla") : Component.literal(String.valueOf(v));
    public static final ControlValueFormatter NUMBER = v -> Component.literal(String.valueOf(v));
    public static final ControlValueFormatter PERCENT = v -> Component.literal(v + "%");
    public static final ControlValueFormatter BLOCKS = v -> Component.literal(v + " blocks");

    private SodiumFeatures() {}

    /** Creates a formatter that writes {@code suffix} right after the value. */
    public static ControlValueFormatter suffix(final String suffix) {
        return v -> Component.literal(v + suffix);
    }

    /** Creates the name provider of an enum option, whose constants are translated as {@code translation.<lower case name>}. */
    public static <E extends Enum<E>> Function<E, Component> enumNames(final String translation) {
        return e -> Component.translatable(translation + "." + e.name().toLowerCase(Locale.ROOT));
    }
}
