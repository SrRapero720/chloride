package me.srrapero720.chloride.fabric.mixins;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.Zoom;
import net.minecraft.client.Camera;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// STAND IN FOR THE ViewportEvent.ComputeFov AND InputEvent.MouseScrollingEvent OF NEOFORGE
public class ZoomMixins {

    // THE WORLD AND THE HAND FOV BOTH END IN THIS ROUTINE, WHERE NEOFORGE FIRES ITS EVENT
    @Mixin(Camera.class)
    public static class CameraMixin {
        @ModifyReturnValue(method = "modifyFovBasedOnDeathOrFluid", at = @At("RETURN"))
        private float chloride$zoom(final float fov) {
            if (Zoom.canUseZoom() && ChlorideConfig.zoom.enabled) return (float) Zoom.zoom(fov);
            return fov;
        }
    }

    @Mixin(MouseHandler.class)
    public static class MouseMixin {
        // THE SCROLL DRIVES THE ZOOM LEVEL INSTEAD OF THE HOTBAR WHILE ZOOMING
        @Inject(method = "onScroll(JDD)V", at = @At("HEAD"), cancellable = true)
        private void chloride$zoomScroll(final long window, final double xOffset, final double yOffset, final CallbackInfo ci) {
            if (Zoom.canUseZoom() && ChlorideConfig.zoom.enabled && Zoom.scroll(yOffset)) ci.cancel();
        }
    }
}
