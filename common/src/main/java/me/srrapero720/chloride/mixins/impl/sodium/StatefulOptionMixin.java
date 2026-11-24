package me.srrapero720.chloride.mixins.impl.sodium;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import me.srrapero720.chloride.impl.GraphicsEngine;
import me.srrapero720.chloride.impl.sodium.salty.SaltyOptions;
import net.caffeinemc.mods.sodium.api.config.option.OptionFlag;
import net.caffeinemc.mods.sodium.client.config.structure.StatefulOption;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashSet;
import java.util.Set;

/**
 * Makes the options locked from the config refuse every change. Sodium only checks the enabled state in its
 * widgets, so a disabled option can still be reset to its default; every control and reset of every screen
 * ends in {@code modifyValue}, which is where a locked option is stopped.
 */
@Mixin(StatefulOption.class)
public class StatefulOptionMixin {
    @Unique private static final Identifier chloride$GRAPHICS_API = Identifier.parse("sodium:general.graphics_api");

    @Unique private boolean chloride$locked;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void chloride$resolveLock(final CallbackInfo ci) {
        this.chloride$locked = SaltyOptions.locked(((OptionAccessor) this).chloride$id());
    }

    @Inject(method = "modifyValue", at = @At("HEAD"), cancellable = true)
    private void chloride$refuseLocked(final Object value, final CallbackInfo ci) {
        if (this.chloride$locked) ci.cancel();
    }

    // THE GRAPHICS API APPLIES LIVE WHILE THE HOTSWAP IS ON, SO APPLYING IT ASKS FOR NO RESTART
    @ModifyReturnValue(method = "getFlags", at = @At("RETURN"))
    private Set<Identifier> chloride$liveGraphicsApi(final Set<Identifier> flags) {
        if (flags == null || !chloride$GRAPHICS_API.equals(((OptionAccessor) this).chloride$id()) || !GraphicsEngine.liveAfterApply()) return flags;
        final Set<Identifier> live = new HashSet<>(flags);
        live.remove(OptionFlag.REQUIRES_GAME_RESTART.getId());
        return live;
    }
}
