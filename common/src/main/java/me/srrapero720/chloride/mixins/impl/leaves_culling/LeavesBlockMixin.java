package me.srrapero720.chloride.mixins.impl.leaves_culling;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.LeavesCulling;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = LeavesBlock.class, priority = 1100)
public class LeavesBlockMixin extends Block {
    public LeavesBlockMixin(final Properties pProperties) {
        super(pProperties);
    }

    // THE GAME DECLARES LeavesBlock#skipRendering ITSELF ON THIS VERSION AND SODIUM NO LONGER OVERRIDES IT, SO ITS
    // RESULT IS AUGMENTED. ONLY LEAVES OF THE SAME BLOCK HIDE EACH OTHER, LeavesDepthMixins THEN KEEPS THE SHALLOW FACES
    @ModifyReturnValue(method = "skipRendering", at = @At("RETURN"))
    private boolean chloride$cullLeaves(final boolean skipped, final BlockState state, final BlockState neighborState, final Direction direction) {
        return skipped || (ChlorideConfig.world.leavesCulling != LeavesCulling.Mode.OFF && neighborState.getBlock() == this);
    }
}
