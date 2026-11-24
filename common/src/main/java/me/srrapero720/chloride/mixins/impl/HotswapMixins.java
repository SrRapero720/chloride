package me.srrapero720.chloride.mixins.impl;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.shaders.GpuDebugOptions;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import me.srrapero720.chloride.impl.GraphicsEngine;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ArrayListDeque;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// WHAT THE GRAPHICS HOTSWAP RESETS OR KEEPS FROM THE BOOT
public class HotswapMixins {

    @Mixin(RenderSystem.class)
    public interface RenderSystemAccessor {
        @Accessor("DEVICE")
        static void chloride$device(final GpuDevice device) {
            throw new AssertionError();
        }

        @Accessor("projectionMatrixBuffer")
        static void chloride$projectionMatrixBuffer(final GpuBufferSlice slice) {
            throw new AssertionError();
        }

        @Accessor("savedProjectionMatrixBuffer")
        static void chloride$savedProjectionMatrixBuffer(final GpuBufferSlice slice) {
            throw new AssertionError();
        }

        @Accessor("shaderFog")
        static void chloride$shaderFog(final GpuBufferSlice slice) {
            throw new AssertionError();
        }

        @Accessor("shaderLightDirections")
        static void chloride$shaderLightDirections(final GpuBufferSlice slice) {
            throw new AssertionError();
        }

        @Accessor("globalSettingsUniform")
        static void chloride$globalSettingsUniform(final GpuBuffer buffer) {
            throw new AssertionError();
        }

        @Accessor("sharedSequential")
        static RenderSystem.AutoStorageIndexBuffer chloride$sharedSequential() {
            throw new AssertionError();
        }

        @Accessor("sharedSequentialQuad")
        static RenderSystem.AutoStorageIndexBuffer chloride$sharedSequentialQuad() {
            throw new AssertionError();
        }

        @Accessor("sharedSequentialLines")
        static RenderSystem.AutoStorageIndexBuffer chloride$sharedSequentialLines() {
            throw new AssertionError();
        }

        @Accessor("PENDING_FENCES")
        static ArrayListDeque<?> chloride$pendingFences() {
            throw new AssertionError();
        }
    }

    @Mixin(RenderSystem.AutoStorageIndexBuffer.class)
    public interface AutoIndexBufferAccessor {
        @Accessor("buffer")
        void chloride$buffer(final GpuBuffer buffer);

        @Accessor("indexCount")
        void chloride$indexCount(final int indexCount);
    }

    // THE BOOT BUILDS THEM FROM LAUNCH ARGUMENTS AND LOADER SETTINGS THE GAME KEEPS NOWHERE ELSE
    @Mixin(Minecraft.class)
    public static class DebugOptionsMixin {
        @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/GpuBackend;createDevice(JLcom/mojang/blaze3d/shaders/ShaderSource;Lcom/mojang/blaze3d/shaders/GpuDebugOptions;Ljava/lang/Runnable;)Lcom/mojang/blaze3d/systems/GpuDevice;"), index = 2)
        private static GpuDebugOptions chloride$keepDebugOptions(final GpuDebugOptions options) {
            GraphicsEngine.debugOptions(options);
            return options;
        }
    }
}
