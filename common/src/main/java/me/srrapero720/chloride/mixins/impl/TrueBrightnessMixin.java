package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LightTexture.class)
public class TrueBrightnessMixin {
    // SECOND Double.floatValue() OF THE METHOD IS THE GAMMA OPTION, THE FIRST ONE IS THE DARKNESS EFFECT SCALE
    @ModifyExpressionValue(method = "updateLightTexture", at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 1))
    private float modify$gamma(final float original) {
        return ChlorideConfig.world.trueBrightness.gamma(original);
    }
}
