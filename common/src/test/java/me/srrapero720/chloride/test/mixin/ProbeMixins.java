package me.srrapero720.chloride.test.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import me.srrapero720.chloride.impl.Darkness;
import me.srrapero720.chloride.test.Probes;
import net.irisshaders.iris.Iris;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.debugchart.ProfilerPieChart;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.util.profiling.ProfileResults;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.ByteBuffer;

// MEASURING POINTS OF THE TESTS, EACH ONE AWAY FROM THE HOOK IT MEASURES SO A BROKEN HOOK CANNOT HIDE ITSELF
public class ProbeMixins {

    @Mixin(FogRenderer.class)
    public static class FogMixin {

        // WHAT THE TERRAIN SHADER RECEIVES ONCE THE GAME AND EVERY MOD HAD THEIR SAY. IT FADES OVER TWO RANGES, A SPHERE
        // AND A CYLINDER, AND THE NEARER ONE IS THE FOG THE PLAYER SEES
        @Inject(method = "updateBuffer", at = @At("HEAD"))
        private void inject$fog(final ByteBuffer buffer, final int position, final Vector4f color, final float environmentalStart, final float environmentalEnd,
                                final float renderDistanceStart, final float renderDistanceEnd, final float skyEnd, final float cloudEnd, final CallbackInfo ci) {
            Probes.fogStart = Math.min(environmentalStart, renderDistanceStart);
            Probes.fogEnd = Math.min(environmentalEnd, renderDistanceEnd);
            Probes.fogs++;
        }
    }

    @Mixin(LevelRenderer.class)
    public static class EntitiesMixin {

        // THE GAME FORGETS THE ENTITIES OF A FRAME WHEN IT ENDS, SO THEIR COUNT IS TAKEN RIGHT BEFORE
        @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/state/LevelRenderState;reset()V"))
        private void inject$entities(final CallbackInfo ci) {
            Probes.entities = ((LevelRenderer) (Object) this).getEntityStatistics();
        }
    }

    @Mixin(Screen.class)
    public static class BackgroundMixin {

        @Inject(method = "renderBackground", at = @At("HEAD"))
        private void inject$background(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick, final CallbackInfo ci) {
            Probes.backgrounds++;
        }
    }

    @Mixin(ProfilerPieChart.class)
    public static class PieMixin {
        @Shadow private ProfileResults profilerPieChartResults;

        // THE CHART IS ASKED TO DRAW ON EVERY DEBUG SCREEN AND ONLY DOES IT WHILE IT HOLDS RESULTS
        @Inject(method = "render", at = @At("HEAD"))
        private void inject$pie(final GuiGraphics graphics, final CallbackInfo ci) {
            if (this.profilerPieChartResults != null) Probes.pies++;
        }
    }

    @Mixin(LightTexture.class)
    public static class LightmapMixin {

        // THE GAMMA THE LIGHTMAP SHADER RECEIVES, THE SEVENTH FLOAT OF ITS UNIFORM BLOCK
        @ModifyArg(method = "updateLightTexture", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/buffers/Std140Builder;putFloat(F)Lcom/mojang/blaze3d/buffers/Std140Builder;", ordinal = 6))
        private float modify$gamma(final float gamma) {
            Probes.gamma = gamma;
            return gamma;
        }
    }

    @Mixin(Darkness.class)
    public static class DarknessMixin {

        // THE GAMMA OF THE LIGHTMAP TRUE DARKNESS BUILDS ON THE CPU IN PLACE OF THE SHADER
        @Inject(method = "fillLightmap", at = @At("HEAD"))
        private static void inject$gamma(final NativeImage pixels, final float ambientLight, final float skyFactor, final float blockFactor, final float nightVision,
                                         final float darknessScale, final float darkenWorld, final float brightness, final int skyLightColor, final Vector3fc ambientColor,
                                         final CallbackInfo ci) {
            Probes.gamma = brightness;
        }
    }

    // ONLY WHERE IRIS IS INSTALLED (Audit)
    @Mixin(Iris.class)
    public static class IrisMixin {

        @Inject(method = "reload", at = @At("HEAD"))
        private static void inject$reload(final CallbackInfo ci) {
            Probes.irisReloads++;
        }
    }
}
