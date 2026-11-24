package me.srrapero720.chloride.forge.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.jellysquid.mods.sodium.client.gui.SodiumOptionsGUI;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.forge.sodium.client.config.ConfigManager;
import me.srrapero720.chloride.impl.SettingsScreens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Turns every construction of Embeddium's settings screen into a settings session and shows the picked style. */
@SuppressWarnings("removal")
@Mixin(value = SodiumOptionsGUI.class, priority = 1100, remap = false)
public class SodiumOptionsGUIMixin {
    @Shadow @Final private List<OptionPage> pages;
    @Shadow @Final private Screen prevScreen;

    // THIS MIXIN VERSION ONLY INJECTS CALLBACKS AT THE RETURN OF A CONSTRUCTOR, SO THE FIRST PAGE CALL IS WRAPPED INSTEAD
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lme/jellysquid/mods/sodium/client/gui/SodiumGameOptionPages;general()Lme/jellysquid/mods/sodium/client/gui/options/OptionPage;"))
    private OptionPage chloride$begin(final Operation<OptionPage> original) {
        ConfigManager.begin();
        return original.call();
    }

    // THE PRIORITY ABOVE THE DEFAULT PUTS THIS AFTER OCULUS ADDS ITS PAGE
    @Inject(method = "<init>", at = @At("RETURN"))
    private void chloride$finish(final Screen prev, final CallbackInfo ci) {
        ConfigManager.finish(this.pages);
    }

    // EMBEDDIUM HANDS OVER TO ITS NEW SCREEN HERE, ANY STYLE BUT SODIUM'S OPENS ONE OF CHLORIDE'S INSTEAD
    @WrapOperation(method = "init", remap = true, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"))
    private void chloride$openStyle(final Minecraft minecraft, final Screen screen, final Operation<Void> original) {
        final SettingsScreens.Style style = ChlorideConfig.ui.settingsScreen;
        original.call(minecraft, style == SettingsScreens.Style.SODIUM ? screen : style.screen(this.prevScreen));
    }

    // SHIFT+S KEEPS EMBEDDIUM'S LEGACY SCREEN, WHICH CANNOT DRAW THE SALTY ROWS OF A SESSION BUILT FOR ANOTHER STYLE
    @Inject(method = "init", remap = true, at = @At("TAIL"))
    private void chloride$skipLegacy(final CallbackInfo ci) {
        final SettingsScreens.Style style = ChlorideConfig.ui.settingsScreen;
        final Minecraft minecraft = Minecraft.getInstance();
        if (style != SettingsScreens.Style.SODIUM && minecraft.screen == (Object) this) minecraft.setScreen(style.screen(this.prevScreen));
    }
}
