package me.srrapero720.chloride.api;

import net.minecraft.resources.Identifier;

public interface IParticleTypeData {
    /** Returns the registry id of this particle type, or {@code null} when it was never registered. */
    Identifier getId();
    /** True while the config turns this particle type off. */
    boolean chloride$disabled();
}
