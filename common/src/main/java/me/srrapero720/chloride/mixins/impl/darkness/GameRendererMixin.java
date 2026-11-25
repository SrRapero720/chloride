package me.srrapero720.chloride.mixins.impl.darkness;

import me.srrapero720.chloride.impl.Darkness;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.GameRenderState;
import net.minecraft.util.profiling.Profiler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow @Final private LightmapRenderStateExtractor lightmapRenderStateExtractor;
    @Shadow @Final private GameRenderState gameRenderState;
    @Shadow @Final public Minecraft minecraft;

    // THE LIGHTMAP IS UPDATED BEFORE THE LEVEL RENDER NOW, SO THE LUMINANCE IS COMPUTED RIGHT BEFORE THAT UPDATE
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Lightmap;render(Lnet/minecraft/client/renderer/state/LightmapRenderState;)V"))
    private void inject$renderLevel(final CallbackInfo ci) {
        if (this.gameRenderState.lightmapRenderState.needsUpdate) {
            Profiler.get().push("darkenLightTexture");
            // THE GAME'S DELTA TRACKER IS THE ONE THE EXTRACT STEP BEFORE THIS RENDER USED
            Darkness.updateLuminance(this.minecraft.getDeltaTracker().getGameTimeDeltaTicks(), this.minecraft, (GameRenderer) (Object) this, this.lightmapRenderStateExtractor.blockLightFlicker);
            Profiler.get().pop();
        }
    }
}