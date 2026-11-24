package me.srrapero720.chloride.mixins.impl.sodium;

import me.jellysquid.mods.sodium.client.util.Dim2i;
import me.srrapero720.chloride.forge.sodium.client.gui.Layout;
import me.srrapero720.chloride.forge.sodium.client.gui.VideoSettingsScreen;
import me.srrapero720.chloride.impl.sodium.controls.StyleSwitchButton;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.embeddedt.embeddium.gui.EmbeddiumVideoOptionsScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// EMBEDDIUM'S OWN SCREEN IS THE SODIUM STYLE HERE, THE STYLE THE VIDEO SETTINGS BUTTON OPENS IS PICKED IN SodiumOptionsGUIMixin
@Mixin(EmbeddiumVideoOptionsScreen.class)
public abstract class VideoSettingsScreenMixin extends Screen {
    @Shadow(remap = false) @Final private Screen prevScreen;
    @Unique private Dim2i chloride$slot;
    @Unique private StyleSwitchButton chloride$style;

    protected VideoSettingsScreenMixin(final Component title) {
        super(title);
    }

    // CEDE A SQUARE SLOT PLUS A GAP ON THE LEFT OF THE SEARCH BAR SO THE BUTTON READS AS ITS OWN ELEMENT
    @ModifyArg(method = "parentFrameBuilder", remap = false, index = 0, at = @At(value = "INVOKE",
            target = "Lorg/embeddedt/embeddium/gui/frame/components/SearchTextFieldComponent;<init>(Lme/jellysquid/mods/sodium/client/util/Dim2i;Ljava/util/List;Lorg/embeddedt/embeddium/gui/frame/components/SearchTextFieldModel;)V"))
    private Dim2i chloride$shiftSearchBar(final Dim2i dim) {
        final int inset = Layout.BUTTON_SHORT + Layout.INNER_MARGIN;
        this.chloride$slot = dim;
        return new Dim2i(dim.x() + inset, dim.y(), dim.width() - inset, dim.height());
    }

    // ADDED AT TAIL SO THE BUTTON (AND ITS TOOLTIP) RENDERS ABOVE EVERY OTHER WIDGET
    @Inject(method = "init", at = @At("TAIL"))
    private void chloride$styleButton(final CallbackInfo ci) {
        this.chloride$style = this.addRenderableWidget(VideoSettingsScreen.styleButton(this.chloride$slot.x(), this.chloride$slot.y(), this.prevScreen));
    }

    // EMBEDDIUM'S render NEVER CALLS THE ONE OF Screen, WHICH IS WHAT DRAWS THE WIDGETS ADDED ABOVE
    @Inject(method = "render", at = @At("TAIL"))
    private void chloride$renderStyleButton(final GuiGraphics graphics, final int mouseX, final int mouseY, final float delta, final CallbackInfo ci) {
        if (this.chloride$style != null) this.chloride$style.render(graphics, mouseX, mouseY, delta);
    }
}
