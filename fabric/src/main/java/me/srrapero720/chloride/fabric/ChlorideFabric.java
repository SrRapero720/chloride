package me.srrapero720.chloride.fabric;

import me.srrapero720.chloride.Chloride;
import me.srrapero720.chloride.impl.Overlay;
import me.srrapero720.chloride.impl.Zoom;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;

// THE HOOKS FABRIC API HAS NO EVENT FOR LIVE IN THE fabric.mixins PACKAGE
public class ChlorideFabric implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        Chloride.LOGGER.info(Chloride.IT, "Chloride is here, lets make your experience taste-able");
        KeyMapping.Category.register(Zoom.CATEGORY.id());
        KeyBindingHelper.registerKeyBinding(Zoom.KEY);
        // DRAWN AFTER EVERY VANILLA ELEMENT, OVER THE HUD
        HudElementRegistry.addLast(Chloride.id("overlay"), (graphics, delta) -> Overlay.render(graphics));
        ClientLifecycleEvents.CLIENT_STARTED.register(mc -> Chloride.load());
    }
}
