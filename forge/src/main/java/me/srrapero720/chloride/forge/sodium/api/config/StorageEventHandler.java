package me.srrapero720.chloride.forge.sodium.api.config;

/** Flushes the storage of a group of options once they have been written to their bindings. */
@FunctionalInterface
public interface StorageEventHandler {
    /** Runs after every changed option of the group has been written, to persist their storage. */
    void afterSave();
}
