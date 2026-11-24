package me.srrapero720.chloride.mixins.impl;

import it.unimi.dsi.fastutil.ints.IntList;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.api.IParticleTypeData;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.FireworkParticles;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public class ParticlesMixins {

    // SMALL OPTIMIZATION
    @Mixin(ParticleType.class)
    public static class ParticleTypeMixin implements IParticleTypeData {
        @Unique private Identifier chloride$id;

        @Override
        public Identifier getId() {
            if (this.chloride$id == null) {
                this.chloride$id = BuiltInRegistries.PARTICLE_TYPE.getKey((ParticleType<?>) (Object) this);
            }
            return this.chloride$id;
        }
    }

    @Mixin(WeatherEffectRenderer.class)
    public static class LevelRendererMixin {
        // THE STATE IS EMPTIED AFTER EVERY FRAME, SO SKIPPING ITS EXTRACTION DRAWS NO RAIN AND SAVES THE COLUMN SCAN
        @Inject(method = "extractRenderState", at = @At(value = "HEAD"), cancellable = true)
        private void inject$render(final CallbackInfo ci) {
            if (!ChlorideConfig.particles.rain || !ChlorideConfig.world.weather.enabled) {
                ci.cancel();
            }
        }
    }

    // THE BLOCK BREAK AND HIT PARTICLES LEFT ParticleEngine FOR ClientLevel
    @Mixin(ClientLevel.class)
    public static class ClientLevelMixin {
        @Inject(method = "tickWeatherEffects", at = @At(value = "HEAD"), cancellable = true)
        public void inject$tick(final CallbackInfo callbackInfo) {
            // SPLASHES AND SOUND HAVE THEIR OWN CONDITIONS IN WeatherMixins, THE TICK ONLY STOPS WHEN NEITHER IS WANTED
            if (!ChlorideConfig.world.weather.enabled || (!ChlorideConfig.particles.rainDrops && !ChlorideConfig.world.weather.sound)) {
                callbackInfo.cancel();
            }
        }

        @Inject(method = "addDestroyBlockEffect", at = @At(value = "HEAD"), cancellable = true)
        public void inject$destroy(BlockPos pPos, BlockState pSide, CallbackInfo ci) {
            if (!ChlorideConfig.particles.blockDestroyed) {
                ci.cancel();
            }
        }

        // NEOFORGE ADDS AN OVERLOAD WITH THE HitResult, SO THE HOOK MATCHES EVERY ONE BY NAME
        @Inject(method = "addBreakingBlockEffect*", at = @At(value = "HEAD"), cancellable = true)
        public void inject$crack(final CallbackInfo ci) {
            if (!ChlorideConfig.particles.blockCracking) {
                ci.cancel();
            }
        }
    }

    @Mixin(ParticleEngine.class)
    public static class EngineMixin {
        @Inject(method = "createParticle", at = @At(value = "HEAD"), cancellable = true)
        public void inject$create(ParticleOptions parameters, double x, double y, double z, double speeX, double speeY, double speeZ, CallbackInfoReturnable<Particle> cir) {
            final var id = ((IParticleTypeData) parameters.getType()).getId();
            if (ChlorideConfig.particles.disabled.contains(id)) {
                cir.setReturnValue(null);
            }
        }
    }

    @Mixin(FireworkParticles.Starter.class)
    public static final class FireworkStarterMixin {
        @Unique private Identifier chloride$id;

        @Inject(method = "createParticle", at = @At(value = "HEAD"), cancellable = true)
        public void inject$create(double x, double y, double z, double velocityX, double velocityY, double velocityZ, IntList colors, IntList fadeColors, boolean trail, boolean flicker, CallbackInfo ci) {
            if (ChlorideConfig.particles.disabled.contains(this.getId())) {
                ci.cancel();
            }
        }

        @Unique
        private Identifier getId() {
            if (this.chloride$id == null) {
                this.chloride$id = BuiltInRegistries.PARTICLE_TYPE.getKey(ParticleTypes.FIREWORK.getType());
            }
            return this.chloride$id;
        }
    }
}
