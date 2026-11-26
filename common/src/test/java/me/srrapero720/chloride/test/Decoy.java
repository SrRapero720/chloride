package me.srrapero720.chloride.test;

/** The class the canary hook of the tests aims at. With the audit watching it must refuse to load, which proves the audit sees a dead hook. */
public final class Decoy {
    private Decoy() {}

    /** Does nothing. Calling it is what loads the class. */
    public static void touch() {}
}
