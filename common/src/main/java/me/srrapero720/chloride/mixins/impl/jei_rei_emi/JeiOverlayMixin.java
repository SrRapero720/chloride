package me.srrapero720.chloride.mixins.impl.jei_rei_emi;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import me.srrapero720.chloride.ChlorideConfig;
import mezz.jei.gui.input.GuiTextFieldFilter;
import mezz.jei.gui.overlay.IngredientListOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static me.srrapero720.chloride.Chloride.LOGGER;

// JEI GUI INTERNALS CHANGE BETWEEN RELEASES (ISSUES #172, #187, #191), SO EVERY HOOK IS OPTIONAL. THE SHADOW IS NOT:
// WITHOUT searchField THE WHOLE MIXIN FAILS, WHICH @Pseudo DOES NOT COVER. chloride.optional.mixin.json IS NOT
// REQUIRED, SO MIXIN SKIPS IT THEN INSTEAD OF STOPPING THE GAME
@Mixin(value = IngredientListOverlay.class, remap = false)
@Pseudo
public class JeiOverlayMixin {
    @Unique private static final Marker chloride$IT = MarkerManager.getMarker("JREMI");
    @Unique private static boolean chloride$failed;

    @Shadow @Final private GuiTextFieldFilter searchField;

    // GRID DRAW CALL: <= 19.28 (IngredientGridWithNavigation), 19.32-19.39 (draw) AND 19.42+ (drawForeground)
    // JEI 29.19 OF 26.1.2 CALLS drawForeground AND drawBackground ON THE INTERFACE OUTSIDE THE ingredients PACKAGE
    @WrapWithCondition(method = {"drawScreen", "drawForeground"}, at = {
            @At(value = "INVOKE", target = "Lmezz/jei/gui/overlay/IngredientGridWithNavigation;draw(Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"),
            @At(value = "INVOKE", target = "Lmezz/jei/gui/overlay/IIngredientListOverlayContents;draw(Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"),
            @At(value = "INVOKE", target = "Lmezz/jei/gui/overlay/IIngredientListOverlayContents;drawForeground(Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"),
            @At(value = "INVOKE", target = "Lmezz/jei/gui/overlay/ingredients/IIngredientListOverlayContents;drawForeground(Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V")
    }, require = 0, expect = 0)
    private boolean wrap$drawGrid(@Coerce final Object contents, final Minecraft minecraft, final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTicks) {
        return !this.chloride$hidden();
    }

    // GRID BACKGROUND: 19.42-19.57 DRAWS IT DIRECTLY, 19.64+ QUEUES A PANEL WHEN IT IS ENABLED
    @WrapWithCondition(method = "drawBackground", at = {
            @At(value = "INVOKE", target = "Lmezz/jei/gui/overlay/IIngredientListOverlayContents;drawBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"),
            @At(value = "INVOKE", target = "Lmezz/jei/gui/overlay/ingredients/IIngredientListOverlayContents;drawBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V")
    }, require = 0, expect = 0)
    private boolean wrap$drawGridBackground(@Coerce final Object contents, final GuiGraphicsExtractor graphics) {
        return !this.chloride$hidden();
    }

    // JEI 19.70 COMPILES THIS CALL AGAINST THE PARENT INTERFACE, SO BOTH OWNERS ARE LISTED
    @ModifyExpressionValue(method = "drawBackground", at = {
            @At(value = "INVOKE", target = "Lmezz/jei/gui/overlay/ingredients/IIngredientListOverlayContents;isBackgroundEnabled()Z"),
            @At(value = "INVOKE", target = "Lmezz/jei/gui/overlay/ingredients/IIngredientGridView;isBackgroundEnabled()Z")
    }, require = 0, expect = 0)
    private boolean modify$gridBackgroundEnabled(final boolean original) {
        return original && !this.chloride$hidden();
    }

    // IN THESE METHODS isListDisplayed() ONLY GUARDS THE GRID, SO A HIDDEN GRID SHOWS NO TOOLTIPS AND TAKES NO CLICKS.
    // THE TRAILING * COVERS THE THREE getIngredientUnderMouse OVERLOADS, A BARE NAME ONLY SELECTS THE FIRST.
    // FROM 19.76 ON THE PAGE BUTTONS JEI REPORTS TO OTHER MODS READ IT TOO (getNextButton, getBackButton)
    @ModifyExpressionValue(method = {"drawTooltips", "drawOnForeground", "getIngredientUnderMouse*", "getDraggableIngredientUnderMouse", "getVisibleIngredients", "getNextButton", "getBackButton"},
            at = @At(value = "INVOKE", target = "Lmezz/jei/gui/overlay/IngredientListOverlay;isListDisplayed()Z"), require = 0, expect = 0)
    private boolean modify$gridDisplayed(final boolean original) {
        return original && !this.chloride$hidden();
    }

    // THE HINT RIDES ON THE SEARCH FIELD DRAW CALL, WHICH ONLY RUNS WHILE THE FIELD IS ON SCREEN
    @Inject(method = {"drawScreen", "drawForeground"}, at = {
            @At(value = "INVOKE", target = "Lmezz/jei/gui/input/GuiTextFieldFilter;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"),
            @At(value = "INVOKE", target = "Lmezz/jei/gui/input/GuiTextFieldFilter;extractForegroundRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V")
    }, require = 0, expect = 0)
    private void inject$drawHint(final Minecraft minecraft, final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTicks, final CallbackInfo ci) {
        if (ChlorideConfig.ui.hideJREMIHint || !this.chloride$hidden()) return;
        graphics.centeredText(minecraft.font, Component.translatable("chloride.jei.message"), this.searchField.getX() + (this.searchField.getWidth() / 2), graphics.guiHeight() / 2, 0xFFFFFFFF);
    }

    // getValue() LINKS AGAINST THE CLASS OF JEI'S FIELD, WHICH MIXIN DOES NOT CHECK: A FAILED CALL LEAVES THE LIST VISIBLE
    @Unique
    private boolean chloride$hidden() {
        if (!ChlorideConfig.ui.hideJREMI || chloride$failed) return false;
        try {
            return this.searchField.getValue().isBlank();
        } catch (final Throwable e) {
            chloride$failed = true;
            LOGGER.warn(chloride$IT, "Failed to hide the JEI list, it stays visible", e);
            return false;
        }
    }
}
