package me.srrapero720.chloride.impl;

import com.mojang.blaze3d.platform.Window;
import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

public class Borderless {
    /** Applies the configured window mode again. */
    public static void reloadFullscreenMode() {
        setFullScreenMode(ChlorideConfig.fullscreen.mode);
    }

    /** Changes the window mode, keeping the vanilla fullscreen option, the config and both files in step. */
    public static void setFullScreenMode(final Mode value) {
        final Minecraft client = Minecraft.getInstance();
        final Options opts = client.options;
        final Window window = client.getWindow();
        final boolean wasFullscreen = opts.fullscreen().get();
        final boolean wasExclusive = opts.exclusiveFullscreen().get();
        final Mode previous = ChlorideConfig.fullscreen.mode;

        ChlorideConfig.fullscreen.mode = value;
        opts.fullscreen().set(value != Mode.WINDOWED);
        // EVERY FULLSCREEN MODE WRITES WHETHER IT WANTS EXCLUSIVE FULLSCREEN
        // THE WINDOW APPLIES THAT AT ONCE AND READS IT FROM options.txt WHEN THE GAME STARTS
        // A CHANGE IS SAVED RIGHT AWAY
        if (value != Mode.WINDOWED) {
            final boolean exclusive = value == Mode.EXCLUSIVE_FULLSCREEN;
            final boolean changed = opts.exclusiveFullscreen().get() != exclusive;
            if (changed) {
                opts.exclusiveFullscreen().set(exclusive);
                opts.save();
            }
        }

        // THE GAME APPLIES A NEW FULLSCREEN STATE ON THE NEXT FRAME AND A NEW KIND OF FULLSCREEN RIGHT AWAY.
        // TWO FULLSCREEN MODES THAT SHARE BOTH OPTIONS (BORDERLESS AND FULLSCREEN) ONLY SWITCH WHEN THE MODE IS APPLIED HERE
        if (wasFullscreen && opts.fullscreen().get() && wasExclusive == opts.exclusiveFullscreen().get()) {
            window.dirty = true;
            window.changeFullscreenVideoMode();
        }

        // BOTH FILES DECIDE THE WINDOW OF THE NEXT BOOT, AND F11 HAS NO OTHER SAVE BEHIND IT
        if (previous != value) ChlorideConfig.write();
        if (wasFullscreen != opts.fullscreen().get()) opts.save();
    }

    public enum AttachMode {
        ATTACH, REPLACE, OFF
    }

    // BORDERLESS IS AN UNDECORATED WINDOW OVER THE MONITOR, FULLSCREEN THE SOFT FULLSCREEN OF THE GAME (SODIUM'S "BORDERLESS")
    // AND EXCLUSIVE_FULLSCREEN TAKES THE MONITOR WITH A RESOLUTION SWITCH
    public enum Mode {
        WINDOWED, BORDERLESS, FULLSCREEN, EXCLUSIVE_FULLSCREEN;

        /** Returns the mode after {@code current} in the cycle windowed, borderless, fullscreen, exclusive fullscreen. */
        public static Mode nextOf(final Mode current) {
            return switch (current) {
                case WINDOWED -> BORDERLESS;
                case BORDERLESS -> FULLSCREEN;
                case FULLSCREEN -> EXCLUSIVE_FULLSCREEN;
                case EXCLUSIVE_FULLSCREEN -> WINDOWED;
            };
        }

        /** Returns the mode a toggle between windowed and borderless switches to. */
        public static Mode nextBorderless(final Mode current) {
            return switch (current) {
                case FULLSCREEN, EXCLUSIVE_FULLSCREEN, BORDERLESS -> WINDOWED;
                case WINDOWED -> BORDERLESS;
            };
        }

        /** Returns the mode a toggle between windowed and fullscreen switches to. */
        public static Mode nextFullscreen(final Mode current) {
            return switch (current) {
                case FULLSCREEN, EXCLUSIVE_FULLSCREEN, BORDERLESS -> WINDOWED;
                case WINDOWED -> FULLSCREEN;
            };
        }

        /** True for the borderless mode. */
        public boolean isBorderless() {
            return this == BORDERLESS;
        }
    }
}
