package me.srrapero720.chloride.mixins.impl.darkness;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import me.srrapero720.chloride.impl.Darkness;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.util.profiling.Profiler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 1.21.11 COMPUTES THE LIGHTMAP ON GPU (lightmap.fsh + LightmapInfo UBO), SO DARKNESS CAN'T TOUCH ITS PIXELS ANYMORE
// WHEN DARKNESS IS ON, Darkness.fillLightmap DOES THE SHADER MATH ON CPU AND THIS UPLOADS IT
@Mixin(Lightmap.class)
public abstract class LightTextureMixin {
    @Shadow @Final private GpuTexture texture;

    @Unique private NativeImage chloride$pixels;

    // RESOURCE PACKS THAT OVERRIDE lightmap.fsh ARE BYPASSED WHILE TRUE DARKNESS IS ON
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    public void inject$darkenedUpdate(final LightmapRenderState renderState, final CallbackInfo ci) {
        if (!Darkness.enabled) return;

        ci.cancel();
        if (!renderState.needsUpdate) return;

        Profiler.get().push("lightTex");

        // THE STATE ALREADY HOLDS THE LIGHTMAP INPUTS, FILLED BY THE GAME THROUGH THE SAME PATHS SHADER MODS AND ExtendedBrightnessMixin HOOK
        if (this.chloride$pixels == null) this.chloride$pixels = new NativeImage(16, 16, false);
        Darkness.fillLightmap(this.chloride$pixels, renderState.skyFactor, renderState.blockFactor, renderState.nightVisionEffectIntensity,
                renderState.darknessEffectScale, renderState.bossOverlayWorldDarkening, renderState.brightness, renderState.blockLightTint,
                renderState.skyLightColor, renderState.ambientColor, renderState.nightVisionColor);

        RenderSystem.getDevice().createCommandEncoder().writeToTexture(this.texture, this.chloride$pixels);
        Profiler.get().pop();
    }

    @Inject(method = "close", at = @At("TAIL"))
    public void inject$close(final CallbackInfo ci) {
        if (this.chloride$pixels != null) {
            this.chloride$pixels.close();
            this.chloride$pixels = null;
        }
    }
}