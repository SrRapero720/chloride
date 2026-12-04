package me.srrapero720.chloride.mixins.impl.jei_rei_emi;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.config.SidebarType;
import dev.emi.emi.runtime.EmiDrawContext;
import dev.emi.emi.screen.EmiScreenManager;
import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.network.chat.Component;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import static me.srrapero720.chloride.Chloride.LOGGER;

// EMI INTERNALS, SO THE HOOK IS OPTIONAL AND ITS BODY IS GUARDED: A REFACTOR LEAVES THE LIST VISIBLE INSTEAD OF A CRASH
@Mixin(value = EmiScreenManager.class, remap = false)
@Pseudo
public class EmiOverlayMixin {
    @Unique private static final Marker chloride$IT = MarkerManager.getMarker("JREMI");
    @Unique private static boolean chloride$failed;

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Ldev/emi/emi/screen/EmiScreenManager$SidebarPanel;render(Ldev/emi/emi/runtime/EmiDrawContext;IIF)V"), require = 0, expect = 0)
    private static void inject$renderStackOverlay(final EmiScreenManager.SidebarPanel instance, final EmiDrawContext context, final int mouseX, final int mouseY, final float delta, final Operation<Void> original) {
        if (ChlorideConfig.ui.hideJREMI && !chloride$failed) {
            try {
                if (instance.getType() == SidebarType.INDEX && EmiScreenManager.search.getValue().isEmpty()) {
                    if (!ChlorideConfig.ui.hideJREMIHint) {
                        final Bounds bounds = instance.getBounds();
                        context.drawCenteredTextWithShadow(Component.translatable("chloride.jei.message"), bounds.x() + (bounds.width() / 2), bounds.y() + (bounds.height() / 2), 0xFFFFFF);
                    }
                    return;
                }
            } catch (final Throwable e) {
                chloride$failed = true;
                LOGGER.warn(chloride$IT, "Failed to hide the EMI list, it stays visible", e);
            }
        }
        // EMI'S OWN DRAW RUNS OUTSIDE THE TRY, ITS ERRORS ARE NOT SWALLOWED
        original.call(instance, context, mouseX, mouseY, delta);
    }
}
