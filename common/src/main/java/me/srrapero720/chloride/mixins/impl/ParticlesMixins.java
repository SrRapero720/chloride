package me.srrapero720.chloride.mixins.impl;

import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.api.IParticleTypeData;
import me.srrapero720.chloride.impl.Particles;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.FireworkParticles;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

public class ParticlesMixins {

    // SMALL OPTIMIZATION
    @Mixin(ParticleType.class)
    public static class ParticleTypeMixin implements IParticleTypeData {
        @Unique private ResourceLocation chloride$id;
        @Unique private List<ResourceLocation> chloride$source;
        @Unique private boolean chloride$disabled;

        @Override
        public ResourceLocation getId() {
            if (this.chloride$id == null) {
                this.chloride$id = BuiltInRegistries.PARTICLE_TYPE.getKey((ParticleType<?>) (Object) this);
            }
            return this.chloride$id;
        }

        @Override
        public boolean chloride$disabled() {
            // Particles.toggle AND THE CONFIG REPLACE THE LIST ON EVERY EDIT, THE SAME INSTANCE MEANS THE ANSWER STILL HOLDS
            final List<ResourceLocation> source = ChlorideConfig.particles.disabled;
            if (this.chloride$source != source) {
                this.chloride$disabled = Particles.disabled(this.getId());
                this.chloride$source = source;
            }
            return this.chloride$disabled;
        }
    }

    @Mixin(LevelRenderer.class)
    public static class LevelRendererMixin {
        @Inject(method = "tickRain", at = @At(value = "HEAD"), cancellable = true)
        public void inject$tick(Camera cam, CallbackInfo callbackInfo) {
            // SPLASHES AND SOUND HAVE THEIR OWN CONDITIONS IN WeatherMixins, THE TICK ONLY STOPS WHEN NEITHER IS WANTED
            if (!ChlorideConfig.world.weather.enabled || (!ChlorideConfig.particles.rainDrops && !ChlorideConfig.world.weather.sound)) {
                callbackInfo.cancel();
            }
        }

        @Inject(method = "renderSnowAndRain", at = @At(value = "HEAD"), cancellable = true)
        private void inject$render(LightTexture lightTex, float partialTick, double camX, double camY, double camZ, CallbackInfo ci) {
            if (!ChlorideConfig.particles.rain || !ChlorideConfig.world.weather.enabled) {
                ci.cancel();
            }
        }
    }

    @Mixin(ParticleEngine.class)
    public static class EngineMixin {
        @Inject(method = "destroy", at = @At(value = "HEAD"), cancellable = true)
        public void inject$destroy(BlockPos pPos, BlockState pSide, CallbackInfo ci) {
            if (!ChlorideConfig.particles.blockDestroyed) {
                ci.cancel();
            }
        }

        @Inject(method = "crack", at = @At(value = "HEAD"), cancellable = true)
        public void inject$crack(BlockPos pos, Direction direction, CallbackInfo ci) {
            if (!ChlorideConfig.particles.blockCracking) {
                ci.cancel();
            }
        }

        @Inject(method = "createParticle", at = @At(value = "HEAD"), cancellable = true)
        public void inject$create(ParticleOptions parameters, double x, double y, double z, double speeX, double speeY, double speeZ, CallbackInfoReturnable<Particle> cir) {
            if (((IParticleTypeData) parameters.getType()).chloride$disabled()) cir.setReturnValue(null);
        }
    }

    @Mixin(FireworkParticles.Starter.class)
    public static final class FireworkStarterMixin {
        @Inject(method = "createParticle", at = @At(value = "HEAD"), cancellable = true)
        public void inject$create(final double x, final double y, final double z, final double velocityX, final double velocityY, final double velocityZ, final int[] colors, final int[] fadeColors, final boolean trail, final boolean flicker, final CallbackInfo ci) {
            if (((IParticleTypeData) ParticleTypes.FIREWORK).chloride$disabled()) ci.cancel();
        }
    }
}
