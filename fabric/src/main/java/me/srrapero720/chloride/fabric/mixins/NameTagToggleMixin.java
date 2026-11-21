package me.srrapero720.chloride.fabric.mixins;

import com.mojang.blaze3d.vertex.PoseStack;
import me.srrapero720.chloride.impl.HideNametag;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// STANDS IN FOR THE RenderNameTagEvent OF NEOFORGE
@Mixin(EntityRenderer.class)
public class NameTagToggleMixin<T extends Entity> {

    @Inject(method = "renderNameTag", at = @At("HEAD"), cancellable = true)
    private void chloride$hide(final T entity, final Component displayName, final PoseStack poseStack, final MultiBufferSource buffer, final int packedLight, final float partialTick, final CallbackInfo ci) {
        if (HideNametag.hidden((EntityRenderer<?>) (Object) this)) ci.cancel();
    }
}
