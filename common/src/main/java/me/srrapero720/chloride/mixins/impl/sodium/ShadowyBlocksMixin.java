package me.srrapero720.chloride.mixins.impl.sodium;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import me.srrapero720.chloride.ChlorideConfig;
import me.jellysquid.mods.sodium.client.model.light.data.LightDataAccess;
import me.jellysquid.mods.sodium.client.model.light.data.QuadLightData;
import me.jellysquid.mods.sodium.client.model.light.smooth.SmoothLightPipeline;
import me.jellysquid.mods.sodium.client.model.quad.ModelQuadView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.DirtPathBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.BitSet;

/**
 * Gives back the vanilla shadows of the faces that sit inside their block (path tops, slabs, stairs). Vanilla
 * lights those faces from the block's own position, where full neighbors occlude them, and Sodium blends that
 * with the position in front of the face by how deep the face sits, which leaves shallow faces almost unshaded.
 */
@Mixin(value = SmoothLightPipeline.class, remap = false)
public class ShadowyBlocksMixin {
    @Shadow @Final private LightDataAccess lightCache;
    @Unique private final ModelBlockRenderer.AmbientOcclusionFace chloride$vanillaFace = new ModelBlockRenderer.AmbientOcclusionFace();
    @Unique private final int[] chloride$vertices = new int[32];
    @Unique private final float[] chloride$shape = new float[12];
    @Unique private final BitSet chloride$shapeFlags = new BitSet(3);
    @Unique private float chloride$shadowyness; // OF THE BLOCK BEING LIT, 0 LEAVES SODIUM'S BLEND AS IS

    @Inject(method = "calculate", at = @At("HEAD"), cancellable = true)
    private void inject$calculate(final ModelQuadView quad, final BlockPos pos, final QuadLightData out, final Direction cullFace, final Direction lightFace, final boolean shade, final CallbackInfo ci) {
        final ChlorideConfig.WorldConfig.ShadingConfig config = ChlorideConfig.world.shading;
        this.chloride$shadowyness = 0.0F;
        if (config.shadowyness == 0 && !config.vanillaPaths) return;

        final BlockAndTintGetter level = this.lightCache.getWorld();
        final BlockState state = level.getBlockState(pos);
        final boolean path = state.getBlock() instanceof DirtPathBlock;
        if (path && config.vanillaPaths) {
            // VANILLA READS THE QUAD SHAPE FROM ITS OWN VERTEX FORMAT, 8 INTS PER VERTEX STARTING WITH THE POSITION
            final int[] vertices = this.chloride$vertices;
            for (int i = 0; i < 4; i++) {
                vertices[i * 8] = Float.floatToRawIntBits(quad.getX(i));
                vertices[i * 8 + 1] = Float.floatToRawIntBits(quad.getY(i));
                vertices[i * 8 + 2] = Float.floatToRawIntBits(quad.getZ(i));
            }
            final ModelBlockRenderer.AmbientOcclusionFace face = this.chloride$vanillaFace;
            Minecraft.getInstance().getBlockRenderer().getModelRenderer().calculateShape(level, state, pos, vertices, lightFace, this.chloride$shape, this.chloride$shapeFlags);
            face.calculate(level, state, pos, lightFace, this.chloride$shape, this.chloride$shapeFlags, shade);
            System.arraycopy(face.brightness, 0, out.br, 0, 4);
            System.arraycopy(face.lightmap, 0, out.lm, 0, 4);
            ci.cancel();
            return;
        }

        // FLUIDS ARE LIT THROUGH THIS PIPELINE TOO AND THEIR SURFACE MUST NOT GET DARK EDGES
        if ((path || !config.onlyPaths) && state.getFluidState().isEmpty()) this.chloride$shadowyness = config.shadowyness / 100.0F;
    }

    // THE DEPTH IS THE WEIGHT OF THE BLOCK'S OWN POSITION IN SODIUM'S BLEND, RAISING IT TOWARDS 1 IS THE VANILLA LOOK.
    // DEPTH 0 IS A FACE ON THE BLOCK BOUNDARY, WHICH VANILLA ALSO LIGHTS FROM THE POSITION IN FRONT. EMBEDDIUM HAS NO INSET GATHER
    @ModifyExpressionValue(method = {"applyParallelFace", "applyNonParallelFace"}, require = 2,
            at = @At(value = "INVOKE", target = "Lme/jellysquid/mods/sodium/client/model/light/smooth/AoNeighborInfo;getDepth(FFF)F"))
    private float modify$depth(final float depth) {
        final float shadowyness = this.chloride$shadowyness;
        return shadowyness == 0.0F || Mth.equal(depth, 0.0F) ? depth : depth + (1.0F - depth) * shadowyness;
    }
}
