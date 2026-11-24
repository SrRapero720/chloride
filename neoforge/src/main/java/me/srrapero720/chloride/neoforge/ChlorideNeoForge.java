package me.srrapero720.chloride.neoforge;

import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.ChlorideConfig;
import me.srrapero720.chloride.impl.FastBlocks;
import me.srrapero720.chloride.impl.GraphicsEngine;
import me.srrapero720.chloride.impl.HideNametag;
import me.srrapero720.chloride.impl.Overlay;
import me.srrapero720.chloride.impl.Zoom;
import net.minecraft.server.packs.PackType;
import net.minecraft.util.TriState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.client.event.FlipFrameEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.event.AddPackFindersEvent;

@Mod(Chloride.ID)
public class ChlorideNeoForge {

    public ChlorideNeoForge() {
        if (FMLLoader.getCurrent().getDist().isClient()) Chloride.LOGGER.info(Chloride.IT, "Chloride is here, lets make your experience taste-able");
        else Chloride.LOGGER.info(Chloride.IT, "Chloride is not intended to be on servers, loaded in inner mode");
    }

    // THE CLIENT HOOKS STAY IN THEIR OWN CLASS SO A DEDICATED SERVER NEVER LOADS THEM
    @EventBusSubscriber(modid = Chloride.ID, value = Dist.CLIENT)
    public static final class Client {

        @SubscribeEvent
        public static void setup(final FMLClientSetupEvent e) {
            // ENQUEUED TO RUN ON THE MAIN THREAD ONCE THE WINDOW IS READY
            e.enqueueWork(Chloride::load);
        }

        @SubscribeEvent
        public static void keys(final RegisterKeyMappingsEvent e) {
            Zoom.KEY.setKeyConflictContext(KeyConflictContext.IN_GAME);
            e.registerCategory(Zoom.CATEGORY);
            e.register(Zoom.KEY);
        }

        @SubscribeEvent
        public static void packs(final AddPackFindersEvent e) {
            if (e.getPackType() == PackType.CLIENT_RESOURCES) e.addRepositorySource(FastBlocks.source());
        }

        // THE WINDOW AND THE DEVICE ARE ONLY REBUILT AFTER A PRESENTED FRAME
        @SubscribeEvent
        public static void frame(final FlipFrameEvent e) {
            EarlyWindow.release();
            GraphicsEngine.onFrame();
        }

        @SubscribeEvent
        public static void overlay(final RenderGuiEvent.Pre e) {
            Overlay.render(e.getGuiGraphics());
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void nametag(final RenderNameTagEvent.CanRender e) {
            if (HideNametag.hidden(e.getEntityRenderer())) e.setCanRender(TriState.FALSE);
        }

        @SubscribeEvent
        public static void scroll(final InputEvent.MouseScrollingEvent e) {
            if (Zoom.canUseZoom() && ChlorideConfig.zoom.enabled) e.setCanceled(Zoom.scroll(e.getScrollDeltaY()));
        }

        @SubscribeEvent
        public static void fov(final ViewportEvent.ComputeFov e) {
            if (Zoom.canUseZoom() && ChlorideConfig.zoom.enabled) e.setFOV((float) Zoom.zoom(e.getFOV()));
        }
    }
}
