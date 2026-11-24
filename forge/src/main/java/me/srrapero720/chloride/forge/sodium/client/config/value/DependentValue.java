package me.srrapero720.chloride.forge.sodium.client.config.value;

import me.srrapero720.chloride.forge.sodium.client.config.structure.Config;

/** Value of an option property, resolved against the config of the session. */
@FunctionalInterface
public interface DependentValue<V> {
    V get(Config config);
}
