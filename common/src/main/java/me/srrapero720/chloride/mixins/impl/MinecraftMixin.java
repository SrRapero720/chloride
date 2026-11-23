package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.srrapero720.chloride.Chloride;
import net.minecraft.client.Minecraft;
import net.minecraft.util.profiling.metrics.profiling.MetricsRecorder;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    // A FIELD INITIALIZER, SO IT RUNS BEFORE THE CONSTRUCTOR BODY CREATES THE OPTIONS AND THE WINDOW
    @WrapOperation(method = "<init>", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD, target = "Lnet/minecraft/client/Minecraft;metricsRecorder:Lnet/minecraft/util/profiling/metrics/profiling/MetricsRecorder;"))
    private void inject$init(final Minecraft instance, final MetricsRecorder value, final Operation<Void> original) {
        original.call(instance, value);
        Chloride.earlyLoad();
    }
}
