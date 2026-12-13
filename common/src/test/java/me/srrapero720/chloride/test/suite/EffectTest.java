package me.srrapero720.chloride.test.suite;

import com.mojang.blaze3d.platform.NativeImage;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.api.IParticleTypeData;
import me.srrapero720.chloride.api.IRenderableEntity;
import me.srrapero720.chloride.impl.Darkness;
import me.srrapero720.chloride.impl.EntityCulling;
import me.srrapero720.chloride.impl.Particles;
import me.srrapero720.chloride.impl.TrueBrightness;
import me.srrapero720.chloride.impl.Zoom;
import me.srrapero720.chloride.test.Harness;
import me.srrapero720.chloride.test.Probes;
import me.srrapero720.chloride.test.Protocol;
import net.caffeinemc.mods.sodium.client.model.light.data.HashLightDataCache;
import net.caffeinemc.mods.sodium.client.model.light.data.QuadLightData;
import net.caffeinemc.mods.sodium.client.model.light.smooth.SmoothLightPipeline;
import net.caffeinemc.mods.sodium.client.model.quad.ModelQuadView;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Verifies inside a world that the options reach the game: fog distances, entity limit, whitelists, particles, darkness, True Brightness, path shading, zoom and the profiler chart. */
public final class EffectTest {
    private static final int PIGS = 24;
    private static final int PIGS_S = 20;
    private static final int BLOCK_S = 5;
    // FRAMES A CHANGED OPTION GETS TO REACH THE SCREEN BEFORE A PROBE IS READ
    private static final int SETTLE_FRAMES = 5;
    private static final int SAMPLE_FRAMES = 30;
    private static final int STAY_FRAMES = 600;
    // THE LAST BLEND OF THE LIGHTMAP TOWARDS 0.75 LEAVES A WHITE PIXEL AT 0.99, ONLY A HIGHER GAMMA PUSHES A CHANNEL PAST IT
    private static final int FULLBRIGHT = 252;
    // "E: drawn/total" OF THE DEBUG SCREEN, THE ENTITIES THE GAME REALLY DREW
    private static final Pattern DRAWN = Pattern.compile("E: (\\d+)/");

    private EffectTest() {}

    /** Registers the tests of this suite. */
    public static void register() {
        Harness.test("fog.custom", Protocol.TAG_WORLD, "the custom fog start and end are the ones the terrain shader receives", () -> {
            Harness.render(() -> {
                ChlorideConfig.world.fog.enabled = true;
                ChlorideConfig.world.fog.custom = true;
                ChlorideConfig.world.fog.start = 7;
                ChlorideConfig.world.fog.end = 133;
            });
            final int before = Probes.fogs;
            Harness.frames(SETTLE_FRAMES);
            Harness.check(Probes.fogs > before, "the terrain fog was not set up, so the probe measures nothing");
            Harness.equal(7.0F, Probes.fogStart, "fog start");
            Harness.equal(133.0F, Probes.fogEnd, "fog end");
        });

        Harness.test("fog.off", Protocol.TAG_WORLD, "fog turned off pushes start and end out of sight, and vanilla fog comes back with it on", () -> {
            Harness.render(() -> {
                ChlorideConfig.world.fog.enabled = false;
                ChlorideConfig.world.fog.custom = false;
            });
            Harness.frames(SETTLE_FRAMES);
            Harness.equal(1_000_000.0F, Probes.fogStart, "fog start with fog off");
            Harness.equal(1_000_000.0F, Probes.fogEnd, "fog end with fog off");
            Harness.render(() -> ChlorideConfig.world.fog.enabled = true);
            Harness.frames(SETTLE_FRAMES);
            final float start = Probes.fogStart;
            final float end = Probes.fogEnd;
            Harness.note("vanilla fog " + start + " to " + end);
            Harness.check(start < end && end < 1_000_000.0F, "vanilla fog did not come back: " + start + " to " + end);
        });

        Harness.test("fog.band", Protocol.TAG_WORLD, "the world keeps drawing with the blue band off", () -> {
            Harness.render(() -> ChlorideConfig.world.fog.blueBand = false);
            final int before = Probes.fogs;
            Harness.frames(SAMPLE_FRAMES);
            Harness.check(Probes.fogs > before && Harness.read(() -> Minecraft.getInstance().level != null), "the world stopped drawing");
        });

        Harness.test("entity.nearest", Protocol.TAG_WORLD, "the entity limit keeps the nearest entities and always the camera one", () -> {
            pigs();
            Harness.render(() -> {
                final Minecraft mc = Minecraft.getInstance();
                final Camera camera = mc.gameRenderer.getMainCamera();
                final Vec3 position = camera.getPosition();
                final List<Entity> others = new ArrayList<>();
                for (final Entity entity: mc.level.entitiesForRendering()) if (entity != camera.getEntity()) others.add(entity);
                others.sort(Comparator.comparingDouble(entity -> entity.distanceToSqr(position)));
                for (final int limit: new int[] {0, 1, 2, 5, 12, PIGS - 1, PIGS, 100}) {
                    final List<Entity> nearest = EntityCulling.nearest(mc.level.entitiesForRendering(), camera, limit);
                    final int expected = Math.min(limit, others.size());
                    final double cut = expected == 0 ? -1.0 : others.get(expected - 1).distanceToSqr(position);
                    Harness.equal(expected + 1, nearest.size(), "entities kept with limit " + limit + " of " + others.size());
                    Harness.check(nearest.contains(camera.getEntity()), "limit " + limit + " dropped the camera entity");
                    for (final Entity entity: nearest) Harness.check(entity == camera.getEntity() || entity.distanceToSqr(position) <= cut, "limit " + limit + " kept an entity farther than the nearest " + expected);
                }
            });
        });

        Harness.test("entity.limit", Protocol.TAG_WORLD, "an entity limit of 5 draws 5 entities and no limit draws more", () -> {
            pigs();
            final Minecraft mc = Minecraft.getInstance();
            Harness.render(() -> ChlorideConfig.entities.culling.entityLimit = 5);
            Harness.frames(SETTLE_FRAMES);
            final String limited = Harness.read(mc.levelRenderer::getEntityStatistics);
            Harness.render(() -> ChlorideConfig.entities.culling.entityLimit = 512);
            Harness.frames(SETTLE_FRAMES);
            final String unlimited = Harness.read(mc.levelRenderer::getEntityStatistics);
            final Matcher few = DRAWN.matcher(limited);
            final Matcher all = DRAWN.matcher(unlimited);
            Harness.note(limited + " | " + unlimited);
            Harness.check(few.find() && all.find(), "the entity statistics changed their format");
            Harness.equal(5, Integer.parseInt(few.group(1)), "entities drawn with a limit of 5");
            Harness.check(Integer.parseInt(all.group(1)) > 5, "without a limit only " + all.group(1) + " entities were drawn");
        });

        Harness.test("whitelist.live", Protocol.TAG_WORLD, "the culling whitelists follow the config without a restart", () -> Harness.render(() -> {
            final IRenderableEntity pig = (IRenderableEntity) EntityType.PIG;
            final List<ResourceLocation> entities = ChlorideConfig.entities.culling.entityWhitelist;
            final boolean first = pig.chloride$whitelisted();
            ChlorideConfig.entities.culling.entityWhitelist = ChlorideConfig.toId("minecraft:pig");
            final boolean second = pig.chloride$whitelisted();
            ChlorideConfig.entities.culling.entityWhitelist = entities;
            Harness.check(!first && second && !pig.chloride$whitelisted(), "the entity whitelist answered " + first + ", " + second + " listed, " + pig.chloride$whitelisted() + " after");

            final IRenderableEntity chest = (IRenderableEntity) BlockEntityType.CHEST;
            final List<ResourceLocation> tiles = ChlorideConfig.entities.culling.tileEntityWhitelist;
            final boolean tileFirst = chest.chloride$whitelisted();
            ChlorideConfig.entities.culling.tileEntityWhitelist = ChlorideConfig.toId("minecraft:*");
            final boolean tileSecond = chest.chloride$whitelisted();
            ChlorideConfig.entities.culling.tileEntityWhitelist = tiles;
            Harness.check(!tileFirst && tileSecond && !chest.chloride$whitelisted(), "the block entity whitelist answered " + tileFirst + ", " + tileSecond + " with minecraft:all, " + chest.chloride$whitelisted() + " after");
        }));

        Harness.test("particle.list", Protocol.TAG_WORLD, "the particle list honours modid:all and is replaced, never edited, on every toggle", () -> Harness.render(() -> {
            final ResourceLocation flame = ResourceLocation.parse("minecraft:flame");
            final ResourceLocation smoke = ResourceLocation.parse("minecraft:smoke");
            final ResourceLocation all = ResourceLocation.parse("minecraft:all");
            final IParticleTypeData flameType = (IParticleTypeData) ParticleTypes.FLAME;
            final IParticleTypeData smokeType = (IParticleTypeData) ParticleTypes.SMOKE;

            ChlorideConfig.particles.disabled = new ArrayList<>();
            Harness.check(!Particles.disabled(flame) && !flameType.chloride$disabled() && !Particles.disabled(null), "an empty list disables a particle");
            ChlorideConfig.particles.disabled = new ArrayList<>(List.of(all));
            Harness.check(Particles.disabled(flame) && Particles.disabled(smoke) && flameType.chloride$disabled() && smokeType.chloride$disabled(), "minecraft:all leaves a vanilla particle on");

            // TURNING ONE PARTICLE ON SPLITS THE WILDCARD INTO THE REST OF ITS NAMESPACE, IN A NEW LIST
            final List<ResourceLocation> wildcard = ChlorideConfig.particles.disabled;
            Particles.toggle(flame, true);
            final List<ResourceLocation> split = ChlorideConfig.particles.disabled;
            Harness.check(split != wildcard && wildcard.size() == 1, "the toggle edited the list the config thread may be saving");
            Harness.check(!flameType.chloride$disabled() && smokeType.chloride$disabled() && !split.contains(all), "enabling flame under minecraft:all did not split the wildcard");
            Particles.toggle(flame, true);
            Harness.check(ChlorideConfig.particles.disabled == split, "enabling an enabled particle replaced the list");
            Particles.toggle(flame, false);
            final List<ResourceLocation> again = ChlorideConfig.particles.disabled;
            Harness.check(flameType.chloride$disabled() && again.size() == split.size() + 1, "disabling flame did not add it to the list");
            Particles.toggle(flame, false);
            Harness.check(ChlorideConfig.particles.disabled == again, "disabling a disabled particle replaced the list");
        }));

        Harness.test("darkness.blocklight", Protocol.TAG_WORLD, "Block Light Only takes the sky out of True Darkness", () -> {
            // THE FACTOR IS PRIVATE TO THE FEATURE, AND WHAT IT RETURNS IS WHAT THE LIGHTMAP GETS DARKENED BY
            final Method skyFactor = Darkness.class.getDeclaredMethod("skyFactor", Level.class);
            skyFactor.setAccessible(true);
            Harness.render(() -> {
                final Level level = Minecraft.getInstance().level;
                ChlorideConfig.darkness.mode = Darkness.DarkMode.DARK;
                ChlorideConfig.darkness.onOverworld = true;
                ChlorideConfig.darkness.blockLightOnly = true;
                final float only = (float) skyFactor.invoke(null, level);
                ChlorideConfig.darkness.blockLightOnly = false;
                final float both = (float) skyFactor.invoke(null, level);
                Harness.note("sky factor " + only + " with it on, " + both + " with it off");
                Harness.check(only == 0.0F && both > 0.0F, "the sky factor is " + only + " with Block Light Only and " + both + " without it");
            });
            Harness.frames(SAMPLE_FRAMES);
        });

        Harness.test("brightness.levels", Protocol.TAG_WORLD, "True Brightness replaces the Brightness setting, Brightest lights the whole lightmap and True Darkness follows it", () -> {
            final Minecraft mc = Minecraft.getInstance();
            final double gamma = Harness.read(() -> mc.options.gamma().get());
            try {
                final Lightmap dim = lightmap(TrueBrightness.OFF, 0.0);
                final Lightmap off = lightmap(TrueBrightness.OFF, 1.0);
                final Lightmap brighterDim = lightmap(TrueBrightness.BRIGHTER, 0.0);
                final Lightmap brighter = lightmap(TrueBrightness.BRIGHTER, 1.0);
                final Lightmap brightest = lightmap(TrueBrightness.BRIGHTEST, 1.0);
                Harness.note("darkest channel " + dim.darkest() + " and " + off.darkest() + " off at 0% and 100%, " + brighter.darkest() + " brighter, " + brightest.darkest() + " brightest");
                Harness.check(dim.darkest() < off.darkest(), "Off ignores the Brightness setting: darkest channel " + dim.darkest() + " at 0% and " + off.darkest() + " at 100%");
                Harness.equal(brighterDim.darkest(), brighter.darkest(), "darkest channel of Brighter at 0% and 100% Brightness");
                Harness.check(off.darkest() < brighter.darkest() && brighter.darkest() < brightest.darkest(), "darkest channel " + off.darkest() + " off, " + brighter.darkest() + " brighter and " + brightest.darkest() + " brightest");
                Harness.check(brightest.darkest() >= FULLBRIGHT, "Brightest left a channel at " + brightest.darkest());

                // TRUE DARKNESS BUILDS ITS OWN CURVE WITH THE SAME GAMMA, SCALED BY THE LIGHT LEVEL
                Harness.render(() -> {
                    ChlorideConfig.darkness.mode = Darkness.DarkMode.BLACKNESS;
                    ChlorideConfig.darkness.onOverworld = true;
                });
                final Lightmap darkOff = lightmap(TrueBrightness.OFF, 1.0);
                final Lightmap darkBrightest = lightmap(TrueBrightness.BRIGHTEST, 1.0);
                Harness.note("True Darkness curve " + darkOff.curve() + " off and " + darkBrightest.curve() + " brightest");
                Harness.check(darkBrightest.curve() > darkOff.curve(), "the True Darkness curve ignores True Brightness: " + darkOff.curve() + " off and " + darkBrightest.curve() + " brightest");
                Harness.equal(darkOff.darkest(), darkBrightest.darkest(), "darkest channel of an unlit place under True Darkness with Brightest");
            } finally {
                Harness.render(() -> mc.options.gamma().set(gamma));
            }
        });

        Harness.test("shading.paths", Protocol.TAG_WORLD, "Vanilla Path Lighting reads the path quad through Sodium and lights it the vanilla way", () -> {
            final Minecraft mc = Minecraft.getInstance();
            // A PATH SUNK INTO THE GROUND NEXT TO THE PLAYER, ITS FULL NEIGHBOURS OCCLUDE THE TOP THE VANILLA WAY
            final BlockPos pos = Harness.read(() -> BlockPos.containing(mc.player.getX() + 2.0, mc.player.getY() - 1.0, mc.player.getZ()));
            Harness.check(Harness.command("setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " minecraft:dirt_path"), "the path could not be placed");
            Harness.await("the path on the client", BLOCK_S, () -> mc.level.getBlockState(pos).is(Blocks.DIRT_PATH));
            Harness.render(() -> {
                final BlockState state = mc.level.getBlockState(pos);
                BakedQuad top = null;
                for (final BakedQuad quad: mc.getBlockRenderer().getBlockModel(state).getQuads(state, null, RandomSource.create(42L))) if (quad.getDirection() == Direction.UP) top = quad;
                Harness.check(top != null, "the path model has no top face");
                final float[] sodium = light(top, pos, false);
                final float[] vanilla = light(top, pos, true);
                Harness.note("top corners " + Arrays.toString(sodium) + " by Sodium, " + Arrays.toString(vanilla) + " the vanilla way");
                Harness.check(!Arrays.equals(sodium, vanilla), "Vanilla Path Lighting left Sodium's light: " + Arrays.toString(vanilla));
            });
        });

        Harness.test("zoom.divisor", Protocol.TAG_WORLD, "zoom divides the mouse turn while its key is held and never writes the sensitivity option", () -> {
            try {
                Harness.render(() -> {
                    final Minecraft mc = Minecraft.getInstance();
                    final double sensitivity = mc.options.sensitivity().get();
                    ChlorideConfig.zoom.enabled = true;
                    ChlorideConfig.zoom.smooth = false;
                    Zoom.KEY.setDown(true);
                    final double zoomed = Zoom.zoom(70.0);
                    final double held = Zoom.divisor();
                    Harness.equal(sensitivity, mc.options.sensitivity().get(), "the sensitivity option while zooming");
                    ChlorideConfig.zoom.enabled = false;
                    final double disabled = Zoom.divisor();
                    ChlorideConfig.zoom.enabled = true;
                    Zoom.KEY.setDown(false);
                    final double released = Zoom.divisor();
                    final double restored = Zoom.zoom(70.0);
                    Harness.note("fov 70 became " + zoomed + ", the turn is divided by " + held);
                    Harness.check(held > 1.0 && zoomed == 70.0 / held, "holding the key gave fov " + zoomed + " and divisor " + held);
                    Harness.check(disabled == 1.0 && released == 1.0 && restored == 70.0, "zoom off divides by " + disabled + ", a released key by " + released + " and gives fov " + restored);
                });
                // THE GAME READS THE FOV THROUGH THE HOOK OF THE LOADER, A FEW FRAMES WITH THE KEY HELD GO THROUGH IT
                Harness.render(() -> Zoom.KEY.setDown(true));
                Harness.frames(SAMPLE_FRAMES);
            } finally {
                Harness.render(() -> Zoom.KEY.setDown(false));
            }
        });

        Harness.test("pie.draws", Protocol.TAG_WORLD, "the profiler chart is drawn while its option is on and only then", () -> {
            Harness.render(() -> ChlorideConfig.ui.profilerPie = true);
            // THE FIRST FRAMES ONLY COLLECT THE NUMBERS THE CHART SHOWS
            Harness.frames(SETTLE_FRAMES);
            final int on = Probes.pies;
            Harness.frames(SAMPLE_FRAMES);
            final int shown = Probes.pies - on;
            Harness.render(() -> ChlorideConfig.ui.profilerPie = false);
            Harness.frames(SETTLE_FRAMES);
            final int off = Probes.pies;
            Harness.frames(SAMPLE_FRAMES);
            final int hidden = Probes.pies - off;
            Harness.note("charts in " + SAMPLE_FRAMES + " frames: " + shown + " on, " + hidden + " off");
            Harness.check(shown > 0, "the chart was never drawn with the option on");
            Harness.equal(0, hidden, "charts drawn with the option off");
        });

        Harness.test("world.stay", Protocol.TAG_WORLD, "the world keeps drawing for " + STAY_FRAMES + " frames with the default config", () -> {
            pigs();
            final int before = Probes.fogs;
            Harness.frames(STAY_FRAMES);
            Harness.check(Probes.fogs - before >= STAY_FRAMES / 2 && Harness.read(() -> Minecraft.getInstance().level != null), "the world stopped drawing after " + (Probes.fogs - before) + " frames");
        });
    }

    // SETS THE LEVEL AND THE VANILLA BRIGHTNESS, THEN READS THE LIGHTMAP THE GAME REBUILDS WITH THEM
    private static Lightmap lightmap(final TrueBrightness level, final double gamma) throws Exception {
        final Minecraft mc = Minecraft.getInstance();
        final LightTexture light = mc.gameRenderer.lightTexture();
        final Field pixels = LightTexture.class.getDeclaredField("lightPixels");
        pixels.setAccessible(true);
        Harness.render(() -> {
            ChlorideConfig.world.trueBrightness = level;
            mc.options.gamma().set(gamma);
            light.updateLightTexture = true;
        });
        Harness.await("the lightmap rebuild", 5, () -> !light.updateLightTexture);
        return Harness.read(() -> {
            final NativeImage image = (NativeImage) pixels.get(light);
            int darkest = 255;
            int curve = 0;
            // X IS THE BLOCK LIGHT AND Y THE SKY LIGHT
            for (int i = 0; i < 256; i++) {
                final int pixel = image.getPixelRGBA(i & 15, i >> 4);
                for (int shift = 0; shift < 24; shift += 8) darkest = Math.min(darkest, pixel >> shift & 0xFF);
                // WHITE DARKENED BY TRUE DARKNESS IS ITS TARGET LUMINANCE FOR THAT BLOCK AND SKY LIGHT
                curve += Darkness.darken(0xFFFFFFFF, i & 15, i >> 4) & 0xFF;
            }
            return new Lightmap(darkest, curve);
        });
    }

    // THE CORNER BRIGHTNESS SODIUM'S SMOOTH PIPELINE GIVES THE QUAD, BAKED QUADS ARE MODEL QUADS OF SODIUM
    private static float[] light(final BakedQuad quad, final BlockPos pos, final boolean vanillaPaths) {
        ChlorideConfig.world.shading.vanillaPaths = vanillaPaths;
        final QuadLightData out = new QuadLightData();
        new SmoothLightPipeline(new HashLightDataCache(Minecraft.getInstance().level)).calculate((ModelQuadView) (Object) quad, pos, out, null, Direction.UP, true, false);
        return out.br.clone();
    }

    // A ROW OF STILL PIGS IN FRONT OF THE PLAYER, WHO LOOKS EAST FROM THE SPOT THE HARNESS PUTS IT ON
    private static void pigs() throws Exception {
        final Minecraft mc = Minecraft.getInstance();
        for (int i = 0; i < PIGS; i++) Harness.check(Harness.command("execute at @p run summon minecraft:pig ~" + (4 + i) + " ~ ~" + (i % 5 - 2) + " {NoAI:1b}"), "pig " + i + " could not be summoned");
        Harness.await(PIGS + " pigs on the client", PIGS_S, () -> {
            int seen = 0;
            for (final Entity entity: mc.level.entitiesForRendering()) if (entity.getType() == EntityType.PIG) seen++;
            return seen >= PIGS;
        });
        Harness.frames(SETTLE_FRAMES);
    }

    // DARKEST CHANNEL OF THE LIGHTMAP AND SUM OF THE TRUE DARKNESS CURVE. THE DARKEST IS THE UNLIT PIXEL, WHICH NEITHER THE SKY NOR THE TORCH FLICKER MOVE
    private record Lightmap(int darkest, int curve) {}
}
