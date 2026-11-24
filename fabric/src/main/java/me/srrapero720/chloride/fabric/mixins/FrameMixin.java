package me.srrapero720.chloride.fabric.mixins;

import me.srrapero720.chloride.impl.GraphicsEngine;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// STANDS IN FOR THE FlipFrameEvent OF NEOFORGE
@Mixin(Minecraft.class)
public class FrameMixin {
    @Inject(method = "runTick", at = @At("TAIL"))
    private void chloride$onFrame(final boolean advanceGameTime, final CallbackInfo ci) {
        GraphicsEngine.onFrame();
    }
}
