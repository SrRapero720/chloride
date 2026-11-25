package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.Weather;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.WeatherAttributes;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

public class WeatherMixins {
    // ONLY THE VISUAL READS OF THE RAIN AND THUNDER LEVELS ARE ZEROED. THE LEVELS THEMSELVES STAY, THE CLIENT
    // ALSO USES THEM FOR GAMEPLAY PREDICTION (RIPTIDE, FOR ONE)
    @Mixin(ClientLevel.class)
    public static class LevelMixin {
        @ModifyReturnValue(method = "getSkyFlashTime", at = @At("RETURN"))
        private int modify$skyFlashTime(final int original) {
            return Weather.flashes() ? original : 0;
        }
    }

    // RAIN AND THUNDER DARKEN THE SKY, THE FOG, THE CLOUDS AND THE LIGHT THROUGH THE WEATHER LAYERS OF THE ENVIRONMENT
    // ATTRIBUTES. THE LAYERS OF A CLIENT LEVEL READ BOTH LEVELS THROUGH AN ACCESS THAT ANSWERS 0 WHILE DARKENING IS OFF
    @Mixin(EnvironmentAttributeSystem.class)
    public static class AttributesMixin {
        @WrapOperation(method = "addDynamicLayers", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/attribute/WeatherAttributes$WeatherAccess;from(Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/attribute/WeatherAttributes$WeatherAccess;"))
        private static WeatherAttributes.WeatherAccess wrap$weatherLevels(final Level level, final Operation<WeatherAttributes.WeatherAccess> original) {
            final WeatherAttributes.WeatherAccess access = original.call(level);
            return level.isClientSide() ? new Weather.Darkening(access) : access;
        }
    }

    // RAIN FADES THE SUN AND THE MOON
    @Mixin(SkyRenderer.class)
    public static class SkyMixin {
        @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F"))
        private float modify$skyRainLevel(final float original) {
            return Weather.darkens() ? original : 0.0F;
        }
    }

    // THE RAIN SPLASHES AND SOUNDS OF THE WEATHER RENDERER ARE TICKED BY THE CLIENT LEVEL
    @Mixin(ClientLevel.class)
    public static class RendererMixin {
        @WrapWithCondition(method = "tickWeatherEffects", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
        private boolean wrap$addRainSplash(final ClientLevel level, final ParticleOptions particle, final double x, final double y, final double z, final double xSpeed, final double ySpeed, final double zSpeed) {
            return ChlorideConfig.particles.rainDrops;
        }

        @WrapWithCondition(method = "tickWeatherEffects", require = 2, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;playLocalSound(Lnet/minecraft/core/BlockPos;Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"))
        private boolean wrap$playRainSound(final ClientLevel level, final BlockPos pos, final SoundEvent sound, final SoundSource source, final float volume, final float pitch, final boolean distanceDelay) {
            return Weather.sounds();
        }
    }
}
