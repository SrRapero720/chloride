package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import me.srrapero720.chloride.api.ISpriteTicker;
import me.srrapero720.chloride.impl.TextureAnimations;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.SpriteTicker;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public class TextureAnimationsMixins {
    @Mixin(TextureAtlasSprite.class)
    public static class SpriteMixin {
        @Shadow @Final private ResourceLocation atlasLocation;
        @Shadow @Final private SpriteContents contents;

        // ONLY THE BLOCK ATLAS IS TAGGED, SO THE ANIMATED SPRITES OF THE GUI AND THE TITLE SCREEN ARE NEVER FROZEN
        @ModifyExpressionValue(method = "createTicker", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/SpriteContents;createTicker()Lnet/minecraft/client/renderer/texture/SpriteTicker;"))
        private SpriteTicker chloride$tagTicker(final SpriteTicker ticker) {
            if (ticker instanceof final ISpriteTicker tagged && this.atlasLocation.equals(InventoryMenu.BLOCK_ATLAS))
                tagged.chloride$kind(TextureAnimations.kind(this.contents.name()));
            return ticker;
        }
    }

    @Mixin(targets = "net.minecraft.client.renderer.texture.SpriteContents$Ticker")
    public static class TickerMixin implements ISpriteTicker {
        @Unique private TextureAnimations.Kind chloride$kind;

        @Override
        public void chloride$kind(final TextureAnimations.Kind kind) {
            this.chloride$kind = kind;
        }

        // A SKIPPED TICK UPLOADS NOTHING, SO THE TEXTURE STAYS ON ITS LAST FRAME UNTIL THE GROUP IS TURNED BACK ON
        @Inject(method = "tickAndUpload(II)V", at = @At("HEAD"), cancellable = true)
        private void chloride$freeze(final CallbackInfo ci) {
            if (this.chloride$kind != null && !this.chloride$kind.enabled()) ci.cancel();
        }
    }
}
