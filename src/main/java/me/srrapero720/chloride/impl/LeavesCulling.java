package me.srrapero720.chloride.impl;

import me.srrapero720.chloride.ChlorideConfig;
import net.caffeinemc.mods.sodium.client.SodiumClientMod;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class LeavesCulling {
    /** True when fewer leaves than the culling depth cover a leaves face, which keeps that face visible. */
    public static boolean shallow(final BlockState state, final BlockGetter level, final BlockPos pos, final Direction facing, @Nullable final BlockPos.MutableBlockPos cursor) {
        final int depth = ChlorideConfig.world.leavesCulling.depth;
        // DEPTH 1 ONLY ASKS FOR THE NEIGHBOR AND FAST LEAVES ARE OPAQUE, NEITHER NEEDS THE SCAN
        if (depth <= 1 || !(state.getBlock() instanceof LeavesBlock)) return false;
        if (!SodiumClientMod.options().quality.leavesQuality.isFancy(Minecraft.getInstance().options.graphicsMode().get())) return false;

        // SODIUM'S SLICE HOLDS 2 BLOCKS AROUND THE SECTION, ANYTHING FARTHER READS AS AIR AND KEEPS THE FACE.
        // A NULL CURSOR IS FOR CALLERS WITHOUT A SCRATCH POSITION, WHICH THEN ONLY GETS CREATED FOR THE SCAN
        final BlockPos.MutableBlockPos at = cursor != null ? cursor : new BlockPos.MutableBlockPos();
        for (int step = 2; step <= depth; step++) {
            at.set(pos.getX() + facing.getStepX() * step, pos.getY() + facing.getStepY() * step, pos.getZ() + facing.getStepZ() * step);
            if (!(level.getBlockState(at).getBlock() instanceof LeavesBlock)) return true;
        }
        return false;
    }

    /** Culling levels sorted by how much they cull, each with the leaves in a row a face needs in front to be culled. */
    public enum Mode {
        OFF(0), LESS(4), HALF(3), LOT(2), ALL(1);

        public final int depth;

        Mode(final int depth) {
            this.depth = depth;
        }
    }
}
