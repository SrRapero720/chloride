package me.srrapero720.chloride.impl.sodium.salty;

import me.srrapero720.chloride.forge.sodium.api.config.StorageEventHandler;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Value of one of Chloride's own option types. Sodium only stores an inert placeholder carrying the name,
 * tooltip and enabled state, so the pending value, the applied value and the binding live here instead.
 */
public abstract class SaltyOption<V> extends SaltyEntry {
    private final StorageEventHandler storage;
    private final Set<ResourceLocation> flags;
    private final Consumer<V> save;
    private final Supplier<V> load;
    private final V fallback;
    private final boolean locked;
    private V applied;
    private V pending;

    private SaltyOption(final ResourceLocation id, @Nullable final Consumer<List<Path>> fileDrop, @Nullable final StorageEventHandler storage,
                        final Set<ResourceLocation> flags, final Consumer<V> save, final Supplier<V> load, final V fallback) {
        super(id, fileDrop);
        this.storage = storage;
        this.flags = flags;
        this.save = save;
        this.load = load;
        this.fallback = fallback;
        this.locked = SaltyOptions.locked(id);
        this.undo();
    }

    /** Returns the value being edited, which the row widgets read and write directly. */
    public V value() {
        return this.pending;
    }

    /** Stages a value, which a locked option refuses. */
    public void value(final V value) {
        if (this.locked) return;
        this.pending = value;
    }

    /** True when the loaded value matches the configured default. */
    public boolean appliedDefault() {
        return Objects.equals(this.applied, this.fallback);
    }

    /** Drops only this option's pending edit without reloading its binding. */
    public void restore() {
        this.pending = this.copy(this.applied);
    }

    // A LOCKED OPTION NEVER COUNTS AS CHANGED, WHICH ALSO KEEPS apply() FROM WRITING A LIST EDITED IN PLACE
    @Override
    public boolean changed() {
        return !this.locked && !Objects.equals(this.pending, this.applied);
    }

    @Override
    public void reset() {
        if (this.locked) return;
        this.pending = this.copy(this.fallback);
    }

    // WRITES THE PENDING VALUE THROUGH THE BINDING. WHOEVER APPLIES FLUSHES THE STORAGE HANDLER AND RUNS THE FLAGS
    @Override
    void apply(final Set<StorageEventHandler> storages, final Set<ResourceLocation> flags) {
        if (!this.changed()) return;
        this.save.accept(this.copy(this.pending));
        // THE BINDING HAS THE LAST WORD: IT MAY CLAMP THE VALUE OR NOT TAKE IT
        this.applied = this.copy(this.load.get());
        this.pending = this.copy(this.applied);
        if (this.storage != null) storages.add(this.storage);
        flags.addAll(this.flags);
    }

    // DROPS THE PENDING VALUE AND READS THE CONFIG AGAIN
    @Override
    void undo() {
        this.applied = this.copy(this.load.get());
        this.pending = this.copy(this.applied);
    }

    // THE CONFIG INSTANCE IS NEVER SHARED WITH THE PENDING STATE, OR EDITING WOULD WRITE THROUGH IT
    protected abstract V copy(V value);

    /** Free text value. */
    public static final class Text extends SaltyOption<String> {
        public final int maxLength;

        Text(final ResourceLocation id, final Consumer<List<Path>> fileDrop, final StorageEventHandler storage, final Set<ResourceLocation> flags,
             final Consumer<String> save, final Supplier<String> load, final String fallback, final int maxLength) {
            super(id, fileDrop, storage, flags, save, load, fallback);
            this.maxLength = maxLength;
        }

        @Override
        protected String copy(final String value) {
            return value;
        }
    }

    /** One string out of a set, shown as a dropdown or as a column of single-choice flags. */
    public static final class Choices extends SaltyOption<String> {
        private final Supplier<List<String>> entries;
        private final boolean radio;

        Choices(final ResourceLocation id, final Consumer<List<Path>> fileDrop, final StorageEventHandler storage, final Set<ResourceLocation> flags,
                final Consumer<String> save, final Supplier<String> load, final String fallback, final Supplier<List<String>> entries, final boolean radio) {
            super(id, fileDrop, storage, flags, save, load, fallback);
            this.entries = entries;
            this.radio = radio;
        }

        /** Returns the values this option can take, resolved every time its row is built. */
        public List<String> entries() {
            return this.entries.get();
        }

        /** True when the values are drawn as one flag row each instead of a dropdown. */
        public boolean radio() {
            return this.radio;
        }

        @Override
        protected String copy(final String value) {
            return value;
        }
    }

    /** List of identifiers, edited entry by entry. */
    public static final class Identifiers extends SaltyOption<List<ResourceLocation>> {
        Identifiers(final ResourceLocation id, final Consumer<List<Path>> fileDrop, final StorageEventHandler storage, final Set<ResourceLocation> flags,
                    final Consumer<List<ResourceLocation>> save, final Supplier<List<ResourceLocation>> load, final List<ResourceLocation> fallback) {
            super(id, fileDrop, storage, flags, save, load, fallback);
        }

        @Override
        protected List<ResourceLocation> copy(final List<ResourceLocation> value) {
            return new ArrayList<>(value);
        }
    }
}
