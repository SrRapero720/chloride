package me.srrapero720.chloride.fabric;

import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.Platform;
import net.fabricmc.loader.api.FabricLoader;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;

public final class FabricPlatform implements Platform {

    @Override
    public boolean installed(final String modid) {
        return FabricLoader.getInstance().isModLoaded(modid);
    }

    @Override
    public @Nullable String modName(final String modid) {
        return FabricLoader.getInstance().getModContainer(modid).map(mod -> mod.getMetadata().getName()).orElse(null);
    }

    @Override
    public Path gameDir() {
        return FabricLoader.getInstance().getGameDir();
    }

    @Override
    public Path resource(final String path) {
        return FabricLoader.getInstance().getModContainer(Chloride.ID).orElseThrow().findPath(path).orElseThrow();
    }

    @Override
    public void fastBlocksUpdated(final boolean chests) {
        // FABRIC HAS NO EVENT BUS TO ANNOUNCE IT ON
    }

    @Override
    public void resetGlCaches() {
        // FABRIC ADDS NO STATE CACHE TO THE ONES OF THE GAME
    }
}
