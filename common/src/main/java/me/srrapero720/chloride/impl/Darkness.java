package me.srrapero720.chloride.impl;

import com.mojang.blaze3d.platform.NativeImage;
import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import org.joml.Vector3fc;
import org.joml.Vector4f;


public class Darkness {
	public static final double MIN = 0.03D;

	/** Returns a fog color dimmed by {@code factor}, never below the minimum that keeps it visible. */
	public static Vector4f getFogColor(final Vector4f vanilla, final double factor) {
		if (factor == 1.0) return vanilla;
        return vanilla.set((float) Math.max(MIN, vanilla.x * factor), (float) Math.max(MIN, vanilla.y * factor), (float) Math.max(MIN, vanilla.z * factor), vanilla.w);
	}

    private static boolean isDark(final Level world) {
		if (ChlorideConfig.darkness.mode == DarkMode.VANILLA) return false;

		final ResourceKey<Level> dimType = world.dimension();

		if (dimType == Level.OVERWORLD) {
			return ChlorideConfig.darkness.onOverworld;
		} else if (dimType == Level.NETHER) {
			return ChlorideConfig.darkness.onNether;
		} else if (dimType == Level.END) {
			return ChlorideConfig.darkness.onEnd;
		} else if (EntityCulling.isWhitelisted(dimType.identifier(), ChlorideConfig.darkness.dimensionWhitelist)) {
            return true;
        } else if (world.dimensionType().hasSkyLight()) {
			return ChlorideConfig.darkness.byDefault;
		} else {
			return ChlorideConfig.darkness.onNoSkyLight;
		}
	}

	private static float skyFactor(final Level world) {
        if (!isDark(world)) return 1;

        // BLOCK LIGHT ONLY TURNS THE SKY OFF EVERYWHERE, THE SAME WAY A DIMENSION WITHOUT SKY LIGHT HAS IT
        if (ChlorideConfig.darkness.blockLightOnly || !world.dimensionType().hasSkyLight()) return 0;

        // SUN_ANGLE IS 0 AT NOON AND 180 AT MIDNIGHT
        final var probe = Minecraft.getInstance().gameRenderer.getMainCamera().attributeProbe();
        final float angle = Mth.positiveModulo(probe.getValue(EnvironmentAttributes.SUN_ANGLE, 0f) / 360f, 1f);
        if (!(angle > 0.25f) || !(angle < 0.75f)) return 1;


		final float oldWeight = Math.max(0, (Math.abs(angle - 0.5f) - 0.2f)) * 20;
        // FULL MOON (INDEX 0) = 1.0 BRIGHTNESS DOWN TO NEW MOON (INDEX 4) = 0.0
		final float moon = ChlorideConfig.darkness.affectedByMoonPhase
                ? Math.abs(probe.getValue(EnvironmentAttributes.MOON_PHASE, 0f).index() - 4) * 0.25f : 0;
		final float moonInterpolated = (float) Mth.lerp(moon, ChlorideConfig.darkness.newMoonBright, ChlorideConfig.darkness.fullMoonBright);
		return Mth.lerp(oldWeight * oldWeight * oldWeight, moonInterpolated, 1f);
    }

	public static boolean enabled = false;
	private static final float[][] LUMINANCE = new float[16][16];

	/** Returns the lightmap pixel {@code c} scaled down to the luminance of its block and sky light, keeping its hue. */
	public static int darken(final int c, final int blockIndex, final int skyIndex) {
		final float lTarget = LUMINANCE[blockIndex][skyIndex];
		final float r = (c & 0xFF) / 255f;
		final float g = ((c >> 8) & 0xFF) / 255f;
		final float b = ((c >> 16) & 0xFF) / 255f;
		final float l = luminance(r, g, b);
		final float f = l > 0 ? Math.min(1, lTarget / l) : 0;

		return f == 1f ? c : 0xFF000000 | Math.round(f * r * 255) | (Math.round(f * g * 255) << 8) | (Math.round(f * b * 255) << 16);
	}

	/** Returns the perceived luminance of a color. */
	public static float luminance(final float r, final float g, final float b) {
		return r * 0.2126f + g * 0.7152f + b * 0.0722f;
	}

	/** Recomputes the luminance of every block and sky light level for this frame. */
	public static void updateLuminance(final float tickDelta, final Minecraft client, final GameRenderer gameRenderer, final float prevFlicker) {
		final ClientLevel level = client.level;
        if (level == null) return;

        final boolean isDarkOnLevel = Darkness.isDark(level);

		enabled = !(
                !isDarkOnLevel
				|| client.player.hasEffect(MobEffects.NIGHT_VISION)
				|| (client.player.hasEffect(MobEffects.CONDUIT_POWER) && client.player.getWaterVision() > 0)
				|| level.getSkyFlashTime() > 0
                || level.endFlashState() != null
        );

        if (!enabled) return;

        final float dimSkyFactor = Darkness.skyFactor(level);
        // SKY_LIGHT_FACTOR IS THE OLD getSkyDarken(1.0F) * 0.95 + 0.05, TURNED BACK INTO THE SKY DARKEN THIS CURVE WAS MADE FOR
        final float ambient = (client.gameRenderer.getMainCamera().attributeProbe().getValue(EnvironmentAttributes.SKY_LIGHT_FACTOR, 1.0F) - 0.05F) / 0.95F;
        final DimensionType dim = level.dimensionType();
        // EXTENDED BRIGHTNESS REPLACES THE VANILLA GAMMA HERE TOO, UNLIT PLACES STAY DARK BECAUSE THE CURVE SCALES IT BY THE LIGHT LEVEL
        final float brightness = ChlorideConfig.world.brightness > 100 ? ChlorideConfig.world.brightness / 100.0F : client.options.gamma().get().floatValue();

        for (int skyIndex = 0; skyIndex < 16; ++skyIndex) {
            float skyFactor = 1f - skyIndex / 15f;
            skyFactor = 1 - skyFactor * skyFactor * skyFactor * skyFactor;
            skyFactor *= dimSkyFactor;

            final var value = ChlorideConfig.darkness.mode.value;
            if (value == -1) throw new IllegalStateException("Darkness value can't be negative");

            float min = Math.max(skyFactor * 0.05f, value);
            final float rawAmbient = ambient * skyFactor;
            final float minAmbient = rawAmbient * (1 - min) + min;
            final float skyBase = LightTexture.getBrightness(dim, skyIndex) * minAmbient;

            min = Math.max(0.35f * skyFactor, value);
            final float v = skyBase * (rawAmbient * (1 - min) + min);
            float skyRed = v;
            float skyGreen = v;
            float skyBlue = skyBase;

            if (gameRenderer.getDarkenWorldAmount(tickDelta) > 0.0F) {
                final float skyDarkness = gameRenderer.getDarkenWorldAmount(tickDelta);
                skyRed = skyRed * (1.0F - skyDarkness) + skyRed * 0.7F * skyDarkness;
                skyGreen = skyGreen * (1.0F - skyDarkness) + skyGreen * 0.6F * skyDarkness;
                skyBlue = skyBlue * (1.0F - skyDarkness) + skyBlue * 0.6F * skyDarkness;
            }

            for (int blockIndex = 0; blockIndex < 16; ++blockIndex) {
                float blockFactor;

                blockFactor = 1f - blockIndex / 15f;
                blockFactor = 1 - blockFactor * blockFactor * blockFactor * blockFactor;

                final float blockBase = blockFactor * LightTexture.getBrightness(dim, blockIndex) * (prevFlicker * 0.1F + 1.5F);
                min = 0.4f * blockFactor;
                final float blockGreen = blockBase * ((blockBase * (1 - min) + min) * (1 - min) + min);
                final float blockBlue = blockBase * (blockBase * blockBase * (1 - min) + min);

                float red = skyRed + blockBase;
                float green = skyGreen + blockGreen;
                float blue = skyBlue + blockBlue;

                final float f = Math.max(skyFactor, blockFactor);
                min = 0.03f * f;
                red = red * (0.99F - min) + min;
                green = green * (0.99F - min) + min;
                blue = blue * (0.99F - min) + min;

                //the end
                if (level.dimension() == Level.END) {
                    red = skyFactor * 0.22F + blockBase * 0.75f;
                    green = skyFactor * 0.28F + blockGreen * 0.75f;
                    blue = skyFactor * 0.25F + blockBlue * 0.75f;
                }

                if (red > 1.0F) {
                    red = 1.0F;
                }

                if (green > 1.0F) {
                    green = 1.0F;
                }

                if (blue > 1.0F) {
                    blue = 1.0F;
                }

                final float gamma = brightness * f;
                float invRed = 1.0F - red;
                float invGreen = 1.0F - green;
                float invBlue = 1.0F - blue;
                invRed = 1.0F - invRed * invRed * invRed * invRed;
                invGreen = 1.0F - invGreen * invGreen * invGreen * invGreen;
                invBlue = 1.0F - invBlue * invBlue * invBlue * invBlue;
                red = red * (1.0F - gamma) + invRed * gamma;
                green = green * (1.0F - gamma) + invGreen * gamma;
                blue = blue * (1.0F - gamma) + invBlue * gamma;

                min = Math.max(0.03f * f, ChlorideConfig.darkness.mode.value);
                red = red * (0.99F - min) + min;
                green = green * (0.99F - min) + min;
                blue = blue * (0.99F - min) + min;

                red = Mth.clamp(red, 0.0f, 1.0f);
                green = Mth.clamp(green, 0.0f, 1.0f);
                blue = Mth.clamp(blue, 0.0f, 1.0f);

                LUMINANCE[blockIndex][skyIndex] = Darkness.luminance(red, green, blue);
            }
        }
    }

    /** Fills the 16x16 lightmap like lightmap.fsh does with the inputs of its LightmapInfo uniform, darkening every pixel. */
    public static void fillLightmap(final NativeImage pixels, final float ambientLight, final float skyFactor, final float blockFactor, final float nightVision,
                                    final float darknessScale, final float darkenWorld, final float brightness, final int skyLightColor, final Vector3fc ambientColor) {
        final float skyR = ARGB.redFloat(skyLightColor);
        final float skyG = ARGB.greenFloat(skyLightColor);
        final float skyB = ARGB.blueFloat(skyLightColor);

        // X IS THE BLOCK LIGHT AND Y THE SKY LIGHT, THE SAME LAYOUT THE SHADER WRITES
        for (int sky = 0; sky < 16; sky++) {
            final float skyBright = LightTexture.getBrightness(0.0F, sky) * skyFactor;

            for (int block = 0; block < 16; block++) {
                final float blockBright = LightTexture.getBrightness(0.0F, block) * blockFactor;

                // "CUBIC NONSENSE": BLOCK LIGHT DIPS TO YELLOWISH IN THE MIDDLE, WHITE WHEN SATURATED
                float r = blockBright;
                float g = blockBright * ((blockBright * 0.6F + 0.4F) * 0.6F + 0.4F);
                float b = blockBright * (blockBright * blockBright * 0.6F + 0.4F);

                r = Mth.lerp(ambientLight, r, ambientColor.x()) + skyR * skyBright;
                g = Mth.lerp(ambientLight, g, ambientColor.y()) + skyG * skyBright;
                b = Mth.lerp(ambientLight, b, ambientColor.z()) + skyB * skyBright;

                r = Mth.lerp(0.04F, r, 0.75F);
                g = Mth.lerp(0.04F, g, 0.75F);
                b = Mth.lerp(0.04F, b, 0.75F);

                if (ambientLight == 0.0F) {
                    r = Mth.lerp(darkenWorld, r, r * 0.7F);
                    g = Mth.lerp(darkenWorld, g, g * 0.6F);
                    b = Mth.lerp(darkenWorld, b, b * 0.6F);
                }

                if (nightVision > 0.0F) {
                    // SCALE UP UNIFORMLY UNTIL 1.0 IS HIT BY ONE OF THE CHANNELS
                    final float max = Math.max(r, Math.max(g, b));
                    if (max > 0.0F && max < 1.0F) {
                        final float scale = 1.0F / max;
                        r = Mth.lerp(nightVision, r, r * scale);
                        g = Mth.lerp(nightVision, g, g * scale);
                        b = Mth.lerp(nightVision, b, b * scale);
                    }
                }

                if (ambientLight == 0.0F) {
                    r -= darknessScale;
                    g -= darknessScale;
                    b -= darknessScale;
                }

                r = Mth.clamp(r, 0.0F, 1.0F);
                g = Mth.clamp(g, 0.0F, 1.0F);
                b = Mth.clamp(b, 0.0F, 1.0F);

                // notGamma() MIXED IN BY THE BRIGHTNESS SETTING
                final float max = Math.max(r, Math.max(g, b));
                if (max > 0.0F) {
                    final float maxInv = 1.0F - max;
                    final float scale = (1.0F - maxInv * maxInv * maxInv * maxInv) / max;
                    r = Mth.lerp(brightness, r, r * scale);
                    g = Mth.lerp(brightness, g, g * scale);
                    b = Mth.lerp(brightness, b, b * scale);
                }

                r = Mth.lerp(0.04F, r, 0.75F);
                g = Mth.lerp(0.04F, g, 0.75F);
                b = Mth.lerp(0.04F, b, 0.75F);

                // THE GPU TARGET CLAMPS FOR FREE, HERE A BRIGHTNESS ABOVE 100% WOULD SPILL A CHANNEL INTO ITS NEIGHBOUR
                r = Mth.clamp(r, 0.0F, 1.0F);
                g = Mth.clamp(g, 0.0F, 1.0F);
                b = Mth.clamp(b, 0.0F, 1.0F);

                // ABGR PACKING, THE LAYOUT BOTH NativeImage AND darken WORK WITH
                final int abgr = 0xFF000000
                        | ((int) (b * 255.0F + 0.5F) << 16)
                        | ((int) (g * 255.0F + 0.5F) << 8)
                        | (int) (r * 255.0F + 0.5F);
                pixels.setPixelABGR(block, sky, darken(abgr, block, sky));
            }
        }
    }

    public enum DarkMode {
        VANILLA(-1),
        DIM(0.18f),
        DARK(0.12f),
        DARKNESS(0.08f),
        BLACK(0.04f),
        BLACKNESS(0f);

        public final float value;
        DarkMode(final float value) { this.value = value; }
    }
}