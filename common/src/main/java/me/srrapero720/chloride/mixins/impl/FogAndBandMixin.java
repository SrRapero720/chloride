package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.FogShape;
import me.srrapero720.chloride.impl.Weather;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = FogRenderer.class, priority = 910)
public abstract class FogAndBandMixin {
    @Unique private static final float FOG_END = 1_000_000.0F;

    // RUNS AFTER EVERY ENVIRONMENT AND THE NEOFORGE FOG EVENT FILLED THE FogData, WHICH THE RENDER STATE KEEPS FOR THE BUFFER
    // SODIUM COPIES IT FOR ITS TERRAIN AT THE SAME RETURN, AFTER THIS LOWER PRIORITY
    // FLUIDS, BLINDNESS AND DARKNESS PICK OTHER ENVIRONMENTS AND STAY UNTOUCHED
    @Inject(method = "setupFog", at = @At("RETURN"))
    private void inject$fogToggle_fogDistance(final Camera camera, final int renderDistance, final DeltaTracker deltaTracker, final float darkenWorldAmount, final ClientLevel clientLevel, final boolean shouldCreateBossFog, final CallbackInfoReturnable<FogData> cir, @Local final FogData fogData) {
        if (camera.getFogType() != FogType.NONE) return;
        if (camera.entity() instanceof final LivingEntity entity && (entity.hasEffect(MobEffects.BLINDNESS) || entity.hasEffect(MobEffects.DARKNESS))) return;

        if (!ChlorideConfig.world.fog.enabled) { // FOG IS DISABLED
            chloride$override(fogData, FOG_END, FOG_END, FogShape.SPHERE);
            return;
        } else if (ChlorideConfig.world.fog.custom) { // OVERRIDE FOG AT ALL
            chloride$override(fogData, ChlorideConfig.world.fog.start, ChlorideConfig.world.fog.end, ChlorideConfig.world.fog.shape);
            return;
        }

        // TOGGLE PER LEVEL
        if (camera.entity() instanceof final Player player) {
            final Level level = player.level();
            if ((level.dimension() == Level.OVERWORLD && !ChlorideConfig.world.fog.onOverworld)
                    || (level.dimension() == Level.NETHER && !ChlorideConfig.world.fog.onNether)
                    || (level.dimension() == Level.END && !ChlorideConfig.world.fog.onEnd)) {
                chloride$override(fogData, FOG_END, FOG_END, FogShape.SPHERE);
            }

        }
    }

    // THE SHADERS MEASURE THE ENVIRONMENTAL RANGE AS A SPHERE AND THE RENDER DISTANCE ONE AS A CYLINDER, SO THE SHAPE
    // PICKS THE RANGE THAT CARRIES THE VALUES AND THE OTHER ONE GETS NO FOG. SKY AND CLOUDS END WHERE THE FOG ENDS
    @Unique
    private static void chloride$override(final FogData data, final float start, final float end, final FogShape shape) {
        final boolean sphere = shape == FogShape.SPHERE;
        data.environmentalStart = sphere ? start : FOG_END;
        data.environmentalEnd = sphere ? end : FOG_END;
        data.renderDistanceStart = sphere ? FOG_END : start;
        data.renderDistanceEnd = sphere ? FOG_END : end;
        data.skyEnd = end;
        data.cloudEnd = end;
        // A SET FLAG MAKES LevelRenderer#shouldRenderSky SKIP THE SKY, WHATEVER THE DISTANCES SAY
        data.shouldCreateBossFog = false;
    }

    // THE FOG COLOR OF THE ATMOSPHERE: BIOME FOG COLOR, SUNRISE TINT, WEATHER DARKENED SKY COLOR AND A DISTANCE BLEND
    @Mixin(AtmosphericFogEnvironment.class)
    public static class BandMixin {
        @Inject(method = "getBaseColor", at = @At("HEAD"), cancellable = true)
        private void inject$blueband_skyColor(final ClientLevel level, final Camera camera, final int renderDistance, final float partialTick, final CallbackInfoReturnable<Vector3fc> cir) {
            if (!ChlorideConfig.world.fog.blueBand && level.dimensionType().hasSkyLight())
                cir.setReturnValue(camera.attributeProbe().getValue(EnvironmentAttributes.SKY_COLOR, partialTick));
        }

        @WrapOperation(method = "getBaseColor", at = @At(value = "INVOKE", target = "Lorg/joml/Vector3fc;dot(FFF)F", remap = false))
        private float redirect$blueband_dot(final Vector3fc instance, final float x, final float y, final float z, final Operation<Float> original) {
            if (!ChlorideConfig.world.fog.blueBand) return 0;
            return original.call(instance, x, y, z);
        }

        @WrapOperation(method = "getBaseColor", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F"))
        private float redirect$blueband_getRainLevel(final ClientLevel instance, final float v, final Operation<Float> original) {
            if (!ChlorideConfig.world.fog.blueBand || !Weather.darkens()) return 0;
            return original.call(instance, v);
        }

        @WrapOperation(method = "getBaseColor", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getThunderLevel(F)F"))
        private float redirect$blueband_getThunderLevel(final ClientLevel instance, final float v, final Operation<Float> original) {
            if (!ChlorideConfig.world.fog.blueBand || !Weather.darkens()) return 0;
            return original.call(instance, v);
        }
    }
}