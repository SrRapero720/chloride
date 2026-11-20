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

    // SODIUM OVERRIDES LeavesBlock#skipRendering IN ITS OWN MIXIN (DEFAULT PRIORITY 1000). A SECOND
    // OVERRIDE HERE WOULD COLLIDE, SO WE RAISE OUR PRIORITY TO APPLY AFTER SODIUM AND AUGMENT ITS RESULT.
    // ONLY LEAVES OF THE SAME BLOCK HIDE EACH OTHER, LeavesDepthMixins THEN KEEPS THE SHALLOW FACES
    @ModifyReturnValue(method = "skipRendering", at = @At("RETURN"))
    private boolean chloride$cullLeaves(final boolean sodiumReturned, final BlockState state, final BlockState neighborState, final Direction direction) {
        return sodiumReturned || (ChlorideConfig.world.leavesCulling != LeavesCulling.Mode.OFF && neighborState.getBlock() == this);
    }
}
