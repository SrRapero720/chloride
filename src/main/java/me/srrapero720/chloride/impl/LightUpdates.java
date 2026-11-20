package me.srrapero720.chloride.impl;

import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.resources.language.I18n;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;

@EventBusSubscriber(modid = Chloride.ID, value = Dist.CLIENT)
public class LightUpdates {

    // REMINDER ON THE DEBUG SCREEN, FROZEN LIGHTING LOOKS LIKE A BUG TO WHOEVER FORGOT THE OPTION IS OFF
    @SubscribeEvent
    public static void onDebugText(final CustomizeGuiOverlayEvent.DebugText e) {
        if (ChlorideConfig.world.lightUpdates || !ChlorideConfig.world.lightUpdatesWarning) return;
        e.getLeft().add("");
        e.getLeft().add(ChatFormatting.RED + I18n.get("chloride.world.light_updates.warning"));
    }
}
