package me.srrapero720.chloride.impl;

import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.client.Minecraft;

public class AdaptiveSync {
    /** Returns the V-Sync mode the vanilla option and the config add up to. */
    public static Mode mode() {
        if (!Minecraft.getInstance().options.enableVsync().get()) return Mode.OFF;
        return ChlorideConfig.fullscreen.adaptiveSync ? Mode.ADAPTIVE : Mode.ON;
    }

    /** Applies a V-Sync mode to the vanilla option, the config and the window. */
    public static void mode(final Mode mode) {
        final Minecraft mc = Minecraft.getInstance();
        ChlorideConfig.fullscreen.adaptiveSync = mode == Mode.ADAPTIVE;

        // THE VANILLA OPTION ONLY FIRES ITS CALLBACK ON VALUE CHANGES; RE-APPLY MANUALLY SO SWITCHING
        // ON <-> ADAPTIVE (BOTH VSYNC=TRUE) STILL RECONFIGURES THE SURFACE AND REACHES THE PRESENT MODE HOOKS
        mc.options.enableVsync().set(mode != Mode.OFF);
        mc.invalidateSurfaceConfiguration();
    }

    public enum Mode { OFF, ON, ADAPTIVE }
}
