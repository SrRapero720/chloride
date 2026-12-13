package me.srrapero720.chloride.impl;

/** Levels of True Brightness, each one a gamma that replaces the vanilla Brightness setting. */
public enum TrueBrightness {
    OFF,
    BRIGHTER,
    BRIGHTEST;

    /** Returns the gamma of this level, or the vanilla one while off. */
    public float gamma(final float vanilla) {
        // VANILLA BLENDS EACH LIGHTMAP PIXEL TOWARDS A BRIGHTER CURVE BY THE GAMMA WITHOUT CAPPING IT AT 1, 15 SATURATES EVERY PIXEL
        return switch (this) {
            case OFF -> vanilla;
            case BRIGHTER -> 5.0F;
            case BRIGHTEST -> 15.0F;
        };
    }
}
