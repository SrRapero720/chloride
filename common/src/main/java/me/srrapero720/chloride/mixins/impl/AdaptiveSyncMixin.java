package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.device.GpuSurface;
import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDLVideo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Collection;

// THE GAME PICKS A PRESENT MODE FROM THE V-SYNC OPTION AND HANDS IT TO THE SURFACE OF THE ACTIVE BACKEND
public class AdaptiveSyncMixin {
    // THE OPENGL SURFACE TURNS THE PRESENT MODE INTO A SWAP INTERVAL
    @Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlSurface")
    public static class SwapIntervalMixin {
        // SWAP INTERVAL -1 (EXT_swap_control_tear) TEARS INSTEAD OF STALLING WHEN A FRAME MISSES VBLANK
        // SDL REFUSES IT WITHOUT THE EXTENSION AND THE PLAIN INTERVAL APPLIES INSTEAD
        @WrapOperation(method = "configure", at = @At(value = "INVOKE", target = "Lorg/lwjgl/sdl/SDLVideo;SDL_GL_SetSwapInterval(I)Z", remap = false))
        private boolean chloride$adaptiveSync(final int interval, final Operation<Boolean> original) {
            if (interval > 0 && ChlorideConfig.fullscreen.adaptiveSync && SDLVideo.SDL_GL_SetSwapInterval(-1)) return true;
            return original.call(interval);
        }
    }

    // VULKAN HAS ADAPTIVE V-SYNC AS THE FIFO_RELAXED PRESENT MODE
    // THE GAME NEVER PICKS IT ON ITS OWN
    @Mixin(Minecraft.class)
    public static class PresentModeMixin {
        @WrapOperation(method = "renderFrame", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/device/GpuSurface$PresentMode;getSupportedVsyncMode(Ljava/util/Collection;Z)Lcom/mojang/renderpearl/api/device/GpuSurface$PresentMode;"))
        private GpuSurface.PresentMode chloride$relaxedVsync(final Collection<GpuSurface.PresentMode> supported, final boolean vsync, final Operation<GpuSurface.PresentMode> original) {
            final GpuSurface.PresentMode mode = original.call(supported, vsync);
            return vsync && ChlorideConfig.fullscreen.adaptiveSync && supported.contains(GpuSurface.PresentMode.FIFO_RELAXED) ? GpuSurface.PresentMode.FIFO_RELAXED : mode;
        }
    }
}
