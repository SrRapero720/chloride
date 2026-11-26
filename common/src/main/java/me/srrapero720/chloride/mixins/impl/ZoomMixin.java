package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import me.srrapero720.chloride.impl.Zoom;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MouseHandler.class)
public class ZoomMixin {
    // THE FIRST OPTION turnPlayer READS IS THE SENSITIVITY, WITH OR WITHOUT THE TURN EVENT OF NEOFORGE AROUND IT
    @ModifyExpressionValue(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;", ordinal = 0))
    private Object modify$zoomSensitivity(final Object sensitivity) {
        final double divisor = Zoom.divisor();
        return divisor == 1 ? sensitivity : (Object) ((Double) sensitivity / divisor);
    }
}
