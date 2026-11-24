package me.srrapero720.chloride.forge.sodium.api.config.option;

/** Range of an integer option: every value from {@code min} to {@code max} in steps of {@code step}. */
public record SteppedValidator(int min, int max, int step) {}
