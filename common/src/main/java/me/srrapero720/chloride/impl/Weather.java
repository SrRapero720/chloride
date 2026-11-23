package me.srrapero720.chloride.impl;

import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.world.attribute.WeatherAttributes;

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

    /** Weather levels of a client level as its environment attributes read them, 0 while the darkening is off. */
    public record Darkening(WeatherAttributes.WeatherAccess levels) implements WeatherAttributes.WeatherAccess {
        @Override
        public float rainLevel() {
            return darkens() ? this.levels.rainLevel() : 0.0F;
        }

        @Override
        public float thunderLevel() {
            return darkens() ? this.levels.thunderLevel() : 0.0F;
        }
    }
}
