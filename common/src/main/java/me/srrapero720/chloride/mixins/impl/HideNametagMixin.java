package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import me.srrapero720.chloride.impl.HideNametag;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// THE SCORE UNDER A NAME IS DRAWN ON ITS OWN SINCE 1.21.11, FOR EVERY ENTITY SINCE 26.1, SO A HIDDEN NAMETAG TAKES IT ALONG HERE
@Mixin(EntityRenderer.class)
public class HideNametagMixin {
    @ModifyExpressionValue(method = "extractRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;belowNameDisplay()Lnet/minecraft/network/chat/Component;"))
    private Component chloride$hideScore(final Component score) {
        return HideNametag.hidden((EntityRenderer<?, ?>) (Object) this) ? null : score;
    }
}
