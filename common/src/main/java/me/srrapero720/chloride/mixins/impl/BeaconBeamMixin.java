package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.state.BeaconRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(BeaconRenderer.class)
public class BeaconBeamMixin {
    // VANILLA GIVES THE LAST BEAM SECTION A FIXED HEIGHT OF 2048 BLOCKS, HERE IT ENDS AT THE TOP OF THE WORLD
    @ModifyArg(method = "submit(Lnet/minecraft/client/renderer/blockentity/state/BeaconRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/BeaconRenderer;submitBeaconBeam(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;FFIII)V"), index = 5)
    private int chloride$limitBeam(final PoseStack poseStack, final SubmitNodeCollector nodeCollector, final float radiusScale, final float animationTime, final int yOffset, final int height, final int color,
                                   @Local(argsOnly = true) final BeaconRenderState renderState) {
        if (!ChlorideConfig.entities.details.beaconBeamLimit || height != BeaconRenderer.MAX_RENDER_Y) return height;
        return Math.max(1, Minecraft.getInstance().level.getMaxY() + 1 - renderState.blockPos.getY() - yOffset);
    }
}
