package me.srrapero720.chloride.mixins.impl.leaves_culling;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import me.srrapero720.chloride.impl.LeavesCulling;
import me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockOcclusionCache;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Gives leaves culling its depth. {@code skipRendering} knows no position, so it hides every face between two
 * leaves of the same block, and the callers that do know the position bring back the faces that are not buried
 * deep enough.
 */
public class LeavesDepthMixins {
    // EVERY TERRAIN BLOCK EMBEDDIUM RENDERS ASKS THIS CACHE, THE REST GOES THROUGH THE VANILLA RENDERER BELOW
    @Mixin(value = BlockOcclusionCache.class, remap = false)
    public static class SodiumMixin {
        @Unique private final BlockPos.MutableBlockPos chloride$cursor = new BlockPos.MutableBlockPos();

        @ModifyExpressionValue(method = "shouldDrawSide", at = @At(value = "INVOKE", remap = true, target = "Lnet/minecraft/world/level/block/state/BlockState;skipRendering(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;)Z"))
        private boolean chloride$keepShallowLeaves(final boolean skip, final BlockState state, final BlockGetter level, final BlockPos pos, final Direction facing) {
            return skip && !LeavesCulling.shallow(state, level, pos, facing, this.chloride$cursor);
        }
    }

    // THE VANILLA BLOCK RENDERER, STILL USED BY THE MODS THAT DRAW BLOCKS ON THEIR OWN
    @Mixin(Block.class)
    public static class VanillaMixin {
        @ModifyExpressionValue(method = "shouldRenderFace", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;skipRendering(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;)Z"))
        private static boolean chloride$keepShallowLeaves(final boolean skip, final BlockState state, final BlockGetter level, final BlockPos offset, final Direction face, final BlockPos pos) {
            return skip && !LeavesCulling.shallow(state, level, offset, face, null);
        }
    }
}
