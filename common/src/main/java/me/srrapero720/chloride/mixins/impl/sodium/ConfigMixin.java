package me.srrapero720.chloride.mixins.impl.sodium;

import me.srrapero720.chloride.impl.sodium.salty.SaltyOptions;
import net.caffeinemc.mods.sodium.api.config.StorageEventHandler;
import net.caffeinemc.mods.sodium.client.config.structure.Config;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;

/**
 * Applies Chloride's option types along Sodium's own, so their storage handlers and flags join Sodium's: each
 * handler is flushed once and each flag hook runs once per Apply, whichever kind of option raised it.
 */
@Mixin(Config.class)
public class ConfigMixin {
    @Shadow @Final private Set<StorageEventHandler> pendingStorageHandlers;

    // THE FIRST STORE IS THE FLAG SET THE METHOD OPENS WITH, NULL UNTIL AN OPTION RAISES ONE. CHLORIDE'S VALUES ARE WRITTEN
    // THERE, BEFORE SODIUM'S
    @ModifyVariable(method = "applyAllOptions", at = @At(value = "STORE", ordinal = 0))
    private Set<ResourceLocation> chloride$applySalty(@Nullable final Set<ResourceLocation> flags) {
        final Set<ResourceLocation> salty = SaltyOptions.applyAll(this.pendingStorageHandlers);
        if (flags == null) return salty;
        if (salty != null) flags.addAll(salty);
        return flags;
    }

    // THE FLAG HOOKS RUN LAST AND CAN CHANGE WHAT A BINDING READS, LIKE A SHADER PACK THAT FAILS TO LOAD
    @Inject(method = "applyAllOptions", at = @At("RETURN"))
    private void chloride$readSalty(final CallbackInfo ci) {
        SaltyOptions.undoAll();
    }
}
