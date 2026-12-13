package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.platform.Window;
import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.Borderless;
import me.srrapero720.chloride.impl.sodium.salty.SaltyOptions;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

class BorderlessMixin {
    @Mixin(Window.class)
    public static class WindowMixin {
        // THE GAME WIDENS ITS BORDERLESS WINDOW BY THIS PADDING (ONE PIXEL ON WINDOWS WITHOUT DXGI) SO THE DRIVER KEEPS IT A
        // WINDOW, AND LEAVES IT OUT OF THE FRAMEBUFFER. BORDERLESS KEEPS THAT PIXEL ONLY WHILE ITS OPTIMIZATIONS ARE DISABLED
        @ModifyReturnValue(method = "framebufferWidthPadding", at = @At("RETURN"))
        private int modify$borderlessPadding(final int original) {
            return !ChlorideConfig.fullscreen.mode.isBorderless() || ChlorideConfig.fullscreen.disableBorderlessOptimizations ? original : 0;
        }
    }

    // F11 REACHES THE WINDOW THROUGH THIS PRIVATE METHOD OF THE GAME
    @Mixin(Minecraft.class)
    public static class FullscreenToggleMixin {
        @Inject(method = "toggleFullscreen", at = @At("HEAD"), cancellable = true)
        public void redirect$handleFullScreenToggle(final CallbackInfo ci) {
            ci.cancel();
            // A LOCKED WINDOW MODE STAYS AS THE CONFIG HAS IT, F11 INCLUDED
            // TODO A FULLSCREEN CHANGE THE SYSTEM MAKES (Minecraft#fullscreenStateChanged) SKIPS THIS LOCK AND LEAVES THE
            //  CONFIG MODE STALE UNTIL THE NEXT START. NO WAY TO TRIGGER IT ON WINDOWS WAS FOUND
            if (SaltyOptions.locked(Chloride.id("fullScreen"))) return;
            switch (ChlorideConfig.fullscreen.attachModeF11.ordinal()) {
                case 0 -> Borderless.setFullScreenMode(Borderless.Mode.nextOf(ChlorideConfig.fullscreen.mode));
                case 1 -> Borderless.setFullScreenMode(Borderless.Mode.nextBorderless(ChlorideConfig.fullscreen.mode));
                case 2 -> Borderless.setFullScreenMode(Borderless.Mode.nextFullscreen(ChlorideConfig.fullscreen.mode));
            }
            // CANCELLING THE TOGGLE SKIPS THE SAVE OF THE GAME, AND options.txt PICKS THE WINDOW OF THE NEXT BOOT
            ((Minecraft) (Object) this).options.save();
        }
    }
}
