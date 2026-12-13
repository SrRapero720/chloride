package me.srrapero720.chloride.test;

/** Values the probe hooks write from the render thread and the tests read. Counters only ever grow. */
public final class Probes {
    // TERRAIN FOG AS THE SHADER RECEIVES IT
    public static volatile float fogStart = Float.NaN;
    public static volatile float fogEnd = Float.NaN;
    public static volatile int fogs;

    public static volatile int backgrounds; // MENU BACKGROUNDS DRAWN
    public static volatile int pies; // PROFILER CHARTS DRAWN
    public static volatile String entities; // "E: drawn/total" OF THE LAST FRAME, THE LINE OF THE DEBUG SCREEN
    public static volatile String opened; // LAST FILE OR LINK THE GAME TRIED TO HAND TO THE DESKTOP
    public static volatile int irisReloads; // RELOADS OF IRIS, WHOEVER ASKED
    public static volatile float gamma = Float.NaN; // GAMMA OF THE LAST LIGHTMAP, BUILT BY THE SHADER OR BY TRUE DARKNESS

    private Probes() {}
}
