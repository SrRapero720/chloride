package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.GpuSurface;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.AdaptiveSync;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Collection;

// THE GAME PICKS A PRESENT MODE FROM THE V-SYNC OPTION AND HANDS IT TO THE SURFACE OF THE ACTIVE BACKEND
public class AdaptiveSyncMixin {
    // THE OPENGL SURFACE TURNS THE PRESENT MODE INTO A SWAP INTERVAL
    @Mixin(targets = "com.mojang.blaze3d.opengl.GlSurface")
    public static class SwapIntervalMixin {
        // SWAP INTERVAL -1 (EXT_swap_control_tear) TEARS INSTEAD OF STALLING WHEN A FRAME MISSES VBLANK
        @WrapOperation(method = "configure", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwSwapInterval(I)V", remap = false))
        private void chloride$adaptiveSync(final int interval, final Operation<Void> original) {
            GLFW.glfwSwapInterval(interval > 0 && ChlorideConfig.fullscreen.adaptiveSync && AdaptiveSync.supported() ? -1 : interval);
        }
    }

    // VULKAN TAKES FIFO_RELAXED, WHICH IS ADAPTIVE V-SYNC, WHEREVER THE SURFACE OFFERS IT, SO PLAIN V-SYNC GETS FIFO BACK
    @Mixin(Minecraft.class)
    public static class PresentModeMixin {
        @WrapOperation(method = "renderFrame", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/GpuSurface$PresentMode;getSupportedVsyncMode(Ljava/util/Collection;Z)Lcom/mojang/blaze3d/systems/GpuSurface$PresentMode;"))
        private GpuSurface.PresentMode chloride$strictVsync(final Collection<GpuSurface.PresentMode> supported, final boolean vsync, final Operation<GpuSurface.PresentMode> original) {
            final GpuSurface.PresentMode mode = original.call(supported, vsync);
            return mode == GpuSurface.PresentMode.FIFO_RELAXED && !ChlorideConfig.fullscreen.adaptiveSync ? GpuSurface.PresentMode.FIFO : mode;
        }
    }
}
