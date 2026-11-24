package me.srrapero720.chloride.forge.mixins;

import me.jellysquid.mods.sodium.client.gui.options.OptionImpl;
import me.srrapero720.chloride.api.IOptionOverride;
import me.srrapero720.chloride.forge.sodium.client.config.ConfigManager;
import me.srrapero720.chloride.impl.sodium.salty.SaltyOptions;
import net.minecraft.resources.ResourceLocation;
import org.embeddedt.embeddium.client.gui.options.OptionIdentifier;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.BooleanSupplier;

/** Makes locked options refuse every change on Embeddium's own screen and lets an overlay of another mod own the enabled state. */
@Mixin(value = OptionImpl.class, remap = false, priority = 900)
public abstract class OptionImplMixin implements IOptionOverride {
    @Unique private boolean chloride$locked;
    @Unique @Nullable private BooleanSupplier chloride$enabled;

    @Shadow public abstract OptionIdentifier<?> getId();

    @Override
    public void chloride$enabled(final BooleanSupplier provider) {
        this.chloride$enabled = provider;
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void chloride$resolveLock(final CallbackInfo ci) {
        final ResourceLocation id = ConfigManager.id(this.getId());
        this.chloride$locked = id != null && SaltyOptions.locked(id);
    }

    @Inject(method = "setValue", at = @At("HEAD"), cancellable = true)
    private void chloride$refuseLocked(final Object value, final CallbackInfo ci) {
        // EVERY CONTROL OF EMBEDDIUM'S SCREEN WRITES THROUGH setValue, UNDO ONLY RELOADS THE BINDING
        if (this.chloride$locked) ci.cancel();
    }

    @Inject(method = "isAvailable", at = @At("HEAD"), cancellable = true)
    private void chloride$available(final CallbackInfoReturnable<Boolean> cir) {
        // OCULUS CANCELS AT HEAD TOO. MIXINS INJECT IN PRIORITY ORDER, SO THIS LOWER ONE RUNS FIRST AND A LOCK ALWAYS SHOWS
        if (this.chloride$locked) cir.setReturnValue(false);
        else if (this.chloride$enabled != null) cir.setReturnValue(this.chloride$enabled.getAsBoolean());
    }
}
