package me.srrapero720.chloride.mixins.impl.leaves_culling;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.LeavesCulling;
import net.caffeinemc.mods.sodium.client.render.frapi.render.AbstractBlockRenderContext;
import net.caffeinemc.mods.sodium.client.util.DirectionUtil;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Hides the quads without a cull face of the leaves that have their six sides culled. Resource packs like Better
 * Leaves build their bushy planes out of those quads, which no side can cull and would fill the inside of a tree.
 */
@Mixin(AbstractBlockRenderContext.class)
public abstract class BuriedLeavesMixin {
    @Shadow protected BlockState state;
    @Shadow private boolean enableCulling;

    @Shadow public abstract boolean isFaceCulled(@Nullable Direction face);

    @ModifyReturnValue(method = "isFaceCulled", at = @At("RETURN"))
    private boolean chloride$cullBuriedLeaves(final boolean culled, @Nullable final Direction face) {
        if (culled || face != null || !this.enableCulling) return culled;
        if (ChlorideConfig.world.leavesCulling == LeavesCulling.Mode.OFF || !(this.state.getBlock() instanceof LeavesBlock)) return false;

        // THE SIDES ARE CACHED BY THE CONTEXT, AND THE MODEL ASKS FOR ALL OF THEM BEFORE ITS UNCULLED QUADS
        for (final Direction side: DirectionUtil.ALL_DIRECTIONS) {
            if (!this.isFaceCulled(side)) return false;
        }
        return true;
    }
}
