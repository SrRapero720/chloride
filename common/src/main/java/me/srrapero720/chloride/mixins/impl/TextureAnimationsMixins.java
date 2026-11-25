package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import me.srrapero720.chloride.api.ISpriteTicker;
import me.srrapero720.chloride.impl.TextureAnimations;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public class TextureAnimationsMixins {
    @Mixin(TextureAtlasSprite.class)
    public static class SpriteMixin {
        @Shadow @Final private Identifier atlasLocation;
        @Shadow @Final private SpriteContents contents;
        // TEXTURE OF THE BLOCK ATLAS, THE NAME VANILLA KEEPS IN A DEPRECATED CONSTANT OF TextureAtlas
        @Unique private static final Identifier chloride$BLOCK_ATLAS = Identifier.withDefaultNamespace("textures/atlas/blocks.png");

        // ONLY THE BLOCK ATLAS IS TAGGED, SO THE ANIMATED SPRITES OF THE GUI AND THE TITLE SCREEN ARE NEVER FROZEN
        @ModifyExpressionValue(method = "createAnimationState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/SpriteContents;createAnimationState(Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;I)Lnet/minecraft/client/renderer/texture/SpriteContents$AnimationState;"))
        private SpriteContents.AnimationState chloride$tagTicker(final SpriteContents.AnimationState ticker) {
            if (ticker instanceof final ISpriteTicker tagged && this.atlasLocation.equals(chloride$BLOCK_ATLAS))
                tagged.chloride$kind(TextureAnimations.kind(this.contents.name()));
            return ticker;
        }
    }

    @Mixin(targets = "net.minecraft.client.renderer.texture.SpriteContents$AnimationState")
    public static class TickerMixin implements ISpriteTicker {
        @Unique private TextureAnimations.Kind chloride$kind;

        @Override
        public void chloride$kind(final TextureAnimations.Kind kind) {
            this.chloride$kind = kind;
        }

        // A SKIPPED TICK KEEPS THE FRAME, SO THE TEXTURE STAYS ON ITS LAST FRAME UNTIL THE GROUP IS TURNED BACK ON
        @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
        private void chloride$freeze(final CallbackInfo ci) {
            if (this.chloride$kind != null && !this.chloride$kind.enabled()) ci.cancel();
        }

        // THE ATLAS DRAWS AGAIN EVERY FRAME OF AN INTERPOLATED ANIMATION, A FROZEN ONE HAS NOTHING NEW TO DRAW
        @Inject(method = "needsToDraw", at = @At("HEAD"), cancellable = true)
        private void chloride$skipDraw(final CallbackInfoReturnable<Boolean> cir) {
            if (this.chloride$kind != null && !this.chloride$kind.enabled()) cir.setReturnValue(false);
        }
    }
}
