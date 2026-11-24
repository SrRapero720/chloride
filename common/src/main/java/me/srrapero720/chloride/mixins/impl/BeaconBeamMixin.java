package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(BeaconRenderer.class)
public class BeaconBeamMixin {
    // VANILLA GIVES THE LAST BEAM SECTION A FIXED HEIGHT OF 1024 BLOCKS, HERE IT ENDS AT THE TOP OF THE WORLD
    @ModifyArg(method = "render(Lnet/minecraft/world/level/block/entity/BeaconBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/BeaconRenderer;renderBeaconBeam(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;FJII[F)V"), index = 5)
    private int chloride$limitBeam(final PoseStack poseStack, final MultiBufferSource bufferSource, final float partialTick, final long gameTime, final int yOffset, final int height, final float[] colors,
                                   @Local(argsOnly = true) final BeaconBlockEntity blockEntity) {
        if (!ChlorideConfig.entities.details.beaconBeamLimit || height != BeaconRenderer.MAX_RENDER_Y) return height;
        return Math.max(1, blockEntity.getLevel().getMaxBuildHeight() - blockEntity.getBlockPos().getY() - yOffset);
    }
}
