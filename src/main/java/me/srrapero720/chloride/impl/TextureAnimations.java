package me.srrapero720.chloride.impl;

import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.resources.ResourceLocation;

public final class TextureAnimations {
    private TextureAnimations() {}

    /** Group an animated sprite of the block atlas belongs to, each one with its own toggle. */
    public enum Kind {
        WATER, LAVA, FIRE, PORTAL, SCULK, OTHER;

        /** True while the sprites of this group keep animating. */
        public boolean enabled() {
            final ChlorideConfig.WorldConfig.AnimationsConfig config = ChlorideConfig.world.animations;
            if (!config.enabled) return false;
            return switch (this) {
                case WATER -> config.water;
                case LAVA -> config.lava;
                case FIRE -> config.fire;
                case PORTAL -> config.portal;
                case SCULK -> config.sculk;
                case OTHER -> config.other;
            };
        }
    }

    /** Resolves the group of a sprite from its texture name. */
    public static Kind kind(final ResourceLocation sprite) {
        final String path = sprite.getPath();
        final String file = path.substring(path.lastIndexOf('/') + 1);
        // FRAGMENTS REACH MODDED TEXTURES TOO, AND "fire" ALSO COVERS THE CAMPFIRE FLAMES AND LIT LOGS
        if (file.equals("water_still") || file.equals("water_flow")) return Kind.WATER;
        if (file.equals("lava_still") || file.equals("lava_flow")) return Kind.LAVA;
        if (file.equals("nether_portal")) return Kind.PORTAL;
        if (file.contains("sculk")) return Kind.SCULK;
        if (file.contains("fire")) return Kind.FIRE;
        return Kind.OTHER;
    }
}
