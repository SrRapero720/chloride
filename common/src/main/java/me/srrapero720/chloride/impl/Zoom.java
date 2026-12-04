package me.srrapero720.chloride.impl;

import com.mojang.blaze3d.platform.InputConstants;
import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.client.KeyMapping;

import java.util.Arrays;

public class Zoom {
    private static final double DEFAULT = 3;
    private static final double SMOOTH_RATE = Math.log(2.0) * 20.0;

    private static double value = -1;
    private static double shown = 1;
    private static long lastNanos;
    private static final String[] ZOOM_MODS = {
            "justzoom",
            "zume",
            "ok_zoomer",
            "zoomify",
            "zoomlens"
    };
    // THE MOD LIST IS FINAL ONCE LOADED, ANY OTHER ZOOM MOD TURNS OURS OFF FOR THE WHOLE SESSION
    private static final boolean USABLE = Arrays.stream(ZOOM_MODS).noneMatch(Chloride::installed);

    public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(Chloride.id("chloride"));
    // EACH LOADER REGISTERS BOTH AND FEEDS zoom() AND scroll() FROM ITS OWN FOV AND SCROLL HOOKS
    public static final KeyMapping KEY = new KeyMapping("chloride.zoom", InputConstants.Type.KEYBOARD, InputConstants.KEY_C, CATEGORY);

    /** Returns the field of view with the zoom applied, or {@code fov} untouched while the key is up. */
    public static double zoom(final double fov) {
        if (value == -1) value = DEFAULT;

        // A ZOOM TURNED OFF WHILE THE KEY IS HELD ENDS LIKE A RELEASED KEY
        if (!ChlorideConfig.zoom.enabled || !KEY.isDown()) {
            value = DEFAULT;

            if (!ChlorideConfig.zoom.smooth) {
                shown = 1;
                return fov;
            }
            return fov / ease(1.0);
        }

        // THE STARTING ZOOM NEVER GOES PAST THE CONFIGURED MAXIMUM
        if (value > ChlorideConfig.zoom.max) value = ChlorideConfig.zoom.max;

        if (!ChlorideConfig.zoom.smooth) {
            shown = value;
            return fov / value;
        }
        return fov / ease(value);
    }

    private static double ease(final double target) {
        final long now = System.nanoTime();
        final long last = lastNanos;
        lastNanos = now;
        if (last == 0L) return shown = target;
        final double dt = (now - last) / 1.0E9;
        if (dt <= 0.0) return shown;
        if (dt > 0.5) return shown = target;
        shown += (target - shown) * -Math.expm1(-dt * SMOOTH_RATE);
        return shown;
    }

    /** Changes the zoom with the mouse wheel while the key is held, true when the scroll was taken. */
    public static boolean scroll(final double amount) {
        if(!KEY.isDown()) return false;

        if (value == -1) value = DEFAULT;

        value = Math.max(Math.min((amount > 0) ? value * 1.1 : (amount < 0) ? value * 0.9 : value, ChlorideConfig.zoom.max), 1);
        return true;
    }

    /** Returns what divides the mouse sensitivity, 1 while not zooming. The option itself is never written: any save would keep it. */
    public static double divisor() {
        return USABLE && ChlorideConfig.zoom.enabled && KEY.isDown() && value > 1 ? value : 1;
    }

    /** True unless another zoom mod is installed. */
    public static boolean canUseZoom() {
        return USABLE;
    }
}
