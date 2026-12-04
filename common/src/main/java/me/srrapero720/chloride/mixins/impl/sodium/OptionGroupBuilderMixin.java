package me.srrapero720.chloride.mixins.impl.sodium;

import me.srrapero720.chloride.impl.sodium.OptionInsertions;
import me.srrapero720.chloride.impl.sodium.salty.SaltyOptions;
import me.srrapero720.chloride.forge.sodium.api.config.structure.OptionBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.OptionGroupBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Swaps Chloride's option builders for the Sodium placeholder they carry, since the group can only build
 * Sodium's own option types, and performs the insertions queued after an option of another mod.
 */
@Mixin(targets = "me.srrapero720.chloride.forge.sodium.client.config.builder.OptionGroupBuilderImpl", remap = false)
public class OptionGroupBuilderMixin {
    @ModifyVariable(method = "addOption", at = @At("HEAD"), argsOnly = true)
    private OptionBuilder chloride$delegate(final OptionBuilder option) {
        return SaltyOptions.delegate(option, null);
    }

    @Inject(method = "addOption", at = @At("HEAD"), cancellable = true)
    private void chloride$skipHidden(final OptionBuilder option, final CallbackInfoReturnable<OptionGroupBuilder> cir) {
        // THE HOOK ABOVE RUNS FIRST AND UNWRAPS CHLORIDE'S BUILDERS. ONE STILL WRAPPED WOULD CARRY NO ID TO CHECK
        if (!(option instanceof final OptionBuilderAccessor sodium)) return;
        if (!SaltyOptions.hidden(sodium.chloride$id())) return;
        // WHAT WAS QUEUED AFTER THE HIDDEN OPTION STILL TAKES ITS PLACE, THE RETURN HOOK NEVER SEES A CANCELLED CALL
        final OptionBuilder queued = OptionInsertions.take(sodium.chloride$id());
        if (queued != null) ((OptionGroupBuilder) this).addOption(queued);
        cir.setReturnValue((OptionGroupBuilder) this);
    }

    @Inject(method = "addOption", at = @At("RETURN"))
    private void chloride$insertAfter(final OptionBuilder option, final CallbackInfoReturnable<OptionGroupBuilder> cir) {
        final OptionBuilder queued = OptionInsertions.take(((OptionBuilderAccessor) option).chloride$id());
        // THE INSERTED OPTION HAS AN ID OF ITS OWN, SO IT CANNOT QUEUE ANOTHER INSERTION BEHIND ITSELF
        if (queued != null) cir.getReturnValue().addOption(queued);
    }
}
