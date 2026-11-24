package me.srrapero720.chloride.forge;

import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.FastBlocks;
import me.srrapero720.chloride.impl.HideNametag;
import me.srrapero720.chloride.impl.LightUpdates;
import me.srrapero720.chloride.impl.Overlay;
import me.srrapero720.chloride.impl.Zoom;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.PackType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.loading.FMLLoader;

@Mod(Chloride.ID)
public class ChlorideForge {

    public ChlorideForge() {
        if (FMLLoader.getDist().isClient()) Chloride.LOGGER.info(Chloride.IT, "Chloride is here, lets make your experience taste-able");
        else Chloride.LOGGER.info(Chloride.IT, "Chloride is not intended to be on servers, loaded in inner mode");
    }

    // THE CLIENT HOOKS STAY IN THEIR OWN CLASS SO A DEDICATED SERVER NEVER LOADS THEM
    @Mod.EventBusSubscriber(modid = Chloride.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Client {

        @SubscribeEvent
        public static void setup(final FMLClientSetupEvent e) {
            // ENQUEUED TO RUN ON THE MAIN THREAD ONCE THE WINDOW IS READY
            e.enqueueWork(Chloride::load);
        }

        @SubscribeEvent
        public static void keys(final RegisterKeyMappingsEvent e) {
            Zoom.KEY.setKeyConflictContext(KeyConflictContext.IN_GAME);
            e.register(Zoom.KEY);
        }

        @SubscribeEvent
        public static void packs(final AddPackFindersEvent e) {
            if (e.getPackType() == PackType.CLIENT_RESOURCES) e.addRepositorySource(FastBlocks.source());
        }
    }

    // FORGE 47 DETECTS NO BUS, SO THE GAME EVENTS GET A SUBSCRIBER OF THEIR OWN
    @Mod.EventBusSubscriber(modid = Chloride.ID, value = Dist.CLIENT)
    public static final class Game {

        @SubscribeEvent
        public static void overlay(final RenderGuiEvent.Pre e) {
            Overlay.render(e.getGuiGraphics());
        }

        @SubscribeEvent
        public static void debugText(final CustomizeGuiOverlayEvent.DebugText e) {
            // FORGE POSTS IT ON EVERY FRAME, F3 OPEN OR NOT
            if (Minecraft.getInstance().options.renderDebug) LightUpdates.warn(e.getLeft());
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void nametag(final RenderNameTagEvent e) {
            if (HideNametag.hidden(e.getEntityRenderer())) e.setResult(Event.Result.DENY);
        }

        @SubscribeEvent
        public static void scroll(final InputEvent.MouseScrollingEvent e) {
            if (Zoom.canUseZoom() && ChlorideConfig.zoom.enabled) e.setCanceled(Zoom.scroll(e.getScrollDelta()));
        }

        @SubscribeEvent
        public static void fov(final ViewportEvent.ComputeFov e) {
            if (Zoom.canUseZoom() && ChlorideConfig.zoom.enabled) e.setFOV(Zoom.zoom(e.getFOV()));
        }
    }
}
