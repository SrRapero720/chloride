package me.srrapero720.chloride.mixins.impl.darkness;

import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.Darkness;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// DimensionSpecialEffects IS GONE, SO THE NETHER AND END FOG COLOR IS DIMMED WHERE FogRenderer HANDS IT OUT, AFTER THE
// NEOFORGE FOG COLOR EVENT. THE DIMENSION TYPE FIELDS THAT REPLACED THOSE EFFECTS KEEP MODDED DIMENSIONS COVERED
@Mixin(FogRenderer.class)
public class DimensionEffectsMixin {
    @Inject(method = "computeFogColor", at = @At(value = "RETURN"))
    private void inject$brightFogColor(final Camera camera, final float partialTick, final ClientLevel level, final int renderDistance, final float darkenWorldAmount, final Vector4f dest, final CallbackInfo ci) {
        if (ChlorideConfig.darkness.mode == Darkness.DarkMode.VANILLA || camera.getFluidInCamera() != FogType.NONE) return;

        // THE NETHER LIGHTING SUCCEEDS THE CONSTANT AMBIENT LIGHT ONLY THE NETHER EFFECTS HAD, THE END SKYBOX THE END EFFECTS
        final DimensionType type = level.dimensionType();
        if (type.cardinalLightType() == CardinalLighting.Type.NETHER && ChlorideConfig.darkness.onNether)
            Darkness.getFogColor(dest, ChlorideConfig.darkness.netherFogBright);
        else if (type.skybox() == DimensionType.Skybox.END && ChlorideConfig.darkness.onEnd)
            Darkness.getFogColor(dest, ChlorideConfig.darkness.endFogBright);
    }
}