package me.srrapero720.chloride.forge.mixins;

import me.srrapero720.chloride.api.ISteadyDebug;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets the steady debug screen decide in Forge's own F3 overlay, whose {@code update} raycasts the targets. */
@Mixin(targets = "net.minecraftforge.client.gui.overlay.ForgeGui$ForgeDebugScreenOverlay", remap = false)
public class ForgeDebugOverlayMixin {
    @Inject(method = "update", at = @At("HEAD"), cancellable = true)
    private void chloride$steady(final CallbackInfo ci) {
        // THE VANILLA render ONLY DRAWS THE FRAME CHART HERE, AND A SKIPPED UPDATE KEEPS THE PREVIOUS TARGETS
        if (!((ISteadyDebug) this).chloride$schedule()) ci.cancel();
    }
}
