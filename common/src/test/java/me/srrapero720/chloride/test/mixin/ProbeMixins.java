package me.srrapero720.chloride.test.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import me.srrapero720.chloride.test.Probes;
import net.irisshaders.iris.Iris;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.profiling.ProfileResults;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// MEASURING POINTS OF THE TESTS, EACH ONE AWAY FROM THE HOOK IT MEASURES SO A BROKEN HOOK CANNOT HIDE ITSELF
public class ProbeMixins {

    @Mixin(FogRenderer.class)
    public static class FogMixin {

        // WHAT THE TERRAIN SHADER RECEIVES ONCE THE GAME AND EVERY MOD HAD THEIR SAY
        @Inject(method = "setupFog", at = @At("TAIL"))
        private static void inject$fog(final Camera camera, final FogRenderer.FogMode mode, final float distance, final boolean thick, final float partialTick, final CallbackInfo ci) {
            if (mode != FogRenderer.FogMode.FOG_TERRAIN) return;
            Probes.fogStart = RenderSystem.getShaderFogStart();
            Probes.fogEnd = RenderSystem.getShaderFogEnd();
            Probes.fogs++;
        }
    }

    @Mixin(Screen.class)
    public static class BackgroundMixin {

        @Inject(method = "renderBackground", at = @At("HEAD"))
        private void inject$background(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick, final CallbackInfo ci) {
            Probes.backgrounds++;
        }
    }

    @Mixin(Minecraft.class)
    public static class PieMixin {

        @Inject(method = "renderFpsMeter", at = @At("HEAD"))
        private void inject$pie(final GuiGraphics graphics, final ProfileResults results, final CallbackInfo ci) {
            Probes.pies++;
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
