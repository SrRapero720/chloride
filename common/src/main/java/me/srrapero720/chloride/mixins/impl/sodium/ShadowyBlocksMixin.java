package me.srrapero720.chloride.mixins.impl.sodium;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.QuadInstance;
import me.srrapero720.chloride.ChlorideConfig;
import net.caffeinemc.mods.sodium.client.model.light.data.LightDataAccess;
import net.caffeinemc.mods.sodium.client.model.light.data.QuadLightData;
import net.caffeinemc.mods.sodium.client.model.light.smooth.SmoothLightPipeline;
import net.caffeinemc.mods.sodium.client.model.quad.ModelQuadView;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockModelLighter;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.DirtPathBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

import static me.srrapero720.chloride.Chloride.LOGGER;

/**
 * Gives back the vanilla shadows of the faces that sit inside their block (path tops, slabs, stairs). Vanilla
 * lights those faces from the block's own position, where full neighbors occlude them, and Sodium blends that
 * with the position in front of the face by how deep the face sits, which leaves shallow faces almost unshaded.
 */
@Mixin(SmoothLightPipeline.class)
public class ShadowyBlocksMixin {
    @Unique private static final Marker chloride$IT = MarkerManager.getMarker("ShadowyBlocks");
    // SODIUM 0.8.15 RENAMED THE VERTEX GETTERS OF ModelQuadView FROM getX TO sodium$getX, THE OLDER BUILDS OF THE RANGE STILL HAVE getX
    @Unique private static final MethodHandle CHLORIDE$X = chloride$getter("X");
    @Unique private static final MethodHandle CHLORIDE$Y = chloride$getter("Y");
    @Unique private static final MethodHandle CHLORIDE$Z = chloride$getter("Z");

    @Shadow @Final private LightDataAccess lightCache;
    // CREATED BY THE THREAD THAT LIGHTS, ITS LIGHT CACHE IS THE THREAD LOCAL ONE OF BlockModelLighter
    @Unique private BlockModelLighter chloride$vanillaFace;
    @Unique private final QuadInstance chloride$vanillaLight = new QuadInstance();
    @Unique private final Vector3f[] chloride$vertices = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
    // ONE QUAD PER FACING AND SHADE FLAG ON THE VERTICES ABOVE, WHICH EVERY PATH QUAD REWRITES. SAFE AS THE PIPELINE NEVER LEAVES ITS THREAD
    @Unique private final BakedQuad[] chloride$shapes = new BakedQuad[12];
    @Unique private float chloride$shadowyness; // OF THE BLOCK BEING LIT, 0 LEAVES SODIUM'S BLEND AS IS

    // NEOFORGE DEPRECATES THE VANILLA CONSTRUCTOR OF BakedQuad.MaterialInfo FOR ONE OF ITS OWN, WHICH THE SHARED CODE CANNOT CALL
    @SuppressWarnings("deprecation")
    @Inject(method = "calculate", at = @At("HEAD"), cancellable = true)
    private void inject$calculate(final ModelQuadView quad, final BlockPos pos, final QuadLightData out, final Direction cullFace, final Direction lightFace, final boolean shade, final boolean enhanced, final CallbackInfo ci) {
        final ChlorideConfig.WorldConfig.ShadingConfig config = ChlorideConfig.world.shading;
        this.chloride$shadowyness = 0.0F;
        if (config.shadowyness == 0 && !config.vanillaPaths) return;

        final BlockAndTintGetter level = this.lightCache.getLevel();
        final BlockState state = level.getBlockState(pos);
        final boolean path = state.getBlock() instanceof DirtPathBlock;
        if (path && config.vanillaPaths && CHLORIDE$X != null && CHLORIDE$Y != null && CHLORIDE$Z != null) {
            // VANILLA READS THE SHAPE OF THE FACE FROM A BAKED QUAD, ONLY ITS POSITIONS, DIRECTION AND SHADE FLAG MATTER THERE
            final Vector3f[] vertices = this.chloride$vertices;
            for (int i = 0; i < 4; i++) vertices[i].set(chloride$vertex(CHLORIDE$X, quad, i), chloride$vertex(CHLORIDE$Y, quad, i), chloride$vertex(CHLORIDE$Z, quad, i));
            final int side = shade ? lightFace.ordinal() + 6 : lightFace.ordinal();
            if (this.chloride$shapes[side] == null) this.chloride$shapes[side] = new BakedQuad(vertices[0], vertices[1], vertices[2], vertices[3], 0L, 0L, 0L, 0L, lightFace, new BakedQuad.MaterialInfo(null, null, null, -1, shade, 0));
            if (this.chloride$vanillaFace == null) this.chloride$vanillaFace = new BlockModelLighter();
            final QuadInstance light = this.chloride$vanillaLight;
            this.chloride$vanillaFace.prepareQuadAmbientOcclusion(level, state, pos, this.chloride$shapes[side], light);
            // THE BRIGHTNESS COMES BACK AS A GRAY COLOR, EVERY CHANNEL CARRIES IT
            for (int i = 0; i < 4; i++) {
                out.br[i] = ARGB.redFloat(light.getColor(i));
                out.lm[i] = light.getLightCoords(i);
            }
            ci.cancel();
            return;
        }

        // FLUIDS ARE LIT THROUGH THIS PIPELINE TOO AND THEIR SURFACE MUST NOT GET DARK EDGES
        if ((path || !config.onlyPaths) && state.getFluidState().isEmpty()) this.chloride$shadowyness = config.shadowyness / 100.0F;
    }

    // THE DEPTH IS THE WEIGHT OF THE BLOCK'S OWN POSITION IN SODIUM'S BLEND, RAISING IT TOWARDS 1 IS THE VANILLA LOOK.
    // DEPTH 0 IS A FACE ON THE BLOCK BOUNDARY, WHICH VANILLA ALSO LIGHTS FROM THE POSITION IN FRONT
    @ModifyExpressionValue(method = {"applyParallelFace", "applyNonParallelFace", "gatherInsetFace"}, require = 3,
            at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/model/light/smooth/AoNeighborInfo;getDepth(FFF)F"))
    private float modify$depth(final float depth) {
        final float shadowyness = this.chloride$shadowyness;
        return shadowyness == 0.0F || Mth.equal(depth, 0.0F) ? depth : depth + (1.0F - depth) * shadowyness;
    }

    // UTILITY
    // THE GETTER OF ONE AXIS UNDER EITHER NAME, NULL LEAVES THE VANILLA PATH LIGHTING OFF
    @Unique
    private static MethodHandle chloride$getter(final String axis) {
        final MethodType type = MethodType.methodType(float.class, int.class);
        for (final String name: new String[] {"sodium$get" + axis, "get" + axis}) {
            try { return MethodHandles.publicLookup().findVirtual(ModelQuadView.class, name, type); } catch (final ReflectiveOperationException ignored) {}
        }
        LOGGER.warn(chloride$IT, "Sodium's ModelQuadView has no get{} under a known name, Vanilla Path Lighting stays off", axis);
        return null;
    }

    @Unique
    private static float chloride$vertex(final MethodHandle getter, final ModelQuadView quad, final int vertex) {
        try {
            return (float) getter.invokeExact(quad, vertex);
        } catch (final Throwable e) {
            throw new IllegalStateException("Cannot read vertex " + vertex + " of a Sodium quad", e);
        }
    }
}
