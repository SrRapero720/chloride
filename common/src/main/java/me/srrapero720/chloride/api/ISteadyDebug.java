package me.srrapero720.chloride.api;

/** Implemented by the debug overlay: decides once per frame if its text and targets are rebuilt or reused. */
public interface ISteadyDebug {
    /** Returns true when this frame rebuilds the text and the two target raycasts behind it. */
    boolean chloride$schedule();
}
