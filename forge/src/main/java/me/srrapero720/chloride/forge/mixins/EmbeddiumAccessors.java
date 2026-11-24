package me.srrapero720.chloride.forge.mixins;

import me.jellysquid.mods.sodium.client.gui.options.OptionImpl;
import me.jellysquid.mods.sodium.client.gui.options.binding.OptionBinding;
import me.jellysquid.mods.sodium.client.gui.options.control.ControlValueFormatter;
import me.jellysquid.mods.sodium.client.gui.options.control.CyclingControl;
import me.jellysquid.mods.sodium.client.gui.options.control.SliderControl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Private state of Embeddium's option model the settings screens read to describe an option. */
public final class EmbeddiumAccessors {
    private EmbeddiumAccessors() {}

    @Mixin(value = OptionImpl.class, remap = false)
    public interface OptionImplAccessor {
        /** Returns the applied value. The pending one is the public {@code getValue()}. */
        @Accessor("value")
        Object chloride$applied();

        @Accessor("binding")
        OptionBinding<Object, Object> chloride$binding();
    }

    @Mixin(value = SliderControl.class, remap = false)
    public interface SliderAccessor {
        @Accessor("min")
        int chloride$min();

        @Accessor("max")
        int chloride$max();

        @Accessor("interval")
        int chloride$step();

        @Accessor("mode")
        ControlValueFormatter chloride$formatter();
    }

    @Mixin(value = CyclingControl.class, remap = false)
    public interface CyclingAccessor {
        @Accessor("allowedValues")
        Enum<?>[] chloride$allowed();
    }
}
