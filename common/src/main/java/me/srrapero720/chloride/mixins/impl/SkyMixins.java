package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexBuffer;
import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.CubicSampler;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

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

    @Mixin(GameRenderer.class)
    public static class DepthFarMixin {
        @Unique private static final float MIN_SKY_DEPTH = 2048.0F;

        @ModifyReturnValue(method = "getDepthFar", at = @At("RETURN"))
        private float inject$farSkybox(final float original) {
            return ChlorideConfig.world.farSkybox && original < MIN_SKY_DEPTH ? MIN_SKY_DEPTH : original;
        }
    }

    @Mixin(LevelRenderer.class)
    public static class RenderMixin {
        // SKY DOME (0) AND DARK PLANE UNDER THE HORIZON (2), THE STARS (1) GO THROUGH THEIR BRIGHTNESS
        @WrapWithCondition(method = "renderSky", require = 2, at = {
                @At(value = "INVOKE", ordinal = 0, target = "Lcom/mojang/blaze3d/vertex/VertexBuffer;drawWithShader(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lnet/minecraft/client/renderer/ShaderInstance;)V"),
                @At(value = "INVOKE", ordinal = 2, target = "Lcom/mojang/blaze3d/vertex/VertexBuffer;drawWithShader(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lnet/minecraft/client/renderer/ShaderInstance;)V")
        })
        private boolean wrap$drawDome(final VertexBuffer buffer, final Matrix4f pose, final Matrix4f projection, final ShaderInstance shader) {
            return ChlorideConfig.world.sky.dome;
        }

        // A SKIPPED MESH STILL HAS TO BE RELEASED, IT HOLDS A SLICE OF THE SHARED TESSELATOR BUFFER
        @WrapOperation(method = "renderSky", at = @At(value = "INVOKE", ordinal = 0, target = "Lcom/mojang/blaze3d/vertex/BufferUploader;drawWithShader(Lcom/mojang/blaze3d/vertex/BufferBuilder$RenderedBuffer;)V"))
        private void wrap$drawSunrise(final BufferBuilder.RenderedBuffer mesh, final Operation<Void> original) {
            if (ChlorideConfig.world.sky.dome) original.call(mesh);
            else mesh.release();
        }

        @WrapOperation(method = "renderSky", at = @At(value = "INVOKE", ordinal = 1, target = "Lcom/mojang/blaze3d/vertex/BufferUploader;drawWithShader(Lcom/mojang/blaze3d/vertex/BufferBuilder$RenderedBuffer;)V"))
        private void wrap$drawSun(final BufferBuilder.RenderedBuffer mesh, final Operation<Void> original) {
            if (ChlorideConfig.world.sky.sun) original.call(mesh);
            else mesh.release();
        }

        @WrapOperation(method = "renderSky", at = @At(value = "INVOKE", ordinal = 2, target = "Lcom/mojang/blaze3d/vertex/BufferUploader;drawWithShader(Lcom/mojang/blaze3d/vertex/BufferBuilder$RenderedBuffer;)V"))
        private void wrap$drawMoon(final BufferBuilder.RenderedBuffer mesh, final Operation<Void> original) {
            if (ChlorideConfig.world.sky.moon) original.call(mesh);
            else mesh.release();
        }

        @ModifyExpressionValue(method = "renderSky", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getStarBrightness(F)F"))
        private float modify$starBrightness(final float original) {
            return ChlorideConfig.world.sky.stars ? original : 0.0F;
        }
    }

    @Mixin(ClientLevel.class)
    public static class ColorMixin {
        // SKY COLOR OF THE PLAINS, THE ONE MOST OVERWORLD BIOMES ARE CLOSE TO
        @Unique private static final Vec3 chloride$SKY_COLOR = Vec3.fromRGB24(0x78_A7_FF);

        @WrapOperation(method = "getSkyColor", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/CubicSampler;gaussianSampleVec3(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/util/CubicSampler$Vec3Fetcher;)Lnet/minecraft/world/phys/Vec3;"))
        private Vec3 wrap$sampleSkyColor(final Vec3 position, final CubicSampler.Vec3Fetcher fetcher, final Operation<Vec3> original) {
            return ChlorideConfig.world.sky.biomeColors ? original.call(position, fetcher) : chloride$SKY_COLOR;
        }
    }
}
