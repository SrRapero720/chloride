package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.Weather;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

public class WeatherMixins {
    // ONLY THE VISUAL READS OF THE RAIN AND THUNDER LEVELS ARE ZEROED. THE LEVELS THEMSELVES STAY, THE CLIENT
    // ALSO USES THEM FOR GAMEPLAY PREDICTION (RIPTIDE, FOR ONE)
    @Mixin(ClientLevel.class)
    public static class LevelMixin {
        @ModifyExpressionValue(method = {"getSkyDarken", "getSkyColor", "getCloudColor"}, require = 6, at = {
                @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F"),
                @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getThunderLevel(F)F")
        })
        private float modify$weatherLevel(final float original) {
            return Weather.darkens() ? original : 0.0F;
        }

        @ModifyReturnValue(method = "getSkyFlashTime", at = @At("RETURN"))
        private int modify$skyFlashTime(final int original) {
            return Weather.flashes() ? original : 0;
        }
    }

    @Mixin(LevelRenderer.class)
    public static class RendererMixin {
        // RAIN FADES THE SUN, THE MOON AND THE STARS
        @ModifyExpressionValue(method = "renderSky", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F"))
        private float modify$skyRainLevel(final float original) {
            return Weather.darkens() ? original : 0.0F;
        }

        @WrapWithCondition(method = "tickRain", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
        private boolean wrap$addRainSplash(final ClientLevel level, final ParticleOptions particle, final double x, final double y, final double z, final double xSpeed, final double ySpeed, final double zSpeed) {
            return ChlorideConfig.particles.rainDrops;
        }

        @WrapWithCondition(method = "tickRain", require = 2, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;playLocalSound(Lnet/minecraft/core/BlockPos;Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"))
        private boolean wrap$playRainSound(final ClientLevel level, final BlockPos pos, final SoundEvent sound, final SoundSource source, final float volume, final float pitch, final boolean distanceDelay) {
            return Weather.sounds();
        }
    }
}
