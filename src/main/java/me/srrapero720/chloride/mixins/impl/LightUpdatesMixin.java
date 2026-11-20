package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.level.lighting.LevelLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelRenderer.class)
public class LightUpdatesMixin {
    // ONLY THE CLIENT CALL IS SKIPPED, THE ENGINE CLASS IS SHARED WITH THE INTEGRATED SERVER.
    // LIGHT DATA FROM THE SERVER IS STILL TAKEN IN, THE PENDING WORK WAITS INSIDE THE ENGINE UNTIL RE-ENABLED
    @WrapOperation(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/lighting/LevelLightEngine;runLightUpdates()I"))
    private int wrap$runLightUpdates(final LevelLightEngine engine, final Operation<Integer> original) {
        return ChlorideConfig.world.lightUpdates ? original.call(engine) : 0;
    }
}
