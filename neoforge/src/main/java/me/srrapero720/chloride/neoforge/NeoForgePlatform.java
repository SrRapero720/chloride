package me.srrapero720.chloride.neoforge;

import com.mojang.blaze3d.opengl.GlStateManager;
import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.Platform;
import me.srrapero720.chloride.api.events.FastModelSettingsUpdate;
import net.neoforged.fml.ModList;
import net.neoforged.fml.jarcontents.JarContents;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class NeoForgePlatform implements Platform {
    // CONTENT ROOTS OF THE CHLORIDE JAR, A JAR IS OPENED ONCE AS A ZIP FILE SYSTEM THAT STAYS OPEN WITH THE GAME
    private static volatile List<Path> roots;

    @Override
    public boolean installed(final String modid) {
        return FMLLoader.getCurrent().getLoadingModList().getModFileById(modid) != null;
    }

    @Override
    public @Nullable String modName(final String modid) {
        final var mod = ModList.get().getModFileById(modid);
        return mod != null ? mod.getMods().getFirst().getDisplayName() : null;
    }

    @Override
    public Path gameDir() {
        return FMLLoader.getCurrent().getGameDir();
    }

    @Override
    public Path resource(final String path) {
        // FML READS THE MOD JAR WITHOUT A FILE SYSTEM, SO EACH CONTENT ROOT IS OPENED AS ONE THE FIRST TIME
        // A ROOT IS THE JAR IN PRODUCTION AND A BUILD OUTPUT FOLDER IN DEV
        if (NeoForgePlatform.roots == null) {
            synchronized (NeoForgePlatform.class) {
                if (NeoForgePlatform.roots == null) {
                    final JarContents contents = ModList.get().getModContainerById(Chloride.ID).orElseThrow().getModInfo().getOwningFile().getFile().getContents();
                    final List<Path> opened = new ArrayList<>();
                    for (final Path root: contents.getContentRoots()) {
                        try {
                            opened.add(Files.isDirectory(root) ? root : FileSystems.newFileSystem(root).getPath("/"));
                        } catch (final IOException e) {
                            throw new UncheckedIOException("Cannot open " + root + ": " + e.getMessage(), e);
                        }
                    }
                    NeoForgePlatform.roots = List.copyOf(opened);
                }
            }
        }
        for (final Path root: NeoForgePlatform.roots) {
            final Path found = root.resolve(path);
            if (Files.exists(found)) return found;
        }
        throw new IllegalStateException("Chloride ships no " + path);
    }

    @Override
    public void fastBlocksUpdated(final boolean chests) {
        NeoForge.EVENT_BUS.post(chests ? new FastModelSettingsUpdate.ChestEvent() : new FastModelSettingsUpdate.BedEvent());
    }

    // NEOFORGE ADDS A STENCIL STATE CACHE TO THE ONES OF THE GAME
    @Override
    public void resetGlCaches() {
        GlStateManager.STENCIL.mode.enabled = false;
        GlStateManager.STENCIL.frontFunc = 519;
        GlStateManager.STENCIL.frontRef = 0;
        GlStateManager.STENCIL.frontReadMask = -1;
        GlStateManager.STENCIL.backFunc = 519;
        GlStateManager.STENCIL.backRef = 0;
        GlStateManager.STENCIL.backReadMask = -1;
        GlStateManager.STENCIL.writeMask = -1;
        GlStateManager.STENCIL.frontStencilFail = 7_680;
        GlStateManager.STENCIL.frontDepthFail = 7_680;
        GlStateManager.STENCIL.frontPass = 7_680;
        GlStateManager.STENCIL.backStencilFail = 7_680;
        GlStateManager.STENCIL.backDepthFail = 7_680;
        GlStateManager.STENCIL.backPass = 7_680;
    }
}
