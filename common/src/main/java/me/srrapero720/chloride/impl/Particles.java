package me.srrapero720.chloride.impl;

import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public final class Particles {
    /** Prefix of the option id of a particle toggle: {@code chloride:particle/<namespace>/<path>}. */
    public static final String OPTION = "particle";

    private Particles() {}

    /** Returns whether the config turns this particle off, by its id or through a {@code modid:all} entry. */
    public static boolean disabled(final ResourceLocation id) {
        // AN UNREGISTERED PARTICLE TYPE HAS NO ID
        return id != null && EntityCulling.isWhitelisted(id, ChlorideConfig.particles.disabled);
    }

    /** Turns one particle on or off in the config. */
    public static void toggle(final ResourceLocation id, final boolean enabled) {
        if (enabled != disabled(id)) return;

        // THE LIST IS REPLACED, NEVER EDITED: WATERCONFIG SAVES IT FROM ITS OWN THREAD AND THE PARTICLE TYPES CACHE BY INSTANCE
        final List<ResourceLocation> disabled = new ArrayList<>(ChlorideConfig.particles.disabled);
        if (!enabled) disabled.add(id);
        else {
            disabled.remove(id);
            // A modid:all ENTRY STILL COVERS IT, SO THE ENTRY IS SPLIT INTO EVERY OTHER PARTICLE OF THAT MOD
            if (disabled.remove(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "all"))) {
                for (final ResourceLocation other: BuiltInRegistries.PARTICLE_TYPE.keySet()) {
                    if (other.getNamespace().equals(id.getNamespace()) && !other.equals(id) && !disabled.contains(other)) disabled.add(other);
                }
            }
        }
        ChlorideConfig.particles.disabled = disabled;
    }
}
