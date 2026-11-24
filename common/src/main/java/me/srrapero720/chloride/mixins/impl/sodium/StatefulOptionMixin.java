package me.srrapero720.chloride.mixins.impl.sodium;

import me.srrapero720.chloride.impl.sodium.salty.SaltyOptions;
import me.srrapero720.chloride.forge.sodium.client.config.structure.StatefulOption;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Makes the options locked from the config refuse every change. Sodium only checks the enabled state in its
 * widgets, so a disabled option can still be reset to its default; every control and reset of every screen
 * ends in {@code modifyValue}, which is where a locked option is stopped.
 */
@Mixin(value = StatefulOption.class, remap = false)
public class StatefulOptionMixin {
    @Unique private boolean chloride$locked;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void chloride$resolveLock(final CallbackInfo ci) {
        this.chloride$locked = SaltyOptions.locked(((OptionAccessor) this).chloride$id());
    }

    @Inject(method = "modifyValue", at = @At("HEAD"), cancellable = true)
    private void chloride$refuseLocked(final Object value, final CallbackInfo ci) {
        if (this.chloride$locked) ci.cancel();
    }
}
