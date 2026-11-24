package me.srrapero720.chloride.mixins.impl;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.client.gui.components.debugchart.ProfilerPieChart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class ProfilerPieMixin {
    // KEEPS THE SHIFT+F3 CHART ACTIVE EVERY FRAME WITHOUT TOUCHING THE F3 OVERLAY STATE
    @WrapOperation(method = "run", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/DebugScreenOverlay;showProfilerChart()Z"))
    private boolean chloride$profilerPie(final DebugScreenOverlay instance, final Operation<Boolean> original) {
        return original.call(instance) || ChlorideConfig.ui.profilerPie;
    }

    // THE GAME DRAWS THE CHART ONLY NEXT TO THE DEBUG LINES, SO WITHOUT A DEBUG ENTRY ON SHOW IT IS DRAWN HERE,
    // UNDER THE SAME LOADING AND HIDDEN GUI RULES THE DEBUG OVERLAY FOLLOWS
    @Mixin(DebugScreenOverlay.class)
    public static class ChartMixin {
        @Shadow @Final private Minecraft minecraft;
        @Shadow @Final private ProfilerPieChart profilerPieChart;

        @Inject(method = "extractRenderState", at = @At("HEAD"))
        private void inject$drawChart(final GuiGraphicsExtractor graphics, final CallbackInfo ci) {
            if (!ChlorideConfig.ui.profilerPie || !this.minecraft.debugEntries.getCurrentlyEnabled().isEmpty() || !this.minecraft.isGameLoadFinished()) return;
            if (this.minecraft.gui.hud.isHidden() && this.minecraft.gui.screen() == null) return;
            graphics.nextStratum();
            this.profilerPieChart.setBottomOffset(10);
            this.profilerPieChart.extractRenderState(graphics);
        }
    }
}
