package me.srrapero720.chloride.test.mixin;

import me.srrapero720.chloride.test.Probes;
import net.irisshaders.iris.Iris;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.debugchart.ProfilerPieChart;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.util.profiling.ProfileResults;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.ByteBuffer;

// MEASURING POINTS OF THE TESTS, EACH ONE AWAY FROM THE HOOK IT MEASURES SO A BROKEN HOOK CANNOT HIDE ITSELF
public class ProbeMixins {

    @Mixin(FogRenderer.class)
    public static class FogMixin {

        // WHAT THE TERRAIN SHADER RECEIVES ONCE THE GAME AND EVERY MOD HAD THEIR SAY. IT FADES OVER TWO RANGES, A SPHERE
        // AND A CYLINDER, AND THE NEARER ONE IS THE FOG THE PLAYER SEES
        @Inject(method = "updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V", at = @At("HEAD"))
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
        @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/state/level/LevelRenderState;reset()V"))
        private void inject$entities(final CallbackInfo ci) {
            Probes.entities = ((LevelRenderer) (Object) this).getEntityStatistics();
        }
    }

    @Mixin(Screen.class)
    public static class BackgroundMixin {

        @Inject(method = "extractBackground", at = @At("HEAD"))
        private void inject$background(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTick, final CallbackInfo ci) {
            Probes.backgrounds++;
        }
    }

    @Mixin(ProfilerPieChart.class)
    public static class PieMixin {
        @Shadow private ProfileResults profilerPieChartResults;

        // THE CHART IS ASKED TO DRAW ON EVERY DEBUG SCREEN AND ONLY DOES IT WHILE IT HOLDS RESULTS
        @Inject(method = "extractRenderState", at = @At("HEAD"))
        private void inject$pie(final GuiGraphicsExtractor graphics, final CallbackInfo ci) {
            if (this.profilerPieChartResults != null) Probes.pies++;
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
