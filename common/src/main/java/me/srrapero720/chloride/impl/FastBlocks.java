package me.srrapero720.chloride.impl;

import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.KnownPack;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;

import java.nio.file.Path;
import java.util.Optional;

public class FastBlocks {
    private static final boolean CHESTS_USABLE = !Chloride.installed("enhancedblockentities");

    /** True unless Enhanced Block Entities is installed, which already replaces the chest renderer. */
    public static boolean canUseOnChests() {
        return CHESTS_USABLE;
    }

    /** Creates the source of the built-in packs, added to the client pack repository by each loader. */
    public static RepositorySource source() {
        Chloride.LOGGER.info("Registering CHLORIDE built-in packs");
        final Pack beds = pack("solid_beds", "Chloride: Solid Beds");
        final Pack chests = pack("solid_chests", "Chloride: Solid Chests");

        // THE SOURCE RUNS ON EVERY REPOSITORY RELOAD AND THE PACKS ARE REQUIRED, SO EACH ONE FOLLOWS ITS
        // OPTION INSTEAD OF options.txt: A MISSING PACK LEFT CHESTS AND BEDS WITHOUT MODEL (ISSUE #189)
        return consumer -> {
            if (ChlorideConfig.fastBlocks.beds) consumer.accept(beds);
            if (ChlorideConfig.fastBlocks.chests && CHESTS_USABLE) consumer.accept(chests);
        };
    }

    private static Pack pack(final String name, final String title) {
        final Path root = Chloride.PLATFORM.resource("custom_packs/" + name);
        return Pack.readMetaAndCreate(
                new PackLocationInfo(Chloride.ID + "_" + name, Component.literal(title), PackSource.BUILT_IN, Optional.of(new KnownPack(Chloride.ID, name, "1.0.0"))),
                new PathPackResources.PathResourcesSupplier(root),
                PackType.CLIENT_RESOURCES,
                new PackSelectionConfig(true, Pack.Position.TOP, true)
        );
    }
}
