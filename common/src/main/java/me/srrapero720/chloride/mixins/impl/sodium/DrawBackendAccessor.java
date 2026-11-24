package me.srrapero720.chloride.mixins.impl.sodium;

import net.caffeinemc.mods.sodium.client.gpu.device.backend.DrawBackend;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets the graphics backend hotswap pick Sodium's draw backend again for the new device. */
@Mixin(DrawBackend.class)
public interface DrawBackendAccessor {
    @Mutable
    @Accessor("BACKEND")
    static void chloride$backend(final DrawBackend backend) {
        throw new AssertionError();
    }

    @Invoker("chooseBackend")
    static DrawBackend chloride$chooseBackend() {
        throw new AssertionError();
    }
}
