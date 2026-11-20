package me.srrapero720.chloride.impl;

import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.ChlorideConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.BuiltInPackSource;
import net.minecraft.server.packs.repository.KnownPack;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforgespi.locating.IModFile;

import java.nio.file.Path;
import java.util.Optional;

@EventBusSubscriber(value = Dist.CLIENT, modid = Chloride.ID)
public class FastBlocks {
    private static final boolean CHESTS_USABLE = !Chloride.installed("enhancedblockentities");

    public static boolean canUseOnChests() {
        return CHESTS_USABLE;
    }

    @SubscribeEvent
    public static void registerResourcePacks(final AddPackFindersEvent e) {
        if (e.getPackType() != PackType.CLIENT_RESOURCES) return;
        Chloride.LOGGER.info("Registering CHLORIDE built-in packs");
        final IModFile file = ModList.get().getModContainerById(Chloride.ID).orElseThrow().getModInfo().getOwningFile().getFile();
        final Pack beds = pack(file, "solid_beds", "Chloride: Solid Beds");
        final Pack chests = pack(file, "solid_chests", "Chloride: Solid Chests");

        // THE SOURCE RUNS ON EVERY REPOSITORY RELOAD AND THE PACKS ARE REQUIRED, SO EACH ONE FOLLOWS ITS
        // OPTION INSTEAD OF options.txt: A MISSING PACK LEFT CHESTS AND BEDS WITHOUT MODEL (ISSUE #189)
        e.addRepositorySource(consumer -> {
            if (ChlorideConfig.fastBlocks.beds) consumer.accept(beds);
            if (ChlorideConfig.fastBlocks.chests && CHESTS_USABLE) consumer.accept(chests);
        });
    }

    private static Pack pack(final IModFile file, final String name, final String title) {
        final Path root = file.findResource("custom_packs/" + name);
        return Pack.readMetaAndCreate(
                new PackLocationInfo(Chloride.ID + "_" + name, Component.literal(title), PackSource.BUILT_IN, Optional.of(new KnownPack(Chloride.ID, name, "1.0.0"))),
                BuiltInPackSource.fromName(info -> new PathPackResources(info, root) {
                    @Override public boolean isHidden() { return false; }
                }),
                PackType.CLIENT_RESOURCES,
                new PackSelectionConfig(true, Pack.Position.TOP, true)
        );
    }
}
