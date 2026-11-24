package me.srrapero720.chloride.fabric.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import me.srrapero720.chloride.impl.HideNametag;
import net.minecraft.client.renderer.entity.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// STANDS IN FOR THE RenderNameTagEvent OF NEOFORGE: A HIDDEN NAME LEAVES THE RENDER STATE WITHOUT A NAME TAG
// THE CALL SITE COVERS EVERY RENDERER, WHATEVER EACH ONE OVERRIDES TO SUBMIT THE NAME
@Mixin(EntityRenderer.class)
public class NameTagToggleMixin {
    @ModifyExpressionValue(method = "extractNameTags(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FDD)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;shouldShowName(Lnet/minecraft/world/entity/Entity;D)Z"))
    private boolean chloride$hide(final boolean original) {
        return original && !HideNametag.hidden((EntityRenderer<?, ?>) (Object) this);
    }
}
