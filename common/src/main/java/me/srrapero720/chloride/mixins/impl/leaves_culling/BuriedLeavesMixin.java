package me.srrapero720.chloride.mixins.impl.leaves_culling;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockOcclusionCache;
import me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderContext;
import me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer;
import me.jellysquid.mods.sodium.client.util.DirectionUtil;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.LeavesCulling;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.LeavesBlock;
import org.embeddedt.embeddium.render.frapi.IndigoBlockRenderContext;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/**
 * Hides the quads without a cull face of the leaves that have their six sides culled. Resource packs like Better
 * Leaves build their bushy planes out of those quads, which no side can cull and would fill the inside of a tree.
 */
@Mixin(value = BlockRenderer.class, remap = false)
public abstract class BuriedLeavesMixin {
    @Shadow @Final private BlockOcclusionCache occlusionCache;

    // THE MODEL IS ASKED FOR THE QUADS OF EACH SIDE FIRST AND FOR ITS UNCULLED ONES LAST, THE SECOND getGeometry CALL
    @ModifyExpressionValue(method = "renderModel", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lme/jellysquid/mods/sodium/client/render/chunk/compile/pipeline/BlockRenderer;getGeometry(Lme/jellysquid/mods/sodium/client/render/chunk/compile/pipeline/BlockRenderContext;Lnet/minecraft/core/Direction;)Ljava/util/List;"))
    private List<BakedQuad> chloride$cullBuriedLeaves(final List<BakedQuad> quads, @Local(argsOnly = true) final BlockRenderContext ctx) {
        if (quads.isEmpty() || ChlorideConfig.world.leavesCulling == LeavesCulling.Mode.OFF || !(ctx.state().getBlock() instanceof LeavesBlock)) return quads;
        for (final Direction side: DirectionUtil.ALL_DIRECTIONS) {
            if (this.occlusionCache.shouldDrawSide(ctx.state(), ctx.localSlice(), ctx.pos(), side)) return quads;
        }
        return List.of();
    }

    // EMBEDDIUM DRAWS THE MODELS OF FABRIC'S RENDERING API THROUGH INDIGO, ONLY PRESENT WITH IT (SEE MixinPlugin)
    @Mixin(value = IndigoBlockRenderContext.class, remap = false)
    public abstract static class Indigo {
        @Shadow private BlockRenderContext currentContext;

        @Shadow public abstract boolean isFaceCulled(@Nullable Direction face);

        @ModifyReturnValue(method = "isFaceCulled", at = @At("RETURN"))
        private boolean chloride$cullBuriedLeaves(final boolean culled, @Nullable final Direction face) {
            if (culled || face != null) return culled;
            if (ChlorideConfig.world.leavesCulling == LeavesCulling.Mode.OFF || !(this.currentContext.state().getBlock() instanceof LeavesBlock)) return false;

            // THE SIDES ARE CACHED BY THE CONTEXT, AND THE MODEL ASKS FOR ALL OF THEM BEFORE ITS UNCULLED QUADS
            for (final Direction side: DirectionUtil.ALL_DIRECTIONS) {
                if (!this.isFaceCulled(side)) return false;
            }
            return true;
        }
    }
}
