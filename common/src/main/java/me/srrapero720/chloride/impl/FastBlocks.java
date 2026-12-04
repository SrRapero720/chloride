package me.srrapero720.chloride.impl;

import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;

import java.nio.file.Path;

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
        // THIS VERSION HAS NO KNOWN PACKS AND TAKES THE SELECTION FLAGS (REQUIRED, FIXED AT THE TOP) ONE BY ONE
        final String id = Chloride.ID + "_" + name;
        final Pack.ResourcesSupplier resources = pack -> new PathPackResources(pack, root, true);
        return Pack.create(id, Component.literal(title), true, resources, Pack.readPackInfo(id, resources),
                PackType.CLIENT_RESOURCES, Pack.Position.TOP, true, PackSource.BUILT_IN);
    }
}
