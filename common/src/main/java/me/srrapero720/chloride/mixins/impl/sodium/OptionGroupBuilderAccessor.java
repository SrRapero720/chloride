package me.srrapero720.chloride.mixins.impl.sodium;

import me.srrapero720.chloride.forge.sodium.client.config.structure.Option;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/** Exposes the options a group has taken so far, so empty groups can be spotted before they are built. */
@Mixin(targets = "me.srrapero720.chloride.forge.sodium.client.config.builder.OptionGroupBuilderImpl", remap = false)
public interface OptionGroupBuilderAccessor {
    @Accessor("options")
    List<Option> chloride$options();
}
