package me.srrapero720.chloride.impl;

import com.mojang.blaze3d.platform.Window;
import me.srrapero720.chloride.ChlorideConfig;
import net.caffeinemc.mods.sodium.client.config.structure.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

public class Borderless {
    public static Mode previousMode = Mode.WINDOWED;

    /** Applies the configured window mode again. */
    public static void reloadFullscreenMode() {
        setFullScreenMode(ChlorideConfig.fullscreen.mode);
    }

    /** Changes the window mode, keeping the vanilla fullscreen option and the config in step. */
    public static void setFullScreenMode(final Mode value) {
        setFullScreenMode(value, false);
    }

    /** Sets the window mode, {@code applying} when the settings Apply stores it with a pending graphics hotswap toggle. */
    public static void setFullScreenMode(final Mode value, final boolean applying) {
        final Minecraft client = Minecraft.getInstance();
        final Options opts = client.options;
        final Window window = client.getWindow();

        previousMode = ChlorideConfig.fullscreen.mode;
        ChlorideConfig.fullscreen.mode = value;
        opts.fullscreen().set(value != Mode.WINDOWED);
        // ONLY THE FULLSCREEN MODES PICK THE KIND OF FULLSCREEN, WHICH GLFW READS WHEN IT CREATES THE WINDOW AND THE NEOFORGE
        // EARLY WINDOW READS FROM options.txt. A CHANGE IS SAVED RIGHT AWAY AND A KIND THE WINDOW LACKS ASKS FOR A RESTART
        if (value == Mode.FULLSCREEN || value == Mode.EXCLUSIVE_FULLSCREEN) {
            final boolean exclusive = value == Mode.EXCLUSIVE_FULLSCREEN;
            final boolean changed = opts.exclusiveFullscreen().get() != exclusive;
            if (changed) {
                opts.exclusiveFullscreen().set(exclusive);
                opts.save();
            }
            // NO RESTART NOTICE WHILE THE HOTSWAP REBUILDS THE WINDOW WITH IT
            if (exclusive != opts.exclusiveFullscreenFromStartup && (changed || previousMode != value) && !(applying ? GraphicsEngine.liveAfterApply() : GraphicsEngine.live())) Config.onGameNeedsRestart();
        }

        // options.fullscreen.set() ALREADY CALLS window.toggleFullscreen() AS A SIDE-EFFECT WHEN THE
        // BOOLEAN CHANGES, SO THIS BRANCH USUALLY NO-OPS. IT ONLY FIRES FOR BORDERLESS <-> FULLSCREEN
        // (BOTH SHARE WINDOW.FULLSCREEN=TRUE) WHERE VANILLA'S UPDATEDISPLAY PATH WON'T TRIGGER SETMODE.
        final boolean toggled;
        if (window.isFullscreen() != opts.fullscreen().get()) {
            window.toggleFullScreen();
            opts.fullscreen().set(window.isFullscreen());
            toggled = true;
        } else {
            toggled = false;
        }

        if (!toggled && opts.fullscreen().get()) {
            window.dirty = true;
            window.changeFullscreenVideoMode();
        }

        // THE CONFIG KEEPS THE MODE OF THE NEXT BOOT. F11, THE SETTINGS AND THE GAME AT THE END OF THE BOOT SAVE options.txt, THIS ONLY THE KIND OF FULLSCREEN ABOVE
        if (previousMode != value) ChlorideConfig.write();

        // BUMP PREVIOUSMODE TO THE NEW MODE SO THE NEXT SETMODE (THE DUPLICATE ONE FIRED BY
        // UPDATEDISPLAY -> UPDATEFULLSCREEN ONE FRAME LATER) SEES THE POST-TRANSITION STATE AND
        // WON'T OVERWRITE WINDOWEDX/Y/W/H WITH THE ALREADY-TRANSITIONED COORDS.
        previousMode = ChlorideConfig.fullscreen.mode;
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
