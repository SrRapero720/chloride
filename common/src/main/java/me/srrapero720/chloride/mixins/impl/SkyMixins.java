package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.util.ARGB;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeLayer;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public class SkyMixins {
    @Mixin(ClientLevel.ClientLevelData.class)
    public static class HorizonMixin {
        // 63 = vanilla sentinel: keeps the original value so superflat worlds (min build height) stay untouched
        @Unique private static final double VANILLA_HORIZON = 63.0d;

        @ModifyReturnValue(method = "getHorizonHeight", at = @At("RETURN"))
        private double inject$lowerVoidHorizon(final double original) {
            final double horizon = ChlorideConfig.world.lowerVoidHorizon;
            return horizon == VANILLA_HORIZON ? original : horizon;
        }
    }

    @Mixin(Camera.class)
    public static class DepthFarMixin {
        @Unique private static final float MIN_SKY_DEPTH = 2048.0F;

        // THE FAR PLANE OF THE PROJECTION AND OF THE CULLING FRUSTUM, SET ON EVERY CAMERA UPDATE
        @ModifyExpressionValue(method = "update", at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(FF)F"))
        private float inject$farSkybox(final float original) {
            return ChlorideConfig.world.farSkybox && original < MIN_SKY_DEPTH ? MIN_SKY_DEPTH : original;
        }
    }

    @Mixin(SkyRenderer.class)
    public static class RenderMixin {
        // SKY DOME AND DARK PLANE UNDER THE HORIZON
        @Inject(method = {"renderSkyDisc", "renderDarkDisc"}, require = 2, at = @At("HEAD"), cancellable = true)
        private void wrap$drawDome(final CallbackInfo ci) {
            if (!ChlorideConfig.world.sky.dome) ci.cancel();
        }

        // THE SUNRISE FAN BELONGS TO THE DOME
        @Inject(method = "renderSunriseAndSunset", at = @At("HEAD"), cancellable = true)
        private void wrap$drawSunrise(final CallbackInfo ci) {
            if (!ChlorideConfig.world.sky.dome) ci.cancel();
        }

        @Inject(method = "renderSun", at = @At("HEAD"), cancellable = true)
        private void wrap$drawSun(final CallbackInfo ci) {
            if (!ChlorideConfig.world.sky.sun) ci.cancel();
        }

        @Inject(method = "renderMoon", at = @At("HEAD"), cancellable = true)
        private void wrap$drawMoon(final CallbackInfo ci) {
            if (!ChlorideConfig.world.sky.moon) ci.cancel();
        }

        // VANILLA ONLY DRAWS THE STARS WITH A BRIGHTNESS ABOVE 0
        @Inject(method = "renderStars", at = @At("HEAD"), cancellable = true)
        private void modify$starBrightness(final CallbackInfo ci) {
            if (!ChlorideConfig.world.sky.stars) ci.cancel();
        }
    }

    // THE BIOMES REACH THE SKY COLOR AS A POSITIONAL LAYER OF ITS ATTRIBUTE, ONE PER ATTRIBUTE THE BIOMES DEFINE
    @Mixin(EnvironmentAttributeSystem.class)
    public static class ColorMixin {
        // SKY COLOR OF THE PLAINS, THE ONE MOST OVERWORLD BIOMES ARE CLOSE TO
        @Unique private static final Vector3fc chloride$SKY_COLOR = ARGB.vector3fFromRGB24(0x78_A7_FF);

        @SuppressWarnings("unchecked")
        @WrapOperation(method = "addBiomeLayerForAttribute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/attribute/EnvironmentAttributeSystem$Builder;addPositionalLayer(Lnet/minecraft/world/attribute/EnvironmentAttribute;Lnet/minecraft/world/attribute/EnvironmentAttributeLayer$Positional;)Lnet/minecraft/world/attribute/EnvironmentAttributeSystem$Builder;"))
        private static <V> EnvironmentAttributeSystem.Builder wrap$sampleSkyColor(final EnvironmentAttributeSystem.Builder builder, final EnvironmentAttribute<V> attribute, final EnvironmentAttributeLayer.Positional<V> layer, final Operation<EnvironmentAttributeSystem.Builder> original) {
            if (attribute != EnvironmentAttributes.SKY_COLOR) return original.call(builder, attribute, layer);
            final EnvironmentAttributeLayer.Positional<Vector3fc> biomes = (EnvironmentAttributeLayer.Positional<Vector3fc>) layer;
            final EnvironmentAttributeLayer.Positional<Vector3fc> sky = (value, pos, interpolator) -> ChlorideConfig.world.sky.biomeColors ? biomes.applyPositional(value, pos, interpolator) : chloride$SKY_COLOR;
            return original.call(builder, attribute, sky);
        }
    }
}
