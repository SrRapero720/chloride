package me.srrapero720.chloride.neoforge;

import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.Platform;
import me.srrapero720.chloride.api.events.FastModelSettingsUpdate;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;

public final class NeoForgePlatform implements Platform {

    @Override
    public boolean installed(final String modid) {
        return FMLLoader.getLoadingModList().getModFileById(modid) != null;
    }

    @Override
    public @Nullable String modName(final String modid) {
        final var mod = ModList.get().getModFileById(modid);
        return mod != null ? mod.getMods().getFirst().getDisplayName() : null;
    }

    @Override
    public Path gameDir() {
        return FMLLoader.getGamePath();
    }

    @Override
    public Path resource(final String path) {
        return ModList.get().getModContainerById(Chloride.ID).orElseThrow().getModInfo().getOwningFile().getFile().findResource(path);
    }

    @Override
    public void fastBlocksUpdated(final boolean chests) {
        NeoForge.EVENT_BUS.post(chests ? new FastModelSettingsUpdate.ChestEvent() : new FastModelSettingsUpdate.BedEvent());
    }
}
