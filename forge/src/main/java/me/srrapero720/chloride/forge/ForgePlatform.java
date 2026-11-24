package me.srrapero720.chloride.forge;

import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.Platform;
import me.srrapero720.chloride.api.events.FastModelSettingsUpdate;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLLoader;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;

public final class ForgePlatform implements Platform {

    @Override
    public boolean installed(final String modid) {
        // OCULUS DECLARES provides = ["iris"], WHICH FML 47 IGNORES, SO THE SHARED CODE ASKING FOR IRIS FINDS IT HERE
        return FMLLoader.getLoadingModList().getModFileById(modid) != null
                || modid.equals("iris") && FMLLoader.getLoadingModList().getModFileById("oculus") != null;
    }

    @Override
    public @Nullable String modName(final String modid) {
        final var mod = ModList.get().getModFileById(modid);
        return mod != null ? mod.getMods().get(0).getDisplayName() : null;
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
        MinecraftForge.EVENT_BUS.post(chests ? new FastModelSettingsUpdate.ChestEvent() : new FastModelSettingsUpdate.BedEvent());
    }
}
