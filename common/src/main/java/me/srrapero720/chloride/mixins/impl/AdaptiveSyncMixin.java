package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.AdaptiveSync;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Window#updateVsync HANDS THE FLAG TO THE DEVICE, THE OPENGL BACKEND IS THE ONE THAT SETS THE SWAP INTERVAL
@Mixin(targets = "com.mojang.blaze3d.opengl.GlDevice")
public class AdaptiveSyncMixin {
    // SWAP INTERVAL -1 (EXT_swap_control_tear) TEARS INSTEAD OF STALLING WHEN A FRAME MISSES VBLANK
    @WrapOperation(method = "setVsync", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwSwapInterval(I)V", remap = false))
    private void chloride$adaptiveSync(final int interval, final Operation<Void> original) {
        GLFW.glfwSwapInterval(interval > 0 && ChlorideConfig.fullscreen.adaptiveSync && AdaptiveSync.supported() ? -1 : interval);
    }
}
