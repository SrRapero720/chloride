package me.srrapero720.chloride.impl;

import me.srrapero720.chloride.ChlorideConfig;
import me.jellysquid.mods.sodium.client.gl.shader.ShaderLoader;
import me.jellysquid.mods.sodium.client.gl.shader.uniform.GlUniform;
import me.jellysquid.mods.sodium.client.render.chunk.region.RenderRegion;
import net.minecraft.Util;
import net.minecraft.resources.ResourceLocation;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;
import org.lwjgl.opengl.GL20C;

import java.util.Arrays;

import static me.srrapero720.chloride.Chloride.LOGGER;

/**
 * Fades in the terrain sections that get built for the first time. Sodium draws a whole region with one call, so
 * its terrain shader receives the fade of the 256 sections of the region and each vertex picks its own by the
 * section index it already carries, blending the section from the fog color into its real colors.
 */
public final class ChunkFade {
    private static final Marker IT = MarkerManager.getMarker(ChunkFade.class.getSimpleName());

    // SHADER
    public static final int SECTIONS = RenderRegion.REGION_SIZE;
    public static final String FLAG = "u_ChlorideFading";
    public static final String TABLE = "u_ChlorideFade";
    private static final String VARYING = "v_ChlorideFade";
    private static final String MAIN = "void main() {";
    private static final String VERTEX_ANCHOR = "_vert_init();";
    // EMBEDDIUM'S FRAGMENT STAGE NAMES ITS COLOR diffuseColor
    private static final String FRAGMENT_ANCHOR = "fragColor = _linearFog(diffuseColor,";
    private static final ResourceLocation VERTEX = ResourceLocation.fromNamespaceAndPath("sodium", "blocks/block_layer_opaque.vsh");
    private static final ResourceLocation FRAGMENT = ResourceLocation.fromNamespaceAndPath("sodium", "blocks/block_layer_opaque.fsh");

    // STATE
    private static final long NEVER = Long.MIN_VALUE / 2; // FAR ENOUGH IN THE PAST AND SAFE TO SUBTRACT FROM ANY TIME
    private static boolean patchWarned;

    private ChunkFade() {}

    /** Adds the section fade to the sources of Sodium's terrain shader, or returns them untouched if Sodium changed them. */
    public static String patch(final ResourceLocation name, final String source) {
        final boolean vertex = name.equals(VERTEX);
        if (!vertex && !name.equals(FRAGMENT)) return source;

        final String anchor = vertex ? VERTEX_ANCHOR : FRAGMENT_ANCHOR;
        // THE FRAGMENT STAGE CANNOT READ A FADE THE VERTEX STAGE DOES NOT WRITE, THE PROGRAM WOULD NOT LINK
        if (!source.contains(MAIN) || !source.contains(anchor) || (!vertex && !ShaderLoader.getShaderSource(VERTEX).contains(VARYING))) {
            if (!patchWarned) {
                patchWarned = true;
                LOGGER.warn(IT, "Sodium's terrain shader is not the expected one ({}), chunk fade stays off", name);
            }
            return source;
        }

        if (vertex) {
            return source.replace(MAIN, "uniform int " + FLAG + ";\nuniform float " + TABLE + "[" + SECTIONS + "];\nflat out float " + VARYING + ";\n\n" + MAIN)
                    .replace(anchor, anchor + "\n    " + VARYING + " = " + FLAG + " != 0 ? " + TABLE + "[_draw_id] : 1.0;");
        }
        return source.replace(MAIN, "flat in float " + VARYING + ";\n\n" + MAIN)
                .replace(anchor, "diffuseColor.rgb = mix(u_FogColor.rgb, diffuseColor.rgb, " + VARYING + ");\n    " + anchor);
    }

    public enum Speed {
        OFF(0), FAST(500), SLOW(1_500);

        public final int millis;

        Speed(final int millis) {
            this.millis = millis;
        }
    }

    /** When each section of a region was built for the first time. */
    public static final class Region {
        private final long[] born = new long[SECTIONS];
        private long last = NEVER;

        public Region() {
            Arrays.fill(this.born, NEVER);
        }

        /** Starts the fade of a section, counted from now. */
        public void mark(final int section) {
            this.last = this.born[section] = Util.getMillis();
        }

        /** Writes the fade of every section, from 0 (just built) to 1 (done), and returns false when none is fading. */
        public boolean fill(final float[] fades) {
            final int duration = ChlorideConfig.world.chunkFadeSpeed.millis;
            final long now = Util.getMillis();
            if (now - this.last >= duration) return false;

            for (int i = 0; i < SECTIONS; i++) {
                final float progress = Math.min(1.0F, (now - this.born[i]) / (float) duration);
                fades[i] = progress * progress * (3.0F - 2.0F * progress); // SMOOTHSTEP, SLOW AT BOTH ENDS
            }
            return true;
        }
    }

    /** The fade of every section of the region being drawn. */
    public static final class Uniform extends GlUniform<float[]> {
        public Uniform(final int index) {
            super(index);
        }

        @Override
        public void set(final float[] value) {
            GL20C.glUniform1fv(this.index, value);
        }
    }
}
