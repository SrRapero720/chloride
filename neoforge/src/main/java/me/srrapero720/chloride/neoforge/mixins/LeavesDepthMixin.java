package me.srrapero720.chloride.neoforge.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import me.srrapero720.chloride.impl.LeavesCulling;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// NEOFORGE RENDERS VANILLA BLOCKS THROUGH ITS OWN Block#shouldRenderFace OVERLOAD, THE ONE THAT KNOWS THE POSITION
// SAME JOB AS LeavesDepthMixins$VanillaMixin OF THE SHARED CODE
@Mixin(Block.class)
public class LeavesDepthMixin {
    @ModifyExpressionValue(method = "shouldRenderFace(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;)Z", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;skipRendering(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;)Z"))
    private static boolean chloride$keepShallowLeaves(final boolean skip, final BlockGetter level, final BlockPos pos, final BlockState state, final BlockState neighbor, final Direction face) {
        return skip && !LeavesCulling.shallow(state, level, pos, face, null);
    }
}
