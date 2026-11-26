package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.shaders.FogShape;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.Weather;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.CubicSampler;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FogRenderer.class, priority = 910)
public abstract class FogAndBandMixin {
    @Unique private static final float FOG_END = 1_000_000.0F;

    @Shadow
    private static FogRenderer.MobEffectFogFunction getPriorityFogFunction(final Entity entity, final float partialTick) {
        throw new AssertionError();
    }

    // VANILLA BYTECODE ONLY KEEPS THE FogData LOCAL ALIVE AT THIS POINT, THE REST IS READ AGAIN FROM THE CAMERA.
    // IT RUNS BEFORE THE FIRST READ OF FogData.start, LATER THAN THAT THE START IS ALREADY ON THE STACK
    @Inject(method = "setupFog", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/FogRenderer$FogData;start:F", opcode = Opcodes.GETFIELD, ordinal = 0))
    private static void inject$fogToggle_fogDistance(final Camera camera, final FogRenderer.FogMode fogType, final float viewDistance, final boolean thickFog, final float tickDelta, final CallbackInfo ci, @Local final FogRenderer.FogData fogrenderer$fogdata) {
        if (camera.getFluidInCamera() != FogType.NONE) return;
        if (getPriorityFogFunction(camera.getEntity(), tickDelta) != null) return;

        if (!ChlorideConfig.world.fog.enabled) { // FOG IS DISABLED
            fogrenderer$fogdata.start = FOG_END;
            fogrenderer$fogdata.end = FOG_END;
            fogrenderer$fogdata.shape = FogShape.SPHERE;
            return;
        } else if (ChlorideConfig.world.fog.custom) { // OVERRIDE FOG AT ALL
            fogrenderer$fogdata.start = ChlorideConfig.world.fog.start;
            fogrenderer$fogdata.end = ChlorideConfig.world.fog.end;
            fogrenderer$fogdata.shape = ChlorideConfig.world.fog.shape;
            return;
        }

        // TOGGLE PER LEVEL
        if (camera.getEntity() instanceof final Player player) {
            final Level level = player.level();
            if ((level.dimension() == Level.OVERWORLD && !ChlorideConfig.world.fog.onOverworld)
                    || (level.dimension() == Level.NETHER && !ChlorideConfig.world.fog.onNether)
                    || (level.dimension() == Level.END && !ChlorideConfig.world.fog.onEnd)) {
                fogrenderer$fogdata.start = FOG_END;
                fogrenderer$fogdata.end = FOG_END;
                fogrenderer$fogdata.shape = FogShape.SPHERE;
            }

        }
    }

    @WrapOperation(method = "setupColor", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/CubicSampler;gaussianSampleVec3(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/util/CubicSampler$Vec3Fetcher;)Lnet/minecraft/world/phys/Vec3;"))
    private static Vec3 redirect$blueband_gaussianSampleColor(final Vec3 vec, final CubicSampler.Vec3Fetcher fetcher, final Operation<Vec3> original, @Local(argsOnly = true) final Camera camera, @Local(argsOnly = true) final ClientLevel level, @Local(argsOnly = true, ordinal = 0) final float partialTick) {
        if (!ChlorideConfig.world.fog.blueBand && level.dimensionType().hasSkyLight()) return level.getSkyColor(camera.getPosition(), partialTick);
        return original.call(vec, fetcher);
    }

    @WrapOperation(method = "setupColor", at = @At(value = "INVOKE", target = "Lorg/joml/Vector3f;dot(Lorg/joml/Vector3fc;)F", remap = false))
    private static float redirect$blueband_dot(final Vector3f instance, final Vector3fc v, final Operation<Float> original) {
        if (!ChlorideConfig.world.fog.blueBand) return 0;
        return original.call(instance, v);
    }

    @WrapOperation(method = "setupColor", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F"))
    private static float redirect$blueband_getRainLevel(final ClientLevel instance, final float v, final Operation<Float> original) {
        if (!ChlorideConfig.world.fog.blueBand || !Weather.darkens()) return 0;
        return original.call(instance, v);
    }

    @WrapOperation(method = "setupColor", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getThunderLevel(F)F"))
    private static float redirect$blueband_getThunderLevel(final ClientLevel instance, final float v, final Operation<Float> original) {
        if (!ChlorideConfig.world.fog.blueBand || !Weather.darkens()) return 0;
        return original.call(instance, v);
    }
}