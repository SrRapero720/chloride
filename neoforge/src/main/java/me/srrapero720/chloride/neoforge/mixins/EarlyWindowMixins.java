package me.srrapero720.chloride.neoforge.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.GpuBackend;
import me.srrapero720.chloride.neoforge.EarlyWindow;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.loading.EarlyLoadingScreenController;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// THE WINDOW PATCH OF NEOFORGE ADOPTS THE OPENGL WINDOW OF THE FML EARLY LOADING SCREEN
public class EarlyWindowMixins {

    @Mixin(Minecraft.class)
    public static class FinishMixin {
        @Inject(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/client/loading/ClientModLoader;finish()V"))
        private void chloride$beforeModLoaderFinish(final CallbackInfo ci) {
            EarlyWindow.prepareClose();
        }
    }

    @Mixin(Window.class)
    public static class WindowMixin {
        @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/neoforged/fml/loading/EarlyLoadingScreenController;current()Lnet/neoforged/fml/loading/EarlyLoadingScreenController;"))
        private static EarlyLoadingScreenController chloride$earlyOnInit(final Operation<EarlyLoadingScreenController> original, @Local(argsOnly = true) final GpuBackend backend) {
            return EarlyWindow.current(backend, original::call);
        }

        @WrapOperation(method = "createGlfwWindow", at = @At(value = "INVOKE", target = "Lnet/neoforged/fml/loading/EarlyLoadingScreenController;current()Lnet/neoforged/fml/loading/EarlyLoadingScreenController;"))
        private static EarlyLoadingScreenController chloride$earlyOnCreate(final Operation<EarlyLoadingScreenController> original, @Local(argsOnly = true) final GpuBackend backend) {
            return EarlyWindow.current(backend, original::call);
        }

        @WrapOperation(method = "createGlfwWindow", at = @At(value = "INVOKE", target = "Lnet/neoforged/fml/loading/EarlyLoadingScreenController;takeOverGlfwWindow()J"))
        private static long chloride$adoptEarly(final EarlyLoadingScreenController early, final Operation<Long> original) {
            return EarlyWindow.adopt(original.call(early));
        }

        @WrapOperation(method = "close", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwDestroyWindow(J)V", remap = false))
        private void chloride$keepEarly(final long handle, final Operation<Void> original) {
            if (!EarlyWindow.keep(handle)) original.call(handle);
        }
    }
}
