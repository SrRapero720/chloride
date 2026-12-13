package me.srrapero720.chloride.impl.sodium.salty;

import me.srrapero720.chloride.forge.sodium.api.config.StorageEventHandler;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Anything Chloride keeps on its side for an option Sodium only stores as a placeholder. Entries without a
 * value (plain actions) inherit the no-op state handling, so the registry treats every kind the same way.
 */
public abstract class SaltyEntry {
    public final ResourceLocation id;
    private final Consumer<List<Path>> fileDrop;

    SaltyEntry(final ResourceLocation id, @Nullable final Consumer<List<Path>> fileDrop) {
        this.id = id;
        this.fileDrop = fileDrop;
    }

    /** Takes the files dropped on the screen while this entry is on show, false when it wants none. */
    public boolean drop(final List<Path> paths) {
        if (this.fileDrop == null) return false;
        this.fileDrop.accept(paths);
        return true;
    }

    /** True while the entry holds a value that was not applied. */
    public boolean changed() {
        return false;
    }

    /** Stages the default value of the entry. */
    public void reset() {}

    // ADDS THE STORAGE HANDLER AND THE FLAGS OF THE ENTRY WHEN IT WROTE A CHANGE
    void apply(final Set<StorageEventHandler> storages, final Set<ResourceLocation> flags) {}

    void undo() {}
}
