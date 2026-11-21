package me.srrapero720.chloride.impl;

import me.srrapero720.chloride.ChlorideConfig;

public final class Weather {
    private Weather() {}

    /** True while rain and thunder may darken the sky, the clouds, the fog and the light. */
    public static boolean darkens() {
        final ChlorideConfig.WorldConfig.WeatherConfig config = ChlorideConfig.world.weather;
        return config.enabled && config.darkening;
    }

    /** True while lightning may flash the sky. */
    public static boolean flashes() {
        final ChlorideConfig.WorldConfig.WeatherConfig config = ChlorideConfig.world.weather;
        return config.enabled && config.flash;
    }

    /** True while the rain may be heard. */
    public static boolean sounds() {
        final ChlorideConfig.WorldConfig.WeatherConfig config = ChlorideConfig.world.weather;
        return config.enabled && config.sound;
    }
}
