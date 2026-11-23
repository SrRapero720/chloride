package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import me.srrapero720.chloride.impl.HideNametag;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// THE SCORE UNDER A PLAYER NAME IS DRAWN ON ITS OWN SINCE 1.21.11, SO A HIDDEN NAMETAG TAKES IT ALONG HERE
@Mixin(AvatarRenderer.class)
public class HideNametagMixin {
    @ModifyExpressionValue(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/ClientAvatarEntity;belowNameDisplay()Lnet/minecraft/network/chat/Component;"))
    private Component chloride$hideScore(final Component score) {
        return HideNametag.hidden((EntityRenderer<?, ?>) (Object) this) ? null : score;
    }
}
