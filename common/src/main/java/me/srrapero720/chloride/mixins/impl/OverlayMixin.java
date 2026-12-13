package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.systems.TimerQuery;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.Overlay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.profiling.metrics.profiling.MetricsRecorder;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class OverlayMixin {
    @Shadow private static int fps;
    @Shadow public ClientLevel level;
    @Shadow private double gpuUtilization;

    @Unique private double chloride$gpuUsage = 0;
    @Unique private TimerQuery chloride$timing; // THE GPU TIMER OF THIS FRAME UNTIL ITS END IS WRITTEN

    @Redirect(method = "renderFrame", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/profiling/metrics/profiling/MetricsRecorder;isRecording()Z"))
    private boolean redirect$renderDebug(final MetricsRecorder instance) {
        return this.level == null ? instance.isRecording() : ChlorideConfig.overlay.fps.systemDetails.gpu() || instance.isRecording();
    }

    @Redirect(method = "renderFrame", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;gpuUtilization:D", opcode = Opcodes.PUTFIELD))
    private void redirect$assign(final Minecraft instance, final double value) {
        this.chloride$gpuUsage = value;
    }

    // ONCE PER SECOND, WHERE VANILLA PUBLISHES THE FPS. IT NO LONGER BUILDS A DEBUG STRING THERE, SO NOTHING IS LEFT TO SKIP
    @Inject(method = "renderFrame", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;fps:I", opcode = Opcodes.PUTSTATIC, shift = At.Shift.AFTER))
    private void inject$getGPU(final boolean pRenderLevel, final CallbackInfo ci) {
        this.gpuUtilization = this.chloride$gpuUsage;
        Overlay.pushAvgFps(fps);
    }

    @WrapOperation(method = "renderFrame", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/TimerQuery;beginProfile()V"))
    private void wrap$beginGpuTimer(final TimerQuery timer, final Operation<Void> original) {
        original.call(timer);
        this.chloride$timing = timer;
    }

    // VULKAN WAITS FOR THE NEXT IMAGE OF THE WINDOW BEFORE THIS COPY. VANILLA ENDS THE TIMER AFTER IT, SO V-SYNC READ AS 100% GPU
    @Inject(method = "renderFrame", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/device/GpuSurface;blitFromTexture(Lcom/mojang/renderpearl/api/commands/CommandEncoder;Lcom/mojang/renderpearl/api/textures/GpuTextureView;)V"))
    private void inject$endGpuTimer(final boolean pRenderLevel, final CallbackInfo ci) {
        if (this.chloride$timing == null) return;
        this.chloride$timing.endProfile();
        this.chloride$timing = null;
    }

    // ONLY ENDS A TIMER THE COPY DID NOT, A FRAME WITHOUT A WINDOW IMAGE SKIPS THE COPY
    @WrapWithCondition(method = "renderFrame", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/TimerQuery;endProfile()V"))
    private boolean wrap$endGpuTimer(final TimerQuery timer) {
        final boolean open = this.chloride$timing != null;
        this.chloride$timing = null;
        return open;
    }
}
