package me.srrapero720.chloride.test.mixin;

import me.srrapero720.chloride.test.Decoy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// A HOOK THAT MATCHES NOTHING ON PURPOSE: THE AUDIT IS ONLY TRUSTED WHILE THIS ONE KEEPS ITS TARGET FROM LOADING
@Mixin(Decoy.class)
public class CanaryMixin {

    @Inject(method = "touch", at = @At(value = "INVOKE", target = "Lme/srrapero720/chloride/test/Decoy;absent()V"))
    private static void inject$canary(final CallbackInfo ci) {}
}
