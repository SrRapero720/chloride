package me.srrapero720.chloride.mixins.impl.sodium;

import com.llamalad7.mixinextras.sugar.Local;
import me.srrapero720.chloride.impl.sodium.salty.SaltyOptions;
import me.srrapero720.chloride.forge.sodium.api.config.structure.OptionBuilder;
import me.srrapero720.chloride.forge.sodium.api.config.structure.PageBuilder;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Lets Chloride's option types replace an option of another mod, swapping the builder for the Sodium
 * placeholder it carries, the same way {@code OptionGroupBuilderMixin} does when adding one to a group.
 * A lock on the replaced or overlaid option reaches whatever takes its place.
 */
@Mixin(targets = "me.srrapero720.chloride.forge.sodium.client.config.builder.ModOptionsBuilderImpl", remap = false)
public class ModOptionsBuilderMixin {
    @Shadow @Final private String configId;

    // THE * ALSO COVERS THE PRIORITY OVERLOADS OF SODIUM 0.8.13, THE ONES THAT CAST THE BUILDER
    @ModifyVariable(method = {"registerOptionReplacement*", "registerOptionOverlay*"}, at = @At("HEAD"), argsOnly = true)
    private OptionBuilder chloride$delegate(final OptionBuilder option, @Local(argsOnly = true) final ResourceLocation target) {
        return SaltyOptions.delegate(option, target);
    }

    // A PAGE ANOTHER MOD USES TO JUMP INTO ITS OWN SCREEN CAN BE TRADED FOR ONE THAT LIVES IN THE SETTINGS
    @ModifyVariable(method = "addPage", at = @At("HEAD"), argsOnly = true)
    private PageBuilder chloride$replacePage(final PageBuilder page) {
        final PageBuilder replacement = SaltyOptions.replacement(this.configId, ((PageBuilderAccessor) page).chloride$name());
        return replacement == null ? page : replacement;
    }
}
