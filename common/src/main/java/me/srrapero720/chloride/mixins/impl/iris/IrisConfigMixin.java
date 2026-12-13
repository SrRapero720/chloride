package me.srrapero720.chloride.mixins.impl.iris;

import me.srrapero720.chloride.impl.sodium.IrisShaders;
import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.irisshaders.iris.compat.sodium.config.IrisConfig;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static me.srrapero720.chloride.Chloride.LOGGER;

/**
 * Hooks the moment Iris declares its Sodium options, which is the only point where the swap of its shader
 * pack page can be queued no matter the order the config entry points run in.
 */
@Mixin(IrisConfig.class)
public class IrisConfigMixin {
    @Unique private static final Marker chloride$IT = MarkerManager.getMarker("IrisShaders");
    // SODIUM REGISTERS THE CONFIGS AGAIN ON EVERY SWITCH OF THE SETTINGS STYLE
    @Unique private static boolean chloride$warned;

    @Inject(method = "registerConfigLate", at = @At("HEAD"))
    private void chloride$integrateShaders(final ConfigBuilder builder, final CallbackInfo ci) {
        // SODIUM REGISTERS THE CONFIGS WHILE THE GAME FINISHES LOADING: A THROW THERE DROPS EVERY RESOURCE PACK, AND THE GAME
        // OF ISSUE #199 STAYED ON THE LOADING SCREEN. AN IRIS THAT LOST A MEMBER THE PAGE READS KEEPS ITS OWN PAGE INSTEAD
        try {
            IrisShaders.integrate(builder);
        } catch (final LinkageError e) {
            if (!chloride$warned) LOGGER.warn(chloride$IT, "Iris lacks a member the shader pack page reads, its own page stays", e);
            chloride$warned = true;
        }
    }
}
