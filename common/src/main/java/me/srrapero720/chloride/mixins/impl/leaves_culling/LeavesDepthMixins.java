package me.srrapero720.chloride.mixins.impl.leaves_culling;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import me.srrapero720.chloride.impl.LeavesCulling;
import net.caffeinemc.mods.sodium.client.render.model.AbstractBlockRenderContext;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Gives leaves culling its depth. {@code skipRendering} knows no position, so it hides every face between two
 * leaves of the same block, and the callers that do know the position bring back the faces that are not buried
 * deep enough.
 */
public class LeavesDepthMixins {
    // EVERY BLOCK SODIUM RENDERS ASKS ITS BLOCK RENDER CONTEXT
    @Mixin(AbstractBlockRenderContext.class)
    public static abstract class SodiumMixin {
        @Shadow protected BlockAndTintGetter level;
        @Shadow protected BlockState state;
        @Shadow protected BlockPos pos;
        @Unique private final BlockPos.MutableBlockPos chloride$cursor = new BlockPos.MutableBlockPos();

        @ModifyExpressionValue(method = "shouldDrawSide", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;skipRendering(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;)Z"))
        private boolean chloride$keepShallowLeaves(final boolean skip, final Direction facing) {
            return skip && !LeavesCulling.shallow(this.state, this.level, this.pos, facing, this.chloride$cursor);
        }
    }

    // THE VANILLA BLOCK RENDERER, STILL USED BY THE MODS THAT DRAW BLOCKS ON THEIR OWN. VANILLA Block#shouldRenderFace
    // KNOWS NO POSITION, SO THE FACE COMES BACK HERE. NEOFORGE RENDERS THROUGH ITS OWN OVERLOAD (LeavesDepthMixin THERE)
    @Mixin(ModelBlockRenderer.class)
    public static class VanillaMixin {
        @ModifyReturnValue(method = "shouldRenderFace(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/world/level/block/state/BlockState;ZLnet/minecraft/core/Direction;Lnet/minecraft/core/BlockPos;)Z", at = @At("RETURN"))
        private static boolean chloride$keepShallowLeaves(final boolean render, final BlockAndTintGetter level, final BlockState state, final boolean checkSides, final Direction face, final BlockPos neighbor) {
            // THE CHEAP TESTS GO FIRST, THE LEAVES CHECK ALSO SPARES THE POSITION OF EVERY OTHER BLOCK
            return render || (state.getBlock() instanceof LeavesBlock && LeavesCulling.shallow(state, level, neighbor.relative(face.getOpposite()), face, null)
                    && state.skipRendering(level.getBlockState(neighbor), face));
        }
    }
}
