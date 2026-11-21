package me.srrapero720.chloride.mixins.impl.jei_rei_emi;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import me.srrapero720.chloride.ChlorideConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// JEI 19.69+ CAN HIDE THE LIST ITSELF WHILE NOT SEARCHING. CHLORIDE'S TOGGLE TURNS THAT ON SO INPUT, KEYBOARD
// NAVIGATION AND THE CONFIG BUTTON NOTE FOLLOW JEI'S OWN RULES. OLDER BUILDS LACK THE METHOD AND SKIP THIS
@Mixin(targets = "mezz.jei.gui.overlay.IngredientListOverlayController", remap = false)
@Pseudo
public class JeiControllerMixin {
    @ModifyExpressionValue(method = "isListHiddenWhenNotSearching", at = @At(value = "INVOKE", target = "Lmezz/jei/gui/overlay/IngredientListOverlayController$Config;isHideIngredientsWhenNotSearchingEnabled()Z"), require = 0, expect = 0)
    private boolean modify$hideWhenNotSearching(final boolean original) {
        return original || ChlorideConfig.ui.hideJREMI;
    }
}
