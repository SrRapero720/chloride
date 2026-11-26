package me.srrapero720.chloride.api;

import net.minecraft.resources.ResourceLocation;

public interface IParticleTypeData {
    /** Returns the registry id of this particle type, or {@code null} when it was never registered. */
    ResourceLocation getId();
    /** True while the config turns this particle type off. */
    boolean chloride$disabled();
}
