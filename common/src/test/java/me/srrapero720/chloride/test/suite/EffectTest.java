package me.srrapero720.chloride.test.suite;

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
import net.caffeinemc.mods.sodium.client.model.light.data.ArrayLightDataCache;
import net.caffeinemc.mods.sodium.client.model.light.data.QuadLightData;
import net.caffeinemc.mods.sodium.client.model.light.smooth.SmoothLightPipeline;
import net.caffeinemc.mods.sodium.client.model.quad.ModelQuadView;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** Verifies inside a world that the options reach the game: fog distances, entity limit, whitelists, particles, darkness, True Brightness, path shading, zoom and the profiler chart. */
public final class EffectTest {
    private static final int PIGS = 24;
    private static final int PIGS_S = 20;
    private static final int BLOCK_S = 5;
    // FRAMES A CHANGED OPTION GETS TO REACH THE SCREEN BEFORE A PROBE IS READ
    private static final int SETTLE_FRAMES = 5;
    private static final int SAMPLE_FRAMES = 30;
    private static final int STAY_FRAMES = 600;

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

        // ON 26.4 THE BOSS FOG FLAG OF THE FOG DATA MAKES THE GAME SKIP THE SKY, SO FOG OFF HAS TO CLEAR IT TOO
        Harness.test("fog.boss", Protocol.TAG_WORLD, "fog turned off drops the boss fog a dragon fight asks for, and vanilla fog keeps it", () -> {
            final Field field = GameRenderer.class.getDeclaredField("fogRenderer");
            field.setAccessible(true);
            Harness.render(() -> {
                final Minecraft mc = Minecraft.getInstance();
                final FogRenderer fog = (FogRenderer) field.get(mc.gameRenderer);
                final Camera camera = mc.gameRenderer.mainCamera();
                final boolean vanilla = fog.setupFog(camera, mc.options.getEffectiveRenderDistance(), mc.getDeltaTracker(), 0.0F, mc.level, true).shouldCreateBossFog;
                ChlorideConfig.world.fog.enabled = false;
                final boolean off = fog.setupFog(camera, mc.options.getEffectiveRenderDistance(), mc.getDeltaTracker(), 0.0F, mc.level, true).shouldCreateBossFog;
                Harness.check(vanilla && !off, "boss fog " + vanilla + " with vanilla fog and " + off + " with fog off");
            });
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
                final Camera camera = mc.gameRenderer.mainCamera();
                final Vec3 position = camera.position();
                final List<Entity> others = new ArrayList<>();
                for (final Entity entity: mc.level.entitiesForRendering()) if (entity != camera.entity()) others.add(entity);
                others.sort(Comparator.comparingDouble(entity -> entity.distanceToSqr(position)));
                for (final int limit: new int[] {0, 1, 2, 5, 12, PIGS - 1, PIGS, 100}) {
                    final List<Entity> nearest = EntityCulling.nearest(mc.level.entitiesForRendering(), camera, limit);
                    final int expected = Math.min(limit, others.size());
                    final double cut = expected == 0 ? -1.0 : others.get(expected - 1).distanceToSqr(position);
                    Harness.equal(expected + 1, nearest.size(), "entities kept with limit " + limit + " of " + others.size());
                    Harness.check(nearest.contains(camera.entity()), "limit " + limit + " dropped the camera entity");
                    for (final Entity entity: nearest) Harness.check(entity == camera.entity() || entity.distanceToSqr(position) <= cut, "limit " + limit + " kept an entity farther than the nearest " + expected);
                }
            });
        });

        Harness.test("entity.limit", Protocol.TAG_WORLD, "an entity limit of 5 draws 5 entities and no limit draws more", () -> {
            pigs();
            final Minecraft mc = Minecraft.getInstance();
            Harness.render(() -> ChlorideConfig.entities.culling.entityLimit = 5);
            Harness.frames(SETTLE_FRAMES);
            final int limited = Harness.read(mc.levelExtractor::getRenderedEntityCount);
            Harness.render(() -> ChlorideConfig.entities.culling.entityLimit = 512);
            Harness.frames(SETTLE_FRAMES);
            final int unlimited = Harness.read(mc.levelExtractor::getRenderedEntityCount);
            Harness.note(limited + " entities drawn with the limit, " + unlimited + " without");
            Harness.equal(5, limited, "entities drawn with a limit of 5");
            Harness.check(unlimited > 5, "without a limit only " + unlimited + " entities were drawn");
        });

        Harness.test("whitelist.live", Protocol.TAG_WORLD, "the culling whitelists follow the config without a restart", () -> Harness.render(() -> {
            final IRenderableEntity pig = (IRenderableEntity) EntityTypes.PIG;
            final List<Identifier> entities = ChlorideConfig.entities.culling.entityWhitelist;
            final boolean first = pig.chloride$whitelisted();
            ChlorideConfig.entities.culling.entityWhitelist = ChlorideConfig.toId("minecraft:pig");
            final boolean second = pig.chloride$whitelisted();
            ChlorideConfig.entities.culling.entityWhitelist = entities;
            Harness.check(!first && second && !pig.chloride$whitelisted(), "the entity whitelist answered " + first + ", " + second + " listed, " + pig.chloride$whitelisted() + " after");

            final IRenderableEntity chest = (IRenderableEntity) BlockEntityTypes.CHEST;
            final List<Identifier> tiles = ChlorideConfig.entities.culling.tileEntityWhitelist;
            final boolean tileFirst = chest.chloride$whitelisted();
            ChlorideConfig.entities.culling.tileEntityWhitelist = ChlorideConfig.toId("minecraft:*");
            final boolean tileSecond = chest.chloride$whitelisted();
            ChlorideConfig.entities.culling.tileEntityWhitelist = tiles;
            Harness.check(!tileFirst && tileSecond && !chest.chloride$whitelisted(), "the block entity whitelist answered " + tileFirst + ", " + tileSecond + " with minecraft:all, " + chest.chloride$whitelisted() + " after");
        }));

        Harness.test("particle.list", Protocol.TAG_WORLD, "the particle list honours modid:all and is replaced, never edited, on every toggle", () -> Harness.render(() -> {
            final Identifier flame = Identifier.parse("minecraft:flame");
            final Identifier smoke = Identifier.parse("minecraft:smoke");
            final Identifier all = Identifier.parse("minecraft:all");
            final IParticleTypeData flameType = (IParticleTypeData) ParticleTypes.FLAME;
            final IParticleTypeData smokeType = (IParticleTypeData) ParticleTypes.SMOKE;

            ChlorideConfig.particles.disabled = new ArrayList<>();
            Harness.check(!Particles.disabled(flame) && !flameType.chloride$disabled() && !Particles.disabled(null), "an empty list disables a particle");
            ChlorideConfig.particles.disabled = new ArrayList<>(List.of(all));
            Harness.check(Particles.disabled(flame) && Particles.disabled(smoke) && flameType.chloride$disabled() && smokeType.chloride$disabled(), "minecraft:all leaves a vanilla particle on");

            // TURNING ONE PARTICLE ON SPLITS THE WILDCARD INTO THE REST OF ITS NAMESPACE, IN A NEW LIST
            final List<Identifier> wildcard = ChlorideConfig.particles.disabled;
            Particles.toggle(flame, true);
            final List<Identifier> split = ChlorideConfig.particles.disabled;
            Harness.check(split != wildcard && wildcard.size() == 1, "the toggle edited the list the config thread may be saving");
            Harness.check(!flameType.chloride$disabled() && smokeType.chloride$disabled() && !split.contains(all), "enabling flame under minecraft:all did not split the wildcard");
            Particles.toggle(flame, true);
            Harness.check(ChlorideConfig.particles.disabled == split, "enabling an enabled particle replaced the list");
            Particles.toggle(flame, false);
            final List<Identifier> again = ChlorideConfig.particles.disabled;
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

        Harness.test("brightness.levels", Protocol.TAG_WORLD, "True Brightness replaces the Brightness setting the lightmap receives and True Darkness follows it", () -> {
            final Minecraft mc = Minecraft.getInstance();
            final double gamma = Harness.read(() -> mc.options.gamma().get());
            try {
                final Lightmap dim = lightmap(TrueBrightness.OFF, 0.0);
                final Lightmap off = lightmap(TrueBrightness.OFF, 1.0);
                final Lightmap brighterDim = lightmap(TrueBrightness.BRIGHTER, 0.0);
                final Lightmap brighter = lightmap(TrueBrightness.BRIGHTER, 1.0);
                final Lightmap brightest = lightmap(TrueBrightness.BRIGHTEST, 1.0);
                Harness.note("gamma " + dim.gamma() + " and " + off.gamma() + " off at 0% and 100%, " + brighterDim.gamma() + " and " + brighter.gamma() + " brighter, " + brightest.gamma() + " brightest");
                Harness.equal(0.0F, dim.gamma(), "gamma of Off at 0% Brightness");
                Harness.equal(1.0F, off.gamma(), "gamma of Off at 100% Brightness");
                Harness.equal(5.0F, brighterDim.gamma(), "gamma of Brighter at 0% Brightness");
                Harness.equal(5.0F, brighter.gamma(), "gamma of Brighter at 100% Brightness");
                Harness.equal(15.0F, brightest.gamma(), "gamma of Brightest");

                // TRUE DARKNESS BUILDS ITS OWN CURVE WITH THE SAME GAMMA, SCALED BY THE LIGHT LEVEL
                Harness.render(() -> {
                    ChlorideConfig.darkness.mode = Darkness.DarkMode.BLACKNESS;
                    ChlorideConfig.darkness.onOverworld = true;
                });
                final Lightmap darkOff = lightmap(TrueBrightness.OFF, 1.0);
                final Lightmap darkBrightest = lightmap(TrueBrightness.BRIGHTEST, 1.0);
                Harness.note("True Darkness curve " + darkOff.curve() + " off and " + darkBrightest.curve() + " brightest");
                Harness.equal(15.0F, darkBrightest.gamma(), "gamma of Brightest under True Darkness");
                Harness.check(darkBrightest.curve() > darkOff.curve(), "the True Darkness curve ignores True Brightness: " + darkOff.curve() + " off and " + darkBrightest.curve() + " brightest");
                Harness.equal(darkOff.unlit(), darkBrightest.unlit(), "True Darkness curve of an unlit place with Brightest");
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
                final List<BlockStateModelPart> parts = new ArrayList<>();
                mc.getModelManager().getBlockStateModelSet().get(state).collectParts(RandomSource.create(42L), parts);
                BakedQuad top = null;
                for (final BlockStateModelPart part: parts) for (final BakedQuad quad: part.getQuads(null)) if (quad.direction() == Direction.UP) top = quad;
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

    // SETS THE LEVEL AND THE VANILLA BRIGHTNESS, THEN READS THE GAMMA OF THE LIGHTMAP THE GAME EXTRACTS WITH THEM
    private static Lightmap lightmap(final TrueBrightness level, final double gamma) throws Exception {
        final Minecraft mc = Minecraft.getInstance();
        Harness.render(() -> {
            ChlorideConfig.world.trueBrightness = level;
            mc.options.gamma().set(gamma);
        });
        // THE GAME EXTRACTS THE LIGHTMAP AGAIN AFTER EVERY TICK, AND TRUE DARKNESS BUILDS ITS OWN FROM THAT STATE
        final long tick = Harness.read(() -> mc.level.getGameTime());
        Harness.await("two ticks", 5, () -> mc.level.getGameTime() >= tick + 2);
        Harness.frames(SETTLE_FRAMES);
        return Harness.read(() -> measure(mc.gameRenderer.gameRenderState().lightmapRenderState.brightness));
    }

    // THE TRUE DARKNESS CURVE: WHITE DARKENED BY IT IS ITS TARGET LUMINANCE FOR EACH BLOCK AND SKY LIGHT
    private static Lightmap measure(final float gamma) {
        int curve = 0;
        for (int i = 0; i < 256; i++) curve += Darkness.darken(0xFFFFFFFF, i & 15, i >> 4) & 0xFF;
        return new Lightmap(gamma, curve, Darkness.darken(0xFFFFFFFF, 0, 0) & 0xFF);
    }

    // THE CORNER BRIGHTNESS SODIUM'S SMOOTH PIPELINE GIVES THE QUAD, BAKED QUADS ARE MODEL QUADS OF SODIUM
    private static float[] light(final BakedQuad quad, final BlockPos pos, final boolean vanillaPaths) {
        ChlorideConfig.world.shading.vanillaPaths = vanillaPaths;
        final QuadLightData out = new QuadLightData();
        // THE CACHE SODIUM BUILDS A SECTION WITH, IT HOLDS THE NEIGHBOURS AROUND THE SECTION TOO
        final ArrayLightDataCache cache = new ArrayLightDataCache(Minecraft.getInstance().level);
        cache.reset(SectionPos.of(pos));
        new SmoothLightPipeline(cache).calculate((ModelQuadView) (Object) quad, pos, out, null, Direction.UP, null, false);
        return out.br.clone();
    }

    // A ROW OF STILL PIGS IN FRONT OF THE PLAYER, WHO LOOKS EAST FROM THE SPOT THE HARNESS PUTS IT ON
    private static void pigs() throws Exception {
        final Minecraft mc = Minecraft.getInstance();
        for (int i = 0; i < PIGS; i++) Harness.check(Harness.command("execute at @p run summon minecraft:pig ~" + (4 + i) + " ~ ~" + (i % 5 - 2) + " {NoAI:1b}"), "pig " + i + " could not be summoned");
        Harness.await(PIGS + " pigs on the client", PIGS_S, () -> {
            int seen = 0;
            for (final Entity entity: mc.level.entitiesForRendering()) if (entity.getType() == EntityTypes.PIG) seen++;
            return seen >= PIGS;
        });
        Harness.frames(SETTLE_FRAMES);
    }

    // GAMMA THE LIGHTMAP GOT, SUM OF THE TRUE DARKNESS CURVE AND ITS VALUE WITHOUT ANY LIGHT
    private record Lightmap(float gamma, int curve, int unlit) {}
}
