package me.srrapero720.chloride.fabric.mixins;

import me.srrapero720.chloride.impl.FastBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.RepositorySource;
import org.apache.commons.lang3.ArrayUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// STANDS IN FOR THE AddPackFindersEvent OF NEOFORGE
@Mixin(Minecraft.class)
public class FastBlocksPackMixin {

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/repository/PackRepository;<init>([Lnet/minecraft/server/packs/repository/RepositorySource;)V"))
    private RepositorySource[] chloride$packs(final RepositorySource[] sources) {
        return ArrayUtils.add(sources, FastBlocks.source());
    }
}
