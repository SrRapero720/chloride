package me.srrapero720.chloride.forge.sodium.api.config;

import me.srrapero720.chloride.forge.sodium.api.config.structure.ConfigBuilder;

/** Entry point a mod implements to declare its options, called on every settings session. */
public interface ConfigEntryPoint {
    void registerConfigLate(ConfigBuilder builder);
}
