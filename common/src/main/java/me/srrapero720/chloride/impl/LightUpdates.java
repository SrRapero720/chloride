package me.srrapero720.chloride.impl;

import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.resources.language.I18n;

import java.util.List;

public class LightUpdates {

    /** Adds the frozen lighting reminder to the left column of the debug screen. */
    public static void warn(final List<String> left) {
        // FROZEN LIGHTING LOOKS LIKE A BUG TO WHOEVER FORGOT THE OPTION IS OFF
        if (ChlorideConfig.world.lightUpdates || !ChlorideConfig.world.lightUpdatesWarning) return;
        left.add("");
        left.add(ChatFormatting.RED + I18n.get("chloride.world.light_updates.warning"));
    }
}
