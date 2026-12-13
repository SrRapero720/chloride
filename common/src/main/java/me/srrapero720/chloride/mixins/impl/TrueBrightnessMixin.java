package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LightmapRenderStateExtractor.class)
public class TrueBrightnessMixin {
    // FIRST Double.floatValue() OF THE METHOD IS THE GAMMA OPTION, THE SECOND ONE IS THE DARKNESS EFFECT SCALE
    @ModifyExpressionValue(method = "extract", at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 0))
    private float modify$gamma(final float original) {
        return ChlorideConfig.world.trueBrightness.gamma(original);
    }
}
