package me.srrapero720.chloride;

import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;

/** Loader services the shared code cannot reach by itself, implemented once per loader project. */
public interface Platform {

    /** Returns true when a mod with that id is present, usable before the mods get constructed. */
    boolean installed(String modid);

    /** Returns the display name of a mod, or null when no mod has that id. */
    @Nullable String modName(String modid);

    /** Returns the game directory. */
    Path gameDir();

    /** Returns the path of a file or folder shipped inside the Chloride jar. */
    Path resource(String path);

    /** Announces that the Fast Blocks option of chests or beds changed. */
    void fastBlocksUpdated(boolean chests);

    /** Resets the OpenGL state caches the loader adds next to the ones of the game, for a context that was just created. */
    void resetGlCaches();
}
