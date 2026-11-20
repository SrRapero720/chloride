package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LightTexture.class)
public class ExtendedBrightnessMixin {
    // SECOND Double.floatValue() OF THE METHOD IS THE GAMMA OPTION, THE FIRST ONE IS THE DARKNESS EFFECT SCALE.
    // VANILLA BLENDS EACH LIGHTMAP PIXEL TOWARDS A BRIGHTER CURVE BY THIS FACTOR WITHOUT CAPPING IT AT 1
    @ModifyExpressionValue(method = "updateLightTexture", at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 1))
    private float modify$gamma(final float original) {
        final int brightness = ChlorideConfig.world.brightness;
        return brightness > 100 ? brightness / 100.0F : original;
    }
}
