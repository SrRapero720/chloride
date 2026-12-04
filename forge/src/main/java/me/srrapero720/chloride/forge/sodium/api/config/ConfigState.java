package me.srrapero720.chloride.forge.sodium.api.config;

import net.minecraft.resources.ResourceLocation;

/** Read access to the pending values of the options of the current settings session. */
public interface ConfigState {
    /** Dependency marker of values that must be recomputed whenever the screen is rebuilt. */
    ResourceLocation UPDATE_ON_REBUILD = ResourceLocation.parse("__meta__:update_on_rebuild");

    /** Returns the pending value of the boolean option {@code id}. */
    boolean readBooleanOption(ResourceLocation id);

    /** Returns the pending value of the integer option {@code id}. */
    int readIntOption(ResourceLocation id);

    /** Returns the pending constant of the enum option {@code id}, whose constants are of {@code enumClass}. */
    <E extends Enum<E>> E readEnumOption(ResourceLocation id, Class<E> enumClass);
}
