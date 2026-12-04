package me.srrapero720.chloride.mixins.impl.jei_rei_emi;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.impl.client.REIRuntimeImpl;
import me.shedaniel.rei.impl.client.gui.ScreenOverlayImpl;
import me.shedaniel.rei.impl.client.gui.widget.entrylist.EntryListWidget;
import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import static me.srrapero720.chloride.Chloride.LOGGER;

// REI INTERNALS, SO THE HOOK IS OPTIONAL AND ITS BODY IS GUARDED: A REFACTOR LEAVES THE LIST VISIBLE INSTEAD OF A CRASH
@Mixin(value = ScreenOverlayImpl.class, priority = 500, remap = false)
@Pseudo
public class ReiOverlayMixin {
    @Unique private static final Marker chloride$IT = MarkerManager.getMarker("JREMI");
    @Unique private static boolean chloride$failed;

    // REI'S PRODUCTION JAR CALLS VANILLA'S render BY ITS SRG NAME, THE DEV RUNTIME BY ITS MOJANG ONE
    @WrapOperation(method = "renderWidgets", at = {
            @At(value = "INVOKE", target = "Lme/shedaniel/rei/api/client/gui/widgets/Widget;render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"),
            @At(value = "INVOKE", target = "Lme/shedaniel/rei/api/client/gui/widgets/Widget;m_88315_(Lnet/minecraft/client/gui/GuiGraphics;IIF)V")
    }, require = 0, expect = 0)
    private void redirect$rendering(final Widget instance, final GuiGraphics graphics, final int mouseX, final int mouseY, final float deltaTick, final Operation<Void> original) {
        if (ChlorideConfig.ui.hideJREMI && !chloride$failed) {
            try {
                if (instance instanceof final EntryListWidget widget && REIRuntimeImpl.getSearchField().getText().isEmpty()) {
                    if (!ChlorideConfig.ui.hideJREMIHint) {
                        final Rectangle bounds = widget.getBounds();
                        graphics.drawCenteredString(Minecraft.getInstance().font, Component.translatable("chloride.jei.message"), bounds.getCenterX(), bounds.getCenterY(), 0xFFFFFF);
                    }
                    return;
                }
            } catch (final Throwable e) {
                chloride$failed = true;
                LOGGER.warn(chloride$IT, "Failed to hide the REI list, it stays visible", e);
            }
        }
        // REI'S OWN DRAW RUNS OUTSIDE THE TRY, ITS ERRORS ARE NOT SWALLOWED
        original.call(instance, graphics, mouseX, mouseY, deltaTick);
    }
}
