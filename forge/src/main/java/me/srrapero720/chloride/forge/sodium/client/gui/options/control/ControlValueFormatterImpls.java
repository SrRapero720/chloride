package me.srrapero720.chloride.forge.sodium.client.gui.options.control;

import com.mojang.blaze3d.platform.Monitor;
import me.srrapero720.chloride.forge.sodium.api.config.option.ControlValueFormatter;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Formatters the settings screens share. */
public final class ControlValueFormatterImpls {
    private ControlValueFormatterImpls() {}

    /** Labels a fullscreen video mode: 0 is the current one, {@code n} the mode {@code n - 1} of the best monitor. */
    public static ControlValueFormatter resolution() {
        return value -> {
            final Monitor monitor = Minecraft.getInstance().getWindow().findBestMonitor();
            final Util.OS os = Util.getPlatform();
            // ONLY WINDOWS AND MACOS LET THE GAME PICK A MODE, ANYWHERE ELSE EVERY LABEL IS EMPTY
            if (monitor == null || os != Util.OS.WINDOWS && os != Util.OS.OSX) return Component.empty();
            if (value == 0) return Component.translatable("options.fullscreen.current");
            return Component.literal(monitor.getMode(Math.min(value - 1, monitor.getModeCount() - 1)).toString().replace(" (24bit)", ""));
        };
    }
}
