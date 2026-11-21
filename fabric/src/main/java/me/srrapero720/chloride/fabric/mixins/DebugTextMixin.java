package me.srrapero720.chloride.fabric.mixins;

import com.llamalad7.mixinextras.sugar.Local;
import me.srrapero720.chloride.impl.LightUpdates;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

// STANDS IN FOR THE CustomizeGuiOverlayEvent.DebugText OF NEOFORGE
@Mixin(DebugScreenOverlay.class)
public class DebugTextMixin {

    @Inject(method = "drawGameInformation", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/DebugScreenOverlay;renderLines(Lnet/minecraft/client/gui/GuiGraphics;Ljava/util/List;Z)V"))
    private void chloride$lightWarning(final GuiGraphics graphics, final CallbackInfo ci, @Local final List<String> left) {
        LightUpdates.warn(left);
    }
}
