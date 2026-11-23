package me.srrapero720.chloride.mixins.impl;

import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Exposes the tooltip slot GuiGraphics draws last, over every widget, so a widget can draw its own tooltip there. */
@Mixin(GuiGraphics.class)
public interface GuiGraphicsAccessor {
    @Accessor("deferredTooltip")
    void chloride$deferredTooltip(Runnable tooltip);
}
