package me.srrapero720.chloride.mixins.impl.sodium;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.srrapero720.chloride.api.IChunkFadeRegion;
import me.srrapero720.chloride.api.IChunkFadeShader;
import me.srrapero720.chloride.impl.ChunkFade;
import me.jellysquid.mods.sodium.client.gl.GlObject;
import me.jellysquid.mods.sodium.client.gl.shader.ShaderLoader;
import me.jellysquid.mods.sodium.client.gl.shader.uniform.GlUniformInt;
import me.jellysquid.mods.sodium.client.render.chunk.DefaultChunkRenderer;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSection;
import me.jellysquid.mods.sodium.client.render.chunk.data.BuiltSectionInfo;
import me.jellysquid.mods.sodium.client.render.chunk.region.RenderRegion;
import me.jellysquid.mods.sodium.client.render.chunk.shader.ChunkShaderInterface;
import me.jellysquid.mods.sodium.client.render.chunk.shader.ChunkShaderOptions;
import me.jellysquid.mods.sodium.client.render.chunk.shader.ShaderBindingContext;
import me.jellysquid.mods.sodium.client.render.viewport.CameraTransform;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL20C;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hooks of {@link ChunkFade} into Sodium, which shader packs skip because Iris draws the terrain with its own shaders. */
public class ChunkFadeMixins {
    @Mixin(value = ShaderLoader.class, remap = false)
    public static class LoaderMixin {
        @ModifyReturnValue(method = "getShaderSource", at = @At("RETURN"))
        private static String chloride$patchTerrain(final String source, final ResourceLocation name) {
            return ChunkFade.patch(name, source);
        }
    }

    @Mixin(value = ChunkShaderInterface.class, remap = false)
    public static class InterfaceMixin implements IChunkFadeShader {
        @Unique private final float[] chloride$fades = new float[ChunkFade.SECTIONS];
        @Unique private GlUniformInt chloride$flag;
        @Unique private ChunkFade.Uniform chloride$table;
        @Unique private boolean chloride$fading; // LAST FLAG SENT, THE PROGRAM KEEPS IT BETWEEN DRAWS

        // BOTH UNIFORMS ARE MISSING WHEN THE SHADER COULD NOT BE PATCHED. EMBEDDIUM THROWS ON A MISSING UNIFORM AND HAS
        // NO OPTIONAL BINDING, SO THE PROGRAM BEHIND THE CONTEXT IS ASKED DIRECTLY. OCULUS SUBCLASSES THIS INTERFACE
        // FOR SHADER PACKS WITH A CONTEXT THAT IS NO PROGRAM, AND THOSE SHADERS ARE NOT PATCHED ANYWAY
        @Inject(method = "<init>", at = @At("RETURN"))
        private void chloride$bindFade(final ShaderBindingContext context, final ChunkShaderOptions options, final CallbackInfo ci) {
            if (!(context instanceof final GlObject program)) return;
            final int flag = GL20C.glGetUniformLocation(program.handle(), ChunkFade.FLAG);
            final int table = GL20C.glGetUniformLocation(program.handle(), ChunkFade.TABLE);
            this.chloride$flag = flag < 0 ? null : new GlUniformInt(flag);
            this.chloride$table = table < 0 ? null : new ChunkFade.Uniform(table);
        }

        @Override
        public void chloride$fade(final ChunkFade.Region region) {
            if (this.chloride$flag == null || this.chloride$table == null) return;

            final boolean fading = region.fill(this.chloride$fades);
            if (fading) this.chloride$table.set(this.chloride$fades);
            if (fading == this.chloride$fading) return;
            this.chloride$fading = fading;
            this.chloride$flag.setInt(fading ? 1 : 0);
        }
    }

    @Mixin(value = RenderRegion.class, remap = false)
    public static class RegionMixin implements IChunkFadeRegion {
        @Unique private final ChunkFade.Region chloride$fade = new ChunkFade.Region();

        @Override
        public ChunkFade.Region chloride$fade() {
            return this.chloride$fade;
        }
    }

    @Mixin(value = RenderSection.class, remap = false)
    public static class SectionMixin {
        @Shadow @Final private RenderRegion region;
        @Shadow @Final private int sectionIndex;
        @Shadow private boolean built;

        // ONLY THE FIRST BUILD FADES, A REBUILD AFTER A BLOCK CHANGE LEAVES THE SECTION AS IT IS
        @Inject(method = "setRenderState", at = @At("HEAD"))
        private void chloride$startFade(final BuiltSectionInfo info, final CallbackInfo ci) {
            if (!this.built) ((IChunkFadeRegion) this.region).chloride$fade().mark(this.sectionIndex);
        }
    }

    @Mixin(value = DefaultChunkRenderer.class, remap = false)
    public static class RendererMixin {
        // THE REGION OFFSET IS SET RIGHT BEFORE EACH REGION IS DRAWN, WHICH IS WHEN ITS FADES MUST BE IN PLACE TOO
        @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lme/jellysquid/mods/sodium/client/render/chunk/DefaultChunkRenderer;setModelMatrixUniforms(Lme/jellysquid/mods/sodium/client/render/chunk/shader/ChunkShaderInterface;Lme/jellysquid/mods/sodium/client/render/chunk/region/RenderRegion;Lme/jellysquid/mods/sodium/client/render/viewport/CameraTransform;)V"))
        private void chloride$fadeRegion(final ChunkShaderInterface shader, final RenderRegion region, final CameraTransform camera, final Operation<Void> original) {
            original.call(shader, region, camera);
            if (shader instanceof final IChunkFadeShader fade) fade.chloride$fade(((IChunkFadeRegion) region).chloride$fade());
        }
    }
}
