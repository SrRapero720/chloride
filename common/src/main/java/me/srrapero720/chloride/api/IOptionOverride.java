package me.srrapero720.chloride.api;

import java.util.function.BooleanSupplier;

/** Implemented by Embeddium's options: lets another mod's provider take over the enabled state. */
public interface IOptionOverride {
    void chloride$enabled(BooleanSupplier provider);
}
